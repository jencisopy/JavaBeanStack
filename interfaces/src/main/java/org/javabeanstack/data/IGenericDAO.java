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

import org.javabeanstack.datactrl.IDataObject;
import java.io.Serializable;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import jakarta.persistence.Query;
import org.javabeanstack.error.IErrorInfo;
import org.javabeanstack.security.IOAuthConsumerData;
import org.javabeanstack.security.model.IUserSession;


/**
 * Contiene metodos para gestionar la capa de datos, (lectura y grabación de
 * datos), utiliza DBManager.
 *
 * @author Jorge Enciso
 */
public interface IGenericDAO extends Serializable {

    /**
     * Devuelve el objeto DBLinkInfo(info de la conexión) a partir del sessionid o token
     * @param sessionId identificador de la sesión o token 
     * @return objeto DBLinkInfo(info de la conexión) a partir del sessionid o token
     */
    public IDBLinkInfo getDBLinkInfo(String sessionId);
    /**
     * Sincroniza un ejb con la base de datos.
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario
     * @param ejb objeto mapeado a un registro de una tabla.
     * @return Devuelve un objeto con el resultado de la grabación
     *
     */
    public <T extends IDataRow> IDataResult save(String sessionId, T ejb);

    /**
     * Sincroniza una lista de ejbs con la base de datos.
     *
     * @param ejbs lista de objetos mapeados a los registros de una tabla.
     * @param sessionId identificador de la sesión del usuario
     * @return Devuelve un objeto con el resultado de la grabación
     */
    public IDataResult save(String sessionId, IDataObject ejbs);

    /**
     * Sincroniza una lista de ejbs con la base de datos.
     *
     * @param <T>
     * @param ejbs lista de objetos mapeados a los registros de una tabla.
     * @param sessionId identificador de la sesión del usuario 
     * @return Devuelve un objeto con el resultado de la grabación
     */
    public <T extends IDataRow> IDataResult save(String sessionId, List<T> ejbs);

    /**
     * Sincroniza una lista de ejbs con la base de datos.
     *
     * @param dataSet cada elemento es un objeto mapeado a una tabla
     * @param sessionId identificador de la sesión del usuario
     * correcta (unidad de persistencia, sesión id etc).
     * @return Devuelve un objeto con el resultado de la grabación
     */
    public IDataResult save(String sessionId, IDataSet dataSet);
    
    //
    /**
     * Deshace (rollback) la transacción activa de la unidad de persistencia.
     */
    public void dbRollBack();    

    /**
     * Agrega un registro en la tabla
     *
     * @param <T> tipo de dato generalemente hereda de DataRow
     * @param sessionId identificador de la sesión del usuario
     * @param ejb el objeto con los valores del registro
     * @return  IDataResult conteniendo los registros actualizados.
     * @throws java.lang.Exception
     */
    public <T extends IDataRow> IDataResult persist(String sessionId, T ejb) throws Exception;

    /**
     * Modifica un registro en la tabla dada
     *
     * @param <T> tipo de dato generalemente hereda de DataRow
     * @param sessionId identificador de la sesión del usuario
     * @param ejb el objeto con los valores del registro
     * @return IDataResult conteniendo los registros actualizados.
     * @throws java.lang.Exception
     */
    public <T extends IDataRow> IDataResult merge(String sessionId, T ejb) throws Exception;

    /**
     * Borra un registro en la tabla dada
     *
     * @param <T> tipo de dato generalemente hereda de DataRow
     * @param sessionId identificador de la sesión del usuario
     * @param ejb el objeto con los valores del registro
     * @return IDataResult conteniendo los registros eliminados.
     * @throws java.lang.Exception
     */
    public <T extends IDataRow> IDataResult remove(String sessionId, T ejb) throws Exception;

    /**
     * Recupera todos los registros de una tabla
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión del usuario
     * @return una list con los registros de una tabla
     * @throws Exception
     */
    public <T extends Object> List<T> findAll(Class<T> entityClass, String sessionId) throws Exception;

    /**
     * Devuelve un registro de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión del usuario
     * @param id identificador del registro
     * @return un registro solicitado
     * @throws Exception
     */
    public <T extends IDataRow> T findById(Class<T> entityClass, String sessionId, Object id) throws Exception;

    /**
     * Devuelve un registro solo si pertenece a la empresa de la sesión o a una
     * de las que esa empresa agrupa.
     *
     * <p>Se usa en lugar de {@link #findById(Class, String, Object)} cuando el
     * identificador llega de afuera (la ruta o el cuerpo de un servicio REST,
     * por ejemplo): {@code findById} busca solo por la clave primaria y
     * devuelve también los registros de otras empresas. No filtra por período:
     * un registro propio de otro año se devuelve.</p>
     *
     * <p>La empresa del registro es el atributo {@code idempresa} de la entidad
     * o, si no lo tiene, el camino declarado en
     * {@code @DBFilter(fieldKey = "idempresa", fieldName = "...")}. No cuentan
     * un {@code idempresa} heredado de una superclase ni otro atributo, como
     * {@code idcompany}. Con una entidad que no tiene ninguna de las dos formas
     * falla, en lugar de devolver el registro sin control; para esas se usa
     * {@code findById}.</p>
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión del usuario
     * @param id identificador del registro
     * @return el registro solicitado; nulo, sin distinguir el motivo, si no
     * existe, si es de otra empresa o si no tiene empresa asignada.
     * @throws Exception {@code IllegalArgumentException} si la entidad no
     * declara su empresa (un cliente del EJB la recibe como causa de una
     * {@code EJBException}); {@code CompanyError} si la sesión no existe,
     * venció o no tiene empresa.
     */
    public <T extends IDataRow> T findByIdInCompany(Class<T> entityClass, String sessionId, Object id) throws Exception;

    /**
     * Devuelve una lista de registros de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión del usuario
     * @return lista de objetos
     * @throws Exception
     */
    public <T extends IDataRow> List<T> find(Class<T> entityClass, String sessionId) throws Exception;    
    
    /**
     * Devuelve un registro de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión del usuario
     * @param order
     * @param filter
     * @param params
     * @return lista de objetos
     * @throws Exception
     */
    public <T extends IDataRow> List<T> find(Class<T> entityClass, String sessionId, String order, String filter, Map<String, Object> params) throws Exception;

    /**
     * Devuelve una lista de registros de una tabla dada
     *
     * @param <T>
     * @param entityClass clase mapeada a la tabla
     * @param sessionId identificador de la sesión del usuario
     * @param order
     * @param filter
     * @param params
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return lista de objetos
     * @throws Exception
     */
    public <T extends IDataRow> List<T> find(Class<T> entityClass, String sessionId, String order, String filter, Map<String, Object> params, int first, int max) throws Exception;
    
    
    /**
     * Devuelve un registro a travéz de su clave unica.
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario
     * @param ejb objeto ejb con los datos de la clave unica
     * @return registro que cumple con las condiciones de busqueda.
     * @throws Exception
     */
    public <T extends IDataRow> T findByUk(String sessionId, T ejb) throws Exception;

    /**
     * Devuelve un registro a travéz de su clave unica.
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario
     * @param queryString sentencia jpql
     * @param parameters parametros de la sentencia
     * @return un objeto con valores del registro de la tabla solicitada
     * @throws Exception
     */
    public <T extends IDataRow> T findByQuery(String sessionId, String queryString, Map<String, Object> parameters) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario
     * @param queryString sentencia jpql
     * @param parameters parametros de la sentencia
     * @return una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * @throws Exception
     */
    public <T extends IDataRow> List<T> findListByQuery(String sessionId, String queryString, Map<String, Object> parameters) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param queryString sentencia jpql
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * @throws Exception
     */
    public <T extends IDataRow> List<T> findListByQuery(String sessionId, String queryString, int first, int max) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param queryString sentencia jpql
     * @param parameters parametros de la sentencia
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * @throws Exception
     */
    public <T extends IDataRow> List<T> findListByQuery(String sessionId, String queryString, Map<String, Object> parameters, int first, int max) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param namedQuery namedQuery
     * @param parameters parámetros de la sentencia.
     * @return un objeto con los datos del registro de la tabla solicitada
     * @throws Exception
     */
    public <T extends IDataRow> T findByNamedQuery(String sessionId, String namedQuery, Map<String, Object> parameters) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param namedQuery namedQuery
     * @param parameters parámetros de la sentencia.
     * @return una lista de objetos con los datos de los registros de la tabla
     * solicitada
     * @throws Exception
     */
    public <T extends IDataRow> List<T> findListByNamedQuery(String sessionId, String namedQuery, Map<String, Object> parameters) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param namedQuery namedQuery
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos con los datos de los registros de la tabla
     * solicitada
     * @throws Exception
     */
    public <T extends IDataRow> List<T> findListByNamedQuery(String sessionId, String namedQuery, int first, int max) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param namedQuery namedQuery
     * @param parameters parámetros de la sentencia.
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos con los registros de la tabla solicitada
     * @throws Exception
     */
    public <T extends IDataRow> List<T> findListByNamedQuery(String sessionId, String namedQuery, Map<String, Object> parameters, int first, int max) throws Exception;

    /**
     * Devuelve una lista de objetos conteniendo los registros de la tabla
     * solicitada
     * 
     * @param sessionId identificador de la sesión del usuario 
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia.
     * @return una lista de objetos con datos de los registros solicitados
     * @throws Exception
     */
    public List<Object> findByNativeQuery(String sessionId, String queryString, Map<String, Object> parameters) throws Exception;

    /**
     * Selecciona datos de la base de datos a travez de una instrucción sql nativa
     *
     * @param sessionId identificador de la sesión del usuario 
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia.
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos con datos de los registros solicitados
     * @throws Exception
     */
    public List<Object> findByNativeQuery(String sessionId, String queryString, Map<String, Object> parameters, int first, int max) throws Exception;
    /**
     * Selecciona datos de la base de datos a travez de una instrucción sql nativa
     *
     * @param <T>
     * @param clazz
     * @param sessionId identificador de la sesión del usuario 
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia.
     * @param first a partir de este nro. de registro se va a traer los datos
     * @param max cantidad maxima de registros
     * @return una lista de objetos con datos de los registros solicitados
     * @throws Exception
     */
    public <T extends IDataRow> List<T> findByNativeQuery(Class<T> clazz, String sessionId, String queryString, Map<String, Object> parameters, int first, int max) throws Exception;

    /**
     * Ejecuta una sentencia (select, insert, update, remove) sobre la base de
     * datos
     *
     * <p>Si la sentencia falla no lanza: devuelve el error. Si hay una
     * transacción activa la marca para deshacer, y se deshace entera, también
     * lo que el llamador haya hecho antes dentro de ella.</p>
     *
     * @param sessionId identificador de la sesión del usuario 
     * @param sqlCommand sentencia sql
     * @param parameters parámetros de la sentencia.
     * @return un objeto error si no se ejecuto la sentencia con exito
     * @throws java.lang.Exception
     */
    public IErrorInfo sqlExec(String sessionId, String sqlCommand, Map<String, Object> parameters) throws Exception;

    /**
     * Ejecuta un procedimiento almacenado
     *
     * @param sessionId identificador de la sesión del usuario 
     * @param procedureName procedimiento almacenado
     * @param params parámetros de la sentencia.
     * @throws java.lang.Exception
     */
    public void execSqlProcedure(String sessionId, String procedureName, Map<String, Object> params) throws Exception;
            
    /**
     * Ejecuta una sentencia (select, insert, update, remove) sobre la base de
     * datos
     *
     * @param sessionId identificador de la sesión del usuario 
     * @param jpaCommand sentencia jpa
     * @param parameters parámetros de la sentencia.
     * @return un objeto error si no se ejecuto la sentencia con exito
     * @throws java.lang.Exception
     */
    public IErrorInfo jpqlExec(String sessionId, String jpaCommand, Map<String, Object> parameters) throws Exception;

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
    public <T extends IDataRow> List<T> getData(String sessionId, String queryString, int maxRows, boolean noCache) throws Exception;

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
    public <T extends IDataRow> List<T> getData(Query query) throws Exception;

    /**
     * Refresca desde la base de datos los valores de un objeto.
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param row objeto o registro a refrescar
     * @return objeto con los datos refrescados de la base de datos
     * @throws Exception
     */
    public <T extends IDataRow> T refreshRow(String sessionId, T row) throws Exception;

    /**
     * Refresca desde la base de datos una lista de objetos.
     *
     * @param <T>
     * @param sessionId identificador de la sesión del usuario 
     * @param rows objetos a refrescar
     * @return lista de objetos con los datos refrescados de la base de datos
     * @throws Exception
     */
    public <T extends IDataRow> List<T> refreshAll(String sessionId, List<T> rows) throws Exception;

    /**
     * Devuelve la cantidad de registros que debería retornar la sentencia.
     *
     * @param sessionId identificador de la sesión del usuario 
     * @param queryString sentencia jpql
     * @param parameters parámetros de la sentencia
     * @return cantidad de registros que debería devolver la sentencia.
     * @throws Exception
     */
    public Long getCount(String sessionId, String queryString, Map<String, Object> parameters) throws Exception;

    /**
     * Devuelve la cantidad de registros que debería retornar la sentencia.
     *
     * @param sessionId identificador de la sesión del usuario 
     * @param queryString sentencia sql
     * @param parameters parámetros de la sentencia
     * @return cantidad de registros que debería devolver la sentencia.
     * @throws Exception
     */
    public Long getCount2(String sessionId, String queryString, Map<String, Object> parameters) throws Exception;

    /**
     * Busca y devuelve el valor de una propiedad solicitada del entity manager
     *
     * @param persistUnit unidad de persistencia
     * @return el valor de una propiedad del entity manager
     */
    public Map<String, Object> getEntityManagerProp(String persistUnit);

    /**
     * Busca y devuelve el valor de una propiedad solicitada
     *
     * @param persistUnit unidad de persistencia.
     * @return devuelve un map con todas las propiedades de la unidad de
     * persistencia solicitada
     */
    public Map<String, Object> getPersistUnitProp(String persistUnit);

    /**
     * Devuelve el nombre del motor de la base de datos.
     *
     * @param persistentUnit unidad de persistencia
     * @return devuelve el nombre de la base de datos.
     */
    public String getDataEngine(String persistentUnit);

    /**
     * Devuelve el schema de datos
     *
     * @param persistentUnit unidad de persistencia
     * @return devuelve el schema
     */
    public String getSchema(String persistentUnit);

    /**
     * Devuelve una conexión a la base solo funciona en un ambiente @local no
     * funciona en @Remote
     *
     * @param sessionId identificador de la sesión del usuario 
     * @return una conexión a la base solo funciona en un ambiente @local no
     * funciona en @Remote
     */
    public Connection getConnection(String sessionId);

    /**
     * Devuelve una conexión del entity manager, solo funciona en un ambiente
     * local no funciona en @Remote
     *
     * @param sessionId identificador de la sesión del usuario 
     * @param conn objeto factory cuya función es devolver una conexión del
     * entity manager
     * @return devuelve una conexión del entity manager
     */
    public Connection getConnection(String sessionId, IDBConnectFactory conn);

    /**
     * Devuelve el objeto userSession con la información de la sesión
     *
     * @param sessionId id de sesión del usuario
     * @return el objeto userSession con la información de la sesión
     */
    public IUserSession getUserSession(String sessionId);
    /**
     * Verifica los datos (usuario, contraseña y empresa a la que se quiere loguear)
     * Si pasa la válidación se puede crear el token.
     * @param data datos conteniendo valores de usuario, pass y empresa
     * @throws Exception 
     */
    public void checkAuthConsumerData(IOAuthConsumerData data) throws Exception;    
    /**
     * Verifica si la combinación iduser, idcompany es válido para una sesión
     * @param iduser   identificador del usuario
     * @param idcompany  identificador de la empresa
     * @return verdadero si cumple y falso si no
     */
    public boolean isCredentialValid(Long iduser, Long idcompany);
    
    /**
     * Devuelve un dato almacenado en el contexto de la sesión del usuario.
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param key clave del dato.
     * @return valor almacenado, o {@code null} si no existe.
     */
    public Object getSessionInfo(String sessionId, String key);
    /**
     * Almacena un dato en el contexto de la sesión del usuario.
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param key clave del dato.
     * @param info valor a almacenar.
     */
    public void addSessionInfo(String sessionId, String key, Object info);
    /**
     * Elimina un dato del contexto de la sesión del usuario.
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param key clave del dato.
     */
    public void removeSessionInfo(String sessionId, String key);  
    /**
     * Construye un registro de error a partir del catálogo de mensajes
     * (tabla {@code AppMessage}), usando el mensaje alternativo si el número no existe.
     *
     * @param messageNumber número de mensaje en el catálogo.
     * @param alternativeMsg mensaje a usar si el número no se encuentra.
     * @param fieldName campo asociado al error.
     * @return registro de error.
     */
    public IErrorInfo getErrorMessage(Integer messageNumber,String alternativeMsg, String fieldName);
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
    public IErrorInfo getErrorMessage(Integer messageNumber,String alternativeMsg, String fieldName, Map<String, String> params);
    
    /**
     * Devuelve las constantes de consulta definidas para la unidad de persistencia.
     *
     * @param persistUnit nombre de la unidad de persistencia.
     * @return mapa nombre → valor de las constantes de consulta.
     */
    public Map<String, String> getQueryConstants(String persistUnit);     
    
    /**
     * Indica si la entidad es auditable.
     *
     * @param <T> tipo de la entidad.
     * @param ejb entidad a evaluar.
     * @return verdadero si es auditable, falso si no.
     */
    public <T extends IDataRow> boolean isAuditAble(T ejb);

    /**
     * Saca una fila del contexto de persistencia de la sesión sin tocar la
     * base: deja de estar administrada y los cambios que no se hayan volcado
     * se descartan. No confirma ni revierte nada de la transacción.
     *
     * <p>Sirve para las grabaciones de muchas filas en una sola transacción:
     * cada fila grabada queda administrada y el {@code flush} de la siguiente
     * —el de {@code save} y el automático antes de cada consulta— recorre todo
     * el contexto, así que el costo crece con el cuadrado de la cantidad de
     * filas. Desprender la fila apenas se graba (ya volcada) mantiene el
     * contexto acotado. Agregado el 2026-11-04 (Maker FINPER, M5-15).</p>
     *
     * <p>La implementación por omisión no hace nada (es solo una
     * optimización): así las implementaciones existentes y los dobles de
     * prueba siguen compilando. {@code AbstractDAO} la implementa.</p>
     *
     * @param <T> tipo de la fila.
     * @param sessionId identificador de la sesión.
     * @param row fila a desprender; nula o no administrada, no hace nada.
     */
    public default <T extends IDataRow> void detach(String sessionId, T row) {
    }
    /**
     * Indica si la entidad (por nombre) es auditable.
     *
     * @param <T> tipo de la entidad.
     * @param entityName nombre de la entidad.
     * @return verdadero si es auditable, falso si no.
     */
    public <T extends IDataRow> boolean isAuditAble(String entityName);    
    /**
     * Indica si la entidad (por su clase) es auditable.
     *
     * @param <T> tipo de la entidad.
     * @param clazz clase de la entidad.
     * @return verdadero si es auditable, falso si no.
     */
    public <T extends IDataRow> boolean isAuditAble(Class<IDataRow> clazz);
    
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
    public List<Object[]> findListObjsByQuery(String sessionId,
            String queryString,
            Map<String, Object> parameters,
            int first, int max) throws Exception;

    /**
     * Ejecuta una consulta JPQL en <b>una sola sentencia</b> y recorre su
     * resultado con un cursor, entregando cada fila al consumidor, sin paginar
     * con {@code offset}.
     *
     * <p>El cursor no sale del método: se abre, se recorre y se cierra dentro de
     * esta invocación, al terminar, cuando el consumidor devuelve
     * {@code false}, al llegar a {@code maxRows} y ante cualquier excepción. El
     * consumidor corre <b>dentro</b> de la invocación (ver las reglas en
     * {@link IRowConsumer}); por eso el método solo tiene sentido por la
     * interfaz local: por la remota el consumidor viajaría serializado y
     * correría en el servidor.</p>
     *
     * <p>El atributo de transacción es {@code SUPPORTS}, como el de las demás
     * lecturas: sin transacción del que llama, la sesión de persistencia y la
     * conexión son las de esta invocación. Una lectura anidada desde el
     * consumidor requiere una transacción del que llama, abierta antes de este
     * recorrido: sin ella, al volver de la lectura anidada el cursor queda sin
     * conexión administrada (el porqué, en {@link IRowConsumer}). Lo que eso
     * implica por motor (lectura incremental o resultado entero en memoria)
     * está en el {@code README} de {@code jbs-business}.</p>
     *
     * <p>La implementación de la interfaz lanza
     * {@link UnsupportedOperationException}; la sobrescriben
     * {@code AbstractDAO} y {@code AbstractDataService}. Es {@code default} para
     * no obligar a los dobles de prueba a implementarla.</p>
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param queryString sentencia JPQL; una proyección de una sola columna
     * llega como escalar y se entrega envuelta en un arreglo de un elemento.
     * @param parameters parámetros nombrados de la consulta.
     * @param maxRows cantidad máxima de filas a entregar; {@code <= 0} es sin
     * tope.
     * @param fetchSize filas que el driver trae por viaje (hint
     * {@code org.hibernate.fetchSize}); {@code <= 0} no lo indica.
     * @param consumer receptor de cada fila.
     * @return cantidad de filas entregadas al consumidor (incluida la fila en
     * la que devolvió {@code false}).
     * @throws RowConsumerException si el consumidor lanzó una excepción; la
     * original es la causa.
     * @throws Exception si ocurre un error de acceso a datos.
     */
    default long forEachObjsByQuery(String sessionId,
            String queryString,
            Map<String, Object> parameters,
            int maxRows, int fetchSize,
            IRowConsumer consumer) throws Exception {
        throw new UnsupportedOperationException("forEachObjsByQuery");
    }

    /**
     * Ejecuta una sentencia SQL <b>nativa</b> en una sola sentencia y recorre su
     * resultado con un cursor, entregando cada fila al consumidor: el gemelo
     * nativo de {@link #forEachObjsByQuery}, con las mismas reglas
     * ({@link IRowConsumer}). La sentencia admite las mismas constantes que
     * {@link #findByNativeQuery(String, String, Map)} ({@code {schema}},
     * {@code {schemacatalog}}, …).
     *
     * <p><b>El cursor necesita una transacción del que llama.</b> Sin ella,
     * el proveedor puede leer el resultado entero antes de entregar la primera
     * fila y el recorrido no ahorra memoria; con ella, el método
     * ({@code SUPPORTS}) se une a la transacción y la conexión queda tomada
     * mientras dura el recorrido. Quien solo lee abre una transacción propia
     * (por ejemplo, un método {@code REQUIRES_NEW} de otro bean, con su tope
     * de tiempo) y la revierte al terminar.</p>
     *
     * <p>La implementación de la interfaz lanza
     * {@link UnsupportedOperationException}; la sobrescriben
     * {@code AbstractDAO} y {@code AbstractDataService}. Es {@code default}
     * para no obligar a los dobles de prueba a implementarla.</p>
     *
     * @param sessionId identificador de la sesión del usuario.
     * @param queryString sentencia SQL nativa.
     * @param parameters parámetros nombrados de la sentencia.
     * @param maxRows cantidad máxima de filas a entregar; {@code <= 0} es sin
     * tope.
     * @param fetchSize filas que el driver trae por viaje (hint
     * {@code org.hibernate.fetchSize}); {@code <= 0} no lo indica.
     * @param consumer receptor de cada fila; una sentencia de una sola columna
     * entrega cada fila como arreglo de un elemento.
     * @return cantidad de filas entregadas al consumidor (incluida la fila en
     * la que devolvió {@code false}).
     * @throws RowConsumerException si el consumidor lanzó una excepción; la
     * original es la causa.
     * @throws Exception si ocurre un error de acceso a datos.
     */
    default long forEachObjsByNativeQuery(String sessionId,
            String queryString,
            Map<String, Object> parameters,
            int maxRows, int fetchSize,
            IRowConsumer consumer) throws Exception {
        throw new UnsupportedOperationException("forEachObjsByNativeQuery");
    }

}
