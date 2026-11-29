/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*
* This library is free software; you can redistribute it and/or
* modify it under the terms of the GNU Lesser General Public
* License as published by the Free Software Foundation; either
* version 3 of the License, or (at your option) any later version.
*
* This library is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
* Lesser General Public License for more details.
*
* You should have received a copy of the GNU Lesser General Public
* License along with this library; if not, write to the Free Software
* Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
* MA 02110-1301  USA
 */
package org.javabeanstack.data;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Transient;

import org.javabeanstack.annotation.ColumnFunction;
import org.javabeanstack.annotation.ColumnSource;
import org.javabeanstack.util.Strings;

/**
 * Copia inversa <b>tabla → modelo de vista</b>: lleva cada fila de la tabla a
 * los valores de las columnas de un modelo de vista, en el orden de esas
 * columnas, <b>sin instanciar el modelo de vista</b> y sin consultar la vista
 * SQL. Es la operación contraria a {@code AbstractDataService.copyTo} (que
 * lleva una fila del modelo de vista a la tabla, en la importación), y la usa
 * la exportación a planilla.
 *
 * <p><b>Plan.</b> {@link #of(Class, Class)} arma <b>una sola vez</b> por par de
 * clases el plan de todas las columnas del modelo de vista: de dónde sale cada
 * una en la tabla, la expresión JPQL que la proyecta y qué conversión de tipo
 * hace falta. El plan es inmutable, queda en caché y se puede usar desde
 * varios hilos a la vez. La clase no usa {@code EntityManager}, metamodelo ni
 * {@code DataInfo}, ni toca la base.</p>
 *
 * <p><b>Proyección escalar.</b> La forma normal de leer es
 * {@link Selection#projectSelect(String, Map)}: toma la sentencia de la tabla
 * que arma el servicio ({@code getSelectCmd}: {@code select o from Tabla o
 * where ... order by ...}) y reemplaza su selección por las columnas del plan,
 * en su orden: {@code select o.fecha, o.moneda.idmoneda, (select ...), (expr)
 * from Tabla o where ... order by ...}. El {@code where}, el {@code order by}
 * (con los términos que reescribe {@link AssociationOrderBy} y su desempate) y
 * los límites de filas que ponga quien la ejecuta quedan como están. Cada fila
 * llega como un {@code Object[]} de escalares y
 * {@link Selection#values(Object[])} lo convierte a los tipos del modelo de
 * vista. <b>No se carga ninguna entidad</b>, así que tampoco se disparan sus
 * asociaciones {@code EAGER}: es una sola sentencia. Lo normal es recorrerla
 * entera con cursor ({@code forEachObjsByQuery} de {@code IDataLink} o del
 * servicio); paginarla también sirve, con una sentencia por página.</p>
 *
 * <p><b>Columnas del modelo de vista.</b> Los campos de instancia con
 * {@code @Column} y sin {@code @Transient}, de la superclase a la subclase y
 * en orden de declaración, salvo los {@code byte[]} (que se informan en
 * {@link #getBinaryColumns()}). Al modelo de vista <b>no se le exige</b>
 * {@code @Entity}, {@code IDataRow}, {@code @Table} ni {@code @Id}: solo
 * aporta la estructura.</p>
 *
 * <p><b>De dónde sale cada columna</b>, en este orden de precedencia, y qué se
 * proyecta:</p>
 * <ol>
 * <li>{@code org.javabeanstack.annotation.ColumnSource} con {@code path}: el
 * camino de atributos desde la fila ({@code moneda.codigo}); un tramo nulo da
 * nulo. Con {@code expression}: la expresión, entre paréntesis.</li>
 * <li>{@code org.javabeanstack.annotation.ColumnFunction} con fórmula vacía
 * o que no empieza con {@code fn_} ({@code :campo}): {@code o.campo} o, si la
 * tabla no lo tiene, el id de la asociación cuya {@code @JoinColumn} se llama
 * como la columna.</li>
 * <li>{@code ColumnFunction} {@code fn_*} con {@code classMapped}: el id de la
 * asociación {@code fieldMapped} o, sin él, la del nombre sin el prefijo
 * {@code id} ({@code idmoneda} → {@code o.moneda.idmoneda}); si la tabla no
 * tiene esa asociación, la de la columna de unión y, si tampoco, el escalar
 * del mismo nombre (la tabla que guarda la clave foránea como un
 * {@code Long}).</li>
 * <li>{@code ColumnFunction} {@code fn_*} sin {@code classMapped}: el id de
 * la fila: el atributo {@code fieldMapped}, el del mismo nombre o, si no
 * existe, el {@code @Id} de la tabla.</li>
 * <li>Sin anotación, por convención: el atributo del mismo nombre o, si no
 * existe, el id de la asociación cuya {@code @JoinColumn} coincide con la
 * columna.</li>
 * </ol>
 * <p>Ninguna regla toma un atributo de la tabla que no se persiste: un campo
 * {@code @Transient} o un getter sin campo (un valor calculado en Java, como
 * un total). Las reglas implícitas lo saltean; un
 * {@code @ColumnSource(path)} que pasa por uno es un error del plan, porque
 * JPQL no puede navegarlo. Lo calculado va por {@code expression}.</p>
 *
 * <p><b>Caminos sin perder filas.</b> Hibernate resuelve la navegación
 * implícita de un camino ({@code o.subrubro.codigo}) con un {@code join}
 * <b>interno</b>, que descarta las filas con la asociación nula, y un
 * {@code left join} explícito en el {@code from} vuelve ambiguos los atributos
 * sin calificar de los filtros del framework ({@code idempresa = 6}). Por eso
 * un camino que pasa por una asociación se proyecta como <b>subconsulta
 * escalar correlacionada por la clave foránea del primer salto</b>, la misma
 * forma que usa {@link AssociationOrderBy} para el orden:</p>
 * <pre>
 * moneda.codigo          →  (select jbs_vm7.codigo from Moneda jbs_vm7 where jbs_vm7 = o.moneda)
 * moneda.empresa.nombre  →  (select jbs_vm8.empresa.nombre from Moneda jbs_vm8 where jbs_vm8 = o.moneda)
 * moneda.idmoneda        →  o.moneda.idmoneda   (se lee de la clave foránea, sin join)
 * </pre>
 * <p>Si la asociación es nula, la subconsulta no encuentra nada y da nulo; los
 * saltos siguientes van <b>dentro</b> de la subconsulta, donde un {@code join}
 * interno solo hace que dé nulo. Cuando el primer salto no tiene una clave
 * foránea simple hacia la clave del destino (lado inverso, otra columna
 * referenciada, columnas compuestas), la subconsulta se correlaciona por la
 * raíz: {@code (select jbs_vmN.a.b from Tabla jbs_vmN where jbs_vmN = o)}.</p>
 *
 * <p><b>Tipos.</b> Si el tipo del origen no es el del campo de destino, se
 * admiten solo las conversiones numéricas que no pierden nada (un entero a un
 * entero más ancho o a {@code BigDecimal}; {@code Float} a {@code Double}) y
 * {@code Character} ↔ {@code String}; otra diferencia es un motivo del plan.
 * El tipo de una expresión recién se conoce con la primera fila: se convierte
 * de forma exacta (también a un entero más angosto si el valor cabe) y, si no
 * se puede, la conversión falla nombrando la columna. Los demás valores salen
 * tal como los da la base: un texto {@code char(n)} con su relleno, un lógico
 * como {@code Boolean}.</p>
 *
 * <p><b>Entidades ya leídas.</b> {@link Selection#values(Object)} hace la misma
 * copia sobre una entidad en memoria (una grilla no paginada, filas sin
 * grabar), leyendo por los getters: en un proxy de Hibernate los campos valen
 * nulo y es el getter el que el proxy atiende. Las expresiones no se pueden
 * calcular así.</p>
 *
 * <p>Uso típico:</p>
 * <pre>
 * ViewModelMapper.Selection columnas = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
 *         .selectExcluding(excluidas)
 *         .check();
 * String sentencia = columnas.projectSelect(servicio.getSelectCmd(sesion, Cotizacion.class, orden, filtro),
 *         servicio.getQueryConstants(unidad));
 * servicio.forEachObjsByQuery(sesion, sentencia, parametros, tope, 500, fila -&gt; {
 *     writer.writeRow(columnas.values(fila));
 *     return true;
 * });
 * </pre>
 *
 * @author Jorge Enciso
 */
public final class ViewModelMapper {

    /** Alias de la raíz en las sentencias del framework y en las expresiones. */
    public static final String ROOT_ALIAS = "o";

    /** Prefijo de los alias de las subconsultas de los caminos. */
    static final String ALIAS_PREFIX = "jbs_vm";

    /**
     * Comienzo de la sentencia que arma {@code getSelectCmd}: {@code select o}
     * seguido de {@code from} o de las columnas que un servicio ya agregó
     * ({@code select o, function(...) as status from ...}).
     */
    private static final Pattern SELECT_ROOT = Pattern.compile(
            "^\\s*select\\s+" + ROOT_ALIAS + "(?=\\s*,|\\s+from\\s)", Pattern.CASE_INSENSITIVE);

    /** Planes ya armados: por clase de la tabla, y dentro por modelo de vista. */
    private static final ClassValue<Map<Class<?>, ViewModelMapper>> CACHE
            = new ClassValue<Map<Class<?>, ViewModelMapper>>() {
        @Override
        protected Map<Class<?>, ViewModelMapper> computeValue(Class<?> type) {
            return new ConcurrentHashMap<>();
        }
    };

    /** De dónde sale el valor de una columna. */
    public enum Origin {
        /** {@code @ColumnSource(path)}: camino de atributos. */
        PATH,
        /** {@code @ColumnSource(expression)}: expresión de la consulta. */
        EXPRESSION,
        /** {@code @ColumnFunction} vacía o {@code :campo}: el mismo nombre. */
        SAME_NAME,
        /** {@code @ColumnFunction fn_*} con {@code classMapped}: id de la asociación. */
        ASSOCIATION_ID,
        /** {@code @ColumnFunction fn_*} sin {@code classMapped}: id de la fila. */
        ROW_ID,
        /** Sin anotación: mismo nombre o columna de unión de una asociación. */
        CONVENTION,
        /** Tabla y modelo de vista son la misma clase. */
        IDENTITY,
        /** Sin origen o con un origen que no sirve: ver el motivo. */
        NONE
    }

    /** Conversión del valor del origen al tipo del campo de destino. */
    private enum Conversion {
        NONE, NUMERIC, CHARACTER_TO_STRING, STRING_TO_CHARACTER, RUNTIME
    }

    private final Class<?> sourceType;
    private final Class<?> targetType;
    private final List<ColumnMapping> columns;
    private final Map<String, ColumnMapping> byName;
    private final List<String> binaryColumns;

    private ViewModelMapper(Class<?> sourceType, Class<?> targetType) {
        this.sourceType = sourceType;
        this.targetType = targetType;
        List<ColumnMapping> list = new ArrayList<>();
        List<String> binary = new ArrayList<>();
        for (Field field : columnFields(targetType)) {
            if (field.getType() == byte[].class || field.getType() == Byte[].class) {
                binary.add(field.getName());
                continue;
            }
            list.add(resolve(field, list.size() + 1));
        }
        Map<String, ColumnMapping> names = new HashMap<>();
        for (ColumnMapping column : list) {
            names.put(column.name.toLowerCase(Locale.ROOT), column);
            if (!column.columnName.isEmpty()) {
                names.putIfAbsent(column.columnName.toLowerCase(Locale.ROOT), column);
            }
        }
        this.columns = Collections.unmodifiableList(list);
        this.byName = Collections.unmodifiableMap(names);
        this.binaryColumns = Collections.unmodifiableList(binary);
    }

    /**
     * Devuelve el plan de copia de un par de clases; lo arma la primera vez y
     * después lo toma de la caché.
     *
     * @param sourceType clase de la entidad de la tabla (la que se recorre).
     * @param targetType clase del modelo de vista (la que da las columnas).
     * @return el plan, inmutable.
     * @throws IllegalArgumentException si alguna de las clases es nula.
     */
    public static ViewModelMapper of(Class<?> sourceType, Class<?> targetType) {
        if (sourceType == null || targetType == null) {
            throw new IllegalArgumentException("Falta la clase de la tabla o la del modelo de vista");
        }
        return CACHE.get(sourceType).computeIfAbsent(targetType,
                target -> new ViewModelMapper(sourceType, target));
    }

    /**
     * Devuelve la clase de la tabla.
     *
     * @return clase de la entidad que se recorre.
     */
    public Class<?> getSourceType() {
        return sourceType;
    }

    /**
     * Devuelve la clase del modelo de vista.
     *
     * @return clase que da las columnas.
     */
    public Class<?> getTargetType() {
        return targetType;
    }

    /**
     * Devuelve los nombres de todas las columnas del modelo de vista, en
     * orden, sin los {@code byte[]}.
     *
     * @return nombres de los atributos.
     */
    public List<String> getColumnNames() {
        List<String> result = new ArrayList<>(columns.size());
        for (ColumnMapping column : columns) {
            result.add(column.name);
        }
        return result;
    }

    /**
     * Devuelve las columnas {@code byte[]} del modelo de vista, que no entran
     * en el plan.
     *
     * @return nombres de los atributos binarios.
     */
    public List<String> getBinaryColumns() {
        return binaryColumns;
    }

    /**
     * Devuelve de dónde sale una columna.
     *
     * @param column nombre del atributo o de la columna, sin distinguir
     * mayúsculas.
     * @return el origen; {@link Origin#NONE} si no tiene uno válido.
     * @throws IllegalArgumentException si la columna no está en el plan.
     */
    public Origin getOrigin(String column) {
        return find(column).origin;
    }

    /**
     * Describe el origen de una columna, para informes de cobertura: el
     * camino, la expresión o el motivo por el que no tiene origen.
     *
     * @param column nombre del atributo o de la columna.
     * @return descripción del origen.
     * @throws IllegalArgumentException si la columna no está en el plan.
     */
    public String describeOrigin(String column) {
        ColumnMapping mapping = find(column);
        return mapping.problem != null ? mapping.problem : mapping.description;
    }

    /**
     * Devuelve la expresión JPQL con que se proyecta una columna, sin las
     * constantes de la unidad de persistencia resueltas.
     *
     * @param column nombre del atributo o de la columna.
     * @return la expresión, o {@code null} si la columna no tiene origen.
     * @throws IllegalArgumentException si la columna no está en el plan.
     */
    public String getSelectTerm(String column) {
        return find(column).jpql;
    }

    /**
     * Elige las columnas a convertir, en el orden pedido.
     *
     * @param columnNames atributos (o columnas) del modelo de vista.
     * @return la selección.
     * @throws IllegalArgumentException si la lista es nula o nombra una
     * columna que no está en el plan.
     */
    public Selection select(List<String> columnNames) {
        if (columnNames == null) {
            throw new IllegalArgumentException("Falta la lista de columnas");
        }
        List<ColumnMapping> selected = new ArrayList<>(columnNames.size());
        for (String name : columnNames) {
            selected.add(find(name));
        }
        return new Selection(this, selected);
    }

    /**
     * Elige todas las columnas del modelo de vista, en su orden, menos las
     * excluidas.
     *
     * @param excluded atributos o columnas que no se exportan, sin distinguir
     * mayúsculas; puede ser nulo. Los nombres que no corresponden a ninguna
     * columna se ignoran.
     * @return la selección.
     */
    public Selection selectExcluding(Collection<String> excluded) {
        Set<String> out = new HashSet<>();
        if (excluded != null) {
            for (String name : excluded) {
                if (name != null) {
                    out.add(name.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        List<ColumnMapping> selected = new ArrayList<>(columns.size());
        for (ColumnMapping column : columns) {
            if (out.contains(column.name.toLowerCase(Locale.ROOT))
                    || (!column.columnName.isEmpty() && out.contains(column.columnName.toLowerCase(Locale.ROOT)))) {
                continue;
            }
            selected.add(column);
        }
        return new Selection(this, selected);
    }

    private ColumnMapping find(String column) {
        ColumnMapping mapping = column == null ? null : byName.get(column.trim().toLowerCase(Locale.ROOT));
        if (mapping == null) {
            throw new IllegalArgumentException("«" + column + "» no es una columna de "
                    + targetType.getSimpleName());
        }
        return mapping;
    }

    // ----------------------------------------------------------------------
    // Armado del plan
    // ----------------------------------------------------------------------

    /**
     * Resuelve el origen de una columna del modelo de vista.
     *
     * @param field campo del modelo de vista.
     * @param position posición de la columna en el plan (base 1); numera el
     * alias de su subconsulta, si tiene.
     * @return el mapeo, con su motivo si no tiene origen válido.
     */
    private ColumnMapping resolve(Field field, int position) {
        Spec spec = new Spec(field.getName(), field.getAnnotation(Column.class), box(field.getType()),
                ALIAS_PREFIX + position);
        if (sourceType == targetType) {
            Attribute attribute = persistent(Attribute.find(sourceType, spec.name));
            if (attribute == null) {
                return spec.problem("no es un atributo persistente de " + sourceType.getSimpleName());
            }
            return spec.mapping(Origin.IDENTITY, spec.name, new Attribute[]{attribute}, Conversion.NONE,
                    ROOT_ALIAS + "." + spec.name);
        }
        ColumnSource source = field.getAnnotation(ColumnSource.class);
        if (source != null) {
            String path = source.path().trim();
            String expression = source.expression().trim();
            if (path.isEmpty() == expression.isEmpty()) {
                return spec.problem("@ColumnSource lleva path o expression, uno solo");
            }
            if (!path.isEmpty()) {
                return resolvePath(spec, path);
            }
            return new ColumnMapping(spec, Origin.EXPRESSION, "expresión: " + expression, new Attribute[0],
                    Conversion.RUNTIME, "(" + expression + ")", expression, null);
        }
        ColumnFunction function = field.getAnnotation(ColumnFunction.class);
        if (function != null) {
            String formula = function.formula().trim();
            if (formula.startsWith("fn_")) {
                if (!function.classMapped().trim().isEmpty()) {
                    return resolveAssociationId(spec, function);
                }
                return resolveRowId(spec, function.fieldMapped().trim());
            }
            return resolveSameName(spec, Origin.SAME_NAME);
        }
        return resolveSameName(spec, Origin.CONVENTION);
    }

    /**
     * El atributo del mismo nombre o, si no existe, el id de la asociación
     * cuya columna de unión se llama como la columna.
     */
    private ColumnMapping resolveSameName(Spec spec, Origin origin) {
        Attribute attribute = persistent(Attribute.find(sourceType, spec.name));
        if (attribute != null) {
            if (attribute.isAssociation()) {
                return spec.problem("el atributo «" + spec.name + "» de " + sourceType.getSimpleName()
                        + " es una asociación (" + attribute.type.getSimpleName() + "): falta @ColumnSource(path)");
            }
            return scalar(spec, origin, attribute);
        }
        Attribute association = associationByJoinColumn(spec.joinName(), spec.name);
        if (association != null) {
            return associationId(spec, origin, association);
        }
        return spec.problem("sin origen en " + sourceType.getSimpleName());
    }

    /** El id de la asociación de una fórmula {@code fn_*} con {@code classMapped}. */
    private ColumnMapping resolveAssociationId(Spec spec, ColumnFunction function) {
        String associationName = function.fieldMapped().trim();
        if (associationName.isEmpty()) {
            associationName = spec.name.startsWith("id") && spec.name.length() > 2 ? spec.name.substring(2) : spec.name;
        }
        Attribute attribute = persistent(Attribute.find(sourceType, associationName));
        if (attribute != null && attribute.isAssociation()) {
            return associationId(spec, Origin.ASSOCIATION_ID, attribute);
        }
        Attribute association = associationByJoinColumn(spec.joinName(), spec.name);
        if (association != null) {
            return associationId(spec, Origin.ASSOCIATION_ID, association);
        }
        //La tabla guarda la clave foránea como un escalar del mismo nombre
        //(idcajalog), sin asociación o con una asociación @Transient: es el mismo id.
        Attribute scalar = persistent(Attribute.find(sourceType, spec.name));
        if (scalar != null && !scalar.isAssociation()) {
            return scalar(spec, Origin.ASSOCIATION_ID, scalar);
        }
        if (attribute != null) {
            return spec.problem("el atributo «" + associationName + "» de " + sourceType.getSimpleName()
                    + " no es una asociación");
        }
        return spec.problem("no existe la asociación «" + associationName + "» en " + sourceType.getSimpleName());
    }

    /** El id de la fila de una fórmula {@code fn_*} sin {@code classMapped}. */
    private ColumnMapping resolveRowId(Spec spec, String fieldMapped) {
        String attributeName = fieldMapped.isEmpty() ? spec.name : fieldMapped;
        Attribute attribute = persistent(Attribute.find(sourceType, attributeName));
        if (attribute == null) {
            Field id = singleId(sourceType);
            attribute = id == null ? null : persistent(Attribute.find(sourceType, id.getName()));
        }
        if (attribute == null) {
            return spec.problem("no existe el atributo «" + attributeName + "» ni un @Id simple en "
                    + sourceType.getSimpleName());
        }
        if (attribute.isAssociation()) {
            return associationId(spec, Origin.ROW_ID, attribute);
        }
        return scalar(spec, Origin.ROW_ID, attribute);
    }

    /** Un camino de atributos de {@code @ColumnSource(path)}. */
    private ColumnMapping resolvePath(Spec spec, String path) {
        String[] segments = path.split("\\.", -1);
        Attribute[] steps = new Attribute[segments.length];
        Class<?> current = sourceType;
        boolean navigates = false;
        for (int i = 0; i < segments.length; i++) {
            String segment = segments[i].trim();
            if (segment.isEmpty()) {
                return spec.problem("camino mal escrito: «" + path + "»");
            }
            Attribute attribute = Attribute.find(current, segment);
            if (attribute == null) {
                return spec.problem("el tramo «" + segment + "» de «" + path + "» no existe en "
                        + current.getSimpleName());
            }
            if (persistent(attribute) == null) {
                return spec.problem("el tramo «" + segment + "» de «" + path + "» no se persiste en "
                        + current.getSimpleName() + " (@Transient o getter sin campo): usar expression");
            }
            if (i < segments.length - 1) {
                if (isCollection(attribute.type)) {
                    return spec.problem("el tramo «" + segment + "» de «" + path + "» es una colección");
                }
                if (isScalar(attribute.type)) {
                    return spec.problem("el tramo «" + segment + "» de «" + path + "» no es una asociación");
                }
                navigates |= attribute.isAssociation();
            }
            steps[i] = attribute;
            current = attribute.type;
        }
        String jpql;
        if (!navigates) {
            jpql = ROOT_ALIAS + "." + String.join(".", trimmed(segments, 0));
        } else if (steps.length == 2 && keyOfTarget(steps[0], steps[1])) {
            //asociacion.<clave>: Hibernate la lee de la clave foránea, sin join.
            jpql = ROOT_ALIAS + "." + steps[0].name + "." + steps[1].name;
        } else {
            jpql = correlated(spec, steps[0], String.join(".", trimmed(segments, 1)), String.join(".", trimmed(segments, 0)));
        }
        return leaf(spec, Origin.PATH, path, steps, jpql);
    }

    /** El id (o la columna referenciada) de la entidad de una asociación. */
    private ColumnMapping associationId(Spec spec, Origin origin, Attribute association) {
        Class<?> related = association.type;
        Attribute key = null;
        JoinColumn join = association.field == null ? null : association.field.getAnnotation(JoinColumn.class);
        String referenced = join == null ? "" : join.referencedColumnName().trim();
        if (!referenced.isEmpty()) {
            key = attributeByColumn(related, referenced);
        }
        if (key == null) {
            Field id = singleId(related);
            key = id == null ? null : Attribute.find(related, id.getName());
        }
        if (key == null) {
            return spec.problem("la asociación «" + association.name + "» no tiene un id simple en "
                    + related.getSimpleName());
        }
        String jpql = keyOfTarget(association, key)
                ? ROOT_ALIAS + "." + association.name + "." + key.name
                : correlated(spec, association, key.name, association.name + "." + key.name);
        return leaf(spec, origin, association.name + "." + key.name, new Attribute[]{association, key}, jpql);
    }

    /** Un atributo escalar de la raíz: {@code o.atributo}. */
    private ColumnMapping scalar(Spec spec, Origin origin, Attribute attribute) {
        return leaf(spec, origin, attribute.name, new Attribute[]{attribute}, ROOT_ALIAS + "." + attribute.name);
    }

    /**
     * Subconsulta escalar de un camino que navega una asociación:
     * correlacionada por la clave foránea del primer salto si es simple, y si
     * no, por la raíz.
     *
     * @param spec columna.
     * @param first primer tramo (una asociación).
     * @param rest camino desde la entidad del primer tramo.
     * @param full camino completo desde la raíz.
     * @return la subconsulta, entre paréntesis.
     */
    private String correlated(Spec spec, Attribute first, String rest, String full) {
        String alias = spec.alias;
        if (simpleForeignKey(first)) {
            return "(select " + alias + "." + rest + " from " + entityName(first.type) + " " + alias
                    + " where " + alias + " = " + ROOT_ALIAS + "." + first.name + ")";
        }
        return "(select " + alias + "." + full + " from " + entityName(sourceType) + " " + alias
                + " where " + alias + " = " + ROOT_ALIAS + ")";
    }

    /** Cierra un mapeo de camino con el control de tipos del último tramo. */
    private static ColumnMapping leaf(Spec spec, Origin origin, String description, Attribute[] steps, String jpql) {
        Class<?> leafType = box(steps[steps.length - 1].type);
        Conversion conversion = conversion(leafType, spec.type);
        if (conversion == null) {
            String kind = isScalar(leafType) ? leafType.getSimpleName()
                    : "una entidad (" + leafType.getSimpleName() + "): falta el atributo, por ejemplo «"
                    + description + ".codigo»,";
            return spec.problem("tipo incompatible: «" + description + "» es " + kind + " y la columna "
                    + spec.type.getSimpleName());
        }
        return spec.mapping(origin, description, steps, conversion, jpql);
    }

    /**
     * Indica si la asociación es el lado dueño de una clave foránea simple
     * hacia la clave del destino: una sola columna de unión, sin tabla
     * intermedia, que referencia la {@code @Id} simple de la entidad
     * relacionada. Solo entonces la subconsulta se puede correlacionar por la
     * asociación ({@code where jbs_vm = o.asociacion}).
     */
    private static boolean simpleForeignKey(Attribute association) {
        Field field = association.field;
        if (!association.isAssociation() || field.isAnnotationPresent(JoinColumns.class)
                || field.isAnnotationPresent(JoinTable.class)) {
            return false;
        }
        OneToOne oneToOne = field.getAnnotation(OneToOne.class);
        if (oneToOne != null && !oneToOne.mappedBy().isEmpty()) {
            return false;
        }
        Field id = singleId(association.type);
        if (id == null) {
            return false;
        }
        JoinColumn join = field.getAnnotation(JoinColumn.class);
        String referenced = join == null ? "" : join.referencedColumnName().trim();
        if (referenced.isEmpty()) {
            return true;
        }
        Column column = id.getAnnotation(Column.class);
        String idColumn = column == null || column.name().trim().isEmpty() ? id.getName() : column.name().trim();
        return referenced.equalsIgnoreCase(idColumn);
    }

    /**
     * Indica si {@code asociacion.<clave>} se lee de la clave foránea de la
     * raíz sin {@code join}: la asociación es una clave foránea simple hacia
     * la clave del destino, y {@code key} es esa clave.
     */
    private static boolean keyOfTarget(Attribute association, Attribute key) {
        if (!simpleForeignKey(association) || key.field == null) {
            return false;
        }
        Field id = singleId(association.type);
        return id != null && id.getName().equals(key.name);
    }

    /**
     * Busca la asociación a uno de la tabla cuya {@code @JoinColumn} se llama
     * como la columna (o como el atributo).
     */
    private Attribute associationByJoinColumn(String columnName, String name) {
        for (Field field : hierarchyFields(sourceType)) {
            if (!isAssociationField(field) || field.isAnnotationPresent(JoinColumns.class)
                    || field.isAnnotationPresent(Transient.class)) {
                continue;
            }
            JoinColumn join = field.getAnnotation(JoinColumn.class);
            if (join == null) {
                continue;
            }
            String joinName = join.name().trim();
            if (joinName.equalsIgnoreCase(columnName) || joinName.equalsIgnoreCase(name)) {
                return Attribute.find(sourceType, field.getName());
            }
        }
        return null;
    }

    /** Atributo de una clase cuya {@code @Column} tiene el nombre dado. */
    private static Attribute attributeByColumn(Class<?> type, String columnName) {
        for (Field field : hierarchyFields(type)) {
            Column column = field.getAnnotation(Column.class);
            if (column != null && column.name().trim().equalsIgnoreCase(columnName)) {
                return Attribute.find(type, field.getName());
            }
        }
        return null;
    }

    /** El único {@code @Id} de una clase; nulo si no tiene o es compuesto. */
    private static Field singleId(Class<?> type) {
        Field result = null;
        for (Field field : hierarchyFields(type)) {
            if (field.isAnnotationPresent(EmbeddedId.class)) {
                return null;
            }
            if (field.isAnnotationPresent(Id.class)) {
                if (result != null) {
                    return null;
                }
                result = field;
            }
        }
        return result;
    }

    /**
     * Descarta un atributo de la tabla que no se persiste: un campo
     * {@code @Transient} o un getter sin campo (un valor calculado en Java).
     *
     * @param attribute atributo encontrado, o {@code null}.
     * @return el mismo atributo, o {@code null} si no es persistente.
     */
    private static Attribute persistent(Attribute attribute) {
        return attribute == null || attribute.field == null || attribute.isTransient() ? null : attribute;
    }

    // ----------------------------------------------------------------------
    // Reflexión
    // ----------------------------------------------------------------------

    /**
     * Columnas del modelo de vista: campos de instancia con {@code @Column} y
     * sin {@code @Transient}, de la superclase a la subclase.
     *
     * @param type modelo de vista.
     * @return los campos, en orden.
     */
    static List<Field> columnFields(Class<?> type) {
        List<Field> result = new ArrayList<>();
        for (Field field : hierarchyFields(type)) {
            if (field.isAnnotationPresent(Column.class) && !field.isAnnotationPresent(Transient.class)) {
                result.add(field);
            }
        }
        return result;
    }

    /** Campos no estáticos ni sintéticos, de la superclase a la subclase. */
    private static List<Field> hierarchyFields(Class<?> type) {
        Deque<Class<?>> chain = new ArrayDeque<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            chain.push(c);
        }
        List<Field> result = new ArrayList<>();
        for (Class<?> c : chain) {
            for (Field field : c.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                    result.add(field);
                }
            }
        }
        return result;
    }

    /** Nombre de la entidad en JPQL: el de {@code @Entity}, o el simple de la clase. */
    private static String entityName(Class<?> type) {
        Entity entity = type.getAnnotation(Entity.class);
        return entity != null && !entity.name().trim().isEmpty() ? entity.name().trim() : type.getSimpleName();
    }

    private static List<String> trimmed(String[] segments, int from) {
        List<String> result = new ArrayList<>();
        for (int i = from; i < segments.length; i++) {
            result.add(segments[i].trim());
        }
        return result;
    }

    private static boolean isAssociationField(Field field) {
        return field != null && (field.isAnnotationPresent(ManyToOne.class) || field.isAnnotationPresent(OneToOne.class));
    }

    private static boolean isCollection(Class<?> type) {
        return Collection.class.isAssignableFrom(type) || Map.class.isAssignableFrom(type) || type.isArray();
    }

    private static boolean isScalar(Class<?> type) {
        Class<?> boxed = box(type);
        return boxed == String.class || boxed == Character.class || boxed == Boolean.class
                || Number.class.isAssignableFrom(boxed) || boxed.isEnum()
                || java.util.Date.class.isAssignableFrom(boxed) || boxed.getName().startsWith("java.time.");
    }

    private static Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        return type;
    }

    // ----------------------------------------------------------------------
    // Tipos
    // ----------------------------------------------------------------------

    /** Posición de los numéricos en la escala de anchos que no pierden nada. */
    private static int integralRank(Class<?> type) {
        if (type == Byte.class) {
            return 1;
        }
        if (type == Short.class) {
            return 2;
        }
        if (type == Integer.class) {
            return 3;
        }
        if (type == Long.class) {
            return 4;
        }
        if (type == BigInteger.class) {
            return 5;
        }
        return 0;
    }

    /**
     * Conversión que hace falta del tipo del origen al del destino.
     *
     * @return la conversión, o {@code null} si los tipos son incompatibles.
     */
    private static Conversion conversion(Class<?> from, Class<?> to) {
        if (to.isAssignableFrom(from)) {
            return Conversion.NONE;
        }
        int fromRank = integralRank(from);
        int toRank = integralRank(to);
        if (fromRank > 0 && (to == BigDecimal.class || (toRank > 0 && fromRank < toRank))) {
            return Conversion.NUMERIC;
        }
        if (from == Float.class && (to == Double.class || to == BigDecimal.class)) {
            return Conversion.NUMERIC;
        }
        if (from == Double.class && to == BigDecimal.class) {
            return Conversion.NUMERIC;
        }
        if (from == Character.class && to == String.class) {
            return Conversion.CHARACTER_TO_STRING;
        }
        if (from == String.class && to == Character.class) {
            return Conversion.STRING_TO_CHARACTER;
        }
        return null;
    }

    /**
     * Convierte un valor al tipo de la columna.
     *
     * @param value valor del origen.
     * @param column columna destino.
     * @return el valor convertido.
     * @throws IllegalStateException si la conversión perdería información o
     * los tipos no se pueden convertir.
     */
    private static Object convert(Object value, ColumnMapping column) {
        if (value == null) {
            return null;
        }
        if (column.type.isInstance(value)) {
            return value;
        }
        switch (column.conversion) {
            case CHARACTER_TO_STRING:
                return value.toString();
            case STRING_TO_CHARACTER:
                return toCharacter(value, column);
            case NUMERIC:
                return toNumber((Number) value, column);
            default:
                // RUNTIME (expresiones) o un valor de otro tipo que el
                // declarado por el atributo: se convierte de forma exacta.
                if (value instanceof Number && Number.class.isAssignableFrom(column.type)) {
                    return toNumber((Number) value, column);
                }
                if (value instanceof Character && column.type == String.class) {
                    return value.toString();
                }
                if (value instanceof String && column.type == Character.class) {
                    return toCharacter(value, column);
                }
                throw new IllegalStateException("La columna «" + column.name + "» recibió "
                        + value.getClass().getSimpleName() + " y la columna es " + column.type.getSimpleName());
        }
    }

    private static Character toCharacter(Object value, ColumnMapping column) {
        String text = value.toString();
        if (text.isEmpty()) {
            return null;
        }
        if (text.length() > 1) {
            throw new IllegalStateException("El valor de la columna «" + column.name
                    + "» tiene más de un carácter y la columna es Character");
        }
        return text.charAt(0);
    }

    /** Conversión numérica exacta: falla si el valor no cabe sin perder nada. */
    private static Number toNumber(Number value, ColumnMapping column) {
        Class<?> to = column.type;
        if (to.isInstance(value)) {
            return value;
        }
        try {
            BigDecimal decimal = value instanceof BigDecimal ? (BigDecimal) value : new BigDecimal(value.toString());
            if (to == BigDecimal.class) {
                return decimal;
            }
            if (to == Long.class) {
                return decimal.longValueExact();
            }
            if (to == Integer.class) {
                return decimal.intValueExact();
            }
            if (to == Short.class) {
                return decimal.shortValueExact();
            }
            if (to == Byte.class) {
                return decimal.byteValueExact();
            }
            if (to == BigInteger.class) {
                return decimal.toBigIntegerExact();
            }
            if (to == Double.class) {
                double result = decimal.doubleValue();
                if (new BigDecimal(Double.toString(result)).compareTo(decimal) == 0) {
                    return result;
                }
            } else if (to == Float.class) {
                float result = decimal.floatValue();
                if (new BigDecimal(Float.toString(result)).compareTo(decimal) == 0) {
                    return result;
                }
            }
        } catch (ArithmeticException | NumberFormatException ex) {
            // Se informa abajo, con la columna.
        }
        throw new IllegalStateException("El valor " + value + " de la columna «" + column.name
                + "» no se puede llevar a " + to.getSimpleName() + " sin perder información");
    }

    // ----------------------------------------------------------------------
    // Tipos internos
    // ----------------------------------------------------------------------

    /** Atributo de una clase y la forma de leerlo (getter o, si no hay, campo). */
    private static final class Attribute {
        private final String name;
        private final Class<?> type;
        private final Field field;
        private final AccessibleObject reader;

        private Attribute(String name, Class<?> type, Field field, AccessibleObject reader) {
            this.name = name;
            this.type = type;
            this.field = field;
            this.reader = reader;
        }

        /**
         * Busca un atributo por su nombre exacto: el campo en la jerarquía y su
         * getter público ({@code getX} o, si es lógico, {@code isX}).
         *
         * @return el atributo, o {@code null} si no hay campo ni getter.
         */
        static Attribute find(Class<?> type, String name) {
            Field field = null;
            for (Class<?> c = type; c != null && c != Object.class && field == null; c = c.getSuperclass()) {
                try {
                    Field candidate = c.getDeclaredField(name);
                    if (!Modifier.isStatic(candidate.getModifiers())) {
                        field = candidate;
                    }
                } catch (NoSuchFieldException ex) {
                    // Se sigue con la superclase.
                }
            }
            Method getter = getter(type, name);
            if (getter != null) {
                return new Attribute(name, field != null ? field.getType() : getter.getReturnType(), field, getter);
            }
            if (field != null) {
                field.setAccessible(true);
                return new Attribute(name, field.getType(), field, field);
            }
            return null;
        }

        private static Method getter(Class<?> type, String name) {
            String suffix = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            for (String prefix : new String[]{"get", "is"}) {
                try {
                    Method method = type.getMethod(prefix + suffix);
                    if (method.getReturnType() != void.class && !Modifier.isStatic(method.getModifiers())
                            && ("get".equals(prefix) || box(method.getReturnType()) == Boolean.class)) {
                        return method;
                    }
                } catch (NoSuchMethodException ex) {
                    // Se prueba con el otro prefijo.
                }
            }
            return null;
        }

        boolean isAssociation() {
            return isAssociationField(field);
        }

        boolean isTransient() {
            return field != null && field.isAnnotationPresent(Transient.class);
        }

        Object read(Object target) {
            try {
                if (reader instanceof Method) {
                    return ((Method) reader).invoke(target);
                }
                return ((Field) reader).get(target);
            } catch (InvocationTargetException ex) {
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                throw new IllegalStateException("No se pudo leer «" + name + "»: " + cause.getMessage(), cause);
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException("No se pudo leer «" + name + "»: " + ex.getMessage(), ex);
            }
        }
    }

    /** Datos de la columna del modelo de vista mientras se resuelve su origen. */
    private static final class Spec {
        private final String name;
        private final String columnName;
        private final Class<?> type;
        private final String alias;

        private Spec(String name, Column column, Class<?> type, String alias) {
            this.name = name;
            this.columnName = column == null ? "" : column.name().trim();
            this.type = type;
            this.alias = alias;
        }

        /** Nombre con el que se busca la columna de unión. */
        String joinName() {
            return columnName.isEmpty() ? name : columnName;
        }

        ColumnMapping problem(String problem) {
            return new ColumnMapping(this, Origin.NONE, null, new Attribute[0], Conversion.NONE, null, null, problem);
        }

        ColumnMapping mapping(Origin origin, String description, Attribute[] steps, Conversion conversion,
                String jpql) {
            return new ColumnMapping(this, origin, description, steps, conversion, jpql, null, null);
        }
    }

    /** Plan de una columna del modelo de vista. */
    private static final class ColumnMapping {
        private final String name;
        private final String columnName;
        private final Class<?> type;
        private final Origin origin;
        private final String description;
        private final Attribute[] steps;
        private final Conversion conversion;
        private final String jpql;
        private final String expression;
        private final String problem;

        private ColumnMapping(Spec spec, Origin origin, String description, Attribute[] steps,
                Conversion conversion, String jpql, String expression, String problem) {
            this.name = spec.name;
            this.columnName = spec.columnName;
            this.type = spec.type;
            this.origin = origin;
            this.description = description;
            this.steps = steps;
            this.conversion = conversion;
            this.jpql = jpql;
            this.expression = expression;
            this.problem = problem;
        }

        Object read(Object row) {
            Object value = row;
            for (Attribute step : steps) {
                if (value == null) {
                    return null;
                }
                value = step.read(value);
            }
            return convert(value, this);
        }
    }

    /**
     * Columnas elegidas de un plan, listas para proyectar la consulta y
     * convertir sus filas. Es inmutable y se puede usar desde varios hilos.
     */
    public static final class Selection {
        private final ViewModelMapper mapper;
        private final List<ColumnMapping> columns;

        private Selection(ViewModelMapper mapper, List<ColumnMapping> columns) {
            this.mapper = mapper;
            this.columns = Collections.unmodifiableList(new ArrayList<>(columns));
        }

        /**
         * Devuelve los nombres de las columnas elegidas, en orden.
         *
         * @return nombres de los atributos del modelo de vista.
         */
        public List<String> getColumnNames() {
            List<String> result = new ArrayList<>(columns.size());
            for (ColumnMapping column : columns) {
                result.add(column.name);
            }
            return result;
        }

        /**
         * Devuelve el tipo (con los primitivos como su clase) de cada columna
         * elegida, en orden; es el que va al escritor de la planilla.
         *
         * @return tipos de las columnas.
         */
        public List<Class<?>> getColumnTypes() {
            List<Class<?>> result = new ArrayList<>(columns.size());
            for (ColumnMapping column : columns) {
                result.add(column.type);
            }
            return result;
        }

        /**
         * Devuelve las columnas elegidas que no tienen un origen válido, con
         * su motivo, en el orden de las columnas.
         *
         * @return motivo por columna; vacío si todas tienen origen.
         */
        public Map<String, String> getProblems() {
            Map<String, String> result = new LinkedHashMap<>();
            for (ColumnMapping column : columns) {
                if (column.problem != null) {
                    result.put(column.name, column.problem);
                }
            }
            return result;
        }

        /**
         * Devuelve los nombres de las columnas elegidas sin origen válido.
         *
         * @return nombres, en orden; vacío si todas tienen origen.
         */
        public List<String> getMissingColumns() {
            return new ArrayList<>(getProblems().keySet());
        }

        /**
         * Indica si todas las columnas elegidas tienen un origen válido.
         *
         * @return {@code true} si se puede proyectar y convertir.
         */
        public boolean isValid() {
            return getProblems().isEmpty();
        }

        /**
         * Verifica que todas las columnas elegidas tengan un origen válido.
         *
         * @return esta misma selección, para encadenar.
         * @throws MappingException con la lista de columnas sin origen y sus
         * motivos.
         */
        public Selection check() {
            Map<String, String> problems = getProblems();
            if (!problems.isEmpty()) {
                throw new MappingException(mapper.sourceType, mapper.targetType, problems);
            }
            return this;
        }

        /**
         * Indica si alguna columna elegida es una expresión: esas solo se
         * pueden leer con la sentencia proyectada.
         *
         * @return {@code true} si hay expresiones.
         */
        public boolean hasExpressions() {
            for (ColumnMapping column : columns) {
                if (column.origin == Origin.EXPRESSION) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Devuelve la lista de la selección: la expresión JPQL de cada
         * columna, en su orden, separadas por coma.
         *
         * @param constants constantes de la unidad de persistencia
         * ({@code schema}, {@code schemacatalog}...) para los marcadores
         * {@code {clave}} de las expresiones; puede ser nulo.
         * @return la lista de la selección.
         * @throws MappingException si alguna columna no tiene origen.
         */
        public String getSelectList(Map<String, String> constants) {
            check();
            StringBuilder list = new StringBuilder();
            for (ColumnMapping column : columns) {
                if (list.length() > 0) {
                    list.append(", ");
                }
                list.append(column.origin == Origin.EXPRESSION ? Strings.textMerge(column.jpql, constants)
                        : column.jpql);
            }
            return list.toString();
        }

        /**
         * Reemplaza la selección de la sentencia de la tabla por las columnas
         * elegidas: {@code select o from Tabla o where ... order by ...} pasa a
         * {@code select <columnas> from Tabla o where ... order by ...}. El
         * {@code from}, el {@code where}, el {@code order by} (con los
         * términos de {@link AssociationOrderBy} y su desempate) y la
         * paginación no cambian.
         *
         * <p><b>Servicio que ya proyecta.</b> Si la sentencia trae columnas
         * agregadas por el servicio ({@code select o, function(...) as status
         * from ...}, como {@code ItemmovimientoSrv}), se <b>reemplazan</b>: el
         * servicio las agrega para completar la entidad que carga, y acá no se
         * carga ninguna; una columna del modelo de vista que necesite ese
         * valor lo declara con {@code @ColumnSource(expression)}. Un parámetro
         * que solo usaba esa columna ({@code :today}) queda sin uso y el DAO no
         * lo asigna.</p>
         *
         * @param selectCmd sentencia de la tabla, con la forma de
         * {@code getSelectCmd}: {@code select o from <Entidad> o ...} o
         * {@code select o, <columnas> from <Entidad> o ...}.
         * @param constants constantes de la unidad de persistencia para los
         * marcadores {@code {clave}} de las expresiones; puede ser nulo.
         * @return la sentencia proyectada.
         * @throws IllegalArgumentException si la sentencia es nula o no tiene
         * esa forma.
         * @throws MappingException si alguna columna no tiene origen.
         */
        public String projectSelect(String selectCmd, Map<String, String> constants) {
            if (selectCmd == null) {
                throw new IllegalArgumentException("Falta la sentencia de la tabla");
            }
            if (columns.isEmpty()) {
                throw new IllegalArgumentException("La selección no tiene columnas");
            }
            Matcher matcher = SELECT_ROOT.matcher(selectCmd);
            if (!matcher.find()) {
                throw new IllegalArgumentException("La sentencia no empieza con «select " + ROOT_ALIAS
                        + " from» ni con «select " + ROOT_ALIAS + ",»: " + selectCmd);
            }
            int from = topLevelFrom(selectCmd, matcher.end());
            if (from < 0) {
                throw new IllegalArgumentException("La sentencia no tiene «from»: " + selectCmd);
            }
            return "select " + getSelectList(constants) + " " + selectCmd.substring(from);
        }

        /**
         * Posición del {@code from} de la sentencia principal: el primero que
         * no está dentro de paréntesis ni de un literal de texto.
         */
        private static int topLevelFrom(String text, int start) {
            int depth = 0;
            boolean quoted = false;
            for (int i = start; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\'') {
                    quoted = !quoted;
                } else if (!quoted) {
                    if (c == '(') {
                        depth++;
                    } else if (c == ')') {
                        depth--;
                    } else if (depth == 0 && (c == 'f' || c == 'F') && i > 0
                            && Character.isWhitespace(text.charAt(i - 1))
                            && text.regionMatches(true, i, "from", 0, 4)
                            && (i + 4 == text.length() || Character.isWhitespace(text.charAt(i + 4)))) {
                        return i;
                    }
                }
            }
            return -1;
        }

        /**
         * Convierte una fila de la sentencia proyectada
         * ({@link #projectSelect(String, Map)}): un valor por columna elegida,
         * en su orden, llevado al tipo del modelo de vista.
         *
         * @param projectedRow fila proyectada.
         * @return los valores de las columnas, en su orden.
         * @throws IllegalArgumentException si la fila no trae un valor por
         * columna.
         * @throws IllegalStateException si una columna no tiene origen o un
         * valor no se puede convertir.
         */
        public Object[] values(Object[] projectedRow) {
            if (projectedRow == null || projectedRow.length != columns.size()) {
                throw new IllegalArgumentException("La fila proyectada tiene que traer " + columns.size()
                        + " valores, uno por columna");
            }
            check();
            Object[] values = new Object[columns.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = convert(projectedRow[i], columns.get(i));
            }
            return values;
        }

        /**
         * Convierte una entidad de la tabla ya leída (una grilla no
         * paginada, una fila sin grabar) en los valores de las columnas
         * elegidas, leyendo por los getters.
         *
         * @param row entidad de la tabla (o, si la tabla y el modelo de vista
         * son la misma clase, el modelo de vista).
         * @return los valores; nulo donde el camino tiene un tramo nulo.
         * @throws IllegalStateException si la selección tiene expresiones (solo
         * la base las calcula), si una columna no tiene origen o si un valor
         * no se puede convertir.
         */
        public Object[] values(Object row) {
            if (row instanceof Object[]) {
                return values((Object[]) row);
            }
            if (hasExpressions()) {
                throw new IllegalStateException("La selección tiene expresiones: solo se pueden leer con la "
                        + "sentencia proyectada (projectSelect y values(Object[]))");
            }
            check();
            Object[] values = new Object[columns.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = columns.get(i).read(row);
            }
            return values;
        }
    }

    /**
     * Columnas del modelo de vista sin un origen válido en la tabla. El
     * mensaje las lista con sus motivos; {@link #getColumns()} da los nombres,
     * para que la aplicación los muestre con su número de mensaje.
     */
    public static class MappingException extends IllegalStateException {
        private static final long serialVersionUID = 1L;
        private final Map<String, String> problems;

        /**
         * Crea la excepción.
         *
         * @param sourceType clase de la tabla.
         * @param targetType clase del modelo de vista.
         * @param problems motivo por columna, en orden.
         */
        public MappingException(Class<?> sourceType, Class<?> targetType, Map<String, String> problems) {
            super(message(sourceType, targetType, problems));
            this.problems = Collections.unmodifiableMap(new LinkedHashMap<>(problems));
        }

        private static String message(Class<?> sourceType, Class<?> targetType, Map<String, String> problems) {
            StringBuilder text = new StringBuilder("Columnas de ").append(targetType.getSimpleName())
                    .append(" sin origen en ").append(sourceType.getSimpleName()).append(": ");
            String separator = "";
            for (Map.Entry<String, String> entry : problems.entrySet()) {
                text.append(separator).append(entry.getKey()).append(" (").append(entry.getValue()).append(")");
                separator = "; ";
            }
            return text.toString();
        }

        /**
         * Devuelve los nombres de las columnas sin origen, en orden.
         *
         * @return nombres de los atributos.
         */
        public List<String> getColumns() {
            return new ArrayList<>(problems.keySet());
        }

        /**
         * Devuelve el motivo de cada columna sin origen.
         *
         * @return motivo por columna, en orden.
         */
        public Map<String, String> getProblems() {
            return problems;
        }
    }
}
