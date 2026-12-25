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

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import jakarta.xml.bind.annotation.XmlTransient;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.javabeanstack.annotation.AuditEntity;
import org.javabeanstack.annotation.SignatureField;

import org.javabeanstack.error.IErrorInfo;
import org.javabeanstack.error.ErrorInfo;
import org.javabeanstack.error.ErrorManager;
import org.javabeanstack.exceptions.FieldException;
import org.javabeanstack.util.Fn;
import org.javabeanstack.util.IRegionalFormat;

/**
 * Es la clase base de todos los modelos ejb mapeados a las tablas o vistas.
 *
 * @author Jorge Enciso
 */
public class DataRow implements IDataRow, Cloneable {

    private static final Logger LOGGER = LogManager.getLogger(DataRow.class);
    @XmlTransient
    private int persistMode = IDataRow.PERSIST;
    /**
     * Identificador de respaldo de la fila, usado cuando todavia no tiene
     * identidad persistente. Ver {@link #getIdAlternative()}.
     *
     * <p>Lleva solo {@code @XmlTransient} y <b>no</b> el {@code transient} de
     * java a proposito: asi el valor sobrevive a la serializacion del objeto y
     * la fila conserva su clave entre peticiones.</p>
     */
    @XmlTransient
    private Object idAlternative;
    @XmlTransient
    private int action = 0;
    @XmlTransient
    protected String queryUK = "";
    @XmlTransient
    private String idFunctionFind = "";
    @XmlTransient
    private boolean rowChecked = false;
    @XmlTransient
    private Map<String, Boolean> fieldsChecked = null;
    @XmlTransient
    private Map<String, IErrorInfo> errors = new HashMap();
    @XmlTransient
    private Map<String, IErrorInfo> warnings = new HashMap<>();
    @XmlTransient
    protected IDataRow fieldsOldValues;
    @XmlTransient
    protected IDataRow fieldsBeforeValues;
    @XmlTransient
    protected boolean noSetBeforeValues = false;
    @XmlTransient
    protected Boolean onSetterActivated = true;
    @XmlTransient
    protected Boolean onGetterActivated = true;
    @XmlTransient
    private Map<String, Object> properties;
    @XmlTransient
    private String signature = "SINFIRMA";

    @XmlTransient
    private boolean auditable = false;
    @XmlTransient
    private Class<? extends IDataRow> auditTable;

    /**
     * Constructor por defecto; inicializa la operación en 0 (sin acción).
     */
    public DataRow() {
        this.action = 0;
    }

    /**
     * Devuelve una copia superficial del registro.
     *
     * @return copia del registro.
     */
    @Override
    public Object clone() {
        Object obj = null;
        try {
            obj = super.clone();
        } catch (CloneNotSupportedException e) {
            ErrorManager.showError(e, LOGGER);
        }
        return obj;
    }

    /**
     * Devuelve el modo de persistencia del registro.
     *
     * @return {@link #PERSIST} o {@link #MERGE}.
     */
    @Override
    public final int getPersistMode() {
        return persistMode;
    }

    /**
     * Asigna el modo de persistencia del registro.
     *
     * @param persistMode {@link #PERSIST} o {@link #MERGE}.
     */
    @Override
    public final void setPersistMode(int persistMode) {
        this.persistMode = persistMode;
    }

    /**
     * Devuelve un atributo con los valores originales antes de ser modificado.
     *
     * @return un atributo con los valores originales antes de ser modificado.
     */
    protected IDataRow getFieldsOldValues() {
        return fieldsOldValues;
    }

    /**
     * Se guarda en un atributo los valores originales del objeto
     */
    @Override
    public void setOldValues() {
        fieldsOldValues = null;
        fieldsOldValues = (IDataRow) this.clone();
        fieldsBeforeValues = (IDataRow) this.clone();
        ((DataRow) fieldsBeforeValues).noSetBeforeValues = true;
    }

    /**
     * Se guarda en un atributo los valores originales del objeto
     *
     * @param fieldName
     * @param value
     */
    public final void setBeforeValue(String fieldName, Object value) {
        if (noSetBeforeValues) {
            return;
        }
        if (fieldsBeforeValues == null) {
            fieldsBeforeValues = (IDataRow) this.clone();
            ((DataRow) fieldsBeforeValues).noSetBeforeValues = true;
            fieldsBeforeValues.setOnSetterActivated(false);
            fieldsBeforeValues.setOnGetterActivated(false);
        }
        try {
            fieldsBeforeValues.setValue(fieldName, value);
        } catch (Exception exp) {
            //nada
        }
    }

    /**
     * Devuelve el valor original de un campo antes de ser modificado.
     *
     * @param fieldName nombre del atributo o campo.
     * @return el valor original antes de ser modificado de un campo.
     */
    @Override
    public Object getOldValue(String fieldName) {
        if (action == IDataRow.INSERT) {
            return null;
        }
        if (fieldsOldValues == null) {
            return this.getValue(fieldName);
        }
        return fieldsOldValues.getValue(fieldName);
    }

    /**
     * Devuelve el valor original de un campo antes de ser modificado.
     *
     * @param fieldName nombre del atributo o campo.
     * @return el valor original antes de ser modificado de un campo.
     */
    @Override
    public Object getBeforeValue(String fieldName) {
        if (fieldsBeforeValues == null) {
            return this.getValue(fieldName);
        }
        return fieldsBeforeValues.getValue(fieldName);
    }

    /**
     * Devuelve el valor del atributo operacion que indica la operación
     * realizada sobre la fila o miembro dado<br>
     * 1 Agregar <br>
     * 2 Modificar<br>
     * 3 Borrar<br>
     * 4 Consultar<br>
     *
     * @return valor de operación.
     */
    @Override
    public int getAction() {
        return action;
    }

    /**
     * Devuelve una sentencia para buscar un registro especifico utilizando los
     * valores de los campos unicos.
     *
     * <p>La arma {@link DataInfo#createQueryUkCommand(IDataRow)} a partir de la
     * primera {@code @UniqueConstraint} de la entidad, traduciendo cada nombre
     * de <b>columna</b> al nombre del <b>atributo</b> o de la asociación que la
     * mapea (plan {@code QUERYUK}, hallazgo {@code I5-12}): HQL se escribe con
     * atributos y la anotación declara columnas. Por eso una entidad ya no
     * necesita sobrescribir este método cuando la columna y el atributo se
     * escriben distinto o cuando la clave incluye una clave foránea mapeada
     * solo como asociación.</p>
     *
     * <p>La sentencia se calcula una sola vez por instancia; una entidad puede
     * fijar otra asignando el atributo {@code queryUK} en su constructor, y en
     * ese caso el framework la respeta.</p>
     *
     * @return sentencia con la condición de la clave unica.
     */
    @Override
    public String getQueryUK() {
        if (queryUK == null || queryUK.equals("")) {
            queryUK = DataInfo.createQueryUkCommand(this);
        }
        return queryUK;
    }

    /**
     * Devuelve el identificador de la función de búsqueda asociada al registro.
     *
     * @return identificador de la función de búsqueda.
     */
    @Override
    public String getIdFunctionFind() {
        return idFunctionFind;
    }

    /**
     * Devuelve la variable rowChecked, el cual indica si el registro fue
     * verificado o no.
     *
     * @return verdadero si fue verificado este componente o falso si no.
     */
    @Override
    public boolean isRowChecked() {
        return rowChecked;
    }

    /**
     * Asigna la propiedad rowChecked
     *
     * @param checkrow
     */
    @Override
    public void setRowChecked(boolean checkrow) {
        this.rowChecked = checkrow;
    }

    /**
     * Devuelve si un campo fue verificado o no.
     *
     * @param fieldName nombre del campo.
     * @return verdadero o falso de acuerdo a si el campo dado fue verificado.
     */
    @Override
    public boolean isFieldChecked(String fieldName) {
        if (this.fieldsChecked == null) {
            return true;
        }
        fieldName = "_" + fieldName.toLowerCase();
        if (this.fieldsChecked.get(fieldName) == null) {
            return true;
        }
        return this.fieldsChecked.get(fieldName);
    }

    /**
     * Devuelve un map con los campos que fuerón verificados.
     *
     * @return map con los campos que fuerón verificados.
     */
    @Override
    public Map getFieldsChecked() {
        return this.fieldsChecked;
    }

    /**
     * Asigna un map con los campos verificados.
     *
     * @param fieldChecked
     */
    @Override
    public void setFieldsChecked(Map fieldChecked) {
        this.fieldsChecked = fieldChecked;
    }

    /**
     * Asigna un campo si fue verificado o no
     *
     * @param fieldName nombre del campo
     * @param checkField verdero fue verificado, falso no lo fue.
     */
    @Override
    public void setFieldChecked(String fieldName, boolean checkField) {
        if (this.fieldsChecked != null && !this.fieldsChecked.isEmpty()) {
            fieldName = "_" + fieldName.toLowerCase();
            if (this.fieldsChecked.get(fieldName) != null) {
                this.fieldsChecked.put(fieldName, checkField);
                if (checkField == false) {
                    this.setRowChecked(false);
                }
            }
        }
    }

    /**
     * Devuelve las advertencias de validación registradas por campo. Van en un
     * mapa propio, aparte del de errores.
     *
     * @return mapa campo → advertencia; vacío si no hubo.
     */
    @XmlTransient
    @Override
    public Map<String, IErrorInfo> getWarnings() {
        return warnings;
    }

    /**
     * Reemplaza las advertencias de validación. Guarda una copia, así las filas
     * obtenidas con {@link #clone()} no comparten los cambios.
     *
     * @param warnings mapa campo → advertencia; nulo lo deja vacío.
     */
    @Override
    public void setWarnings(Map<String, IErrorInfo> warnings) {
        this.warnings = warnings == null ? new HashMap<>() : new HashMap<>(warnings);
    }

    /**
     * Devuelve los errores de validación registrados por campo (excluye las
     * advertencias).
     *
     * @return devuelve map con una lista de errores por campo si lo hubiese.
     */
    @XmlTransient
    @Override
    public Map<String, IErrorInfo> getErrors() {
        if (this.errors == null) {
            this.errors = new HashMap();
            return this.errors;
        }
        Map<String, IErrorInfo> errorNoWarns = new HashMap();
        for (Map.Entry<String, IErrorInfo> entry : errors.entrySet()) {
            if (!entry.getValue().isWarning()) {
                errorNoWarns.put(entry.getKey(), entry.getValue());
            }
        }
        return errorNoWarns;
    }

    /**
     * Asigna un map con los errores ocurridos por campo.
     *
     * @param errorInfo
     */
    @Override
    public void setErrors(Map<String, IErrorInfo> errorInfo) {
        this.errors = errorInfo;
        if (getErrors() != null && !getErrors().isEmpty()) {
            boolean error = false;
            for (Map.Entry<String, IErrorInfo> entry : errors.entrySet()) {
                if (!entry.getValue().isWarning()) {
                    error = true;
                    break;
                }
            }
            if (error) {
                setRowChecked(false);
            }
        }
    }

    /**
     * Agrega un error al map de errores.
     *
     * @param errorInfo objeto conteniendo datos del error.
     * @param fieldName el campo sobre el cual se genero el error.
     */
    @Override
    public void setErrors(IErrorInfo errorInfo, String fieldName) {
        if (fieldName == null) {
            fieldName = "datageneric";
        }
        if (errors == null) {
            errors = new HashMap<>();
        }
        this.errors.put(fieldName.toLowerCase(), errorInfo);
    }

    /**
     * Asigna un mensaje de error al map de errores
     *
     * @param errorMsg mensaje de error
     * @param fieldname campo sobre el cual ocurrio el error.
     * @param errorNumber nro de error. (ver en IAppMensaje)
     */
    @Override
    public void setErrors(String errorMsg, String fieldname, int errorNumber) {
        if (fieldname == null) {
            fieldname = "datageneric";
        }
        IErrorInfo error = new ErrorInfo();
        error.setMessage(errorMsg);
        error.setFieldName(fieldname);
        error.setErrorNumber(errorNumber);
        this.setErrors(error, fieldname);
    }
    
    /**
     * Devuelve el texto concatenado de todos los mensajes de error (no
     * advertencias) registrados en el registro.
     *
     * @return mensajes de error, separados por salto de línea.
     */
    @Override
    public String getErrorMsg(){
        if (this.errors == null) {
            return "";
        }
        String retornar = "";
        for (Map.Entry<String, IErrorInfo> entry : errors.entrySet()) {
            if (!entry.getValue().isWarning()) {
                retornar += entry.getValue().getMessage()+"\n";
            }
        }
        return retornar;
    }

    /**
     * Asigna tipo de operación a realizarse en la base de datos.
     *
     * @param action
     * <br><br>
     * 1 Agregar <br>
     * 2 Modificar<br>
     * 3 Borrar<br>
     * 4 Consultar<br>
     */
    @Override
    public void setAction(int action) {
        if (action > 1) {
            if (this.action != action) {
                this.setOldValues();
            }
        } else {
            this.fieldsOldValues = null;
            this.fieldsBeforeValues = null;
        }
        this.action = action;
    }

    /**
     * Devuelve el valor identificador de este componente.
     *
     * @return identificador del componente.
     */
    @XmlTransient
    @Override
    public Object getId() {
        return DataInfo.getIdvalue(this);
    }

    /**
     * Devuelve la clave de fila (rowkey) que combina el tipo y el identificador
     * del componente; si no tiene identificador devuelve una cadena vacía.
     *
     * @return clave de fila del componente.
     */
    @XmlTransient
    @Override
    public String getRowkey() {
        Object obj = getId();
        if (obj == null) {
            obj = getIdAlternative();
            if (obj == null) {
                return "";
            }
            return obj.toString();
        }
        String fieldType;
        if (obj instanceof DataRow) {
            fieldType = obj.getClass().getName();
            return "{" + fieldType + "}" + ((DataRow) obj).getId();
        }
        fieldType = obj.getClass().getSimpleName();
        return "{" + fieldType + "}" + obj;
    }

    /**
     * Devuelve el valor de un atributo del objeto
     *
     * @param fieldname
     * @return valor de un atributo o campo.
     */
    @Override
    public Object getValue(String fieldname) {
        return DataInfo.getFieldValue(this, fieldname);
    }

    /**
     * Devuelve el valor de un campo o propiedad calculada, invocando por
     * convención la sobrecarga {@code get<Propiedad>(IRegionalFormat)} cuando
     * exista y {@code format} no sea nulo.
     *
     * @param fieldname nombre del campo o propiedad.
     * @param format formato regional efectivo, o {@code null}.
     * @return valor del campo o propiedad.
     */
    public Object getValue(String fieldname, IRegionalFormat format) {
        if (format == null) {
            return getValue(fieldname);
        }
        return DataInfo.getFieldValue(this, fieldname, format);
    }

    /**
     * Devuelve el tipo de dato de un campo o atributo.
     *
     * @param fieldname nombre del campo
     * @return tipo de dato del campo solicitado.
     */
    @Override
    public Class getFieldType(String fieldname) {
        Class result = DataInfo.getFieldType(this.getClass(), fieldname);
        if (result == null) {
            result = DataInfo.getMethodReturnType(this.getClass(), fieldname, true);
        }
        return result;
    }

    /**
     * Asigna el valor identificador (clave primaria) del registro.
     *
     * @param id valor identificador.
     */
    @Override
    public void setId(Object id) {
        DataInfo.setIdvalue(this, id);
    }

    /**
     * Asigna un valor a un atributo
     *
     * @param fieldname nombre del campo o atributo
     * @param value valor a asignar
     * @throws org.javabeanstack.exceptions.FieldException
     */
    @Override
    public void setValue(String fieldname, Object value) throws FieldException {
        if (fieldsBeforeValues != null) {
            //Guardar el valor anterior por si se necesita utilizar posteriormente
            setBeforeValue(fieldname, value);
        }
        //Asignar el valor en el atributo
        Boolean exito = DataInfo.setFieldValue(this, fieldname, value);
        if (!exito) {
            LOGGER.error("fieldname: " + fieldname);
            throw new FieldException("Error en " + fieldname + ", no existe el campo o el tipo es incorrecto");
        }
        if (this.action == 0) {
            this.action = IDataRow.UPDATE;
        }
    }

    /**
     * Devuelve el identificador alternativo del registro, usado cuando todavia
     * no tiene identidad persistente (por ejemplo una fila recien agregada a
     * una grilla, antes de grabarla).
     *
     * <p>Si nadie le asigno uno se genera un UUID la primera vez que se lo
     * pide y queda guardado en el registro. Es lo que hace que
     * {@link #getRowkey()} devuelva un valor <b>unico y estable</b> para cada
     * fila sin identificador: unico porque dos filas nuevas nunca comparten el
     * UUID (con lo cual la grilla no confunde una con otra al seleccionarla), y
     * estable porque es el mismo en todas las peticiones mientras la fila
     * viva.</p>
     *
     * <p>Antes se devolvia {@code System.identityHashCode(this)}, que no
     * cumple ninguna de las dos condiciones: la maquina virtual no garantiza
     * que dos objetos vivos tengan hash de identidad distinto, y el valor
     * cambia si el objeto se serializa y se vuelve a construir.</p>
     *
     * @return identificador alternativo, nunca nulo.
     */
    @Override
    public Object getIdAlternative() {
        if (idAlternative == null) {
            idAlternative = UUID.randomUUID().toString();
        }
        return idAlternative;
    }

    /**
     * Asigna el identificador alternativo del registro.
     *
     * @param idAlternative identificador alternativo.
     */
    @Override
    public void setIdAlternative(Object idAlternative) {
        this.idAlternative = idAlternative;
    }

    /**
     * Indica si el registro es auditable (si sus cambios deben registrarse en
     * la tabla de auditoría).
     *
     * @return verdadero si es auditable, falso si no.
     */
    @Override
    public boolean isAuditAble() {
        return auditable;
    }

    /**
     * Asigna si el registro es auditable.
     *
     * @param auditable verdadero si el registro debe auditarse.
     */
    @Override
    public final void setAuditAble(boolean auditable) {
        this.auditable = auditable;
    }

    /**
     * Devuelve la clase de la entidad de auditoría asociada al registro.
     *
     * @return clase de auditoría, o {@code null} si no aplica.
     */
    @Override
    public final Class<? extends IDataRow> getAuditClass() {
        return auditTable;
    }

    /**
     * Asigna la clase de la entidad de auditoría asociada al registro.
     *
     * @param auditTable clase de auditoría.
     */
    @Override
    public final void setAuditClass(Class<? extends IDataRow> auditTable) {
        this.auditTable = auditTable;
    }

    /**
     * Marca el objeto o registro como borrado
     *
     * @return verdadero si tuvo exito, falso si no.
     */
    @Override
    public boolean delete() {
        this.action = IDataRow.DELETE;
        return true;
    }

    /**
     * Identificador del objeto
     *
     * @return identificador del objeto
     */
    @Override
    public int hashCode() {
        int hash = 0;
        hash += (getId() != null ? getId().hashCode() : 0);
        hash *= getClass().getName().hashCode();
        return hash;
    }

    /**
     * Determina si este objeto es igual a uno que se recibe como parámetro
     *
     * @param obj objeto a comparar.
     * @return verdadero si es igual y falso si no
     */
    @Override
    public boolean equals(Object obj) {
        if (obj == null) {
            return false;
        }
        // Debe ser exactamente del mismo tipo
        if (this.getClass() != obj.getClass()) {
            return false;
        }
        final IDataRow other = (IDataRow) obj;
        if (this.getId() == null && this.getIdAlternative() != null) {
            return Objects.equals(this.getIdAlternative(), other.getIdAlternative());
        }
        return Objects.equals(this.getId(), other.getId());
    }

    /**
     * Determina si este objeto es equivalente (ciertos atributos son iguales) a
     * el objeto que se pasa como parámetro.
     *
     * @param o objeto a comparar.
     * @return verdadero si es equivalente y falso si no
     */
    @Override
    public boolean equivalent(Object o) {
        throw new UnsupportedOperationException("Debe implementar el metodo equivalent en " + getClass().getName());
    }

    /**
     * Si se aplica o no el filtro por defecto en la selección de datos. Este
     * metodo se modifica en las clases derivadas si se debe cambiar el
     * comportamiento.
     *
     * @return verdadero si y falso no
     */
    @XmlTransient
    @Override
    public boolean isApplyDBFilter() {
        return true;
    }

    /**
     * Verifica que el valor de idcompany sea válido (En caso que corresponda,
     * hay componentes que no se deben realizar esta validación)
     *
     * @param idcompany
     * @return verdadero si pasa la validación y falso si no.
     */
    @Override
    public boolean checkFieldIdcompany(Long idcompany) {
        if (!DataInfo.isFieldExist(this.getClass(), "idcompany")
                && !DataInfo.isFieldExist(this.getClass(), "idempresa")) {
            return true;
        }
        Long idempresaThis = Fn.nvl((Long) this.getValue("idempresa"), 0L);
        Long idcompanyThis = Fn.nvl((Long) this.getValue("idcompany"), 0L);
        return idcompanyThis.equals(idcompany) || idempresaThis.equals(idcompany);
    }

    /**
     * Para ejecutarse al llamar a un getter
     *
     * @param fieldName nombre del atributo
     */
    @Override
    public void onGetter(String fieldName) {
        if (!onGetterActivated) {
            return;
        }
        //Implementar en clases derivadas
    }

    /**
     * Se ejecuta en el setter despues de la asignación
     *
     * @param fieldName nombre del atributo
     * @param newValue valor nuevo
     * @param oldValue valor anterior
     */
    @Override
    public void onSetter(String fieldName, Object oldValue, Object newValue) {
        if (!onSetterActivated) {
            return;
        }
        //Implementar en clases derivadas
        setBeforeValue(fieldName, oldValue);
    }

    /**
     * Setea valores por defectos en los campos en caso se tener valor nulo y no
     * se permita valores nulos
     *
     * @throws Exception
     */
    @Override
    public void setDefaults() throws Exception {
        Class classType = this.getClass();
        Field[] fields = classType.getDeclaredFields();
        for (Field field : fields) {
            NotNull annotation = field.getAnnotation(NotNull.class);
            if (annotation != null && this.getValue(field.getName()) == null) {
                if (getFieldType(field.getName()) == BigDecimal.class) {
                    setValue(field.getName(), BigDecimal.ZERO);
                } else if (getFieldType(field.getName()) == Boolean.class) {
                    setValue(field.getName(), false);
                } else if (getFieldType(field.getName()) == Long.class) {
                    setValue(field.getName(), 0L);
                } else if (getFieldType(field.getName()) == Integer.class) {
                    setValue(field.getName(), 0);
                } else if (getFieldType(field.getName()) == Short.class) {
                    setValue(field.getName(), Short.valueOf("0"));
                }
            }
        }
    }

    /**
     * Indica si el punto de extensión {@link #onGetter(String)} está activo.
     *
     * @return verdadero si está activo.
     */
    @XmlTransient
    @Override
    public Boolean getOnGetterActivated() {
        return onGetterActivated;
    }

    /**
     * Indica si el punto de extensión {@link #onSetter(String, Object, Object)}
     * está activo.
     *
     * @return verdadero si está activo.
     */
    @XmlTransient
    @Override
    public Boolean getOnSetterActivated() {
        return onSetterActivated;
    }

    /**
     * Activa o desactiva el punto de extensión {@link #onGetter(String)}.
     *
     * @param onGetter verdadero para activarlo.
     */
    @Override
    public void setOnGetterActivated(boolean onGetter) {
        this.onGetterActivated = onGetter;
    }

    /**
     * Activa o desactiva el punto de extensión
     * {@link #onSetter(String, Object, Object)}.
     *
     * @param onSetter verdadero para activarlo.
     */
    @Override
    public void setOnSetterActivated(boolean onSetter) {
        this.onSetterActivated = onSetter;
    }

    /**
     * Copia los valores de los campos de este registro al registro destino,
     * opcionalmente solo los campos no nulos.
     *
     * @param <X> tipo del registro destino.
     * @param target registro destino.
     * @param onlyFieldsNotNulls verdadero para copiar solo los campos no nulos.
     * @return el registro destino con los valores copiados.
     * @throws Exception si falla la asignación de algún campo.
     */
    @Override
    public <X extends IDataRow> X copyTo(X target, boolean onlyFieldsNotNulls) throws Exception {
        IDataRow source = this;
        if (source == null || target == null) {
            return target;
        }
        Field[] fields = target.getClass().getDeclaredFields();
        //Recorrer atributos del destino para copiar desde el origen
        for (Field field : fields) {
            String fieldName = field.getName();
            if (field.getAnnotations().length == 0){
                continue;
            }
            Class fieldTargetClass = target.getFieldType(fieldName);
            Class fieldSourceClass = source.getFieldType(fieldName);
            //Si existe el campo en el origen
            if (fieldSourceClass != null && fieldTargetClass.isAssignableFrom(fieldSourceClass)) {
                if (!onlyFieldsNotNulls) {
                    target.setValue(fieldName, source.getValue(fieldName));
                } else if (source.getValue(fieldName) != null) {
                    target.setValue(fieldName, source.getValue(fieldName));
                }
            }
        }
        return target;
    }

    /**
     * Copia los valores de los campos del registro origen a este registro,
     * opcionalmente solo los campos no nulos.
     *
     * @param <X> tipo del registro origen.
     * @param source registro origen.
     * @param onlyFieldsNotNulls verdadero para copiar solo los campos no nulos.
     * @throws Exception si falla la asignación de algún campo.
     */
    @Override
    public <X extends IDataRow> void copyFrom(X source, boolean onlyFieldsNotNulls) throws Exception {
        IDataRow target = this;
        if (source == null || target == null) {
            return;
        }
        Field[] fields = source.getClass().getDeclaredFields();
        //Recorrer atributos del destino para copiar desde el origen
        for (Field field : fields) {
            String fieldName = field.getName();
            if (field.getAnnotations().length == 0){
                continue;
            }
            Class fieldSourceClass = source.getFieldType(fieldName);            
            Class fieldTargetClass = target.getFieldType(fieldName);
            //Si existe el campo en el origen
            if (fieldTargetClass != null && fieldTargetClass.isAssignableFrom(fieldSourceClass)) {
                if (!onlyFieldsNotNulls) {
                    target.setValue(fieldName, source.getValue(fieldName));
                } else if (source.getValue(fieldName) != null) {
                    target.setValue(fieldName, source.getValue(fieldName));
                }
            }
        }
    }
    
    /**
     * Copia los valores de los campos de este registro al registro destino.
     *
     * @param <X> tipo del registro destino.
     * @param target registro destino.
     * @return el registro destino con los valores copiados.
     * @throws Exception si falla la asignación de algún campo.
     */
    @Override
    public <X extends IDataRow> X copyTo(X target) throws Exception {
        return copyTo(target, false);
    }

    /**
     * Copia los valores de los campos del registro origen a este registro.
     *
     * @param <X> tipo del registro origen.
     * @param source registro origen.
     */
    @Override
    public <X extends IDataRow> void copyFrom(X source){
        try {
            copyFrom(source, false);            
        } catch (Exception e) {
            ErrorManager.showError(e, LOGGER);
        }
    }
    
    /**
     * Devuelve el nombre de la entidad de auditoría declarado en la anotación
     * {@code @AuditEntity} de la clase.
     *
     * @return nombre de la entidad de auditoría, o {@code null} si no está anotada.
     */
    @XmlTransient
    @Override
    public String getAuditEntity() {
        AuditEntity auditEntityAnnotation = getClass().getAnnotation(AuditEntity.class);
        if (auditEntityAnnotation != null) {
            return auditEntityAnnotation.name().toLowerCase();
        }
        return null;
    }

    /**
     * Devuelve el valor de una propiedad libre por su clave.
     *
     * @param key clave de la propiedad.
     * @return valor de la propiedad, o {@code null} si no existe.
     */
    @XmlTransient
    @Override
    public Object getProperty(String key) {
        if (properties == null) {
            return null;
        }
        return properties.get(key);
    }
    
    /**
     * Devuelve el mapa de propiedades libres asociadas al registro.
     *
     * @return mapa de propiedades.
     */
    @XmlTransient
    @Override
    public Map<String, Object> getProperties() {
        if (properties == null) {
            properties = new HashMap();
        }
        return properties;
    }

    /**
     * Reemplaza el mapa de propiedades libres del registro.
     *
     * @param properties mapa de propiedades.
     */
    @Override
    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }

    /**
     * Agrega o reemplaza una propiedad libre.
     *
     * @param key clave de la propiedad.
     * @param value valor de la propiedad.
     */
    @Override
    public void addProperty(String key, Object value) {
        if (this.properties == null) {
            this.properties = new HashMap();
        }
        this.properties.put(key, value);
    }
    
    /**
     * Agrega en bloque un conjunto de propiedades libres.
     *
     * @param properties mapa de propiedades a agregar.
     */
    @Override
    public void addProperties(Map<String, Object> properties) {
        if (properties == null) {
            return;
        }
        if (this.properties == null) {
            this.properties = new HashMap();
        }
        this.properties.putAll(properties);
    }

    /**
     * Devuelve la firma digital actual del registro.
     *
     * @return firma del registro ({@code "SINFIRMA"} si no fue firmado).
     */
    @XmlTransient
    @Override
    public String getSignature() {
        return signature;
    }

    /**
     * Asigna la firma digital del registro.
     *
     * @param signature firma a asignar.
     */
    @Override
    public void setSignature(String signature) {
        this.signature = signature;
    }

    /**
     * Devuelve el texto a firmar, compuesto por los campos anotados con
     * {@code @SignatureField} y la firma actual.
     *
     * @return texto a firmar.
     */
    @XmlTransient
    @Override
    public String getTextToSign() {
        String retornar = "";
        Field[] fields = getClass().getDeclaredFields();
        IDataRow ejb;
        for (Field field : fields) {
            SignatureField annotation = field.getAnnotation(SignatureField.class);
            if (annotation != null) {
                field.setAccessible(true);
                try {
                    Object obj = field.get(this);
                    if (obj != null && obj instanceof IDataRow) {
                        ejb = (IDataRow) obj;
                        if (ejb.getId() != null) {
                            retornar += "{" + Fn.nvl(DataInfo.getIdFieldName(ejb.getClass()), field.getName()) + ":" + ejb.getId().toString() + "}";
                        }
                    } else if (obj != null) {
                        String value;
                        if (obj instanceof BigDecimal) {
                            value = Fn.getValueFormatted(obj);
                        } else if (obj instanceof Number) {
                            value = Fn.getValueFormatted(obj, "##0");
                        } else if (obj instanceof LocalDateTime) {
                            value = Fn.getValueFormatted(obj, "yyyy-MM-dd'T'HH:mm");
                        } else {
                            value = obj.toString().replaceAll("\\s+$", ""); //se elimina espacios a la derecha.
                        }
                        retornar += "{" + field.getName() + ":" + value + "}";
                    }
                } catch (Exception e) {
                    ErrorManager.showError(e, LOGGER);
                }
            }
        }
        retornar += "{SIGNATURE:" + Fn.nvl(signature, "") + "}";
        return retornar;
    }
}
