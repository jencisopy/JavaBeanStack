/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2018 - 2027 Jorge Enciso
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
package org.javabeanstack.web.jsf.controller;

import jakarta.faces.context.FacesContext;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;

import org.javabeanstack.data.DataInfo;
import org.javabeanstack.data.IDataRow;
import org.javabeanstack.util.Strings;
import org.javabeanstack.error.ErrorManager;
import org.javabeanstack.util.Fn;
import org.javabeanstack.util.IRegionalFormat;
import org.javabeanstack.util.LocalDates;
import org.javabeanstack.web.model.IColumnModel;
import org.javabeanstack.web.util.DataTableFilterUtil;
import org.primefaces.model.FilterMeta;

/**
 * Modelo de datos lazy (página a página) que conecta el dataTable de
 * PrimeFaces con un {@link AbstractDataController}. La consulta, el filtrado y
 * el ordenamiento se resuelven en la base de datos a través del controller
 * (setFirstRow/setMaxRows + requery), no en memoria.
 *
 * <p><b>Ciclo de vida en PrimeFaces 15</b> (ver
 * {@code DataTable.loadLazyScrollData}):</p>
 * <ol>
 * <li>{@link #count(java.util.Map)} — se invoca <b>antes</b> de load; su valor
 * se usa en {@code calculateFirst()} para recortar el nro. de primer registro
 * si quedó fuera de rango.</li>
 * <li>{@link #load(int, int, java.util.Map, java.util.Map)} — trae la página
 * solicitada, calcula el total real y lo fija vía {@code setRowCount()}
 * (patrón "single-call" documentado en {@link LazyDataModel#count}).</li>
 * </ol>
 *
 * <p><b>Modos de filtro por columna</b> (atributo {@code filterMode} de
 * {@code IColumnModel}, aplica solo a columnas alfanuméricas):</p>
 * <ul>
 * <li>{@code exact}, {@code exact_trim}, {@code exact_ltrim} — igualdad
 * (con trim/ltrim sobre el campo).</li>
 * <li>{@code contain}, {@code contain_trim} o vacío — LIKE %valor%
 * (insensible a mayúsculas). Es el modo por defecto.</li>
 * <li>{@code contain_ltrim} — LIKE valor% (comienza con).</li>
 * <li>{@code contain_rtrim} — LIKE %valor (termina con).</li>
 * </ul>
 *
 * <p><b>Máscaras de filtro</b> (atributo {@code filterMask} de
 * {@code IColumnModel}): {@code right_blank_N} / {@code left_blank_N} rellenan
 * el valor con espacios hasta N posiciones; {@code replace('a','b')} sustituye
 * texto en el valor buscado.</p>
 *
 * <p><b>Otras banderas:</b> con {@code noCount=true} se omite el SELECT COUNT
 * y el total se estima con la página cargada (para consultas cuyo count es
 * costoso). El atributo {@code "nolazyload"} del FacesContext (fijado por
 * ej. en {@code AbstractDataController.update()}) evita re-ejecutar la
 * consulta cuando solo se refresca el componente.</p>
 *
 * @author jenciso
 * @param <T> tipo de la fila, derivado de IDataRow
 */
public class LazyDataRows<T extends IDataRow> extends LazyDataModel<T> {

    private static final Logger LOGGER = LogManager.getLogger(LazyDataRows.class);
    public AbstractDataController context;
    private boolean noCount = false;
    private int timesLoaded = 0;
    private List<ColumnFilterTerm> columnFilterTerms = List.of();

    /**
     * Crea el modelo lazy asociado al controlador indicado.
     *
     * @param context controlador de datos propietario.
     */
    public LazyDataRows(AbstractDataController context) {
        this.context = context;
    }

    /**
     * Si es verdadero no se ejecuta el SELECT COUNT en cada carga; el total se
     * estima a partir de la página traída (ver {@link #calculateRowCount}).
     *
     * @return valor de la bandera noCount.
     */
    public boolean isNoCount() {
        return noCount;
    }

    /**
     * Define si se omite el conteo total de registros (para grillas sin paginación exacta).
     *
     * @param noCount verdadero para omitir el conteo.
     */
    public void setNoCount(boolean noCount) {
        this.noCount = noCount;
    }

    /**
     * Devuelve las condiciones que aportaron los filtros de columna en la
     * última consulta de la grilla, en el orden en que se agregaron al
     * {@code WHERE}. Una carga que reutiliza la página en memoria no las
     * cambia.
     *
     * @return lista no modificable, nunca nula; vacía si no hubo filtros de
     * columna o si el controller armó el filtro completo con
     * {@link AbstractDataController#onGetFilterString}.
     */
    public List<ColumnFilterTerm> getColumnFilterTerms() {
        return columnFilterTerms;
    }

    /**
     * Devuelve la lista de registros de la última página cargada por el
     * controller.
     *
     * @return lista de registros o nulo si no hay controller asociado.
     */
    public List<T> getRows() {
        if (context != null) {
            return context.getDataRows();
        }
        return null;
    }

    /**
     * Busca el registro correspondiente a un rowKey generado por
     * {@code IDataRow.getRowkey}. El formato normal es
     * <code>{Tipo}valor</code> (ej. {Long}150); si el registro no tiene id
     * el rowkey es el id alternativo sin formato.
     *
     * @param rowKey clave de fila enviada por el dataTable.
     * @return el registro correspondiente o nulo si no se encuentra.
     */
    @Override
    public T getRowData(String rowKey) {
        if (context == null || rowKey == null || rowKey.isEmpty()) {
            return null;
        }
        //rowKey sin formato {Tipo}valor (id alternativo), comparar contra getRowkey()
        if (!rowKey.contains("}")) {
            if (getRows() == null) {
                return null;
            }
            for (T row : getRows()) {
                if (row != null && rowKey.equals(row.getRowkey())) {
                    return row;
                }
            }
            return null;
        }
        String rowKeyValue = rowKey.substring(rowKey.indexOf("}") + 1);
        String rowKeyType = rowKey.substring(1, rowKey.indexOf("}"));
        //Verificar si el registro actual posicionado es igual al rowKeyValue
        if (context.getRow() != null && context.getRow().getId() != null
                && rowKeyValue.equals(context.getRow().getId().toString())) {
            return (T) context.getRow();
        }
        if (getRows() == null) {
            return null;
        }
        Object id = getIdValue(rowKeyType, rowKeyValue);
        if (id == null) {
            return null;
        }
        //Buscar el registro que coincida con el id en la lista de registros
        for (T row : getRows()) {
            if (row != null && id.equals(row.getId())) {
                return row;
            }
        }
        return null;
    }

    /**
     * Convierte el valor texto del rowkey al tipo de dato del id de la
     * entidad. Si el tipo es una clase DataRow (id compuesto por otra
     * entidad) recupera la entidad desde la base de datos.
     *
     * @param type nombre del tipo (Long, Integer, Short, String o nombre de
     * clase DataRow).
     * @param value valor del id en formato texto.
     * @return el id convertido o nulo si no fue posible convertirlo.
     */
    protected Object getIdValue(String type, String value) {
        try {
            if (type.equals("Long")) {
                return Long.valueOf(value);
            }
            if (type.equals("Integer")) {
                return Integer.valueOf(value);
            }
            if (type.equals("Short")) {
                return Short.valueOf(value);
            }
            if (type.equals("String")) {
                return value;
            }
            //Tipo DataRow
            Class clazz = Class.forName(type);
            Long id = Long.valueOf(value);
            return context.getDAO().findById(clazz, id);
        } catch (Exception ex) {
            ErrorManager.showError(ex, LOGGER);
        }
        return null;
    }

    @Override
    public String getRowKey(T row) {
        if (row == null) {
            return "";
        }
        return row.getRowkey();
    }

    /**
     * Devuelve la clase de la entidad manejada por el controller.
     *
     * @return clase de la entidad o nulo si no hay controller asociado.
     */
    public Class<T> getEntityClass() {
        if (context != null) {
            return context.getType();
        }
        return null;
    }

    /**
     * Invocado por el dataTable en cada cambio de página, filtro u orden.
     * Convierte el sortBy de PrimeFaces a una expresión ORDER BY y delega la
     * carga en {@link #load(int, int, String, java.util.Map)}.
     *
     * @param first primer registro de la página (base 0).
     * @param pageSize cantidad de registros por página.
     * @param sortBy información de ordenamiento del dataTable.
     * @param filterBy filtros activos del dataTable.
     * @return los registros de la página solicitada.
     */
    @Override
    public List<T> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        if (context == null) {
            return new ArrayList();
        }
        try {
            String order;
            if (sortBy != null) {
                order = orderOf(sortBy);
            } else {
                order = context.getOrder();
            }
            return load(first, pageSize, order, filterBy);
        } catch (Exception ex) {
            ErrorManager.showError(ex, LOGGER);
        }
        return new ArrayList<>();
    }

    /**
     * Arma la expresión {@code ORDER BY} con el orden de la grilla: un término
     * por columna ordenada, en el orden en que llegan, con su dirección.
     *
     * <p>El campo de orden de una columna puede tener <b>varios términos</b>
     * (el atributo {@code order} de la columna en el xml de la pantalla:
     * {@code "lastName, firstName"}). La dirección se agrega a
     * <b>cada</b> término que no traiga una propia: antes se pegaba al final
     * del texto y en descendente solo el último término quedaba
     * {@code desc}. Las comas dentro de paréntesis o de
     * comillas (una función: {@code coalesce(a, b)}) no parten el campo.
     * Una columna sin campo de orden no aporta término.</p>
     *
     * @param sortBy orden de la grilla.
     * @return la expresión, o {@code ""} si ninguna columna está ordenada.
     */
    static String orderOf(Map<String, SortMeta> sortBy) {
        String order = "";
        for (SortMeta sortMeta : sortBy.values()) {
            final SortOrder orders = sortMeta.getOrder();
            if (orders == SortOrder.ASCENDING || orders == SortOrder.DESCENDING) {
                String term = sortTerm(sortMeta.getField(), orders == SortOrder.DESCENDING);
                if (term != null) {
                    order = order + " " + term + ",";
                }
            }
        }
        if (!Strings.isNullorEmpty(order)) {
            order = order.substring(0, order.length() - 1);
        }
        return order;
    }

    /**
     * Agrega la dirección a cada término de un campo de orden que no la traiga
     * ({@code asc} / {@code desc}, con o sin {@code nulls first|last}).
     *
     * <p>Un término que <b>ya trae dirección</b> la conserva aunque se pida la
     * contraria: es un orden fijo que declaró quien configuró la columna
     * ({@code "createdAt desc, number"} ordena siempre de lo más nuevo a lo
     * más viejo y solo {@code number} sigue la flecha). Un término con
     * {@code nulls first|last} y sin dirección la recibe antes de
     * {@code nulls} ({@code createdAt nulls last} → {@code createdAt desc
     * nulls last}).</p>
     *
     * @param field campo de orden de la columna (uno o varios términos).
     * @param descending dirección pedida.
     * @return los términos con su dirección, separados por {@code ", "}, o
     * {@code null} si el campo es nulo o vacío.
     */
    static String sortTerm(String field, boolean descending) {
        String direction = descending ? " desc" : " asc";
        if (field == null || field.trim().isEmpty()) {
            return null;
        }
        List<String> terms = splitTerms(field);
        if (terms.size() <= 1) {
            String term = field.trim();
            return hasDirection(term) ? term : withDirection(field, direction);
        }
        StringBuilder result = new StringBuilder();
        for (String term : terms) {
            String trimmed = term.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (result.length() > 0) {
                result.append(", ");
            }
            result.append(hasDirection(trimmed) ? trimmed : withDirection(trimmed, direction));
        }
        return result.toString();
    }

    /** Sufijo {@code nulls first|last} de un término de orden. */
    private static final java.util.regex.Pattern NULLS_SUFFIX = java.util.regex.Pattern
            .compile("(?is)^(.*?)(\\s+nulls\\s+(?:first|last))\\s*$");

    /**
     * Agrega la dirección a un término que no la trae, antes de un
     * {@code nulls first|last} si lo tiene.
     */
    private static String withDirection(String term, String direction) {
        java.util.regex.Matcher nulls = NULLS_SUFFIX.matcher(term);
        if (nulls.matches()) {
            return nulls.group(1) + direction + nulls.group(2);
        }
        return term + direction;
    }

    private static boolean hasDirection(String term) {
        return term.matches("(?is).*\\s(asc|desc)(\\s+nulls\\s+(first|last))?");
    }

    /**
     * Parte un campo de orden por las comas que no están dentro de paréntesis
     * ni de comillas simples.
     */
    private static List<String> splitTerms(String field) {
        List<String> terms = new ArrayList<>();
        int depth = 0;
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i < field.length(); i++) {
            char c = field.charAt(i);
            if (c == '\'') {
                quoted = !quoted;
            } else if (!quoted && c == '(') {
                depth++;
            } else if (!quoted && c == ')') {
                depth = Math.max(0, depth - 1);
            } else if (!quoted && depth == 0 && c == ',') {
                terms.add(field.substring(start, i));
                start = i + 1;
            }
        }
        terms.add(field.substring(start));
        return terms;
    }

    /**
     * Realiza la carga de la página: aplica los filtros del dataTable sobre el
     * controller (filtro "borrar"), ejecuta la consulta, calcula el total de
     * registros y reposiciona la página si quedó fuera de rango.
     *
     * @param first primer registro de la página (base 0).
     * @param pageSize cantidad de registros por página.
     * @param order expresión ORDER BY; si es vacía se conserva el orden ya
     * definido en el controller.
     * @param filters filtros activos del dataTable.
     * @return los registros de la página solicitada.
     */
    private List<T> load(int first, int pageSize, String order, Map<String, FilterMeta> filters) {
        if (context == null) {
            return new ArrayList();
        }
        try {
            if (!context.beforeLazyRowsLoad() || !context.isOpen()) {
                return new ArrayList<>();
            }
            if (context.getNoLazyRowsLoad()) {
                return cachedRows(first, pageSize);
            }
            //Con el atributo "nolazyload" se evita re-ejecutar la consulta cuando
            //solo se refresca el componente (ver AbstractDataController.update)
            if (context.getFacesCtx().getFacesContext().getAttributes().get("nolazyload") != null) {
                Boolean noLazyLoad = (Boolean) context.getFacesCtx().getFacesContext().getAttributes().get("nolazyload");
                if (timesLoaded > 0 && noLazyLoad) {
                    return cachedRows(first, pageSize);
                }
                context.getFacesCtx().getFacesContext().getAttributes().put("nolazyload", false);
            }
            if (filters == null) {
                filters = new HashMap<>();
            }
            FilterBuildResult filterResult = buildFilter(filters);
            String extraFilter = filterResult.expression();
            Map<String, Object> params = filterResult.params();
            context.setFirstRow(first);
            context.setMaxRows(pageSize);

            context.removeFilter("borrar");
            context.addFilter("borrar", extraFilter);
            columnFilterTerms = filterResult.terms();
            if (!params.isEmpty()) {
                context.addFilterParams(params);
            }
            if (!Strings.isNullorEmpty(order)) {
                context.setOrder(order);
            }
            context.requery();
            List<T> rows = context.getDataRows();
            timesLoaded++;

            int rowCount = calculateRowCount(first, pageSize, rows);
            setRowCount(rowCount);
            //Si la página solicitada quedó fuera de rango (ej. un filtro redujo
            //el total) reposicionar en la última página válida y volver a consultar
            int firstAdjusted = recalculateFirst(first, pageSize, rowCount);
            if (firstAdjusted != first) {
                context.setFirstRow(firstAdjusted);
                context.requery();
                rows = context.getDataRows();
            }
            context.setRowSelected(null);
            context.afterLazyRowsLoad();
            return rows;
        } catch (Exception ex) {
            ErrorManager.showError(ex, LOGGER);
        }
        return new ArrayList<>();
    }

    /**
     * Devuelve la página que el controller tiene en memoria, sin volver a
     * consultar, y en la última página ajusta el total de registros a lo que
     * esa lista tiene grabado. Sin el ajuste, después de agregar o borrar
     * sobre la página cacheada el total quedaba con el valor anterior: con una
     * grilla que estaba vacía (total 0) PrimeFaces decide que no hay datos y
     * no muestra el registro recién grabado. No cuenta las filas en alta
     * todavía sin grabar (la fila en blanco del alta), así que cancelar o
     * borrar también bajan el total. Solo ajusta si la página pedida es la que
     * está en memoria: al paginar con la caché activa (alta encadenada) se
     * devuelve la misma lista y el total no se toca.
     *
     * @param first primer registro de la página (base 0).
     * @param pageSize cantidad de registros por página.
     * @return los registros que el controller tiene en memoria.
     */
    private List<T> cachedRows(int first, int pageSize) {
        List<T> rows = context.getDataRows();
        if (rows != null && first == context.getFirstRow()
                && first + pageSize >= getRowCount()) {
            int grabadas = (int) rows.stream()
                    .filter(row -> row != null && row.getAction() != IDataRow.INSERT)
                    .count();
            setRowCount(first + grabadas);
        }
        return rows;
    }

    /**
     * Calcula el total de registros de la consulta. Con noCount en falso
     * ejecuta el SELECT COUNT sobre la última consulta generada; caso
     * contrario estima el total con la página traída (si la página vino
     * completa se declara un registro más para habilitar la página siguiente
     * en el paginador).
     *
     * @param first primer registro de la página (base 0).
     * @param pageSize cantidad de registros por página.
     * @param rows registros traídos por la consulta.
     * @return total de registros (real o estimado).
     * @throws Exception error al ejecutar el count en la base.
     */
    private int calculateRowCount(int first, int pageSize, List<T> rows) throws Exception {
        if (!noCount) {
            return context.getDAO().getCount(context.getLastQuery(), context.getFilterParams()).intValue();
        }
        int loaded = (rows != null) ? rows.size() : 0;
        if (loaded < pageSize) {
            return first + loaded;
        }
        return first + pageSize + 1;
    }

    private static final Object INVALID_FILTER_VALUE = new Object();

    /**
     * Resultado cohesivo del armado de filtros de columnas de la grilla lazy:
     * expresión {@code WHERE}, parámetros tipados y términos por columna
     * generados en un único recorrido.
     *
     * @param expression sentencia JPQL para la cláusula {@code WHERE}.
     * @param params parámetros nombrados correspondientes.
     * @param terms condición de cada columna filtrada, en lista no
     * modificable; vacía si el controller armó el filtro completo.
     */
    record FilterBuildResult(String expression, Map<String, Object> params, List<ColumnFilterTerm> terms) {
    }

    /**
     * Determina si un filtro del dataTable debe procesarse. Se ignoran los
     * filtros sin valor, con texto en blanco, colecciones vacías y el filtro
     * global (no mapea a una columna).
     *
     * @param e entrada del map de filtros.
     * @return verdadero si el filtro se traduce a la consulta.
     */
    private boolean isFilterable(Map.Entry<String, FilterMeta> e) {
        if (e.getValue() == null || e.getValue().getFilterValue() == null
                || FilterMeta.GLOBAL_FILTER_KEY.equals(e.getKey())) {
            return false;
        }
        Object filterValue = e.getValue().getFilterValue();
        if (filterValue instanceof Collection<?> col && col.isEmpty()) {
            return false;
        }
        return !filterValue.toString().trim().isEmpty();
    }

    /**
     * Construye en un único recorrido la sentencia {@code WHERE}, el mapa de
     * parámetros tipados y el término de cada columna para los filtros activos.
     *
     * @param filters filtros activos del dataTable (campo, FilterMeta).
     * @return expresión JPQL, mapa de parámetros y términos por columna.
     */
    FilterBuildResult buildFilter(Map<String, FilterMeta> filters) {
        Map<String, Object> params = new HashMap<>();
        if (context == null || filters == null || filters.isEmpty()) {
            return new FilterBuildResult("", params, List.of());
        }
        String customWhere = Fn.nvl(context.onGetFilterString(filters), "");
        if (!customWhere.isEmpty()) {
            return new FilterBuildResult(customWhere, buildLegacyParams(filters), List.of());
        }
        Class<T> entityClass = getEntityClass();
        StringBuilder queryWhere = new StringBuilder();
        List<ColumnFilterTerm> terms = new ArrayList<>();
        String separador = "";
        for (Map.Entry<String, FilterMeta> e : filters.entrySet()) {
            if (!isFilterable(e)) {
                continue;
            }
            String fieldName = e.getKey();
            Object value = e.getValue().getFilterValue();
            String customCol = context.onGetColumnFilter(fieldName, value, params);
            if (customCol != null) {
                String trimmedCustom = customCol.trim();
                if (!trimmedCustom.isEmpty()) {
                    queryWhere.append(separador).append(" (").append(trimmedCustom).append(")");
                    terms.add(new ColumnFilterTerm(fieldName, value, "(" + trimmedCustom + ")", true));
                    separador = " and ";
                }
                continue;
            }
            Class<?> clase = DataInfo.getFieldType(entityClass, fieldName);
            if (entityClass == null || clase == null || DataInfo.isTransientField(entityClass, fieldName)) {
                continue;
            }
            String key = fieldName.replace(".", "");
            int termStart = queryWhere.length() + separador.length();
            if (String.class.isAssignableFrom(clase)) {
                String filterMode = getFilterMode(fieldName).toLowerCase();
                params.put(key, buildStringParamValue(value.toString(), fieldName, filterMode));
                String operand = DataInfo.isLobField(entityClass, fieldName)
                        ? "cast(o." + fieldName + " as String)"
                        : "o." + fieldName;
                appendStringFilterClause(queryWhere, separador, operand, key, filterMode);
            } else {
                Object converted = tryConvertFilterValue(clase, value);
                if (converted == INVALID_FILTER_VALUE) {
                    queryWhere.append(separador).append(" 1 = 0");
                } else {
                    params.put(key, converted);
                    queryWhere.append(separador).append(" o.").append(fieldName).append(" = :").append(key);
                }
            }
            terms.add(new ColumnFilterTerm(fieldName, value, queryWhere.substring(termStart).trim(), false));
            separador = " and ";
        }
        return new FilterBuildResult(queryWhere.toString(), params, List.copyOf(terms));
    }

    private String buildStringParamValue(String rawValue, String fieldName, String filterMode) {
        String texto = getValueWithFilterMask(rawValue, fieldName);
        return switch (filterMode) {
            case "exact", "exact_trim", "exact_ltrim" -> texto;
            case "contain_ltrim" -> texto + "%";
            case "contain_rtrim" -> "%" + texto;
            default -> "%" + texto + "%";
        };
    }

    private static void appendStringFilterClause(StringBuilder queryWhere, String separador,
            String operand, String key, String filterMode) {
        switch (filterMode) {
            case "exact":
                queryWhere.append(separador).append(" ").append(operand).append(" = :").append(key);
                break;
            case "exact_trim":
                queryWhere.append(separador).append(" trim(").append(operand).append(") = :").append(key);
                break;
            case "exact_ltrim":
                queryWhere.append(separador).append(" ltrim(").append(operand).append(") = :").append(key);
                break;
            case "contain_ltrim":
                queryWhere.append(separador).append(" ltrim(upper(").append(operand).append(")) like upper(:").append(key).append(")");
                break;
            case "contain_rtrim":
                queryWhere.append(separador).append(" rtrim(upper(").append(operand).append(")) like upper(:").append(key).append(")");
                break;
            default:
                queryWhere.append(separador).append(" upper(").append(operand).append(") like upper(:").append(key).append(")");
                break;
        }
    }

    private Map<String, Object> buildLegacyParams(Map<String, FilterMeta> filters) {
        Map<String, Object> params = new HashMap<>();
        Class<T> entityClass = getEntityClass();
        for (Map.Entry<String, FilterMeta> e : filters.entrySet()) {
            if (!isFilterable(e)) {
                continue;
            }
            String fieldName = e.getKey();
            String key = fieldName.replace(".", "");
            Object value = e.getValue().getFilterValue();
            Class<?> clase = DataInfo.getFieldType(entityClass, fieldName);
            if (clase == null) {
                params.put(key, value);
            } else if (String.class.isAssignableFrom(clase)) {
                String filterMode = getFilterMode(fieldName).toLowerCase();
                params.put(key, buildStringParamValue(value.toString(), fieldName, filterMode));
            } else {
                Object converted = tryConvertFilterValue(clase, value);
                if (converted != INVALID_FILTER_VALUE) {
                    params.put(key, converted);
                }
            }
        }
        return params;
    }

    private Object tryConvertFilterValue(Class<?> clase, Object value) {
        if (clase.isInstance(value)) {
            if (value instanceof Double d && !Double.isFinite(d)) {
                return INVALID_FILTER_VALUE;
            }
            if (value instanceof Float f && !Float.isFinite(f)) {
                return INVALID_FILTER_VALUE;
            }
            return value;
        }
        if (Long.class.isAssignableFrom(clase) || long.class.equals(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), true);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                return Long.valueOf(norm);
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (Integer.class.isAssignableFrom(clase) || int.class.equals(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), true);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                return Integer.valueOf(norm);
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (Short.class.isAssignableFrom(clase) || short.class.equals(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), true);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                return Short.valueOf(norm);
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (Byte.class.isAssignableFrom(clase) || byte.class.equals(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), true);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                return Byte.valueOf(norm);
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (BigInteger.class.isAssignableFrom(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), true);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                return new BigInteger(norm);
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (BigDecimal.class.isAssignableFrom(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), false);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                return new BigDecimal(norm);
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (Double.class.isAssignableFrom(clase) || double.class.equals(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), false);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                Double parsed = Double.valueOf(norm);
                return Double.isFinite(parsed) ? parsed : INVALID_FILTER_VALUE;
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (Float.class.isAssignableFrom(clase) || float.class.equals(clase)) {
            String norm = normalizeNumericFilterText(value.toString(), false);
            if (norm == null) {
                return INVALID_FILTER_VALUE;
            }
            try {
                Float parsed = Float.valueOf(norm);
                return Float.isFinite(parsed) ? parsed : INVALID_FILTER_VALUE;
            } catch (NumberFormatException ignored) {
                return INVALID_FILTER_VALUE;
            }
        }
        if (LocalDateTime.class.isAssignableFrom(clase)) {
            if (value instanceof LocalDate ld) {
                return ld.atStartOfDay();
            }
            if (value instanceof Date d) {
                return LocalDates.toDateTime(d);
            }
            LocalDateTime parsed = parseFilterDateTime(value.toString());
            return parsed != null ? parsed : INVALID_FILTER_VALUE;
        }
        if (LocalDate.class.isAssignableFrom(clase)) {
            if (value instanceof LocalDateTime ldt) {
                return ldt.toLocalDate();
            }
            if (value instanceof Date d) {
                return LocalDates.toDateTime(d).toLocalDate();
            }
            LocalDateTime parsed = parseFilterDateTime(value.toString());
            return parsed != null ? parsed.toLocalDate() : INVALID_FILTER_VALUE;
        }
        if (Date.class.isAssignableFrom(clase)) {
            if (value instanceof LocalDate ld) {
                return Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
            }
            if (value instanceof LocalDateTime ldt) {
                return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
            }
            Date parsed = parseFilterDate(value.toString());
            return parsed != null ? parsed : INVALID_FILTER_VALUE;
        }
        if (Boolean.class.isAssignableFrom(clase) || boolean.class.equals(clase)) {
            return Boolean.valueOf(value.toString().trim());
        }
        return value;
    }

    private String normalizeNumericFilterText(String raw, boolean integerOnly) {
        IRegionalFormat rf = (context != null) ? context.getRegionalFormat() : null;
        return DataTableFilterUtil.normalizeNumericText(raw, rf, integerOnly);
    }

    /**
     * Devuelve el mapa de parámetros tipados para los filtros indicados
     * delegando en {@link #buildFilter(Map)}.
     *
     * @param filters filtros activos del dataTable (campo, FilterMeta).
     * @return map de parámetros para la consulta.
     */
    private Map<String, Object> getParams(Map<String, FilterMeta> filters) {
        return buildFilter(filters).params();
    }

    /**
     * Interpreta un texto de filtro de fecha como {@link LocalDateTime} de
     * forma tolerante: intenta primero con
     * {@link AbstractDataController#getDateFilterPattern()}, luego formato ISO
     * ({@code yyyy-MM-dd} / {@code yyyy-MM-dd'T'HH:mm[:ss]}) y finalmente el
     * formato estándar {@code dd/MM/yyyy[ HH:mm:ss]}. Si el texto es parcial o
     * inválido devuelve {@code null} sin lanzar excepción ni registrar errores.
     *
     * @param raw texto ingresado en el filtro de la grilla.
     * @return fecha y hora interpretada, o {@code null} si no es válida.
     */
    private LocalDateTime parseFilterDateTime(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return null;
        }
        String pattern = (context != null) ? context.getDateFilterPattern() : null;
        if (!Strings.isNullorEmpty(pattern)) {
            LocalDateTime parsed = tryParseWithPattern(text, pattern.trim());
            if (parsed != null) {
                return parsed;
            }
        }
        LocalDateTime iso = tryParseIso(text);
        if (iso != null) {
            return iso;
        }
        try {
            return LocalDates.toDateTime(text);
        } catch (DateTimeParseException | IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * Interpreta un texto de filtro de fecha como {@link Date} de forma
     * tolerante y sin emitir trazas de error en el log cuando la entrada es
     * parcial o inválida.
     *
     * @param raw texto ingresado en el filtro de la grilla.
     * @return fecha interpretada, o {@code null} si ningún formato coincide.
     */
    private Date parseFilterDate(String raw) {
        LocalDateTime parsed = parseFilterDateTime(raw);
        if (parsed == null) {
            return null;
        }
        return Date.from(parsed.atZone(ZoneId.systemDefault()).toInstant());
    }

    private LocalDateTime tryParseWithPattern(String text, String pattern) {
        if (text.isEmpty() || pattern.isEmpty()) {
            return null;
        }
        return LocalDates.tryParseFlexible(text, pattern, resolveFilterLocale());
    }

    private static LocalDateTime tryParseIso(String text) {
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text).atStartOfDay();
        } catch (DateTimeParseException ignored) {
            // Intentar con hora ISO
        }
        try {
            return LocalDateTime.parse(text);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private Locale resolveFilterLocale() {
        if (context != null) {
            IRegionalFormat rf = context.getRegionalFormat();
            if (rf != null && rf.getLocale() != null) {
                return rf.getLocale();
            }
        }
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            if (fc != null && fc.getViewRoot() != null && fc.getViewRoot().getLocale() != null) {
                return fc.getViewRoot().getLocale();
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Fuera de petición JSF o sin implementación JSF en classpath de pruebas
        }
        return Locale.getDefault();
    }

    /**
     * Devuelve la sentencia {@code WHERE} generada para los filtros indicados
     * delegando en {@link #buildFilter(Map)}.
     *
     * @param filters filtros activos del dataTable (campo, FilterMeta).
     * @return expresión WHERE a agregar a la consulta.
     */
    private String getFilterExpression(Map<String, FilterMeta> filters) {
        return buildFilter(filters).expression();
    }

    /**
     * Busca la definición de la columna en el modelo del dataTable, primero
     * por el atributo filter y luego por el nombre de la columna.
     *
     * @param columnName nombre del campo filtrado.
     * @return el modelo de la columna o nulo si no existe.
     */
    private IColumnModel findColumn(String columnName) {
        if (context == null || context.getDataTable() == null
                || context.getDataTable().getColumns() == null) {
            return null;
        }
        List<IColumnModel> columns = context.getDataTable().getColumns();
        // Buscar por el campo filter
        for (IColumnModel column : columns) {
            if (Fn.nvl(column.getFilter(), "").equalsIgnoreCase(columnName)) {
                return column;
            }
        }
        // Buscar por el nombre de la columna
        for (IColumnModel column : columns) {
            if (Fn.nvl(column.getName(), "").equalsIgnoreCase(columnName)) {
                return column;
            }
        }
        return null;
    }

    /**
     * Devuelve el modo de filtrado definido en la columna (exact, exact_trim,
     * exact_ltrim, contain, contain_trim, contain_ltrim, contain_rtrim).
     *
     * @param columnName nombre del campo filtrado.
     * @return el modo de filtrado o vacío si no fue definido.
     */
    private String getFilterMode(String columnName) {
        IColumnModel column = findColumn(columnName);
        if (column == null) {
            return "";
        }
        return Fn.nvl(column.getFilterMode(), "");
    }

    /**
     * Devuelve la máscara de búsqueda definida en la columna
     * (right_blank_N, left_blank_N o replace('a','b')).
     *
     * @param columnName nombre del campo filtrado.
     * @return la máscara o vacío si no fue definida.
     */
    private String getFilterMask(String columnName) {
        IColumnModel column = findColumn(columnName);
        if (column == null) {
            return "";
        }
        return Fn.nvl(column.getFilterMask(), "");
    }

    /**
     * Aplica la máscara de búsqueda de la columna sobre el valor filtrado.
     * Con right_blank_N/left_blank_N rellena con espacios hasta N posiciones;
     * con replace('a','b') sustituye texto. Sin máscara devuelve el valor
     * recortado (trim).
     *
     * @param value valor del filtro.
     * @param columnName nombre del campo filtrado.
     * @return el valor con la máscara aplicada.
     */
    private String getValueWithFilterMask(String value, String columnName) {
        if (Fn.nvl(value, "").isEmpty()) {
            return value;
        }
        String filterMask = getFilterMask(columnName);
        if (Fn.nvl(filterMask, "").isEmpty()) {
            return value.trim();
        }
        try {
            if (filterMask.toLowerCase().contains("_blank_")) {
                String[] parts = filterMask.split("_");
                Integer size = Integer.valueOf(parts[2]);
                if (parts[0].equalsIgnoreCase("right")) {
                    value = Strings.rightPad(value.trim(), size, " ");
                } else if (parts[0].equalsIgnoreCase("left")) {
                    value = Strings.leftPad(value.trim(), size, " ");
                }
            } else if (filterMask.toLowerCase().contains("replace")) {
                String[] parts = filterMask.split(",");
                parts[0] = Strings.substr(parts[0], 8).replace("'", "");
                parts[1] = Strings.substr(parts[1], 0, parts[1].trim().length() - 1).replace("'", "");
                value = value.replace(parts[0], parts[1]);
            }
            return value;
        } catch (Exception exp) {
            //Mascara mal formada, se ignora y se filtra con el valor original
            LOGGER.debug("Máscara de filtro inválida en columna " + columnName + ": " + filterMask);
        }
        return value.trim();
    }

    /**
     * En PrimeFaces 11+ este metodo se invoca <b>antes</b> de load (ver
     * DataTable.loadLazyScrollData) para fijar el rowCount con el que se
     * recalcula el primer registro de la página. Este modelo calcula el total
     * real dentro de load junto con los datos (una sola consulta a la base,
     * respetando la bandera noCount y los filtros propios del controller),
     * por lo que aquí se devuelve el último total conocido y load lo corrige
     * luego vía setRowCount/recalculateFirst. No se devuelve 0 porque los
     * caminos que reutilizan la página cacheada (noLazyRowsLoad, atributo
     * "nolazyload") no consultan: solo ajustan el total en la última página
     * (ver cachedRows) y en las demás vaciarían el paginador.
     *
     * @param filterBy filtros activos del dataTable (no se utiliza).
     * @return el último total de registros conocido.
     */
    @Override
    public int count(Map<String, FilterMeta> filterBy) {
        return getRowCount();
    }
}
