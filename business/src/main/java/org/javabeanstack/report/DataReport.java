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
package org.javabeanstack.report;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.javabeanstack.data.model.DataQueryModel;
import org.javabeanstack.data.IDataExpression;
import org.javabeanstack.data.IDataLink;
import org.javabeanstack.data.IDataNativeQuery;
import org.javabeanstack.data.IDataQueryModel;
import org.javabeanstack.error.ErrorManager;

import static org.javabeanstack.util.Strings.*;
import static org.javabeanstack.util.Fn.iif;
import static org.javabeanstack.util.Fn.nvl;


/**
 * Crea y ejecuta una sentencia sql devolviendo los datos solicitados.<br>
 * Se estructura de la siguiente manera. <br><br>
 * <pre>
 * select {columnsGroup1}, {columnsGroup2}, {columnsGroup3}, {columns}
 *    from {instrucción generada a partir de entityRoot y entityToJoin
 *          en la innerclass EntitiesToRelation y EntitiesRelation}
 *    where {whereFilter}
 *    order by {orderBy}
 *    group by {groupBy}
 *
 * </pre>
 *
 * @author Jorge Enciso
 */
public class DataReport {
    private static final Logger LOGGER = LogManager.getLogger(DataReport.class);

    /**
     * Objeto manejador de datos
     */
    private IDataLink dataLink;
    
    /**
     * Lista de entidades desde donde se buscará la información
     */
    private String entitiesToJoin = "";
    /**
     * Lista de entidades con sus alias personalizados
     */
    private String entitiesAlias = "";
    /**
     * Entidad raiz de la sentencia sql a generarse
     */
    private String entityRoot;
    /**
     * Primer grupo de columnas
     */
    private String columnsGroup1;
    /**
     * Segundo grupo de columnas
     */
    private String columnsGroup2;
    /**
     * Tercer grupo de columnas
     */
    private String columnsGroup3;

    /**
     * Lista de columnas
     */
    private String columns;
    /**
     * Condición where
     */
    private IDataExpression whereFilter;
    /**
     * Expresión order by
     */
    private String orderBy;
    /**
     * Expresión group by
     */
    private String groupBy;
    /**
     * Codigo del documento que se utilizará para filtrar información
     */
    private String document;
    /**
     * Nro de reporte generado, para propsitos de auditoria
     */
    private Integer reportNumber = 0;
    /**
     * Objeto query responsable de ejecutar la instrucción sql y exponer el
     * resultado
     */
    private IDataNativeQuery query;
    /**
     * Sentencia sql generada en el metodo sqlSentenciaCreate()
     */
    private String sqlSentence;

    /**
     * Primer conjunto de preferencias del reporte.
     */
    protected Map<String, Object> preference1 = new HashMap();
    /**
     * Segundo conjunto de preferencias del reporte.
     */
    protected Map<String, Object> preference2 = new HashMap();
    
    private int dateGroup = 0; // 0 && Ninguno, 1 año, 2 año y mes

    /**
     * Constructor por defecto.
     */
    public DataReport() {
        // Implementar en clases heredadas
    }

    /**
     * Crea el reporte sobre la conexión de datos indicada.
     *
     * @param dao conexión de datos.
     */
    public DataReport(IDataLink dao) {
        this.dataLink = dao;
    }

    /**
     * Devuelve el criterio de agrupamiento por fecha.
     *
     * @return criterio de agrupamiento por fecha.
     */
    public int getDateGroup() {
        return dateGroup;
    }

    /**
     * Asigna el criterio de agrupamiento por fecha.
     *
     * @param dateGroup criterio de agrupamiento por fecha.
     */
    public void setDateGroup(int dateGroup) {
        this.dateGroup = dateGroup;
    }

    /**
     * Inicializa el reporte con su conexión de datos y las preferencias.
     *
     * @param dao conexión de datos.
     * @param preference1 primer conjunto de preferencias.
     * @param preference2 segundo conjunto de preferencias.
     */
    public void init(IDataLink dao, Map<String, Object> preference1, Map<String, Object> preference2) {
        throw new UnsupportedOperationException("Debe implementar el metodo " + getClass().getName());
    }
    
    /**
     * Inicializa el reporte con las preferencias indicadas.
     *
     * @param preference1 primer conjunto de preferencias.
     * @param preference2 segundo conjunto de preferencias.
     */
    public void init(Map<String, Object> preference1, Map<String, Object> preference2) {
        throw new UnsupportedOperationException("Debe implementar el metodo " + getClass().getName());
    }

    /**
     * Devuelve objeto para acceso a la base de datos
     *
     * @return objeto para acceso a la base de datos
     */
    public final IDataLink getDataLink() {
        return dataLink;
    }

    /**
     * Devuelve la consulta nativa del reporte.
     *
     * @return consulta nativa.
     */
    public IDataNativeQuery getQuery() {
        return query;
    }

    /**
     * Asigna la consulta nativa del reporte.
     *
     * @param query consulta nativa.
     */
    protected void setQuery(IDataNativeQuery query) {
        this.query = query;
    }
    
    /**
     * Asigna el objeto para acceso a la base de datos
     *
     * @param dataLink objeto manejador de datos.
     */
    public final void setDataLink(IDataLink dataLink) {
        this.dataLink = dataLink;
    }

    /**
     * Primer grupo de columnas
     *
     * @return Primer grupo de columnas
     */
    public final String getColumnsGroup1() {
        return columnsGroup1;
    }

    /**
     * Asigna el primer grupo de columnas
     *
     * @param columnsGroup1 primer grupo de columnas
     */
    public final void setColumnsGroup1(String columnsGroup1) {
        this.columnsGroup1 = columnsGroup1;
    }

    /**
     * Segundo grupo de columnas
     *
     * @return Segundo grupo de columnas
     */
    public final String getColumnsGroup2() {
        return columnsGroup2;
    }

    /**
     * Asigna el segundo grupo de columnas
     *
     * @param columnsGroup2 segundo grupo de columnas
     */
    public final void setColumnsGroup2(String columnsGroup2) {
        this.columnsGroup2 = columnsGroup2;
    }

    /**
     * Tercer grupo de columnas
     *
     * @return Tercer grupo de columnas
     */
    public final String getColumnsGroup3() {
        return columnsGroup3;
    }

    /**
     * Asigna el tercer grupo de columnas
     *
     * @param columnsGroup3 primer grupo de columnas
     */
    public final void setColumnsGroup3(String columnsGroup3) {
        this.columnsGroup3 = columnsGroup3;
    }

    /**
     * Lista de columnas
     *
     * @return lista de columnas
     */
    public final String getColumns() {
        return columns;
    }

    /**
     * Asigna la lista de columnas
     *
     * @param columns lista de columnas.
     */
    public final void setColumns(String columns) {
        this.columns = columns;
    }

    /**
     * Lee la lista de entidades (tablas, vistas) que se utilizarán en la
     * consulta
     *
     * @return lista de entidades
     */
    public final String getEntitiesToJoin() {
        return entitiesToJoin;
    }

    /**
     * Asigna la lista de entidades (tablas, vistas) que se utilizarán en la
     * sentencia
     *
     * @param entitiesToJoin lista de entidades a relacionar.
     */
    public final void setEntitiesToJoin(String entitiesToJoin) {
        this.entitiesToJoin = entitiesToJoin;
    }

    /**
     * Devuelve la entidad raiz a partir de la cual se realizarán los joins para
     * construir la sentencia sql.
     *
     * @return entidad raiz.
     */
    public final String getEntityRoot() {
        return entityRoot;
    }

    /**
     * Asigna la entidad raiz de la sentencia sql.
     *
     * @param entityRoot entidad raíz.
     */
    public final void setEntityRoot(String entityRoot) {
        this.entityRoot = entityRoot;
    }

    /**
     * EntitiesAlias es la una lista de entidades (tablas, vistas) que tienen
     * asignado un alias, por la cual serán referenciados en la sentencia sql
     *
     * @return lista separada con coma de entidades con sus alias
     */
    public final String getEntitiesAlias() {
        return entitiesAlias;
    }

    /**
     * Asigna la lista de entidades <br>
     * ej. item a, vendedor b
     *
     * @param entitiesAlias lista de entidades con sus alias.
     */
    public final void setEntitiesAlias(String entitiesAlias) {
        this.entitiesAlias = entitiesAlias;
    }

    /**
     * Devuelve el documento (plantilla) del reporte.
     *
     * @return documento del reporte.
     */
    public final String getDocument() {
        return document;
    }

    /**
     * Asigna el documento (plantilla) del reporte.
     *
     * @param document documento del reporte.
     */
    public final void setDocument(String document) {
        this.document = document;
    }

    /**
     * Devuelve la condición de filtros de la sentencia sql.
     *
     * @return condición where.
     */
    public final IDataExpression getWhereFilter() {
        return whereFilter;
    }

    /**
     * Setea la condición where de la sentencia sql.
     *
     * @param whereFilter condición where.
     */
    public void setWhereFilter(IDataExpression whereFilter) {
        this.whereFilter = whereFilter;
    }

    /**
     * Devuelve lista de campos del group by si lo tuviere
     *
     * @return lista de campos del group by
     */
    public final String getGroupBy() {
        return groupBy;
    }

    /**
     * Asigna la expresión group by para la sentencia sql.
     *
     * @param groupBy expresión group by.
     */
    public final void setGroupBy(String groupBy) {
        this.groupBy = groupBy;
    }

    /**
     * Devuelve la expresión order by asignada
     *
     * @return expresión order by
     */
    public final String getOrderBy() {
        return orderBy;
    }

    /**
     * Asigna la expresión order by
     *
     * @param orderBy expresión order by.
     */
    public final void setOrderBy(String orderBy) {
        this.orderBy = orderBy;
    }


    /**
     * Devuelve el nro de reporte generado.
     *
     * @return nro de reporte.
     */
    public final Integer getReportNumber() {
        return reportNumber;
    }

    /**
     * Devuelve la sentencia generada, previamente debio ejecutarse el metodo
     * createSqlSentence().
     *
     * @return sentencia sql
     */
    public String getSqlSentence() {
        return sqlSentence;
    }

    /**
     * Asigna la propiedad sqlSentence
     *
     * @param sqlSentence sentencia sql.
     */
    protected void setSqlSentence(String sqlSentence) {
        this.sqlSentence = sqlSentence;
    }
    
    /**
     * Devuelve los parámetros para el reporte JasperReports. Debe implementarse
     * en las clases derivadas.
     *
     * @return parámetros del reporte.
     */
    public Map<String, Object> getJasperParams() {
        throw new UnsupportedOperationException("Debe implementar el metodo getJasperParams " + getClass().getName());
    }
    
    /**
     * Acomoda los valores previo a ejecutar el metodo sqlSentenciaCreate()
     */
    protected void setProperties() {
        columnsGroup1 = nvl(columnsGroup1, "").trim();
        if (columnsGroup1.endsWith(",")) {
            columnsGroup1 = left(columnsGroup1, columnsGroup1.length() - 1);
        }
        columnsGroup2 = nvl(columnsGroup2, "").trim();
        if (columnsGroup2.endsWith(",")) {
            columnsGroup2 = left(columnsGroup2, columnsGroup2.length() - 1);
        }
        columnsGroup3 = nvl(columnsGroup3, "").trim();
        if (columnsGroup3.endsWith(",")) {
            columnsGroup3 = left(columnsGroup3, columnsGroup3.length() - 1);
        }
        columns = nvl(columns, "").trim();
        if (columns.endsWith(",")) {
            columns = left(columns, columns.length() - 1);
        }
        groupBy = nvl(groupBy, "");
        orderBy = nvl(orderBy, "");
    }

    /**
     * Punto de extensión ejecutado antes de construir la sentencia de consulta.
     */
    protected void beforeCreateSentence(){
        // Implementar en clases heredadas
    }
    
    /**
     * Genera la sentencia sql a partir de los parámetros asignados
     * (columnsGroup1, columnsGroup2, columns, entityRoot, entitiesToJoin,
     * entitiesAlias, whereFilter, orderBy, groupBy), el valor resultante asigna
     * en el atributo sqlSentence y en el objeto query que luego será utilizado
     * en sqlSentenceExecute.
     */
    public void createSqlSentence() {
        beforeCreateSentence();
        setProperties();

        String select = iif(!isNullorEmpty(columnsGroup1), columnsGroup1 + "," , "")
                + iif(!isNullorEmpty(columnsGroup2), columnsGroup2 + ",", "")
                + iif(!isNullorEmpty(columnsGroup3), columnsGroup3 + ",", "")
                + iif(!isNullorEmpty(columns),  columns, "");
        
        select = select.trim();
        if (select.endsWith(",")){
            select = select.substring(0, select.length()-1);
        }

        EntitiesToRelation entityListRelations = new EntitiesToRelation();
        String sentenceSearch = select + " " + whereFilter.getSentence() + " " + orderBy;
        String entityExpr = entityListRelations.get(entityRoot, entitiesToJoin,
                entitiesAlias, sentenceSearch);

        query = dataLink.newDataNativeQuery();
        query.setApplyDBFilter(false);
        query.select(select)
                .from(entityExpr)
                .where(whereFilter)
                .groupBy(groupBy)
                .orderBy(orderBy);

        sqlSentence = query.createQuerySentence();
        LOGGER.debug(sqlSentence);
        afterCreateSentence();
    }
    
    /**
     * Punto de extensión ejecutado después de construir la sentencia de consulta.
     */
    protected void afterCreateSentence(){
        // Implementar en clases heredadas.
    }

    /**
     * Genera la sentencia sql a partir de los parámetros asignados
     * (columnsGroup1, columnsGroup2, columns, entityRoot, entitiesToJoin,
     * entitiesAlias, whereFilter, orderBy, groupBy), el valor resultante asigna
     * en el atributo sqlSentence y en el objeto query que luego será utilizado
     * en executeSqlSentence.
     *
     * @return instancia de un objeto IDataNativeQuery
     */
    public IDataNativeQuery createDataNativeQuery() {
        IDataNativeQuery queryResult;
        setProperties();
        String select = iif(!isNullorEmpty(columnsGroup1), columnsGroup1 + ",", "")
                + iif(!isNullorEmpty(columnsGroup2), columnsGroup2 + ",", "")
                + iif(!isNullorEmpty(columnsGroup3), columnsGroup3 + ",", "")
                + iif(!isNullorEmpty(columns), columns, "");

        EntitiesToRelation entityListRelations = new EntitiesToRelation();
        String sentenceSearch = select + " " + whereFilter.getSentence() + " " + orderBy;
        String entityExpr = entityListRelations.get(entityRoot, entitiesToJoin,
                entitiesAlias, sentenceSearch);

        queryResult = dataLink.newDataNativeQuery();
        queryResult.setApplyDBFilter(false);        
        queryResult.select(select)
                .from(entityExpr)
                .where(whereFilter)
                .groupBy(groupBy)
                .orderBy(orderBy);

        queryResult.createQuerySentence();
        LOGGER.debug(queryResult.getQuerySentence());
        return queryResult;
    }


    /**
     * Punto de extensión ejecutado antes de ejecutar la sentencia SQL.
     */
    protected void beforeExecuteSqlSentence(){
        // Implementar en clases heredadas
    }
    
    /**
     * Ejecuta la sentencia sql generada previamente en el metodo
     * createSqlSentence.
     *
     * @return el resultado de la ejecución de la sentencia sql.
     * @throws Exception si falla la ejecución de la consulta.
     */
    public List<IDataQueryModel> executeSqlSentence() throws Exception {
        beforeExecuteSqlSentence(); 
        List<IDataQueryModel> result = query.execQuery();
        result = afterExecuteSqlSentence(result);
        return result;
    }
    
    /**
     * Punto de extensión ejecutado después de ejecutar la sentencia SQL, que
     * permite transformar el resultado.
     *
     * @param result resultado de la consulta.
     * @return resultado (posiblemente transformado).
     */
    protected List<IDataQueryModel> afterExecuteSqlSentence(List<IDataQueryModel> result){
        return result;
    }
    

    /**
     * Se encarga de generar la lista de entidades de donde se buscarán extraer
     * la información deseada.
     */
    class EntitiesToRelation {

        String entityList = "";
        String track = "";

        private String get(String mainEntity, String entities,
                String entityAlias, String sentence) {
            this.entityList = entities;
            return get(mainEntity, entityAlias, sentence, 0, "");

        }

        private String get(String mainEntity, String entityAlias, String sentence,
                int level, String processed) {
            if (level == 0) {
                track = "";
            }
            if (level == 10) {
                return entityList;
            }
            if (isNullorEmpty(processed)) {
                processed = "";
            }
            mainEntity = mainEntity.toLowerCase().trim();
            sentence = sentence.toLowerCase();
            track += mainEntity + ",";
            if (!isNullorEmpty(entityAlias)) {
                // Generar expresiones separadas por coma
                List<String> tokenList = convertToList(entityAlias, ",");
                for (String token : tokenList) {
                    // Determinar valor de la entidad y del alias
                    String entity = left(token, token.indexOf(' ')).toLowerCase().trim();
                    String alias = substring(token, token.indexOf(' ') + 1).toLowerCase().trim();
                    // Ver si existe el alias en la expresion de sentencia
                    if (inString(",( ", alias, ".", sentence)) {
                        // Agregar a la lista de entidades si no se encuentra ya
                        if (!inString(",( ", entity, "., *)", this.entityList)) {
                            this.entityList
                                    += iif(!this.entityList.isEmpty(), ", ", "") + entity + " " + alias;
                        }
                    }
                }
            }
            if (level == 0 && isNullorEmpty(entityList)) {
                entityList = mainEntity;
            }
            try {
                // Buscar las relaciones 
                EntitiesRelation entityRela = new EntitiesRelation();
                List<IDataQueryModel> data;
                if (level > 0) {
                    data = entityRela.get(mainEntity, "*-1");
                } else {
                    data = entityRela.get(mainEntity, "");
                }
                String entity;
                // Procesar primero el nivel actual
                for (IDataQueryModel row : data) {
                    entity = ((String) row.getColumn("entity")).toLowerCase().trim();
                    String xml = "<TABLA>" + entity + "</TABLA>";
                    // Determinar si ya fue procesado anteriormente
                    if (findString(entity + ",", track) >= 0 || (occurs(xml, processed) > 0)) {
                        continue;
                    }
                    // Si no fue procesado antes (no esta en entityList ni en processed)
                    if (inString(",( ", entity, ".", sentence)) {
                        if (!inString(", ", entity, ", *)", entityList)
                                && occurs(xml, processed) == 0) {
                            entityList += "," + entity;
                        }
                    }
                }
                boolean recorrer;
                boolean incluirEntity;
                for (IDataQueryModel row : data) {
                    entity = ((String) row.getColumn("entity")).toLowerCase().trim();
                    incluirEntity = true;
                    recorrer = true;
                    String xml = "<TABLA>" + entity + "</TABLA>";
                    // Determinar si ya fue procesado anteriormente
                    if (findString(entity + ",", track) >= 0 || (occurs(xml, processed) > 0)) {
                        recorrer = false;
                    }
                    // Si no fue procesado antes (no esta en entityList ni en processed)
                    if (inString(",( ", entity, ".", sentence)) {
                        if (!inString(", ", entity, ", *)", entityList)
                                && occurs(xml, processed) == 0) {
                            incluirEntity = false;
                        }
                    }
                    int lenLista = entityList.length();
                    // Si es una relacion a si misma o ya se proceso esta entidad
                    if (!mainEntity.equals(entity) && recorrer) {
                        this.get(entity, "", sentence, level + 1, processed + xml);
                    }
                    // Si existe una referencia a una tabla asociada y no sido incluido la tabla actual
                    if (lenLista != entityList.length() && incluirEntity) {
                        if (!inString(", ", entity, ", *", entityList)) {
                            entityList = left(entityList, lenLista) + ", " + entity + "," + substr(entityList, lenLista + 1);
                        }
                    }
                }
            } catch (Exception exp) {
                ErrorManager.showError(exp, LOGGER);
            }
            return entityList;
        }
    }

    /**
     * Se encarga de generar la instrucción que relaciona las entidades para
     * formar la sentencia sql completa.
     */
    class EntitiesRelation {

        List<IDataQueryModel> get(String entity, String relationType) throws Exception {
            Map<String, Object> params = new HashMap();
            params.put("entity", entity);
            List<IDataQueryModel> result = new ArrayList();
            if (isNullorEmpty(relationType) || "*-1".equals(relationType)) {
                String select1;
                select1 = "select entityPK as entity,"
                        + " fieldsPK as expr1,"
                        + " fieldsFK as expr2 "
                        + " from AppTablesRelation "
                        + " where entityFK = :entity"
                        + " and included = true";
                List list = 
                        getDataLink().getDao().findListByQuery(null,select1, params);
                result.addAll(DataQueryModel.convertToDataQueryModel(list, "entity, expr1, expr2", null));
            } 
            if (isNullorEmpty(relationType) || "1-*".equals(relationType)) {
                String select2;                
                select2 = "select entityFK as entity,"
                        + " fieldsFK as expr1,"
                        + " fieldsPK as expr2 "
                        + " from AppTablesRelation "
                        + " where entityPK = :entity"
                        + " and included = true";
                List list = 
                        getDataLink().getDao().findListByQuery(null,select2, params);
                result.addAll(DataQueryModel.convertToDataQueryModel(list, "entity, expr1, expr2", null));
            }
            return result;
        }
    }
    

    /**
     * Construye la cláusula GROUP BY a partir de las columnas indicadas,
     * excluyendo las que contienen funciones de agregación.
     *
     * @param columns columnas separadas por coma.
     * @return lista de campos (separados por coma) apta para la cláusula GROUP BY,
     * excluyendo las columnas con funciones de agregación.
     */
    public final String createGroupBy(String columns) {
        List<String> campos = stringToList(columns);
        String[] groupFunction = {"sum(", "count(", "max(", "min(", "avg("};
        String fieldsGroupBy = "";
        boolean existGroupFunction;
        for (String campo : campos) {
            existGroupFunction = false;
            for (String element : groupFunction) {
                if (campo.toLowerCase().contains(element)) {
                    existGroupFunction = true;
                    break;
                }
            }
            if (!existGroupFunction && !campo.contains("0.00000") && !"".equals(campo)) {
                if (campo.toLowerCase().contains(" as ")) {
                    fieldsGroupBy = fieldsGroupBy + ("".equals(fieldsGroupBy) ? "" : ",") + substring(campo, 0, campo.toLowerCase().indexOf(" as "));
                } else {
                    fieldsGroupBy = fieldsGroupBy + ("".equals(fieldsGroupBy) ? "" : ",") + campo;
                }
            }
        }
        return fieldsGroupBy;
    }

    /**
     * Busca el valor de una preferencia por su clave de forma insensible a
     * mayúsculas y minúsculas, consultando primero {@code preference1} y, si no
     * figura o su valor es {@code null}, {@code preference2}.
     *
     * @param key clave de la preferencia a buscar.
     * @return valor asociado a la clave, o {@code null} si la clave es nula o
     * vacía, los mapas son nulos o no existe un valor no nulo.
     */
    public Object getPreference(String key) {
        if (key == null) {
            return null;
        }
        String lookupKey = key.trim();
        if (lookupKey.isEmpty()) {
            return null;
        }
        Object value = findInPreferenceMap(preference1, lookupKey);
        if (value != null) {
            return value;
        }
        return findInPreferenceMap(preference2, lookupKey);
    }

    /**
     * Devuelve el valor de una preferencia convertido a {@link String}.
     *
     * @param key clave de la preferencia (insensible a mayúsculas/minúsculas).
     * @param defaultValue valor por omisión cuando la preferencia no existe o es {@code null}.
     * @return representación textual del valor o {@code defaultValue} si es {@code null}.
     */
    public String getStringPreference(String key, String defaultValue) {
        Object value = getPreference(key);
        return value != null ? value.toString() : defaultValue;
    }

    /**
     * Devuelve el valor de una preferencia interpretado como {@code boolean}.
     * <p>
     * Convierte instancias de {@link Boolean}, {@link Number} (distinto de cero
     * como {@code true}, cero como {@code false}) y representaciones textuales
     * insensibles a mayúsculas/minúsculas ({@code "true"}, {@code "1"},
     * {@code "s"}, {@code "si"}, {@code "sí"}, {@code "t"}, {@code "y"},
     * {@code "yes"} como {@code true}; {@code "false"}, {@code "0"},
     * {@code "n"}, {@code "no"}, {@code "f"} como {@code false}).
     * </p>
     *
     * @param key clave de la preferencia (insensible a mayúsculas/minúsculas).
     * @param defaultValue valor por omisión si es nulo, vacío o no reconocido.
     * @return valor booleano resultante o {@code defaultValue}.
     */
    public boolean getBooleanPreference(String key, boolean defaultValue) {
        Object value = getPreference(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean boolValue) {
            return boolValue;
        }
        if (value instanceof BigDecimal decimalValue) {
            return decimalValue.compareTo(BigDecimal.ZERO) != 0;
        }
        if (value instanceof BigInteger bigIntValue) {
            return !bigIntValue.equals(BigInteger.ZERO);
        }
        if (value instanceof Byte || value instanceof Short
                || value instanceof Integer || value instanceof Long) {
            return ((Number) value).longValue() != 0L;
        }
        if (value instanceof Number numberValue) {
            double dbl = numberValue.doubleValue();
            return Double.isNaN(dbl) ? defaultValue : dbl != 0.0d;
        }
        String text = value.toString().trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            return defaultValue;
        }
        return switch (text) {
            case "true", "1", "s", "si", "sí", "t", "y", "yes" -> true;
            case "false", "0", "n", "no", "f" -> false;
            default -> defaultValue;
        };
    }

    /**
     * Devuelve el valor de una preferencia convertido a {@code int}.
     * <p>
     * Acepta instancias de {@link Number} enteras dentro del rango de
     * {@code int} y cadenas numéricas enteras (o decimales con parte
     * fraccionaria cero). Si el valor es nulo, vacío, fuera de rango o no
     * parseable, devuelve {@code defaultValue}.
     * </p>
     *
     * @param key clave de la preferencia (insensible a mayúsculas/minúsculas).
     * @param defaultValue valor por omisión cuando no es convertible.
     * @return entero resultante o {@code defaultValue}.
     */
    public int getIntPreference(String key, int defaultValue) {
        Object value = getPreference(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Integer intValue) {
            return intValue;
        }
        if (value instanceof Short || value instanceof Byte) {
            return ((Number) value).intValue();
        }
        if (value instanceof Long longValue) {
            return (longValue >= Integer.MIN_VALUE && longValue <= Integer.MAX_VALUE)
                    ? longValue.intValue()
                    : defaultValue;
        }
        if (value instanceof BigInteger bigIntValue) {
            try {
                return bigIntValue.intValueExact();
            } catch (ArithmeticException ex) {
                return defaultValue;
            }
        }
        if (value instanceof BigDecimal decimalValue) {
            try {
                return decimalValue.intValueExact();
            } catch (ArithmeticException ex) {
                return defaultValue;
            }
        }
        if (value instanceof Number numberValue) {
            try {
                return new BigDecimal(numberValue.toString()).intValueExact();
            } catch (NumberFormatException | ArithmeticException ex) {
                return defaultValue;
            }
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            try {
                return new BigDecimal(text).intValueExact();
            } catch (NumberFormatException | ArithmeticException ex2) {
                return defaultValue;
            }
        }
    }

    /**
     * Devuelve el valor de una preferencia convertido a {@code long}.
     * <p>
     * Acepta instancias de {@link Number} enteras dentro del rango de
     * {@code long} y cadenas numéricas enteras (o decimales con parte
     * fraccionaria cero). Si el valor es nulo, vacío, fuera de rango o no
     * parseable, devuelve {@code defaultValue}.
     * </p>
     *
     * @param key clave de la preferencia (insensible a mayúsculas/minúsculas).
     * @param defaultValue valor por omisión cuando no es convertible.
     * @return entero largo resultante o {@code defaultValue}.
     */
    public long getLongPreference(String key, long defaultValue) {
        Object value = getPreference(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Long longValue) {
            return longValue;
        }
        if (value instanceof Integer || value instanceof Short || value instanceof Byte) {
            return ((Number) value).longValue();
        }
        if (value instanceof BigInteger bigIntValue) {
            try {
                return bigIntValue.longValueExact();
            } catch (ArithmeticException ex) {
                return defaultValue;
            }
        }
        if (value instanceof BigDecimal decimalValue) {
            try {
                return decimalValue.longValueExact();
            } catch (ArithmeticException ex) {
                return defaultValue;
            }
        }
        if (value instanceof Number numberValue) {
            try {
                return new BigDecimal(numberValue.toString()).longValueExact();
            } catch (NumberFormatException | ArithmeticException ex) {
                return defaultValue;
            }
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            try {
                return new BigDecimal(text).longValueExact();
            } catch (NumberFormatException | ArithmeticException ex2) {
                return defaultValue;
            }
        }
    }

    /**
     * Devuelve el valor de una preferencia convertido a {@link BigDecimal}.
     * <p>
     * Convierte {@link BigDecimal}, {@link BigInteger}, tipos enteros y demás
     * {@link Number} a través de su representación textual para evitar
     * artefactos binarios de punto flotante, así como cadenas numéricas con
     * recorte de espacios. Si el valor es nulo, vacío o inválido, devuelve
     * {@code defaultValue}.
     * </p>
     *
     * @param key clave de la preferencia (insensible a mayúsculas/minúsculas).
     * @param defaultValue valor por omisión cuando no es convertible.
     * @return decimal resultante o {@code defaultValue}.
     */
    public BigDecimal getDecimalPreference(String key, BigDecimal defaultValue) {
        Object value = getPreference(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof BigDecimal decimalValue) {
            return decimalValue;
        }
        if (value instanceof BigInteger bigIntValue) {
            return new BigDecimal(bigIntValue);
        }
        if (value instanceof Long || value instanceof Integer
                || value instanceof Short || value instanceof Byte) {
            return BigDecimal.valueOf(((Number) value).longValue());
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return defaultValue;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    /**
     * Devuelve el valor de una preferencia convertido a {@link LocalDateTime}.
     * <p>
     * Soporta {@link LocalDateTime}, {@link LocalDate} (al inicio del día),
     * {@link Timestamp}, {@link java.sql.Date} (al inicio del día),
     * {@link OffsetDateTime}, {@link ZonedDateTime}, {@link Instant},
     * {@link Date} (en la zona horaria del sistema) y cadenas en formato
     * ISO-8601 ({@code yyyy-MM-dd} o {@code yyyy-MM-ddTHH:mm:ss}). Si el valor
     * es nulo, vacío o inválido, devuelve {@code defaultValue}.
     * </p>
     *
     * @param key clave de la preferencia (insensible a mayúsculas/minúsculas).
     * @param defaultValue valor por omisión si es nulo, vacío o inválido.
     * @return fecha y hora convertida o {@code defaultValue}.
     */
    public LocalDateTime getDateTimePreference(String key, LocalDateTime defaultValue) {
        Object value = getPreference(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof LocalDate localDate) {
            return localDate.atStartOfDay();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate().atStartOfDay();
        }
        if (value instanceof OffsetDateTime offsetDateTime) {
            return offsetDateTime.toLocalDateTime();
        }
        if (value instanceof ZonedDateTime zonedDateTime) {
            return zonedDateTime.toLocalDateTime();
        }
        if (value instanceof Instant instant) {
            return instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        if (value instanceof Date utilDate) {
            return Instant.ofEpochMilli(utilDate.getTime())
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
        }
        if (value instanceof CharSequence charSeq) {
            String text = charSeq.toString().trim();
            if (text.isEmpty()) {
                return defaultValue;
            }
            return parseIsoDateTime(text, defaultValue);
        }
        return defaultValue;
    }

    /**
     * Normaliza una expresión {@code ORDER BY} eliminando espacios sobrantes y
     * comas iniciales, finales o repetidas a nivel superior, devolviendo
     * {@code defaultOrderBy} cuando el resultado queda nulo o vacío.
     *
     * @param rawOrderBy expresión cruda de ordenamiento (puede ser {@code null}).
     * @param defaultOrderBy expresión por omisión cuando {@code rawOrderBy} no
     * contiene ningún segmento válido.
     * @return expresión {@code ORDER BY} normalizada o {@code defaultOrderBy}.
     */
    public static String normalizeOrderBy(String rawOrderBy, String defaultOrderBy) {
        if (rawOrderBy == null) {
            return defaultOrderBy;
        }
        String trimmed = rawOrderBy.trim();
        if (trimmed.isEmpty()) {
            return defaultOrderBy;
        }
        List<String> segments = new ArrayList<>();
        int depth = 0;
        boolean inSingleQuote = false;
        int start = 0;
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (ch == '\'') {
                inSingleQuote = !inSingleQuote;
            } else if (!inSingleQuote) {
                if (ch == '(') {
                    depth++;
                } else if (ch == ')' && depth > 0) {
                    depth--;
                } else if (ch == ',' && depth == 0) {
                    String segment = trimmed.substring(start, i).trim();
                    if (!segment.isEmpty()) {
                        segments.add(segment);
                    }
                    start = i + 1;
                }
            }
        }
        String lastSegment = trimmed.substring(start).trim();
        if (!lastSegment.isEmpty()) {
            segments.add(lastSegment);
        }
        if (segments.isEmpty()) {
            return defaultOrderBy;
        }
        return String.join(", ", segments);
    }

    /**
     * Construye una fila {@link IDataQueryModel} ({@link DataQueryModel}) con
     * copias defensivas de los nombres de columna y de los valores posicionales,
     * permitiendo acceso y modificación tanto por nombre (insensible a
     * mayúsculas/minúsculas) como por índice.
     * <p>
     * Si se pasa {@code (Object[]) null} como {@code values}, se rechaza con
     * {@link IllegalArgumentException}; para una fila de una única columna cuyo
     * valor es nulo debe pasarse {@code (Object) null}.
     * </p>
     *
     * @param columnNames arreglo no nulo de nombres de columna (ningún nombre
     * puede ser nulo ni vacío).
     * @param values arreglo no nulo de valores alineados por posición con
     * {@code columnNames}.
     * @return nueva instancia de {@link IDataQueryModel} lista para consulta o
     * edición.
     * @throws IllegalArgumentException si {@code columnNames} o {@code values}
     * es nulo, si algún nombre de columna es nulo o vacío, o si las longitudes
     * de {@code columnNames} y {@code values} no coinciden.
     */
    public static IDataQueryModel newQueryModelRow(String[] columnNames, Object... values) {
        if (columnNames == null) {
            throw new IllegalArgumentException("columnNames no puede ser nulo");
        }
        if (values == null) {
            throw new IllegalArgumentException(
                    "values no puede ser nulo; para una columna única con valor nulo use (Object) null");
        }
        if (columnNames.length != values.length) {
            throw new IllegalArgumentException(
                    "La cantidad de columnas (" + columnNames.length
                    + ") no coincide con la cantidad de valores (" + values.length + ")");
        }
        String[] columnsCopy = new String[columnNames.length];
        for (int i = 0; i < columnNames.length; i++) {
            String col = columnNames[i];
            if (col == null || col.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El nombre de columna en la posición " + i + " no puede ser nulo ni vacío");
            }
            columnsCopy[i] = col.trim();
        }
        Object[] rowCopy = Arrays.copyOf(values, values.length, Object[].class);
        DataQueryModel model = new DataQueryModel();
        model.setColumnList(columnsCopy);
        model.setRow(rowCopy);
        return model;
    }

    private static Object findInPreferenceMap(Map<String, Object> map, String key) {
        if (map == null || map.isEmpty()) {
            return null;
        }
        Object direct = map.get(key);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String entryKey = entry.getKey();
            if (entryKey != null && entryKey.equalsIgnoreCase(key) && entry.getValue() != null) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static LocalDateTime parseIsoDateTime(String text, LocalDateTime defaultValue) {
        try {
            if (text.length() == 10) {
                return LocalDate.parse(text).atStartOfDay();
            }
            String candidate = (text.length() > 10 && text.charAt(10) == ' ')
                    ? text.substring(0, 10) + 'T' + text.substring(11)
                    : text;
            try {
                return LocalDateTime.parse(candidate);
            } catch (DateTimeParseException ex) {
                return OffsetDateTime.parse(candidate).toLocalDateTime();
            }
        } catch (DateTimeParseException ex) {
            return defaultValue;
        }
    }

}
