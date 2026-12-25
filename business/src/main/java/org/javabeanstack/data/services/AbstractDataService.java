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
package org.javabeanstack.data.services;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.ejb.EJB;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Query;
import jakarta.validation.constraints.NotNull;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.javabeanstack.error.ErrorManager;
import org.javabeanstack.error.IErrorInfo;
import org.javabeanstack.exceptions.SessionError;
import org.javabeanstack.security.model.IUserSession;
import org.javabeanstack.data.AssociationOrderBy;
import org.javabeanstack.data.DataInfo;
import org.javabeanstack.data.model.DataResult;
import org.javabeanstack.data.IDataResult;
import org.javabeanstack.data.IDataRow;
import org.javabeanstack.annotation.CheckMethod;
import org.javabeanstack.annotation.ColumnFunction;
import org.javabeanstack.data.IDBConnectFactory;
import org.javabeanstack.data.IDBFilter;
import org.javabeanstack.data.IDBLinkInfo;
import org.javabeanstack.data.IDBManager;
import org.javabeanstack.datactrl.IDataObject;
import org.javabeanstack.data.IDataSet;
import org.javabeanstack.data.IGenericDAO;
import org.javabeanstack.data.IRowConsumer;
import org.javabeanstack.data.model.DataSet;
import org.javabeanstack.error.ErrorInfo;
import org.javabeanstack.exceptions.CheckException;
import org.javabeanstack.security.IOAuthConsumerData;
import org.javabeanstack.util.Fn;
import org.javabeanstack.util.ParamsUtil;
import org.javabeanstack.util.Strings;
import static org.javabeanstack.util.Strings.isNullorEmpty;
import org.javabeanstack.annotation.CheckForeignkey;
import org.javabeanstack.config.IAppConfig;
import org.javabeanstack.security.AppAccessPolicy;
import org.javabeanstack.data.DataNativeQuery;
import org.javabeanstack.data.IDataQueryModel;
import org.javabeanstack.data.events.IDAOEvents;
import org.javabeanstack.io.IOUtil;
import org.javabeanstack.util.LocalDates;

/**
 * Esta clase deriva de AbstractDAO, a travéz de ella se recupera, válida y se
 * graban los registros en la base de datos. Es un ejb que se ejecuta en la capa
 * de la lógica del negocio.
 *
 * @author Jorge Enciso
 */
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public abstract class AbstractDataService implements IDataService {

    private static final Logger LOGGER = LogManager.getLogger(AbstractDataService.class);
    protected List<Method> methodList = this.getListCheckMethods();

    @EJB
    protected IGenericDAO dao;

    @EJB
    protected IAppConfig appConfig;

    /**
     * Entidades exceptuadas del control de escritura de
     * {@code AppAccessPolicy}: son las del propio mecanismo de autenticación y
     * las bitácoras que el sistema escribe en nombre del usuario. Sin estas
     * excepciones el control se bloquearía a sí mismo — un usuario sin permiso
     * de escritura no podría obtener un token ni cambiar su contraseña.
     *
     * <p>La mayoría de estas entidades se graban hoy por el DAO con
     * {@code sessionId} nulo y no llegan a este control; se listan igual para
     * que la excepción no dependa de ese detalle de implementación.</p>
     *
     * <p><b>{@code AppUser} está en la lista</b> porque el usuario debe poder
     * cambiar su contraseña y cargar su correo de identidad aunque su rol no
     * tenga permiso de escritura. Su alcance está acotado por los controles de
     * autorización por objeto, que siguen decidiendo quién abre y modifica el
     * ABM de usuarios.</p>
     */
    protected static final Set<String> WRITE_EXCLUDED_ENTITIES
            = new HashSet<>(Arrays.asList(
                    "AppAuthConsumer", "AppAuthConsumerToken",
                    "AppUser", "AppUserPwdLog", "AppUserLog",
                    "AppMessage", "AppLogRecord",
                    "AppUserVerification"));

    protected boolean inheritCheckMethod = false;

    /**
     * Devuelve el objeto DBLinkInfo(info de la conexión) a partir del sessionid o token
     * @param sessionId identificador de la sesión o token
     * @return objeto DBLinkInfo(info de la conexión) a partir del sessionid o token
     */
    @Override
    public IDBLinkInfo getDBLinkInfo(String sessionId) {
        return dao.getDBLinkInfo(sessionId);
    }

    /**
     * Devuelve la unidad de persistencia asociado a la empresa en la cual
     * inicio sesión el usuario.
     *
     * @param sessionId identificador de la sesión.
     * @return unidad de persistencia.
     */
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    protected String getPersistentUnit(String sessionId) {
        IDBLinkInfo dbInfo = getDBLinkInfo(sessionId);
        return dbInfo.getPersistUnit();
    }

    /**
     * Devuelve el objeto userSession con la información de la sesión
     *
     * @param sessionId id de sesión del usuario
     * @return el objeto userSession con la información de la sesión
     */
    @Override
    public IUserSession getUserSession(String sessionId) {
        return dao.getUserSession(sessionId);
    }

    /**
     * Busca y devuelve el valor de una propiedad solicitada del entity manager
     *
     * @param persistUnit unidad de persistencia
     * @return el valor de una propiedad del entity manager
     */
    @Override
    public Map<String, Object> getEntityManagerProp(String persistUnit) {
        return dao.getEntityManagerProp(persistUnit);
    }

    /**
     * Busca y devuelve el valor de una propiedad solicitada 1
     *
     * @param persistUnit unidad de persistencia.
     * @return devuelve un map con todas las propiedades de la unidad de
     * persistencia solicitada
     */
    @Override
    public Map<String, Object> getPersistUnitProp(String persistUnit) {
        return dao.getPersistUnitProp(persistUnit);
    }

    /**
     * Devuelve el nombre del motor de la base de datos.
     *
     * @param persistentUnit unidad de persistencia
     * @return devuelve el nombre del motor de la base de datos
     */
    @Override
    public String getDataEngine(String persistentUnit) {
        return dao.getDataEngine(persistentUnit);
    }

    /**
     * Devuelve el schema de datos
     *
     * @param persistentUnit unidad de persistencia
     * @return devuelve el schema
     */
    @Override
    public String getSchema(String persistentUnit) {
        return dao.getSchema(persistentUnit);
    }

    /**
     * Genera una lista de los metodos que existen con el proposito de validar
     * datos.
     *
     * @return lista de metodos.
     */
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    protected final List<Method> getListCheckMethods() {
        List methods = new ArrayList();
        Method[] methodsFromClass;
        if (!inheritCheckMethod) {
            methodsFromClass = this.getClass().getDeclaredMethods();
        } else {
            methodsFromClass = this.getClass().getMethods();
        }
        for (Method method : methodsFromClass) {
            CheckMethod anotation = method.getAnnotation(CheckMethod.class);
            /* Ejecutar los metodos cuyo nombre inician con check */
            if (anotation != null) {
                methods.add(method);
            }
        }
        return methods;
    }

    /**
     * Asigna el map fieldsChecked, que básicamente va a informar que campos se
     * verificarón y cuales no
     *
     * @param <T>
     * @param row objeto ejb
     * @return Objeto ejb con atributo fieldsChecked preparado para recibir la
     * información de las validaciones.
     */
    @Override
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public <T extends IDataRow> T setFieldsToCheck(T row) {
        if (row != null && row.getFieldsChecked() == null) {
            String fieldName;
            String key;
            CheckMethod anotation;
            Map<String, Boolean> fieldsChecked = new HashMap<>();
            for (Method method : methodList) {
                anotation = method.getAnnotation(CheckMethod.class);
                if (anotation != null) {
                    fieldName = anotation.fieldName().toLowerCase();
                    key = "_" + fieldName;
                    fieldsChecked.put(key, true);
                }
            }
            row.setFieldsChecked(fieldsChecked);
        }
        return row;
    }

    /**
     * Devuelve un registro de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param id identificador del registro
     * @return un registro solicitado
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> T findById(Class<T> entityClass, String sessionId, Object id) throws Exception {
        return dao.findById(entityClass, sessionId, id);
    }

    /**
     * Devuelve un registro solo si pertenece a la empresa de la sesión o a una
     * de las que esa empresa agrupa. Se usa en lugar de {@code findById} cuando
     * el identificador llega de afuera.
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param id identificador del registro
     * @return el registro solicitado, nulo si no existe o no es de la empresa.
     * @throws Exception si la entidad no declara su empresa o la sesión no
     * tiene empresa.
     */
    @Override
    public <T extends IDataRow> T findByIdInCompany(Class<T> entityClass, String sessionId, Object id) throws Exception {
        return dao.findByIdInCompany(entityClass, sessionId, id);
    }

    /**
     * Devuelve un registro a travéz de su clave unica.
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param ejb objeto ejb con los datos de la clave unica
     * @return un registro que cumple la condición de la clave unica solicitada.
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> T findByUk(String sessionId, T ejb) throws Exception {
        return dao.findByUk(sessionId, ejb);
    }

    /**
     * Devuelve una lista de registros de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @return lista de objetos
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> find(Class<T> entityClass, String sessionId) throws Exception {
        return dao.find(entityClass, sessionId);
    }

    /**
     * Devuelve una lista de registros de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param order
     * @param filter
     * @param params
     * @return lista de objetos
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> find(Class<T> entityClass, String sessionId, String order, String filter, Map<String, Object> params) throws Exception {
        return dao.find(entityClass, sessionId, order, filter, params);
    }

    /**
     * Devuelve una lista de registro de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param order
     * @param filter
     * @param params
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return lista de objetos
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> find(Class<T> entityClass, String sessionId, String order, String filter, Map<String, Object> params, int first, int max) throws Exception {
        return dao.find(entityClass, sessionId, order, filter, params, first, max);
    }

    /**
     * Devuelve un registro a travéz de su clave unica.
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia jpql
     * @param parameters parametros de la sentencia
     * @return un objeto con valores del registro de la tabla solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> T findByQuery(String sessionId, String queryString, Map<String, Object> parameters) throws Exception {
        return dao.findByQuery(sessionId, queryString, parameters);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia jpql
     * @param parameters parametros de la sentencia
     * @return una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> findListByQuery(String sessionId, String queryString, Map<String, Object> parameters) throws Exception {
        return dao.findListByQuery(sessionId, queryString, parameters);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia jpql
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> findListByQuery(String sessionId, String queryString, int first, int max) throws Exception {
        return dao.findListByQuery(sessionId, queryString, first, max);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia jpql
     * @param parameters parametros de la sentencia
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> findListByQuery(String sessionId, String queryString, Map<String, Object> parameters, int first, int max) throws Exception {
        return dao.findListByQuery(sessionId, queryString, parameters, first, max);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param namedQuery namedQuery
     * @param parameters parámetros de la sentencia.
     * @return un objeto con los datos del registro de la tabla solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> T findByNamedQuery(String sessionId, String namedQuery, Map<String, Object> parameters) throws Exception {
        return dao.findByNamedQuery(sessionId, namedQuery, parameters);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param namedQuery namedQuery
     * @param parameters parámetros de la sentencia.
     * @return una lista de objetos con los datos de los registros de la tabla
     * solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> findListByNamedQuery(String sessionId, String namedQuery, Map<String, Object> parameters) throws Exception {
        return dao.findListByNamedQuery(sessionId, namedQuery, parameters);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> findListByNamedQuery(String sessionId, String namedQuery, int first, int max) throws Exception {
        return dao.findListByNamedQuery(sessionId, namedQuery, first, max);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param namedQuery namedQuery
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos con los datos de los registros de la tabla
     * solicitada
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> findListByNamedQuery(String sessionId, String namedQuery, Map<String, Object> parameters, int first, int max) throws Exception {
        return dao.findListByNamedQuery(sessionId, namedQuery, parameters, first, max);
    }

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia.
     * @return una lista de objetos con datos de los registros solicitados
     * @throws Exception
     */
    @Override
    public List<Object> findByNativeQuery(String sessionId, String queryString, Map<String, Object> parameters) throws Exception {
        return dao.findByNativeQuery(sessionId, queryString, parameters);
    }

    /**
     * Selecciona datos de la base de datos a travez de una instrucción sql nativa
     *
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia.
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos con datos de los registros solicitados
     * @throws Exception
     */
    @Override
    public List<Object> findByNativeQuery(String sessionId, String queryString, Map<String, Object> parameters, int first, int max) throws Exception {
        return dao.findByNativeQuery(sessionId, queryString, parameters, first, max);
    }

    /**
     * Selecciona datos de la base de datos a travez de una instrucción sql nativa
     *
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia.
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos con datos de los registros solicitados
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> findByNativeQuery(Class<T> clazz, String sessionId, String queryString, Map<String, Object> parameters, int first, int max) throws Exception {
        return dao.findByNativeQuery(clazz, sessionId, queryString, parameters, first, max);
    }

    /**
     * Refresca desde la base de datos los valores de un objeto.
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param row objeto o registro a refrescar
     * @return objeto con los datos refrescados de la base de datos
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> T refreshRow(String sessionId, T row) throws Exception {
        return dao.refreshRow(sessionId, row);
    }

    /**
     * Calcula la cantidad de registros que devolveria una sentencia sql
     *
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia jpql
     * @param parameters parámetros de la sentencia
     * @return cantidad de registros que debería devolver la sentencia.
     * @throws Exception
     */
    @Override
    public Long getCount(String sessionId, String queryString, Map<String, Object> parameters) throws Exception {
        return dao.getCount(sessionId, queryString, parameters);
    }

    /**
     * Calcula la cantidad de registros que devolveria una sentencia sql
     *
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia
     * @return cantidad de registros que debería devolver la sentencia.
     * @throws Exception
     */
    @Override
    public Long getCount2(String sessionId, String queryString, Map<String, Object> parameters) throws Exception {
        return dao.getCount2(sessionId, queryString, parameters);
    }

    /**
     * Verifica que sea valida la sesión de usuario para poder realizar las
     * operaciones.
     *
     * @param sessionId identificador de la sesión.
     * @throws SessionError error sesión invalida.
     */
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    protected final void checkUserSession(String sessionId) throws SessionError {
        if (isNullorEmpty(sessionId)) {
            return;
        }
        IDBLinkInfo dbLinkInfo = getDBLinkInfo(sessionId);
        if (isNullorEmpty(dbLinkInfo.getSessionOrTokenId())) {
            throw new SessionError("El identificador de la sesión es inválido");
        }
    }

    /**
     * Válida que la clave del registro no exista en la tabla.
     *
     * @param <T>
     * @param row registro con los datos.
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones sobre la base de datos.
     * @return verdadero si no esta duplicado y falso si lo esta.
     */
    @Override
    public <T extends IDataRow> boolean checkUniqueKey(String sessionId, T row) {
        if (row == null) {
            return true;
        }
        try {
            // Buscar registro por la clave unica 
            if (row.getQueryUK() == null) {
                return true;
            }
            T row2 = findByUk(sessionId, row);
            // Si encontro un registro
            if (row2 != null) {
                // Y la operación es agregar 
                if (row.getAction() == IDataRow.INSERT) {
                    return false;
                }
                // Y no son el mismo objeto devolver error
                if (row.hashCode() != row2.hashCode()) {
                    return false;
                }
            }
        } catch (Exception ex) {
            ErrorManager.showError(ex, LOGGER);
        }
        return true;
    }

    /**
     * Válida que los campos definidos como clave foranea existan en la tabla
     * relacionada o sea nulo si así lo permite el campo.
     * <p>
     * Caso especial: si el id de la relación es numérico y vale {@code -1} el
     * control se omite (se da por válido). Es un valor centinela que usan los
     * procesos de importación para validar registros cuyo registro relacionado
     * recién se creará en la fase de grabación (p. ej. el receptor en la
     * importación de planillas Marangatú); el proceso debe reemplazarlo por el
     * id real antes de persistir.
     *
     * @param <T>
     * @param row registro de datos.
     * @param fieldName nombre del campo
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones sobre la base de datos.
     * @return verdadero si existe y falso si no existe.
     */
    @Override
    public <T extends IDataRow> boolean checkForeignKey(String sessionId, T row, String fieldName) {
        boolean result = true;
        if (row == null) {
            return result;
        }
        try {
            Class clase = row.getClass();
            Field field = DataInfo.getDeclaredField(clase, fieldName);
            // Si el campo no existe
            if (field == null) {
                result = true;
            } // Si no es foreignkey
            else if (!DataInfo.isForeignKey(row.getClass(), fieldName)) {
                result = true;
            } else {
                Boolean nullable = field.getAnnotation(JoinColumn.class).nullable();
                // Si el valor es nulo y no se permite nulo
                if (row.getValue(fieldName) == null && !nullable) {
                    result = false;
                } // Buscar valor del foreignkey
                else if (row.getValue(fieldName) != null) {
                    Class fieldType = row.getFieldType(fieldName);
                    Object id = ((IDataRow) row.getValue(fieldName)).getId();
                    //Si el tipo de dato del id es numerico y el valor es -1 no se controla el foreignkey.
                    if (id instanceof Number && id.toString().equals("-1")) {
                        result = true;
                    } else {
                        IDataRow fieldValue = findById(fieldType, sessionId, id);
                        if (fieldValue == null) {
                            result = false;
                        }
                    }
                }
            }
        } catch (Exception exp) {
            result = false;
        }
        return result;
    }

    /**
     * Valida un único campo del registro.
     *
     * @param <T> tipo del registro.
     * @param sessionId identificador de la sesión del usuario.
     * @param row registro a validar.
     * @param fieldName campo a validar.
     * @return error del campo, o {@code null} si es válido.
     */
    @Override
    public <T extends IDataRow> IErrorInfo checkFieldValue(String sessionId, T row, String fieldName) {
        IErrorInfo result = new ErrorInfo();
        IErrorInfo resultWarning = new ErrorInfo();
        if (row == null) {
            return result;
        }
        int[] operacion;
        CheckMethod anotation;
        // Ejecutar metodos de chequeo de datos
        for (Method method : this.methodList) {
            anotation = method.getAnnotation(CheckMethod.class);
            operacion = anotation.action();
            // Si existe un error previo sobre este campo continuar con las otras validaciones
            if (!anotation.fieldName().toLowerCase().equals(fieldName.toLowerCase())) {
                continue;
            }
            try {
                method.setAccessible(true);
                // La validación se ejecuta dependiendo de la operación (agregar, modificar, borrar)
                if (Fn.inArrayInteger(row.getAction(), operacion)) {
                    result = (IErrorInfo) method.invoke(this, sessionId, row);
                    //Si el resultado es un error guardar información en el objeto errors
                    if (result != null && !result.isWarning() && !"".equals(result.getMessage())) {
                        row.setFieldChecked(fieldName, false);
                        break;
                    } else {
                        if (result != null && result.isWarning() && !"".equals(result.getMessage())) {
                            resultWarning = result;
                        }
                        // Paso la verificación del atributo
                        row.setFieldChecked(fieldName, true);
                    }
                }
            } catch (Exception ex) {
                row.setFieldChecked(fieldName, false);
                result = new ErrorInfo(ErrorManager.getStackCause(ex), 50000, fieldName);
                ErrorManager.showError(ex, LOGGER);
                break;
            }
        }
        if (result == null || result.getErrorNumber() == 0) {
            result = resultWarning;
        }
        result.setFieldName(fieldName);
        return result;
    }

    /**
     * Chequea la validez de los datos del registro, ejecutando todos los
     * metodos marcados como validadores (CheckMethod).
     *
     * <p>Las advertencias ({@link IErrorInfo#isWarning()}) no impiden grabar ni
     * van en el resultado. Si el servicio las habilita
     * ({@link #isCheckWarningsEnabled()}) quedan en
     * {@link IDataRow#getWarnings()}, salvo que la propiedad {@code WARNINGS}
     * de la fila sea falsa.</p>
     *
     * @param <T>
     * @param row registro de datos.
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones sobre la base de datos.
     * @return un objeto map conteniendo el resultado de las validaciones de
     * todos los campos, en caso de existir algún error, existe su objeto de
     * error (IErrorInfo) asociado a una clave que en este caso es el nombre del
     * campo.
     */
    @Override
    public <T extends IDataRow> Map<String, IErrorInfo> checkDataRow(String sessionId, T row) {
        Map<String, IErrorInfo> errors = new HashMap<>();
        if (row == null) {
            return errors;
        }
        String fieldName, level;
        int[] operacion;
        IErrorInfo result;
        CheckMethod anotation;
        row.setRowChecked(false);
        row.setWarnings(null);
        Map<String, IErrorInfo> warnings = new HashMap<>();
        Map<String, Object> properties = row.getProperties();
        // Preparar el registro para las verificaciones.
        if (row.getFieldsChecked() == null || row.getFieldsChecked().isEmpty()) {
            setFieldsToCheck(row);
        }

        try {
            // Chequeo de clave duplicada solo si la operación es agregar o modificar
            if (!Fn.toLogical(properties.get("UNIQUEKEY_NOCHECK"))
                    && Fn.inList(row.getAction(), IDataRow.INSERT, IDataRow.UPDATE)) {
                if (!checkUniqueKey(sessionId, row)) {
                    //Los campos del error son los ATRIBUTOS de la clave única,
                    //que es el nombre que conoce el formulario; la anotación
                    //declara COLUMNAS, que pueden escribirse distinto (plan
                    //QUERYUK, hallazgo M0-03). El respaldo no debería hacer
                    //falta —si fueran nulos checkUniqueKey ya habría aprobado—,
                    //pero una entidad que sobreescriba getQueryUK() podría
                    //llegar hasta acá sin atributos traducibles.
                    String[] uniqueKeyFields = DataInfo.getUniqueKeyAttributes(row.getClass());
                    if (uniqueKeyFields == null) {
                        uniqueKeyFields = DataInfo.getUniqueFields(row.getClass());
                    }
                    errors.put("UNIQUEKEY",
                            new ErrorInfo("Este registro ya existe",
                                    50001,
                                    uniqueKeyFields));
                    return errors;
                }
            }
            // Ejecutar control de foreignkey
            // Chequeo del foreignkey solo si la operación es agregar o modificar
            // Colocar valores por defectos en campos numericos y boolean
            if (!Fn.toLogical(properties.get("FOREIGNKEY_NOCHECK"))
                    && Fn.inList(row.getAction(), IDataRow.INSERT, IDataRow.UPDATE)) {
                for (Field field : DataInfo.getDeclaredFields(row.getClass())) {
                    fieldName = field.getName();
                    // Si tiene una marca para no validar el foreignkey
                    CheckForeignkey annotation = field.getAnnotation(CheckForeignkey.class);
                    //Se verifica el level All, Entity, Row
                    if (annotation != null && !annotation.check()) {
                        continue;
                    }
                    if (!checkForeignKey(sessionId, row, fieldName)) {
                        String message = "Dejo en blanco este dato o no existe el registro - " + fieldName;
                        if (annotation != null && !annotation.message().isEmpty()) {
                            message = annotation.message();
                        }
                        errors.put(fieldName.toLowerCase(),
                                new ErrorInfo(message,
                                        50013,
                                        fieldName));
                    }
                    NotNull notNull = field.getAnnotation(NotNull.class);
                    //Colocar un valor por defecto si es nulo
                    if (notNull != null && row.getValue(fieldName) == null) {
                        setDefault(row, fieldName);
                    }
                }
            }
        } catch (Exception ex) {
            ErrorManager.showError(ex, LOGGER);
        }
        // Ejecutar metodos de chequeo de datos
        for (Method method : this.methodList) {
            anotation = method.getAnnotation(CheckMethod.class);
            fieldName = anotation.fieldName();
            operacion = anotation.action();
            level = anotation.level();
            //Se verifica el level All, Entity, Row
            if (level.equals("FIELD") && !Fn.toLogical(properties.get("FIELD_CHECK_INCLUDE"))) {
                continue;
            }
            // Si existe un error previo sobre este campo continuar con las otras validaciones
            if (errors.containsKey(fieldName.toLowerCase())) {
                continue;
            }
            try {
                method.setAccessible(true);
                // La validación se ejecuta dependiendo de la operación (agregar, modificar, borrar)
                if (Fn.inArrayInteger(row.getAction(), operacion)) {
                    result = (IErrorInfo) method.invoke(this, sessionId, row);
                    //Si el resultado es un error guardar información en el objeto errors
                    if (result != null
                            && !"".equals(result.getMessage())
                            && !result.isWarning()) {
                        errors.put(fieldName.toLowerCase(), result);
                        row.setFieldChecked(fieldName, false);
                    } else {
                        // Paso la verificación del atributo
                        row.setFieldChecked(fieldName, true);
                        addWarning(warnings, fieldName, result);
                    }
                }
            } catch (Exception ex) {
                row.setFieldChecked(fieldName, false);
                result = new ErrorInfo(ErrorManager.getStackCause(ex), 50000, fieldName);
                errors.put(fieldName.toLowerCase(), result);
                ErrorManager.showError(ex, LOGGER);
            }
        }
        row.setErrors(errors);
        //Guardar las advertencias si el servicio las habilita y la fila no las apaga
        if (isCheckWarningsEnabled() && Fn.nvl((Boolean) properties.get("WARNINGS"), true)) {
            row.setWarnings(warnings);
        }
        boolean error = false;
        for (Map.Entry<String, IErrorInfo> entry : errors.entrySet()) {
            if (!entry.getValue().isWarning()) {
                error = true;
                break;
            }
        }
        if (!error) {
            row.setRowChecked(true);
        }
        return errors;
    }

    /**
     * Indica si {@link #checkDataRow} conserva las advertencias de los
     * {@code @CheckMethod}. Por compatibilidad está apagado: las advertencias se
     * descartan, como siempre.
     *
     * <p>Un servicio lo habilita redefiniéndolo para que devuelva verdadero.
     * Desde ahí las advertencias de <b>todos</b> sus {@code @CheckMethod}
     * quedan en {@link IDataRow#getWarnings()} y, al grabar, en
     * {@link IDataResult#getWarningsMap()}, y las pantallas las muestran. No
     * cambia lo que bloquea: los errores siguen igual. Una fila las apaga con la
     * propiedad {@code WARNINGS} en falso.</p>
     *
     * @return verdadero para conservar las advertencias.
     */
    protected boolean isCheckWarningsEnabled() {
        return false;
    }

    /**
     * Agrega el resultado de una validación al mapa si es una advertencia con
     * mensaje. La clave es el campo; si ya tiene otra advertencia, se numera
     * ({@code taxid}, {@code taxid#2}) para no perder ninguna; el campo se
     * recupera con {@link ErrorManager#getWarningFieldName(String)}.
     */
    private static void addWarning(Map<String, IErrorInfo> warnings, String fieldName, IErrorInfo result) {
        if (result == null || !result.isWarning() || Strings.isNullorEmpty(result.getMessage())) {
            return;
        }
        String field = fieldName.toLowerCase();
        String key = field;
        for (int i = 2; warnings.containsKey(key); i++) {
            key = field + "#" + i;
        }
        warnings.put(key, result);
    }

    /**
     * Se ejecuta en el metodo checkAndSave, valida los datos del registro
     * (checkDataRow) y devuelve el resultado en un objeto IDataResult
     *
     * @param <T>
     * @param row registro de datos.
     * @param sessionId identificador de la sesión.
     * @return objeto con el resultado del proceso de validación.
     */
    protected final <T extends IDataRow> IDataResult checkDataResult(String sessionId, T row) {
        IDataResult dataResult = new DataResult();
        dataResult.setSuccess(Boolean.TRUE);
        List<IDataRow> ejbsRes = new ArrayList();
        // Validar el registro
        Map<String, IErrorInfo> errors = this.checkDataRow(sessionId, row);
        ejbsRes.add(row);
        if (row != null) {
            dataResult.setWarningsMap(row.getWarnings());
        }
        if (!errors.isEmpty()) {
            // Devolver el error si lo hubo
            dataResult.setSuccess(Boolean.FALSE);
            dataResult.setErrorsMap(errors);
        }
        dataResult.put("1", ejbsRes);
        return dataResult;
    }

    /**
     * Graba un registro en la base de datos.
     *
     * @param <T>
     * @param row registro de datos.
     * @param sessionId identificador de la sesión.
     * @return objeto resultado de la operación.
     * @throws SessionError
     */
    @Override
    public <T extends IDataRow> IDataResult checkAndSave(String sessionId, T row) throws SessionError {
        checkUserSession(sessionId);
        IDataResult dataResult;
        // Validar registro
        dataResult = this.checkDataResult(sessionId, row);
        if (!dataResult.getErrorsMap().isEmpty()) {
            // Devolver el error si lo hubo
            return dataResult;
        }
        try {
            // Grabar registro en la base de datos.
            IDataSet dataSet = new DataSet();
            List<IDataRow> rows = new ArrayList();
            rows.add(row);
            String setKey = "1";
            if (row != null) {
                setKey = row.getClass().getSimpleName();
            }
            dataSet.add(setKey, (List<IDataRow>) rows);
            Map<String, IErrorInfo> warnings = dataResult.getWarningsMap();
            dataResult = save(sessionId, dataSet);
            //Los servicios sobreescriben save y pueden devolver nulo
            if (dataResult != null) {
                dataResult.setWarningsMap(warnings);
            }
            return dataResult;
        } catch (Exception ex) {
            dataResult.setSuccess(false);
            dataResult.setException(ex);
            dataResult.setErrorMsg(ErrorManager.getStackCause(ex));
            ErrorManager.showError(ex, LOGGER);
        }
        return dataResult;
    }

    /**
     * Agrega un registro en la tabla
     *
     * @param <T>
     * @param row registro de datos.
     * @param sessionId identificador de la sesión.
     * @return objeto resultado de la operación.
     * @throws SessionError
     */
    @Override
    public <T extends IDataRow> IDataResult persist(String sessionId, T row) throws SessionError {
        row.setAction(IDataRow.INSERT);
        return checkAndSave(sessionId, row);
    }

    /**
     * Modifica un registro en la tabla
     *
     * @param <T>
     * @param row registro de datos.
     * @param sessionId identificador de la sesión.
     * @return objeto resultado de la operación.
     * @throws org.javabeanstack.exceptions.SessionError
     */
    @Override
    public <T extends IDataRow> IDataResult merge(String sessionId, T row) throws SessionError {
        row.setAction(IDataRow.UPDATE);
        return checkAndSave(sessionId, row);
    }

    /**
     * Borra un registro en la tabla
     *
     * @param <T>
     * @param row registro de datos.
     * @param sessionId identificador de la sesión.
     * @return objeto resultado de la operación.
     * @throws org.javabeanstack.exceptions.SessionError
     */
    @Override
    public <T extends IDataRow> IDataResult remove(String sessionId, T row) throws SessionError {
        row.setAction(IDataRow.DELETE);
        return checkAndSave(sessionId, row);
    }

    /**
     * Prepara y envia los registros de una tabla según los parámetros asignados
     *
     * @param <T>
     * @param sessionId identificador de la sesión.
     * @param type tipo de registro.
     * @param order orden de la consulta
     * @param filter filtro de la consulta
     * @param params parametros particulares
     * @param firstRow
     * @param maxRows maxima cantidad de registros.
     * @return una lista con los objetos/registros solicitados
     * @throws Exception
     */
    @Override
    public <T extends IDataRow> List<T> getDataRows(String sessionId, Class<T> type,
            String order, String filter, Map<String, Object> params, int firstRow, int maxRows) throws Exception {
        String query = getSelectCmd(sessionId, type, order, filter);
        if (maxRows == -1) {
            maxRows = 999999999;
        }
        List<T> dataRows;
        if (maxRows == 0) {
            dataRows = new ArrayList();
        } else {
            dataRows = (ArrayList<T>) dao.findListByQuery(sessionId, query, params, firstRow, maxRows);
        }
        return dataRows;
    }

    /**
     * Prepara y envía los registros de una tabla según los parámetros
     * asignados, con las asociaciones a uno indicadas ya cargadas.
     *
     * <p>Con {@code fetchAssociations} nulo o vacío es
     * {@link #getDataRows(String, Class, String, String, Map, int, int)}. Si
     * no, se queda con las rutas válidas (ver
     * {@link #validFetchAssociations(Class, List)}): cada tramo, separado por
     * punto, tiene que ser una asociación a uno según las <b>anotaciones de
     * los campos</b> ({@code @ManyToOne}, {@code @OneToOne}) de su clase y sus
     * superclases, no según el metamodelo de JPA. Una ruta con un tramo
     * inválido (inexistente, colección, atributo simple), de más de
     * {@value #FETCH_MAX_DEPTH} tramos, o que haría pasar el total de
     * {@value #FETCH_MAX_JOINS} {@code join}, se ignora entera con un aviso en
     * el log, una sola vez por tipo y ruta: la <b>validación de los nombres</b>
     * nunca hace fallar la página. Un error al <b>ejecutar</b> los pasos (de la
     * base o de Hibernate) no se captura ni se reintenta por el camino de
     * siempre: se propaga como en {@link #getDataRows(String, Class, String, String, Map, int, int)},
     * porque capturarlo podría dejar la transacción marcada para deshacer y la
     * página seguiría sobre una transacción rota. Con alguna válida
     * delega en
     * {@link #getDataRowsFetching(String, Class, String, String, Map, int, int, List)};
     * sin ninguno, el camino de siempre.</p>
     *
     * @param <T> tipo de registro.
     * @param sessionId identificador de la sesión.
     * @param type tipo de registro.
     * @param order orden de la consulta.
     * @param filter filtro de la consulta.
     * @param params parámetros particulares.
     * @param firstRow primer registro (base 0).
     * @param maxRows máxima cantidad de registros.
     * @param fetchAssociations rutas de asociaciones a uno desde {@code type}
     * que conviene traer cargadas.
     * @return los registros, los mismos y en el mismo orden que sin la
     * indicación.
     * @throws Exception error al consultar.
     */
    @Override
    public <T extends IDataRow> List<T> getDataRows(String sessionId, Class<T> type,
            String order, String filter, Map<String, Object> params, int firstRow, int maxRows,
            List<String> fetchAssociations) throws Exception {
        if (fetchAssociations == null || fetchAssociations.isEmpty()) {
            return getDataRows(sessionId, type, order, filter, params, firstRow, maxRows);
        }
        List<String> valid = validFetchAssociations(type, fetchAssociations);
        if (valid.isEmpty()) {
            return getDataRows(sessionId, type, order, filter, params, firstRow, maxRows);
        }
        return getDataRowsFetching(sessionId, type, order, filter, params, firstRow, maxRows, valid);
    }

    /**
     * Trae una página con las asociaciones a uno indicadas ya cargadas, en
     * <b>dos pasos</b>, para que la cantidad de sentencias no dependa de la
     * cantidad de filas:
     * <ol>
     * <li>las claves de la página: la sentencia de
     * {@link #getSelectCmd(String, Class, String, String)}, con el mismo
     * filtro, orden y paginación, pero seleccionando solo la clave;</li>
     * <li>los registros de esas claves, con un {@code left join fetch} por
     * tramo de cada ruta, que se devuelven en el orden del primer paso.</li>
     * </ol>
     *
     * <p>Una ruta implica sus prefijos: {@code a.b} une {@code a} y, desde
     * ella, {@code b}. Un prefijo compartido por varias rutas se une <b>una
     * sola vez</b>, con un alias generado ({@code jbs_f1}, {@code jbs_f2},
     * ...). Como todos los tramos son a uno, el segundo paso no multiplica
     * filas; igual, el resultado se arma desde la lista de claves: son
     * exactamente las entidades de esas claves, una vez cada una y en el orden
     * del primer paso (una clave que ya no está se omite).</p>
     *
     * <p>Por qué no un solo paso con el {@code join fetch}: los filtros del
     * framework usan atributos sin calificar ({@code fecha between ...}) y, con
     * un segundo elemento en el {@code from}, Hibernate rechaza todo atributo
     * sin calificar que exista también en la entidad unida (ver
     * {@link AssociationOrderBy}). En el segundo paso el filtro del usuario no
     * está: solo la clave, calificada.</p>
     *
     * <p>Vuelve al camino de siempre (y las asociaciones se cargan como lo
     * decida el mapeo) si la clave no es un único {@code @Id} simple, si
     * {@code maxRows} no es positivo, si la página pasa de
     * {@value #FETCH_MAX_PAGE_ROWS} filas (límites de la lista de un
     * {@code IN} en Oracle y SQL Server) o si la sentencia de selección no es
     * la estándar ({@code select o from ...}), como cuando un servicio la
     * redefine.</p>
     *
     * @param <T> tipo de registro.
     * @param sessionId identificador de la sesión.
     * @param type tipo de registro.
     * @param order orden de la consulta.
     * @param filter filtro de la consulta.
     * @param params parámetros particulares.
     * @param firstRow primer registro (base 0).
     * @param maxRows máxima cantidad de registros.
     * @param fetchAssociations rutas ya validadas por
     * {@link #validFetchAssociations(Class, List)}.
     * @return los registros de la página, en el orden de la consulta.
     * @throws Exception error al consultar.
     */
    protected <T extends IDataRow> List<T> getDataRowsFetching(String sessionId, Class<T> type,
            String order, String filter, Map<String, Object> params, int firstRow, int maxRows,
            List<String> fetchAssociations) throws Exception {
        Field key = simpleKeyField(type);
        String query = getSelectCmd(sessionId, type, order, filter);
        if (key == null || maxRows <= 0 || maxRows > FETCH_MAX_PAGE_ROWS
                || query == null || !query.startsWith(STANDARD_SELECT)) {
            return getDataRows(sessionId, type, order, filter, params, firstRow, maxRows);
        }
        //Paso 1: las claves de la página, con el filtro, el orden y la paginación de siempre.
        String keysQuery = "select o." + key.getName() + query.substring("select o".length());
        List<?> keys = dao.findListObjsByQuery(sessionId, keysQuery, params, firstRow, maxRows);
        List<T> dataRows = new ArrayList<>();
        if (keys == null || keys.isEmpty()) {
            return dataRows;
        }
        //Paso 2: los registros de esas claves con las asociaciones cargadas.
        StringBuilder rowsQuery = new StringBuilder("select o from ").append(type.getSimpleName()).append(" o")
                .append(fetchJoins(fetchAssociations))
                .append(" where o.").append(key.getName()).append(" in :").append(FETCH_KEYS_PARAM);
        Map<String, Object> keysParam = new HashMap<>();
        keysParam.put(FETCH_KEYS_PARAM, keys);
        List<T> rows = dao.findListByQuery(sessionId, rowsQuery.toString(), keysParam);
        //Filas = claves: las entidades de la lista, en el orden del paso 1.
        Map<Object, T> byKey = new HashMap<>();
        key.setAccessible(true);
        for (T row : rows) {
            byKey.put(key.get(row), row);
        }
        for (Object value : keys) {
            T row = byKey.get(value);
            if (row != null) {
                dataRows.add(row);
            }
        }
        return dataRows;
    }

    /** Comienzo de la sentencia estándar de {@link #getSelectCmd(String, Class, String, String)}. */
    private static final String STANDARD_SELECT = "select o from ";

    /** Nombre del parámetro con las claves de la página en el segundo paso. */
    private static final String FETCH_KEYS_PARAM = "jbsFetchKeys";

    /** Página más grande que se trae en dos pasos (lista del {@code IN}). */
    protected static final int FETCH_MAX_PAGE_ROWS = 1000;

    /** Tramos máximos de una ruta de {@code fetchAssociations}. */
    protected static final int FETCH_MAX_DEPTH = 3;

    /** {@code join} máximos del segundo paso, sumando los prefijos de todas las rutas. */
    protected static final int FETCH_MAX_JOINS = 24;

    /** Prefijo de los alias generados para los {@code join} del segundo paso. */
    private static final String FETCH_ALIAS_PREFIX = "jbs_f";

    /**
     * Devuelve las rutas de {@code fetchAssociations} que se pueden traer con
     * la página. Una ruta es uno o más nombres separados por punto
     * ({@code customer.city}); cada tramo tiene que ser una asociación a uno
     * ({@code @ManyToOne} u {@code @OneToOne}) según las <b>anotaciones de los
     * campos</b> de su clase y de sus superclases (no el metamodelo de JPA), y
     * el siguiente tramo se busca en la clase destino ({@code targetEntity} o
     * el tipo del campo). Se ignora la ruta <b>entera</b>, con un aviso en el
     * log (WARN) y sin lanzar, si:
     * <ul>
     * <li>es nula o vacía, o algún tramo no existe, es una colección o un
     * atributo simple;</li>
     * <li>tiene más de {@value #FETCH_MAX_DEPTH} tramos;</li>
     * <li>sus prefijos nuevos harían pasar el total de
     * {@value #FETCH_MAX_JOINS} {@code join} (contando una sola vez los
     * prefijos compartidos con las rutas anteriores).</li>
     * </ul>
     *
     * <p>El aviso sale una sola vez por tipo y ruta
     * ({@link #warnFetchIgnored(Class, String, String)}).</p>
     *
     * @param type tipo de registro.
     * @param fetchAssociations rutas pedidas.
     * @return las rutas válidas, en el orden pedido y sin repetir.
     */
    static List<String> validFetchAssociations(Class<?> type, List<String> fetchAssociations) {
        List<String> valid = new ArrayList<>();
        Set<String> prefixes = new HashSet<>();
        for (String path : fetchAssociations) {
            if (path == null || path.isBlank() || valid.contains(path)) {
                if (path == null || path.isBlank()) {
                    warnFetchIgnored(type, "", "es una ruta vacía");
                }
                continue;
            }
            String[] segments = path.split("\\.", -1);
            if (segments.length > FETCH_MAX_DEPTH) {
                warnFetchIgnored(type, path, "tiene más de " + FETCH_MAX_DEPTH + " tramos");
                continue;
            }
            Class<?> current = type;
            boolean ok = true;
            for (String segment : segments) {
                Field field = segment.isEmpty() ? null : findDeclaredField(current, segment);
                Class<?> target = field == null ? null : toOneTarget(field);
                if (target == null) {
                    warnFetchIgnored(type, path, "'" + segment + "' no es una asociación a uno de "
                            + current.getSimpleName());
                    ok = false;
                    break;
                }
                current = target;
            }
            if (!ok) {
                continue;
            }
            List<String> news = new ArrayList<>();
            for (int i = 1; i <= segments.length; i++) {
                String prefix = String.join(".", Arrays.copyOf(segments, i));
                if (!prefixes.contains(prefix)) {
                    news.add(prefix);
                }
            }
            if (prefixes.size() + news.size() > FETCH_MAX_JOINS) {
                warnFetchIgnored(type, path, "pasaría de " + FETCH_MAX_JOINS + " join");
                continue;
            }
            prefixes.addAll(news);
            valid.add(path);
        }
        return valid;
    }

    /** Rutas ignoradas ya avisadas, por tipo: el WARN sale una sola vez por tipo y ruta. */
    private static final Set<String> FETCH_WARNED = ConcurrentHashMap.newKeySet();

    /**
     * Avisa (WARN) que una ruta de {@code fetchAssociations} se ignora, una
     * sola vez por tipo y por ruta en la vida de la clase: una grilla pide la
     * misma lista en cada página y el aviso no se repite.
     *
     * @param type tipo de registro.
     * @param path ruta ignorada.
     * @param reason motivo.
     * @return {@code true} si se escribió el aviso, {@code false} si ya se
     * había dado.
     */
    static boolean warnFetchIgnored(Class<?> type, String path, String reason) {
        if (!FETCH_WARNED.add(type.getName() + "|" + path)) {
            return false;
        }
        LOGGER.warn("fetchAssociations: se ignora '" + path + "' de " + type.getSimpleName() + ", " + reason);
        return true;
    }

    /**
     * Clase destino de una asociación a uno, o {@code null} si el campo no lo
     * es.
     *
     * @param field campo.
     * @return {@code targetEntity} de la anotación si está declarado; si no,
     * el tipo del campo.
     */
    private static Class<?> toOneTarget(Field field) {
        ManyToOne manyToOne = field.getAnnotation(ManyToOne.class);
        if (manyToOne != null) {
            return manyToOne.targetEntity() != void.class ? manyToOne.targetEntity() : field.getType();
        }
        OneToOne oneToOne = field.getAnnotation(OneToOne.class);
        if (oneToOne != null) {
            return oneToOne.targetEntity() != void.class ? oneToOne.targetEntity() : field.getType();
        }
        return null;
    }

    /**
     * Arma los {@code left join fetch} del segundo paso: uno por prefijo
     * distinto de las rutas, en el orden en que aparecen, con alias
     * generados; cada tramo se une desde el alias de su prefijo ({@code o}
     * para el primero).
     *
     * @param paths rutas ya validadas.
     * @return el texto de los {@code join}, con un espacio adelante, o vacío.
     */
    static String fetchJoins(List<String> paths) {
        StringBuilder joins = new StringBuilder();
        Map<String, String> aliases = new HashMap<>();
        for (String path : paths) {
            String[] segments = path.split("\\.");
            String parent = "o";
            for (int i = 0; i < segments.length; i++) {
                String prefix = String.join(".", Arrays.copyOf(segments, i + 1));
                String alias = aliases.get(prefix);
                if (alias == null) {
                    alias = FETCH_ALIAS_PREFIX + (aliases.size() + 1);
                    aliases.put(prefix, alias);
                    joins.append(" left join fetch ").append(parent).append('.').append(segments[i]).append(' ').append(alias);
                }
                parent = alias;
            }
        }
        return joins.toString();
    }

    /**
     * Devuelve el atributo de la clave si es un único {@code @Id} simple (no
     * una asociación, sin {@code @EmbeddedId} ni {@code @IdClass}).
     *
     * @param type tipo de registro.
     * @return el atributo de la clave, o {@code null} si no es simple.
     */
    static Field simpleKeyField(Class<?> type) {
        Field key = null;
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            if (current.isAnnotationPresent(IdClass.class)) {
                return null;
            }
            for (Field field : current.getDeclaredFields()) {
                if (field.isAnnotationPresent(EmbeddedId.class)) {
                    return null;
                }
                if (field.isAnnotationPresent(Id.class)) {
                    if (key != null || field.isAnnotationPresent(ManyToOne.class)
                            || field.isAnnotationPresent(OneToOne.class)) {
                        return null;
                    }
                    key = field;
                }
            }
        }
        return key;
    }

    /**
     * Busca un atributo por su nombre exacto en el tipo y sus superclases.
     *
     * @param type tipo.
     * @param name nombre del atributo.
     * @return el atributo, o {@code null} si no existe.
     */
    private static Field findDeclaredField(Class<?> type, String name) {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    return field;
                }
            }
        }
        return null;
    }

    /**
     * Setea el atributo selectcmd, sentencia que se ejecutara para recuperar
     * los datos
     *
     * @param <T>
     * @param sessionId identificador de la sesión
     * @param type tipo o modelo de dato
     * @param order orden de la selección; con {@link AssociationOrderBy}, los
     * términos que navegan una asociación que puede ser nula se reescriben
     * para que el orden no descarte filas y se agrega la clave de la entidad
     * como desempate
     * @param filter filtro de la selección
     * @return sentencia JPQL que se ejecutará para recuperar los datos
     */
    @Override
    public <T extends IDataRow> String getSelectCmd(String sessionId, Class<T> type, String order, String filter) {
        String comando;
        String filtro;

        filter = Fn.nvl(filter, "");
        order = Fn.nvl(order, "");
        comando = "select o from " + type.getSimpleName() + " o ";
        IDBLinkInfo dbInfo = getDBLinkInfo(sessionId);
        IDBFilter dbFilter = dbInfo.getDBFilter();
        if (!dbInfo.getPersistUnit().equals(IDBManager.CATALOGO)
                && dbFilter != null) {
            filtro = Fn.nvl(dbFilter.getFilterExpr(type, ""), "");
            if (!"".equals(filter) && !filtro.isEmpty()) {
                filtro += " and (" + filter + ")";
            } else {
                filtro += filter;
            }
        } else {
            filtro = filter;
        }
        //Filtro
        if (!"".equals(filtro)) {
            comando = comando + " where " + filtro;
        }
        //Orden. Los terminos que navegan una asociacion que puede ser nula
        //(customer.name) se reescriben para no descartar filas: Hibernate
        //resuelve esa navegacion con un join interno. Y el orden termina con
        //la clave de la raiz, para que la paginacion sea estable con filas
        //empatadas (ver AssociationOrderBy). Sin orden no se agrega ninguno.
        if (!"".equals(order)) {
            comando = comando + " order by " + AssociationOrderBy.rewrite(type, "o", order);
        }
        return comando;
    }

    /**
     * Sincroniza un ejb con la base de datos.
     *
     * @param <T>
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @param ejb objeto mapeado a un registro de una tabla.
     * @return Devuelve un objeto con el resultado de la grabación
     *
     */
    @Override
    public <T extends IDataRow> IDataResult save(String sessionId, T ejb) {
        isChecked(ejb);
        List<T> ejbs = new ArrayList<>();
        ejbs.add(ejb);
        return save(sessionId, ejbs);
    }

    /**
     * Sincroniza una lista de ejbs con la base de datos.
     *
     * @param ejbs lista de objetos mapeados a los registros de una tabla.
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @return Devuelve un objeto con el resultado de la grabación
     */
    @Override
    public IDataResult save(String sessionId, IDataObject ejbs) {
        isChecked(ejbs.getDataRows());
        return save(sessionId, ejbs.getDataRows());
    }

    /**
     * Sincroniza una lista de ejbs con la base de datos.
     *
     * @param <T>
     * @param ejbs lista de objetos mapeados a los registros de una tabla.
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @return Devuelve un objeto con el resultado de la grabación
     */
    @Override
    public <T extends IDataRow> IDataResult save(String sessionId, List<T> ejbs) {
        isChecked(ejbs);
        IDataSet dataSet = new DataSet();
        String setKey = "1";
        if (ejbs.get(0) != null) {
            setKey = ejbs.get(0).getClass().getSimpleName();
        }
        dataSet.add(setKey, (List<IDataRow>) ejbs);
        return save(sessionId, dataSet);
    }

    /**
     * Sincroniza una lista de ejbs con la base de datos.
     *
     * @param dataSet set de objetos mapeados a los registros de una tabla.
     * @param sessionId identificador de la sesión que permite realizar las
     * operaciones
     * @return Devuelve un objeto con el resultado de la grabación
     */
    @Override
    public IDataResult save(String sessionId, IDataSet dataSet) {
        // Verificar que el rol del usuario tenga permitido escribir en esta
        // aplicación. Es el punto por el que pasan todas las escrituras:
        // checkAndSave, persist, merge, remove y las demás sobrecargas de save.
        IDataResult notAllowed = checkWriteAllowed(sessionId, dataSet);
        if (notAllowed != null) {
            return notAllowed;
        }
        // Recorrer los objetos a actualizar en la base
        dataSet.getMapListSet().entrySet().forEach((entry) -> {
            isChecked(entry.getValue());
        });
        return dao.save(sessionId, dataSet);
    }

    /**
     * Verifica que el rol del usuario de la sesión tenga concedido el permiso
     * de escritura sobre la aplicación, según {@code AppAccessPolicy}.
     *
     * <p>Quedan exceptuadas las entidades del propio mecanismo de
     * autenticación: si no lo estuvieran, un usuario sin permiso de escritura
     * no podría ni siquiera obtener un token o cambiar su contraseña, y el
     * control se bloquearía a sí mismo. La lista es explícita y está en
     * {@link #WRITE_EXCLUDED_ENTITIES}.</p>
     *
     * @param sessionId identificador de la sesión.
     * @param dataSet set de objetos a grabar.
     * @return {@code null} si la escritura está permitida, o un resultado con
     * el error si no lo está.
     */
    protected IDataResult checkWriteAllowed(String sessionId, IDataSet dataSet) {
        try {
            if (appConfig == null || dataSet == null || isNullorEmpty(sessionId)) {
                return null;
            }
            IDBLinkInfo dbLinkInfo = getDBLinkInfo(sessionId);
            IUserSession userSession = (dbLinkInfo == null) ? null : dbLinkInfo.getUserSession();
            if (userSession == null || userSession.getUser() == null) {
                return null;
            }
            //El nombre de la aplicación lo asienta la capa de entrada al validar
            //el ACCESS; sin ese dato no hay política que evaluar acá.
            Object appName = userSession.getInfo(AppAccessPolicy.APPNAME);
            if (appName == null || isNullorEmpty(appName.toString())) {
                return null;
            }
            //Si todas las entidades del set están exceptuadas, no se evalúa
            if (isWriteExcluded(dataSet)) {
                return null;
            }
            if (AppAccessPolicy.isAllowed(appConfig, appName.toString(),
                    AppAccessPolicy.WRITE, userSession.getUser())) {
                return null;
            }
            LOGGER.info("Escritura denegada en " + appName
                    + " para el usuario " + userSession.getUser().getLogin()
                    + " (rol " + userSession.getUser().getRol() + ")");
            IDataResult dataResult = new DataResult();
            dataResult.setSuccess(false);
            dataResult.setErrorMsg("El usuario no tiene autorización para modificar datos en esta aplicación");
            return dataResult;
        } catch (Exception ex) {
            ErrorManager.showError(ex, LOGGER);
        }
        return null;
    }

    /**
     * Determina si todas las entidades de un set están exceptuadas del control
     * de escritura.
     *
     * @param dataSet set de objetos a grabar.
     * @return verdadero si ninguna entidad del set requiere permiso de
     * escritura.
     */
    protected boolean isWriteExcluded(IDataSet dataSet) {
        for (Map.Entry<String, List<? extends IDataRow>> entry : dataSet.getMapListSet().entrySet()) {
            for (IDataRow row : entry.getValue()) {
                if (row == null) {
                    continue;
                }
                if (!WRITE_EXCLUDED_ENTITIES.contains(row.getClass().getSimpleName())) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Verifica los datos (usuario, contraseña y empresa a la que se quiere
     * loguear) Si pasa la válidación se puede crear el token.
     *
     * @param data datos conteniendo valores de usuario, pass y empresa
     * @throws SessionError
     */
    @Override
    public void checkAuthConsumerData(IOAuthConsumerData data) throws Exception {
        dao.checkAuthConsumerData(data);
    }

    /**
     * Verifica si la combinación iduser, idcompany es válido para una sesión
     *
     * @param iduser identificador del usuario
     * @param idcompany identificador de la empresa
     * @return verdadero si cumple y falso si no
     */
    @Override
    public boolean isCredentialValid(Long iduser, Long idcompany) {
        return dao.isCredentialValid(iduser, idcompany);
    }

    /**
     * Devuelve una conexión a la base solo funciona en un ambiente @local no
     * funciona en @Remote
     *
     * @param sessionId identificador de la sesión del usuario
     * @return una conexión a la base solo funciona en un ambiente @local no
     * funciona en @Remote
     */
    @Deprecated
    @Override
    public Connection getConnection(String sessionId) {
        throw new UnsupportedOperationException("Not supported");
    }

    /**
     * Devuelve una conexión del entity manager, solo funciona en un ambiente
     * local no funciona en @Remote
     *
     * @param sessionId identificador de la sesión del usuario
     * @param conn objeto factory cuya función es devolver una conexión del
     * entity manager
     * @return devuelve una conexión del entity manager
     */
    @Deprecated
    @Override
    public Connection getConnection(String sessionId, IDBConnectFactory conn) {
        throw new UnsupportedOperationException("Not supportedt");
    }

    /**
     * Recupera todos los registros de una tabla
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión del usuario
     * @return una list con los registros de una tabla
     * @throws Exception
     */
    @Deprecated
    @Override
    public <T> List<T> findAll(Class<T> entityClass, String sessionId) throws Exception {
        throw new UnsupportedOperationException("Not supported.");
    }

    /**
     * Ejecuta una sentencia (select, insert, update, remove) sobre la base de
     * datos
     *
     * @param sessionId identificador de la sesión del usuario
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia.
     * @return un objeto error si no se ejecuto la sentencia con exito
     * @throws java.lang.Exception
     */
    @Deprecated
    @Override
    public IErrorInfo sqlExec(String sessionId, String queryString, Map<String, Object> parameters) throws Exception {
        throw new UnsupportedOperationException("Not supported");
    }

    /**
     * Ejecuta un procedimiento almacenado
     *
     * @param sessionId identificador de la sesión del usuario
     * @param procedureName procedimiento almacenado
     * @param parameters parámetros de la sentencia.
     * @throws java.lang.Exception
     */
    @Override
    public void execSqlProcedure(String sessionId, String procedureName, Map<String, Object> parameters) throws Exception {
        throw new UnsupportedOperationException("Not supported");
    }

    /**
     * Ejecuta una sentencia (select, insert, update, remove) sobre la base de
     * datos
     *
     * @param sessionId identificador de la sesión del usuario
     * @param queryString sentencia jpa
     * @param parameters parámetros de la sentencia.
     * @return un objeto error si no se ejecuto la sentencia con exito
     * @throws java.lang.Exception
     */
    @Override
    public IErrorInfo jpqlExec(String sessionId, String queryString, Map<String, Object> parameters) throws Exception {
        throw new UnsupportedOperationException("Not supported");
    }

    /**
     * Selecciona datos de la base de datos y los convierte en una lista de
     * objetos.
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario
     * @param queryString sentencia jpql para seleccionar datos
     * @param maxRows maxima cantidad de registros que debe devolver
     * @param noCache
     * @return lista de objetos con los datos solicitados de la base de datos
     * @throws Exception
     */
    @Deprecated
    @Override
    public <T extends IDataRow> List<T> getData(String sessionId, String queryString, int maxRows, boolean noCache) throws Exception {
        throw new UnsupportedOperationException("Not supported");
    }

    /**
     * Selecciona datos de la base de datos y los convierte en una lista de
     * objetos.
     *
     * @param <T>
     * @param query objeto query conteniendo lo necesario para recuperar los
     * datos.
     * @return lista de registros según parámetros enviados.
     * @throws Exception
     */
    @Deprecated
    @Override
    public <T extends IDataRow> List<T> getData(Query query) throws Exception {
        throw new UnsupportedOperationException("Not supported.");
    }

    /**
     * Refresca desde la base de datos una lista de objetos.
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario
     * @param rows objetos a refrescar
     * @return lista de objetos con los datos refrescados de la base de datos
     * @throws Exception
     */
    @Deprecated
    @Override
    public <T extends IDataRow> List<T> refreshAll(String sessionId, List<T> rows) throws Exception {
        throw new UnsupportedOperationException("Not supported.");
    }

    /**
     * Si el ejb o registro paso por el proceso de validación.
     *
     * @param <T>
     * @param ejb ejb o registro
     * @throws CheckException
     */
    protected final <T extends IDataRow> void isChecked(T ejb) throws CheckException {
        if (ejb != null && ejb.getAction() > 0 && !ejb.isRowChecked()) {
            throw new CheckException("El registro no fue verificado");
        }
    }

    /**
     * Si los ejbs fuerón validados
     *
     * @param <T>
     * @param ejbs ejbs o registros
     * @throws CheckException
     */
    protected final <T extends IDataRow> void isChecked(List<T> ejbs) throws CheckException {
        if (ejbs != null) {
            ejbs.forEach((ejb) -> {
                isChecked(ejb);
            });
        }
    }

    /**
     * Copiar de un modelo origen tipo vista a uno destino tipo tabla. Recorre
     * los atributos del origen anotados con {@code @ColumnFunction}:
     * <ul>
     * <li>fórmula vacía o {@code ":campo"}: copia el valor al atributo homónimo;</li>
     * <li>fórmula {@code fn_*} con {@code classMapped}: resuelve el id con la
     * función de la base (si el origen no lo trae) y carga la entidad
     * relacionada en el atributo sin el prefijo {@code id} (o en
     * {@code fieldMapped});</li>
     * <li>fórmula {@code fn_*} sin {@code classMapped}: identificador escalar
     * (el {@code @Id} de la vista, resuelto por su clave alternativa); el id se
     * copia tal cual al atributo homónimo (o a {@code fieldMapped}), con lo que
     * el destino queda con acción de modificación si el registro ya existe.</li>
     * </ul>
     *
     * @param <T>
     * @param <X>
     * @param sessionId identificador de la sesión
     * @param source modelo origen
     * @param target modelo destino
     * @return modelo destino
     * @throws Exception
     */
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    @Override
    public <T extends IDataRow, X extends IDataRow> X copyTo(String sessionId, T source, X target) throws Exception {
        if (source == null || target == null) {
            return target;
        }
        Field[] fields = source.getClass().getDeclaredFields();
        //Recorrer atributos del origen para pasar al destino
        for (Field field : fields) {
            //Si tiene una anotación @ColumnFunction            
            ColumnFunction annotation = field.getAnnotation(ColumnFunction.class);
            if (annotation != null) {
                String fieldSourceName = field.getName();
                String fieldTargetName = field.getName();
                Object fieldValue = source.getValue(fieldSourceName);
                String fn = annotation.formula();
                //Si la función de conversión esta vacio devolver el valor del campo del modelo origen
                if (fn.isEmpty()) {
                    fieldValue = source.getValue(fieldSourceName);
                } //Si la función de conversión es igual al nombre del campo devolver el valor del campo del modelo origen
                else if (fn.equals(":" + fieldSourceName)) {
                    fieldValue = source.getValue(fieldSourceName);
                } //Si la función de conversión comienza con "fn_" 
                else if (Strings.left(fn, 3).equals("fn_")) {
                    Object id = source.getValue(fieldSourceName);
                    if (id == null) {
                        id = getValueFromFn(sessionId, source, fieldSourceName, fn);
                    }
                    if (annotation.classMapped().isEmpty()) {
                        //Función sobre un identificador escalar, sin entidad asociada
                        //(el caso típico es el @Id de la vista, cuya fórmula
                        //—`fn_idxxx(:idxxx,<clave alternativa>,:idempresa)`, la del
                        //`funcionupdate` del diccionario— resuelve el id del registro
                        //que ya existe): el id resuelto se copia tal cual al atributo
                        //homónimo del destino (o al `fieldMapped`), sin recortar el
                        //prefijo "id". Antes esta combinación fallaba: `Class.forName("")`
                        //si había id, o un `setValue` sobre un atributo inexistente si no.
                        fieldValue = id;
                        if (!annotation.fieldMapped().isEmpty()) {
                            fieldTargetName = annotation.fieldMapped();
                        }
                    } else {
                        if (id != null) {
                            Class clazz = Class.forName(annotation.classMapped());
                            //Centinela -1: el registro relacionado aún no existe, se
                            //representa con una instancia vacía que solo lleva el id.
                            if (id instanceof Number && id.toString().equals("-1")) {
                                IDataRow sentinel = (IDataRow) clazz.getConstructor().newInstance();
                                sentinel.setId(id);
                                fieldValue = sentinel;
                            } else {
                                fieldValue = dao.findById(clazz, sessionId, id);
                            }
                        }
                        //Determinar el nombre del campo en el target
                        if (!annotation.fieldMapped().isEmpty()) {
                            fieldTargetName = annotation.fieldMapped();
                        } else if (Strings.left(fieldSourceName, 2).equals("id")) {
                            fieldTargetName = fieldSourceName.substring(2);
                        }
                    }
                }
                if (fieldValue == null) {
                    target.setValue(fieldTargetName, null);
                    continue;
                }
                Class fieldClass = target.getFieldType(fieldTargetName);
                //Si existe el campo en el destino                
                if (fieldClass != null) {
                    //Verificar que sea del mismo tipo                    
                    if (fieldClass.isAssignableFrom(fieldValue.getClass())) {
                        target.setValue(fieldTargetName, fieldValue);
                    }
                }
            }
        }
        return target;
    }

    /**
     * Importa datos desde un conjunto de resultados de consulta hacia entidades
     * destino.
     *
     * @param <S> Tipo de ejb VIEW que va a hacer de intermediario entre los
     * datos tipo dataQueryModel y el ejb destino de tipo TABLE.
     * @param <T> Tipo de ejb TABLE, destino de toda la migración.
     * @param sessionId
     * @param dataQuerySource lista de datos a importar de tipo IDataQueryModel
     * @param ejbClassSource clase intermediario tipo VIEW
     * @param ejbClassTarget clase destino tipo TABLE
     * @param params (si se va a sobreescribir en caso de que ya exista, y si se
     * debe chequear primero antes de grabar)
     * @throws Exception
     */
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    @Override
    public <S extends IDataRow, T extends IDataRow> void importFrom(String sessionId, List<IDataQueryModel> dataQuerySource, Class<S> ejbClassSource, Class<T> ejbClassTarget, Map<String, Object> params) throws Exception {
        if (dataQuerySource == null || dataQuerySource.isEmpty()) {
            return;
        }
        Long idcompany = getUserSession(sessionId).getIdCompany();
        String companyName = getUserSession(sessionId).getCompany().getName();
        String login = getUserSession(sessionId).getUser().getLogin();

        Boolean overWrite = false;
        Boolean checkBeforeUpdate = false;
        Boolean searchIfExists = true;
        if (params != null) {
            overWrite = (Boolean) Fn.nvl(params.get("overwrite"), false);
            checkBeforeUpdate = (Boolean) Fn.nvl(params.get("check"), false);
            searchIfExists = (Boolean) Fn.nvl(params.get("search"), true);
        }
        List<S> sourceList = DataNativeQuery.dataQueryToEjb(dataQuerySource, ejbClassSource);
        List<T> targetList = new ArrayList();
        for (S source : sourceList) {
            T target = ejbClassTarget.getConstructor().newInstance();
            target.setOnSetterActivated(false);
            source.setValue("idempresa", idcompany);
            copyTo(sessionId, source, target);
            if (searchIfExists) {
                //Buscar si existe.
                T existe = dao.findByUk(sessionId, target);
                //Si no existe marcar para agregar
                if (existe == null) {
                    target.setAction(IDataRow.INSERT);
                } else if (overWrite) {
                    target.copyTo(existe, true);
                    target = existe;
                    target.setAction(IDataRow.UPDATE);
                } else {
                    target.setAction(0);
                }
            } else {
                target.setAction(IDataRow.INSERT);
            }
            targetList.add(target);
        }
        String filePath = System.getProperty("jboss.server.config.dir");
        if (appConfig.getSystemParam("APPLOGPATH") != null) {
            filePath = appConfig.getSystemParam("APPLOGPATH").getValueChar();
        }
        filePath = IOUtil.addbs(filePath)
                + "import_" + ejbClassTarget.getSimpleName()
                + "_" + idcompany
                + "_" + LocalDates.toString(LocalDates.now(), "yyyyMMddHHmmss")
                + ".log";
        Path file = Paths.get(filePath);

        String log = "Inicio del proceso " + LocalDates.toString(LocalDates.now(), "dd/MM/yyyy dd:HH:mm:ss") + "\n";
        log += "Empresa " + companyName + "\n";
        log += "Usuario " + login + "\n";
        Files.writeString(file, log, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

        //Recorrer y grabar solo los que estaban marcados para agregar
        Map<String, IErrorInfo> errors;
        IDataResult result;
        int migrados = 0;
        int conErrores = 0;
        int yaExisten = 0;
        for (T data : targetList) {
            if (data.getAction() == 0) {
                //log
                log = data.toString() + ", ya existe \n";
                Files.writeString(file, log, StandardOpenOption.APPEND);
                yaExisten++;
                continue;
            }
            //Si en el parametro esta configurado verificar los datos.
            if (checkBeforeUpdate) {
                errors = checkDataRow(sessionId, data);
                if (!errors.isEmpty()) {
                    log = "";
                    for (Map.Entry<String, IErrorInfo> entry : errors.entrySet()) {
                        String key = entry.getKey();
                        String message = entry.getValue().getMessage();
                        if (!key.equals("UNIQUEKEY")) {
                            log += "       Field: " + key + ", " + message + "\n";
                        } else {
                            log = message + "\n";
                        }
                    }
                    if (!log.contains(data.toString())) {
                        log = data.toString() + log;
                    }
                    Files.writeString(file, log, StandardOpenOption.APPEND);
                    conErrores++;
                    continue;
                }
            }
            result = dao.save(sessionId, data);

            if (!result.isSuccessFul()) {
                //log
                log = data.toString() + ", error: " + result.getErrorMsg() + "\n";
                Files.writeString(file, log, StandardOpenOption.APPEND);
                conErrores++;
            } else {
                migrados++;
            }
        }
        log = "-----------------------------------------------------------------------\n";
        log += "Migrados con exito " + migrados + "\n";
        log += "Registros con errores " + conErrores + "\n";
        log += "Registros existentes que no fueron actualizados " + yaExisten + "\n";
        log += "Fin del proceso " + LocalDates.toString(LocalDates.now(), "dd/MM/yyyy dd:HH:mm:ss");
        Files.writeString(file, log, StandardOpenOption.APPEND);
    }

    /**
     * Asigna el valor por defecto de un campo de la entidad.
     *
     * @param <T> tipo de la entidad.
     * @param row entidad a completar.
     * @param fieldName nombre del campo.
     * @throws Exception si falla la asignación del valor por defecto.
     */
    protected <T extends IDataRow> void setDefault(T row, String fieldName) throws Exception {
        if (row.getFieldType(fieldName) == BigDecimal.class) {
            row.setValue(fieldName, BigDecimal.ZERO);
        } else if (row.getFieldType(fieldName) == Boolean.class) {
            row.setValue(fieldName, false);
        } else if (row.getFieldType(fieldName) == Long.class) {
            row.setValue(fieldName, 0L);
        } else if (row.getFieldType(fieldName) == Integer.class) {
            row.setValue(fieldName, 0);
        } else if (row.getFieldType(fieldName) == Short.class) {
            row.setValue(fieldName, Short.valueOf("0"));
        }
    }

    /**
     * Ejecuta una función de base de datos (dependiente del motor) y devuelve
     * su valor, usando los campos de la entidad como parámetros.
     *
     * @param <T> tipo de la entidad.
     * @param sessionId identificador de la sesión del usuario.
     * @param source entidad con los valores de los parámetros.
     * @param fieldId campo destino del valor calculado.
     * @param fn expresión de la función a ejecutar.
     * @return valor devuelto por la función.
     * @throws Exception si la ejecución falla.
     */
    protected <T extends IDataRow> Object getValueFromFn(String sessionId, T source, String fieldId, String fn) throws Exception {
        Map<String, Object> params;
        IDBLinkInfo dbLinkInfo = getDBLinkInfo(sessionId);
        String dbEngine = getDataEngine(dbLinkInfo.getPersistUnit());
        String queryString = "";
        // Componer el comando a ejecutar en la base de datos.
        if (Fn.inList(dbEngine, "SQLSERVER", "Microsoft SQL Server", "SYBASE")) {
            queryString = "select {schema}." + fn;
        } else if (Fn.inList(dbEngine, "ORACLE", "ORACLE8")) {
            queryString = "select {schema}." + fn + " FROM DUAL";
        } else if ("POSTGRES".equals(dbEngine)) {
            queryString = "select {schema}." + fn;
        } else if ("DB2".equals(dbEngine)) {
            queryString = "select {schema}." + fn + " FROM SYSIBM.SYSDUMMY1";
        }

        params = ParamsUtil.DataRowToMap(source);

        List<Object> result = findByNativeQuery(sessionId, queryString, params);
        if (result == null || result.isEmpty() || result.get(0) == null) {
            return null;
        }
        Class fieldType = source.getFieldType(fieldId);
        Object id;
        if (fieldType.isAssignableFrom(Long.class)) {
            id = Long.valueOf(result.get(0).toString());
        } else if (fieldType.isAssignableFrom(Integer.class)) {
            id = Integer.valueOf(result.get(0).toString());
        } else if (fieldType.isAssignableFrom(Short.class)) {
            id = Short.valueOf(result.get(0).toString());
        } else {
            id = result.get(0).toString();
        }
        return id;
    }

    /**
     * Devuelve un dato almacenado en el contexto de la sesión del usuario.
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param key clave del dato.
     * @return valor almacenado, o {@code null} si no existe.
     */
    @Override
    public Object getSessionInfo(String sessionId, String key) {
        return dao.getSessionInfo(sessionId, key);
    }

    /**
     * Almacena un dato en el contexto de la sesión del usuario.
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param key clave del dato.
     * @param info valor a almacenar.
     */
    @Override
    public void addSessionInfo(String sessionId, String key, Object info) {
        dao.addSessionInfo(sessionId, key, info);
    }

    /**
     * Elimina un dato del contexto de la sesión del usuario.
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param key clave del dato.
     */
    @Override
    public void removeSessionInfo(String sessionId, String key) {
        dao.removeSessionInfo(sessionId, key);
    }

    /**
     * Construye un registro de error a partir del catálogo de mensajes
     * (tabla {@code AppMessage}), usando el mensaje alternativo si el número no existe.
     *
     * @param messageNumber número de mensaje en el catálogo.
     * @param alternativeMsg mensaje a usar si el número no se encuentra.
     * @param fieldName campo asociado al error.
     * @return registro de error.
     */
    @Override
    public IErrorInfo getErrorMessage(Integer messageNumber, String alternativeMsg, String fieldName) {
        return dao.getErrorMessage(messageNumber, alternativeMsg, fieldName);
    }

    /**
     * Construye un registro de error del catálogo de mensajes sustituyendo los
     * parámetros indicados en el texto del mensaje.
     *
     * @param messageNumber número de mensaje en el catálogo.
     * @param alternativeMsg mensaje a usar si el número no se encuentra.
     * @param fieldName campo asociado al error.
     * @param params parámetros de sustitución del mensaje.
     * @return registro de error.
     */
    @Override
    public IErrorInfo getErrorMessage(Integer messageNumber, String alternativeMsg, String fieldName, Map<String, String> params) {
        return dao.getErrorMessage(messageNumber, alternativeMsg, fieldName, params);
    }

    /**
     * Devuelve las constantes de consulta definidas para la unidad de persistencia.
     *
     * @param persistUnit nombre de la unidad de persistencia.
     * @return mapa nombre → valor de las constantes de consulta.
     */
    @Override
    public Map<String, String> getQueryConstants(String persistUnit) {
        return dao.getQueryConstants(persistUnit);
    }

    /**
     * Indica si la entidad (por su clase) es auditable.
     *
     * @param <T> tipo de la entidad.
     * @param ejb clase de la entidad.
     * @return verdadero si es auditable, falso si no.
     */
    @Override
    public <T extends IDataRow> boolean isAuditAble(T ejb) {
        return dao.isAuditAble(ejb);
    }

    /**
     * Saca la fila del contexto de persistencia (delega en el DAO, ver
     * {@link IGenericDAO#detach(String, IDataRow)}).
     *
     * @param <T> tipo de la fila.
     * @param sessionId identificador de la sesión.
     * @param row fila a desprender.
     */
    @Override
    public <T extends IDataRow> void detach(String sessionId, T row) {
        dao.detach(sessionId, row);
    }

    /**
     * Indica si la entidad (por su clase) es auditable.
     *
     * @param <T> tipo de la entidad.
     * @param entityName clase de la entidad.
     * @return verdadero si es auditable, falso si no.
     */
    @Override
    public <T extends IDataRow> boolean isAuditAble(String entityName) {
        return dao.isAuditAble(entityName);
    }

    /**
     * Indica si la entidad (por su clase) es auditable.
     *
     * @param <T> tipo de la entidad.
     * @param clazz clase de la entidad.
     * @return verdadero si es auditable, falso si no.
     */
    @Override
    public <T extends IDataRow> boolean isAuditAble(Class<IDataRow> clazz) {
        return dao.isAuditAble(clazz);
    }

    /**
     * Deshace (rollback) la transacción activa de la unidad de persistencia.
     */
    @Override
    public void dbRollBack() {
        dao.dbRollBack();
    }

    /**
     * Ejecuta una consulta JPQL con proyección y devuelve las filas como arreglos.
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param queryString sentencia JPQL.
     * @param parameters parámetros nombrados de la consulta.
     * @param first índice del primer resultado.
     * @param max cantidad máxima de resultados.
     * @return lista de arreglos de columnas.
     * @throws Exception si ocurre un error de acceso a datos.
     */
    @Override
    public List<Object[]> findListObjsByQuery(String sessionId, String queryString, Map<String, Object> parameters, int first, int max) throws Exception {
        return dao.findListObjsByQuery(sessionId, queryString, parameters, first, max);
    }

    /**
     * Ejecuta una consulta JPQL en una sola sentencia y recorre su resultado con
     * un cursor, entregando cada fila al consumidor. Delega en el DAO del
     * servicio: el consumidor corre dentro de esa invocación y lo que lance
     * llega como {@code org.javabeanstack.data.RowConsumerException}, con la
     * original como causa ({@code AbstractDataLink} la desenvuelve). Una
     * lectura anidada desde el consumidor requiere una transacción del que
     * llama, abierta antes de este recorrido (el porqué, en
     * {@code org.javabeanstack.data.IRowConsumer}).
     *
     * <p>Hace falta aquí porque la conexión de datos de una pantalla suele
     * tener al servicio como DAO ({@code IDataService} extiende
     * {@code IGenericDAO}): sin esta delegación regiría la implementación de
     * la interfaz, que lanza {@code UnsupportedOperationException}.</p>
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param queryString sentencia JPQL.
     * @param parameters parámetros nombrados de la consulta.
     * @param maxRows cantidad máxima de filas; {@code <= 0} es sin tope.
     * @param fetchSize filas por viaje del driver; {@code <= 0} no lo indica.
     * @param consumer receptor de cada fila.
     * @return cantidad de filas entregadas al consumidor.
     * @throws Exception si el consumidor lanzó una excepción (envuelta) o si
     * ocurre un error de acceso a datos.
     */
    @Override
    public long forEachObjsByQuery(String sessionId, String queryString, Map<String, Object> parameters,
            int maxRows, int fetchSize, IRowConsumer consumer) throws Exception {
        return dao.forEachObjsByQuery(sessionId, queryString, parameters, maxRows, fetchSize, consumer);
    }

    /**
     * Ejecuta una sentencia SQL nativa en una sola sentencia y recorre su
     * resultado con un cursor. Delega en el DAO del servicio, por el mismo
     * motivo que {@link #forEachObjsByQuery}: sin esta delegación regiría la
     * implementación de la interfaz, que lanza
     * {@code UnsupportedOperationException}. El cursor necesita una
     * transacción del que llama (ver
     * {@code IGenericDAO.forEachObjsByNativeQuery}).
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param queryString sentencia SQL nativa.
     * @param parameters parámetros nombrados de la sentencia.
     * @param maxRows cantidad máxima de filas; {@code <= 0} es sin tope.
     * @param fetchSize filas por viaje del driver; {@code <= 0} no lo indica.
     * @param consumer receptor de cada fila.
     * @return cantidad de filas entregadas al consumidor.
     * @throws Exception si el consumidor lanzó una excepción (envuelta) o si
     * ocurre un error de acceso a datos.
     */
    @Override
    public long forEachObjsByNativeQuery(String sessionId, String queryString, Map<String, Object> parameters,
            int maxRows, int fetchSize, IRowConsumer consumer) throws Exception {
        return dao.forEachObjsByNativeQuery(sessionId, queryString, parameters, maxRows, fetchSize, consumer);
    }

    /**
     * Devuelve el manejador de eventos del DAO asociado al servicio.
     *
     * @return manejador de eventos.
     */
    @Override
    public IDAOEvents getEvents() {
        return null;
    }
}
