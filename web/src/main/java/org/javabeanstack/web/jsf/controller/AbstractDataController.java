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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.javabeanstack.data.IDataNativeQuery;
import org.javabeanstack.data.IDataQueryModel;

import org.primefaces.event.SelectEvent;

import org.javabeanstack.datactrl.AbstractDataObject;
import org.javabeanstack.web.util.FacesContextUtil;

import org.javabeanstack.data.IDataRow;
import org.javabeanstack.data.IDataSet;
import org.javabeanstack.datactrl.IDataObject;
import org.javabeanstack.datactrl.uicomponents.IDatatable;
import org.javabeanstack.security.model.IUserSession;
import org.javabeanstack.util.Fn;
import org.javabeanstack.util.IRegionalFormat;
import org.javabeanstack.error.IErrorInfo;
import org.javabeanstack.events.IAppSystemEvents;
import org.javabeanstack.util.Strings;
import org.javabeanstack.xml.IXmlDom;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.javabeanstack.events.ICtrlEvents;
import org.javabeanstack.model.IAppObjectAuth;
import org.javabeanstack.web.util.AppResourceSearcher;

/**
 * Controller para los ABMs de las tablas o vistas, hereda funcionalidades de
 * AbstractDataObject
 *
 * @author Jorge Enciso
 * @param <T>
 */
public abstract class AbstractDataController<T extends IDataRow> extends AbstractDataObject<T> {
    private static final Logger LOGGER = LogManager.getLogger(AbstractDataController.class);

    /**
     * Nombre del parámetro que lleva el texto del autocompletado, tal como lo
     * escribió el usuario, a los campos de búsqueda con un operador distinto de
     * "like".
     */
    public static final String COMPLETE_TEXT_PARAM = "jbsCompleteText";

    /**
     * Nombre del parámetro que lleva el patrón del autocompletado a los campos
     * de búsqueda con operador "like": el texto recortado, en minúsculas, con
     * los comodines escapados y entre %.
     */
    public static final String COMPLETE_TEXT_LIKE_PARAM = "jbsCompleteTextLike";

    /**
     * Carácter de escape de los comodines en el patrón del "like". Se evita la
     * barra invertida, que cada capa (Java, JPQL, SQL Server, PostgreSQL)
     * interpreta a su manera.
     */
    private static final char LIKE_ESCAPE = '!';

    /**
     * Aviso de operación no autorizada, al empezarla ({@link #doAction(String)})
     * o al grabarla ({@link #isUpdateAuthorized()}).
     */
    private static final String NOT_AUTHORIZED_MESSAGE = "No esta autorizado para realizar esta operación";
    
    /**
     * Lista de registros de la selección de datos en un proceso que trae los
     * datos por bloque (pagina a pagina)
     */
    private LazyDataRows<T> lazyDataRows;

    private Boolean noLazyRowsLoad = false;
    /**
     * Guarda los registros seleccionados en el UIDataTable o grilla de datos
     */
    private T[] rowsSelected;
    /**
     * Se asigna cuando se selecciona un registro en la grilla de datos
     */
    private T rowSelected;
    /**
     * Registros resultante de la aplicación de un proceso de filtrado
     */
    private List<T> rowsFiltered;
    /**
     * El contexto del servet jsf
     */
    private FacesContextUtil facesCtx = new FacesContextUtil();
    /**
     * identificador del registro de la tabla normalmente se pasa desde otro
     * proceso para realizar una operación sobre el mismo
     */
    private Object id;
    /**
     * Operación a ejecutar, (agregar, modificar, borrar, consultar etc)
     */
    private String action = "";
    /**
     * Operación cuyo permiso autorizó {@link #doAction(String)} para la acción
     * en curso, y la acción para la que vale
     * ({@link #setAuthorizedOperation(String)}).
     */
    private String authorizedOperation;
    private String authorizedOperationAction;

    private ICtrlEvents ctrlEvents = new CtrlEventLocal(this);

    private String xmlResourcePath = "";

    private IXmlDom<Document, Element> xmlResource;

    /**
     * Lista de campos de busquedas los cuales serán parte del filtro en el
     * metodo onCompleteText
     */
    private final Map<String, String> completeTextSearchFields = new TreeMap(String.CASE_INSENSITIVE_ORDER);

    /**
     * Constructor por defecto.
     */
    public AbstractDataController() {
    }

    /**
     * Crea el controlador para la entidad indicada.
     *
     * @param type clase de la entidad.
     */
    public AbstractDataController(Class<T> type) {
        this.setType(type);
    }

    protected abstract AppResourceSearcher getAppResource();

    public abstract IDatatable getDataTable();

    public abstract void configDataTables();

    public abstract void configDataTables(IDatatable dataTable, String nodeName);
    
    protected abstract IAppSystemEvents getAppSysEvents();

    /**
     * Devuelve la ruta del recurso XML de configuración de la pantalla.
     *
     * @return ruta del recurso XML.
     */
    public String getXmlResourcePath() {
        return xmlResourcePath;
    }

    /**
     * Asigna la ruta del recurso XML de configuración de la pantalla.
     *
     * @param xmlResourcePath ruta del recurso XML.
     */
    public void setXmlResourcePath(String xmlResourcePath) {
        this.xmlResourcePath = xmlResourcePath;
    }

    /**
     * Devuelve el nivel de autorización del usuario para la acción indicada.
     *
     * @param action acción a evaluar.
     * @return nivel de autorización.
     */
    public Integer checkAuthorization(String action) {
        return IAppObjectAuth.ALLOWED;
    }

    /**
     * Devuelve el recurso XML de configuración de la pantalla ya procesado.
     *
     * @return documento XML de la pantalla.
     */
    public IXmlDom<Document, Element> getXmlResource() {
        if (xmlResource == null) {
            xmlResource = getAppResource().getXmlDom(xmlResourcePath, "XML", null);
        }
        return xmlResource;
    }

    /**
     * Asigna el contexto para resolver el recurso XML de la pantalla.
     *
     * @param context contexto (entidad) de la pantalla.
     */
    public void setXmlResource(T context) {
        //Leer de la tabla AppResourceSearcher o de un xml
        xmlResource = getAppResource().getXmlDom(xmlResourcePath, "XML", null);
    }

    /**
     * Devuelve el manejador de eventos del controlador.
     *
     * @return manejador de eventos.
     */
    public ICtrlEvents getEvents() {
        return ctrlEvents;
    }

    /**
     * Devuelve el manejador de eventos del controlador.
     *
     * @return manejador de eventos.
     */
    public ICtrlEvents getCtrlEvents() {
        return ctrlEvents;
    }

    /**
     * Asigna el manejador de eventos del controlador.
     *
     * @param ctrlEvents manejador de eventos.
     */
    public void setCtrlEvents(ICtrlEvents ctrlEvents) {
        this.ctrlEvents = ctrlEvents;
    }

    /**
     * Acción a realizar o en ejecución, (agregar, modificar, borrar, consultar
     * etc)
     *
     * @return valor de action (agregar, modificar, borrar, consultar etc)
     */
    public String getAction() {
        return action;
    }

    /**
     * Devuelve la acción a realizar en el registro actual.
     *
     * @return acción a realizar en el registro actual.
     */
    public int getRowAction() {
        if (getRow() == null) {
            return 0;
        }
        return getRow().getAction();
    }

    /**
     * Devuelve el identificador del registro de la tabla normalmente se pasa
     * desde otro proceso para realizar una operación sobre el mismo
     *
     * @return identificador del registro de la tabla
     */
    public Object getId() {
        return id;
    }

    /**
     * Asigna el identificador del registro de la tabla para realizar alguna
     * operación sobre el registro
     *
     * @param id el identificador del registro de la tabla
     */
    public void setId(Object id) {
        this.id = id;
    }

    /**
     * Devuelve la instancia de FacesContext
     *
     * @return la instancia de FacesContext
     */
    public FacesContextUtil getFacesCtx() {
        if (facesCtx == null) {
            facesCtx = new FacesContextUtil();
        }
        return facesCtx;
    }

    /**
     * Indica si se desactiva la carga lazy de filas.
     *
     * @return verdadero si la carga lazy está desactivada.
     */
    public Boolean getNoLazyRowsLoad() {
        return noLazyRowsLoad;
    }

    /**
     * Define si se desactiva la carga lazy de filas.
     *
     * @param noLazyRowsLoad verdadero para desactivar la carga lazy.
     */
    public void setNoLazyRowsLoad(Boolean noLazyRowsLoad) {
        this.noLazyRowsLoad = noLazyRowsLoad;
    }

    /**
     * Devuelve una lista de Registros de la selección de datos en un proceso
     * que trae registros por bloque (pagina a pagina)
     *
     * @return
     */
    public LazyDataRows<T> getLazyDataRows() {
        if (lazyDataRows == null) {
            lazyDataRows = new LazyDataRows(this);
        }
        return lazyDataRows;
    }

    /**
     * Asigna la lista de registros
     *
     * @param lazyDataRows
     */
    public void setLazyDataRows(LazyDataRows<T> lazyDataRows) {
        this.lazyDataRows = lazyDataRows;
    }

    /**
     * Devuelve el registro seleccionado en la grilla que originalmente fue
     * asignado en el metodo onRowSelected()
     *
     * @return registro seleccionado en la grilla.
     */
    public T getRowSelected() {
        return rowSelected;
    }

    /**
     * Asigna en forma manual el atributo rowSelected.
     *
     * @param rowSelected
     */
    public void setRowSelected(T rowSelected) {
        try {
            if (rowSelected == null) {
                this.rowSelected = null;
            } else {
                this.rowSelected = (T) rowSelected;
            }
        } catch (Exception ex) {
            getFacesCtx().showError(ex, LOGGER);
        }
    }

    /**
     * Devuelve los registros seleccionados en la grilla
     *
     * @return registros seleccionados en la grilla.
     */
    public T[] getRowsSelected() {
        return rowsSelected;
    }

    /**
     * Asigna manualmente los registros seleccionados
     *
     * @param rowsSelected
     */
    public void setRowsSelected(T[] rowsSelected) {
        this.rowsSelected = rowsSelected;
    }

    /**
     * Devuelve los Registros que fuerón objeto de un proceso de filtrado en la
     * grilla
     *
     * @return registros filtrados.
     */
    public List<T> getRowsFiltered() {
        return rowsFiltered;
    }

    /**
     * Asigna la lista de registros filtrados.
     *
     * @param rowsFiltered
     */
    public void setRowsFiltered(List<T> rowsFiltered) {
        this.rowsFiltered = rowsFiltered;
    }

    /**
     * Devuelve la cantidad total de registros
     *
     * @return cantidad total de registros de la sentencia
     */
    public Integer getRowsCount() {
        if (lazyDataRows != null) {
            return lazyDataRows.getRowCount();
        } else if (rowsFiltered == null) {
            return getDataRows().size();
        }
        return rowsFiltered.size();
    }

    /**
     * Devuelve la sesión de usuario actual.
     *
     * @return sesión de usuario.
     */
    public IUserSession getUserSession() {
        return facesCtx.getUserSession();
    }

    /**
     * Devuelve el identificador del usuario actual.
     *
     * @return identificador del usuario.
     */
    public Long getUserId() {
        return facesCtx.getUserId();
    }

    /**
     * Devuelve el nombre del archivo xhtml linkeado a este controller
     *
     * @return archivo xhtml linkeado a este controller
     */
    public String getWebFileName() {
        String uri = ((HttpServletRequest) FacesContext.getCurrentInstance().getExternalContext().getRequest()).getRequestURI();
        int indexat = uri.lastIndexOf("/");
        uri = uri.substring(indexat + 1).toLowerCase();
        return uri;
    }

    /**
     * Devuelve los campos utilizados en la búsqueda de autocompletado.
     *
     * @return mapa de campos de búsqueda.
     */
    public Map<String, String> getCompleteTextSearchFields() {
        return completeTextSearchFields;
    }

    /**
     * Se ejecuta al seleccionar un registro en la grilla
     *
     * @param event
     */
    public void onRowSelect(SelectEvent event) {
        if (ctrlEvents != null) {
            ctrlEvents.onRowSelect(event);
        }
    }

    /**
     * Se ejecuta posterior a la ejecución del filtrado de la grilla
     */
    public void onRowFilter() {
        if (ctrlEvents != null) {
            ctrlEvents.onRowFilter();
        }
    }

    /**
     * Se ejecuta en el evento completetext de algunos controles.
     *
     * @param text valor introducido.
     * @return lista de registros que cumplen la condición del filtro.
     */
    public List<T> onCompleteText(String text) {
        if (ctrlEvents != null) {
            return ctrlEvents.onCompleteText(text);
        }
        return null;
    }

    /**
     * Agrega campos a la lista de busquedas las cuales serán parte del filtro.
     *
     * @param field campo
     */
    public void addCompleteFieldSearch(String field) {
        addCompleteFieldSearch(field, "like");
    }

    /**
     * Agrega campos a la lista de busquedas las cuales serán parte del filtro.
     *
     * @param field campo
     * @param operator operador ("like","=")
     */
    public void addCompleteFieldSearch(String field, String operator) {
        this.completeTextSearchFields.put(field, operator);
    }

    /**
     * Su función es crear el filtro que se utilizado en la selección de datos.
     * El texto del usuario no entra en la sentencia: el filtro lo referencia con
     * los parámetros {@link #COMPLETE_TEXT_LIKE_PARAM} (campos con "like") y
     * {@link #COMPLETE_TEXT_PARAM} (los demás operadores), cuyos valores arma
     * {@link #getCompleteTextParams(String)}. Quien use este filtro fuera de
     * {@link #onCompleteText(String)} tiene que agregar también esos
     * parámetros. El filtro va entre paréntesis para que sus "or" no se
     * mezclen con el "and" de otros filtros (por ejemplo el DBFilter de la
     * empresa).
     *
     * @param text dato introducido (no se usa: viaja en los parámetros; se
     * conserva en la firma por compatibilidad con las clases derivadas).
     * @return filtro que se utilizará en la selección de datos en el where, o
     * vacío si no hay campos de búsqueda.
     */
    protected String getCompleteTextFilter(String text) {
        String filter = "";
        String separador = "";
        for (Map.Entry<String, String> entry : completeTextSearchFields.entrySet()) {
            String operator = entry.getValue().trim();
            if ("like".equalsIgnoreCase(operator)) {
                filter += separador + "LOWER(" + entry.getKey() + ") like :" + COMPLETE_TEXT_LIKE_PARAM
                        + " escape '" + LIKE_ESCAPE + "'";
            } else {
                filter += separador + entry.getKey() + " " + operator + " :" + COMPLETE_TEXT_PARAM;
            }
            separador = " or ";
        }
        if (filter.isEmpty()) {
            return filter;
        }
        return "(" + filter + ")";
    }

    /**
     * Devuelve los valores de los parámetros que usa el filtro de
     * {@link #getCompleteTextFilter(String)}.
     *
     * @param text dato introducido.
     * @return mapa nuevo y modificable con {@link #COMPLETE_TEXT_PARAM} (el
     * texto tal cual) y {@link #COMPLETE_TEXT_LIKE_PARAM} (el patrón del
     * "like").
     */
    protected Map<String, Object> getCompleteTextParams(String text) {
        Map<String, Object> params = new HashMap<>();
        params.put(COMPLETE_TEXT_PARAM, text);
        params.put(COMPLETE_TEXT_LIKE_PARAM, "%" + escapeLike(text.trim().toLowerCase()) + "%");
        return params;
    }

    /**
     * Escapa, con {@link #LIKE_ESCAPE}, los caracteres que el "like" toma como
     * comodines: {@code %}, {@code _}, {@code [} (SQL Server) y el propio
     * carácter de escape.
     *
     * @param value texto a escapar.
     * @return texto que el "like" compara literalmente.
     */
    static String escapeLike(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            if (c == LIKE_ESCAPE || c == '%' || c == '_' || c == '[') {
                result.append(LIKE_ESCAPE);
            }
            result.append(c);
        }
        return result.toString();
    }

    /**
     * Se ejecuta en doAction al iniciar cualquier operación (edición, borrado,
     * altas)
     *
     * @param operation operación ("agregar","modificar","consultar" etc)
     * @param success
     */
    protected void initAction(String operation, boolean success) {
        if (success) {
            if (Fn.inList(operation.toLowerCase(), "1", "agregar")) {
                operation = "insert";
            }
            if (Fn.inList(operation.toLowerCase(), "2", "modificar")) {
                operation = "update";
            }
            if ("consult".equals(operation.toLowerCase())) {
                operation = "view";
            }
            action = operation;
            noLazyRowsLoad = true;
        }
    }

    /**
     * Se ejecuta posterior a presionar sobre un boton de agregar, editar,
     * borrar, consultar y otros.
     *
     * @param operation
     * @return verdadero si se le permite (tiene permiso) realizar la operación
     * deseada
     */
    public boolean doAction(String operation) {
        boolean result = true;
        //Verificar permiso 
        Integer authorization = checkOperationAuthorization(operation);
        if (authorization.equals(IAppObjectAuth.DENIED)) {
            facesCtx.showWarn(NOT_AUTHORIZED_MESSAGE);
            action = "";
            clearAuthorizedOperation();
            return false;
        }
        action = operation;
        // Mensajes ya encolados antes de la acción: si la acción se cancela con
        // un aviso propio, no se agrega el genérico encima.
        int mensajesPrevios = getCantidadMensajes();

        // Si no es agregar nuevo registro refrescar el registro actual
        if (!Fn.inList(operation.toLowerCase(), "insert", "insertcopy"," agregar", "1")) {
            refreshRow();
        }
        switch (operation.toLowerCase()) {
            case "1":
            case "insert":
            case "insertcopy":
            case "agregar":
                result = this.allowAction(IDataRow.AGREGAR);
                if (result) {
                    rowsSelected = null;                    
                    if (operation.equals("insertcopy")){
                        result = insertRowFrom();
                    }
                    else{
                        result = insertRow();                        
                    }
                }
                break;
            case "2":
            case "update":
            case "modificar":
            case "confirm":
            case "anular":
                result = this.allowAction(IDataRow.MODIFICAR);
                break;
            case "3":
            case "delete":
            case "borrar":
                result = this.allowAction(IDataRow.BORRAR);
                break;
            case "consultar":
            case "consult":
            case "view":
            case "read":
                result = this.allowAction(IDataRow.CONSULTAR);
                break;
            case "-5":
            case "imprimir":
            case "print":
                result = this.allowAction(IDataRow.IMPRIMIR);
                break;
        }
        if (getErrorApp() != null) {
            facesCtx.showError("Error", getErrorAppInfo());
            result = false;
            action = "";
        } else if (!result) {
            if (getCantidadMensajes() == mensajesPrevios) {
                facesCtx.showWarn("No es posible realizar esta operación");
            }
            action = "";
        }
        initAction(operation, result);
        // Lo que se autorizó se vuelve a controlar al grabar (isUpdateAuthorized)
        String authorized = toWriteOperation(operation);
        if (result && authorized != null) {
            setAuthorizedOperation(authorized);
        } else {
            clearAuthorizedOperation();
        }
        facesCtx.addCallbackParam("result", result);
        if (result) {
            String refreshUI = Fn.nvl((String) getProperty("AFTERACTION_REFRESH_UICOMPONENT"), "");
            refreshUIComponent(refreshUI);
        }
        return result;
    }

    /**
     * Cantidad de mensajes encolados en el FacesContext del request actual.
     *
     * @return cantidad de mensajes, 0 si no hay FacesContext.
     */
    protected int getCantidadMensajes() {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context == null) {
            return 0;
        }
        return context.getMessageList().size();
    }

    /**
     * Retorna una bandera comunicando a la vista que habilite o desabilite la
     * edición de datos de un control.
     *
     * @param fieldName campo
     * @return verdadero o falso para habilitar o desabilitar un control de
     * datos.
     */
    public boolean allowEditField(String fieldName) {
        if (getRow() == null) {
            return false;
        }
        if (Fn.nvl(fieldName, "").isEmpty()) {
            return false;
        }
        return !(getRow().getAction() != IDataRow.AGREGAR
                && getRow().getAction() != IDataRow.MODIFICAR);
    }

    /**
     * Retorna un label según la acción a realizar
     *
     * @return una etiqueta o label según la acción a realizar.
     */
    public String getActionLabel() {
        if (getAction().equals("confirm")) {
            return "Confirmar";
        }
        if (getAction().equals("delete")) {
            return "Eliminar";
        }
        if (getAction().equals("anular")) {
            return "Anular";
        }
        return "Aceptar";
    }

    /**
     * Busca el valor mas alto de un campo en una tabla dada.
     *
     * @param table nombre de la tabla en la base.
     * @param fieldName nombre del campo.
     * @param filter filtro de busqueda.
     * @param parameters parametros a reemplazar en los filtros.
     * @return el valor más alto del campo de la tabla solicitada.
     */
    public Object getNewValue(String table, String fieldName, String filter, Map<String, Object> parameters) {
        IDataNativeQuery query = getDAO().newDataNativeQuery();
        try {
            List<IDataQueryModel> data
                    = query.select("max(" + fieldName + ") as maximo")
                            .from(table)
                            .where(Fn.nvl(filter, ""), parameters)
                            .execQuery();
            if (!data.isEmpty() && data.get(0) != null) {
                return data.get(0).getColumn("maximo");
            }
        } catch (Exception ex) {
            getFacesCtx().showError(ex, LOGGER);
        }
        return null;
    }

    /**
     * Se deberia ejecutar al cambiar un valor en un control de datos
     *
     * @param fieldname nombre del campo asociado al control.
     */
    public void onChange(String fieldname) {
    }

    /**
     * Se deberia ejecutar al cambiar el foco de un control en el formulario
     *
     * @param fieldname nombre del campo asociado al control.
     */
    public void onBlur(String fieldname) {
    }

    /**
     * Valida el valor del campo indicado del registro actual.
     *
     * @param fieldname nombre del campo.
     * @return verdadero si el valor es válido, falso si no.
     */
    public boolean checkFieldValue(String fieldname) {
        return true;
    }

    /**
     * Refresca el valor de un control asociado a un campo.
     *
     * @param fieldname
     */
    public void refresh(String fieldname) {
    }

    /**
     * Actualiza la base de datos.
     *
     * <p>Antes de grabar vuelve a controlar el permiso de la operación
     * ({@link #isUpdateAuthorized()}); sin el permiso no graba.</p>
     *
     * @return verdadero si tuvo exito o falso si no.
     */
    public boolean update() {
        if (!isUpdateAuthorized()) {
            return false;
        }
        boolean success = super.update(false);
        afterAction(success);
        // Devolver resultado de la grabación        
        return success;
    }

    /**
     * Actualiza la base de datos.
     *
     * <p>Antes de grabar vuelve a controlar el permiso de la operación
     * ({@link #isUpdateAuthorized()}); sin el permiso no graba.</p>
     *
     * @param dataSet
     * @return verdadero si tuvo exito o falso si no.
     */
    @Override
    public boolean update(IDataSet dataSet) {
        if (!isUpdateAuthorized()) {
            return false;
        }
        boolean success = super.update(dataSet);
        afterAction(success);
        // Devolver resultado de la grabación                
        return success;
    }

    /**
     * Controla, al grabar, el permiso de la operación que se graba
     * ({@link #getUpdateOperation()}). {@link #doAction(String)} lo controla
     * al empezar la operación, pero una vista abierta con el permiso puede
     * pedir grabar después de que el administrador se lo quitó: por eso
     * {@link #update()} y {@link #update(IDataSet)} vuelven a preguntarlo en
     * cada grabación, con el mismo método que usó {@code doAction}
     * ({@link #checkOperationAuthorization(String)}).
     *
     * <p>Si se niega, muestra el mismo aviso que {@link #doAction(String)},
     * devuelve {@code result} falso a la vista y no graba. Una clase hija
     * puede sumar condiciones (por ejemplo, el permiso de abrir la opción)
     * sobrescribiéndolo y llamando a este.</p>
     *
     * @return verdadero si el usuario puede grabar la operación o si no hay
     * nada que grabar.
     */
    protected boolean isUpdateAuthorized() {
        String operation = getUpdateOperation();
        if (operation == null
                || !Objects.equals(checkOperationAuthorization(operation), IAppObjectAuth.DENIED)) {
            return true;
        }
        getFacesCtx().showWarn(NOT_AUTHORIZED_MESSAGE);
        getFacesCtx().addCallbackParam("result", false);
        return false;
    }

    /**
     * Operación que se va a grabar, para controlar su permiso: la que
     * autorizó {@link #doAction(String)} para la acción en curso
     * ({@link #setAuthorizedOperation(String)}); si no registró ninguna, la
     * de la acción en curso ({@link #toWriteOperation(String)}); y si la
     * acción está vacía o no escribe (consulta, reversión, impresión), la del
     * estado del registro actual: agregado, modificado o borrado. Solo cuenta
     * el registro del controlador: las filas hijas que viajan en el mismo set
     * se graban con el permiso de la pantalla.
     *
     * @return {@code insert}, {@code update}, {@code delete}, la operación
     * registrada, o nulo si no hay nada que grabar.
     */
    protected String getUpdateOperation() {
        if (authorizedOperation != null && Objects.equals(authorizedOperationAction, action)) {
            return authorizedOperation;
        }
        String operation = toWriteOperation(action);
        if (operation != null) {
            return operation;
        }
        T current = getRow();
        if (current == null) {
            return null;
        }
        switch (current.getAction()) {
            case IDataRow.INSERT:
                return "insert";
            case IDataRow.UPDATE:
                return "update";
            case IDataRow.DELETE:
                return "delete";
            default:
                return null;
        }
    }

    /**
     * Permiso de una operación de {@link #doAction(String)}: lo pide al
     * empezarla y, con la operación registrada, al grabarla
     * ({@link #isUpdateAuthorized()}), así que las dos veces se controla
     * contra el mismo objeto. Por omisión, {@link #checkAuthorization(String)}
     * (la pantalla actual); un controlador que autoriza alguna operación
     * contra otro objeto (por ejemplo, la pantalla principal de un formulario
     * que se incluye en varias) lo sobrescribe para esa operación.
     *
     * @param operation operación o permiso a controlar.
     * @return permitido o negado.
     */
    protected Integer checkOperationAuthorization(String operation) {
        return checkAuthorization(operation);
    }

    /**
     * Registra la operación cuyo permiso autorizó {@link #doAction(String)},
     * para volver a controlarla al grabar. Vale mientras la acción en curso
     * ({@link #getAction()}) sea la de este momento; una grabación con éxito,
     * una reversión o un {@code doAction} nuevo la descartan.
     *
     * <p>{@code doAction} la registra para altas, modificaciones, bajas,
     * {@code confirm}, {@code anular} y {@code cerrar}. Una acción propia
     * (que no termina en el {@code doAction} de esta clase) la registra ella,
     * con el permiso que pidió, o con el de abrir la pantalla (por ejemplo
     * {@code execute}) si no pide otro: si no, al grabar se controla el
     * permiso que sale del estado del registro, que puede no ser el que la
     * acción exige.</p>
     *
     * @param operation operación o permiso autorizado.
     */
    protected void setAuthorizedOperation(String operation) {
        authorizedOperation = operation;
        authorizedOperationAction = action;
    }

    /**
     * Descarta la operación registrada por
     * {@link #setAuthorizedOperation(String)}: la próxima grabación controla
     * la que sale de la acción o del estado del registro.
     */
    protected void clearAuthorizedOperation() {
        authorizedOperation = null;
        authorizedOperationAction = null;
    }

    /**
     * Traduce una acción de {@link #doAction(String)} a la operación que la
     * graba: las altas ({@code 1}, {@code insert}, {@code insertcopy},
     * {@code agregar}) a {@code insert}; las modificaciones ({@code 2},
     * {@code update}, {@code modificar}) a {@code update}; las bajas
     * ({@code 3}, {@code delete}, {@code borrar}) a {@code delete}; y
     * {@code confirm}, {@code anular} y {@code cerrar} quedan con su nombre,
     * que es el permiso que controló {@link #doAction(String)}.
     *
     * @param action acción, sin distinguir mayúsculas.
     * @return la operación, o nulo si la acción está vacía o no escribe.
     */
    protected static String toWriteOperation(String action) {
        String operation = Fn.nvl(action, "").trim().toLowerCase();
        switch (operation) {
            case "1":
            case "insert":
            case "insertcopy":
            case "agregar":
                return "insert";
            case "2":
            case "update":
            case "modificar":
                return "update";
            case "3":
            case "delete":
            case "borrar":
                return "delete";
            case "confirm":
            case "anular":
            case "cerrar":
                return operation;
            default:
                return null;
        }
    }

    /**
     * Revierte cualquier modificación hecha a los datos, los deja como esta en
     * la base.
     *
     * @return verdadero si no exito o falso si no.
     */
    @Override
    public boolean revert() {
        boolean success = super.revert();
        action = "revert";
        clearAuthorizedOperation();
        afterAction(success);
        // Devolver resultado de la reversión
        return success;
    }

    /**
     * Refresca el valor de un control de datos.
     */
    protected void refreshUIComponent() {
        String refreshUIComponent = (String) getProperty("refreshUIComponent");
        if (!Strings.isNullorEmpty(refreshUIComponent)) {
            getFacesCtx().refreshView(refreshUIComponent);
        }
    }

    /**
     * Refresca un control de datos en la vista.
     *
     * @param refreshUIComponent control de datos a refrescar.
     */
    protected void refreshUIComponent(String refreshUIComponent) {
        if (!Strings.isNullorEmpty(refreshUIComponent)) {
            getFacesCtx().refreshView(refreshUIComponent);
        }
    }

    /**
     * Se ejecuta al finalizar toda operación, normalmente al final de Update()
     * o Revert()
     *
     * <p>El aviso de operación exitosa se muestra salvo que la propiedad
     * {@code AFTERACTION_SHOW_MESSAGE} sea falsa: la apaga quien llama a este
     * controller y muestra su propio aviso.</p>
     *
     * @param success verdadero o falso en las operaciones update o revert.
     */
    protected void afterAction(boolean success) {
        if (success) {
            // La operación autorizada terminó: no habilita otra grabación
            clearAuthorizedOperation();
        }
        facesCtx.addCallbackParam("result", success);
        if (getErrorApp() != null) {
            facesCtx.showError("Error", getErrorAppInfo());
        } else if (getRow() != null) {
            Map<String, IErrorInfo> warnings = getRow().getWarnings();
            if (warnings != null && !warnings.isEmpty()) {
                facesCtx.showWarn("Warn", warnings);
            }
            Map<String, IErrorInfo> errors = getRow().getErrors();
            if (errors != null && !errors.isEmpty()) {
                facesCtx.showError("Error", getRow().getErrors());
            }
        }

        // Esto con el fin de que no se ejecute el metodo load del lazydatarows
        // en caso de que se actualize un dataTable
        getFacesCtx().setAttribute("nolazyload", Boolean.TRUE);
        if (success) {
            if (Fn.toLogical(Fn.nvl(getProperty("AFTERACTION_SHOW_MESSAGE"), true))) {
                showActionMessage();
            }
            if (getRow() != null) {
                setRowSelected(getRow());
            }
            //Renderizar componentes
            refreshUIComponent((String) getProperty("AFTERACTION_REFRESH_UICOMPONENT"));
        }

        if (Fn.toLogical(getProperty("AFTERINSERT_INSERT_AGAIN"))) {
            //Para inserción multiples
            if (success && Fn.inList(action, "1", "insert", "agregar")) {
                doAction("insert");
                return;
            }
        }
        if (success && Fn.toLogical(getProperty("AFTERACTION_REFRESH_ROW"))) {
            //Refrescar el registro despues de la grabación
            if (success && Fn.inList(action, "2", "update", "modificar")) {
                refreshRow();
            }
        }
        if (success) {
            action = "";
            if (getRow() != null && getRow().getAction() < 0) {
                getRow().setAction(0);
            }
        }
        noLazyRowsLoad = false;
    }

    /**
     * Muestra el aviso de la operación que terminó con éxito: borrado,
     * cancelación o grabación.
     */
    private void showActionMessage() {
        if (Fn.inList(action, "3", "delete", "borrar")) {
            facesCtx.showWarn("Borrado realizado con exito");
        } else if (action.equals("revert")) {
            facesCtx.showInfo("Operación cancelada");
        } else {
            facesCtx.showInfo("Operación realizada con exito");
        }
    }

    /**
     * Cierra la sesión y devuelve la navegación resultante. El cierre de la
     * sesión HTTP y del pool se hace al terminar el pedido (ver
     * {@link FacesContextUtil#logout()}), porque se llama desde
     * {@code init()} en mitad del render.
     *
     * @return destino de navegación tras el logout.
     */
    public String logout() {
        getAppSysEvents().onLogout();
        return facesCtx.logout();
    }

    /**
     * Se utiliza en el LazyDataRows, en este metodo se implementa en forma
     * personalizada el filtro a utilizar posteriormente en la selección de
     * datos.
     *
     * @param filters nombre de campos y valores.
     * @return filtro personalizado.
     */
    public String onGetFilterString(Map<String, Object> filters) {
        return "";
    }

    /**
     * Permite personalizar en el controlador la condición JPQL de filtrado de
     * una columna individual de la grilla lazy (por ejemplo columnas
     * calculadas o {@code @Transient}), componiéndose con el filtrado estándar
     * de las demás columnas.
     *
     * <p>Si devuelve {@code null}, {@link LazyDataRows} aplica el filtrado
     * estándar de la columna; si devuelve una cadena vacía o en blanco, la
     * columna se omite; si devuelve una expresión no vacía, se agrega entre
     * paréntesis al {@code WHERE} y el controlador registra sus parámetros en
     * {@code params}.</p>
     *
     * @param fieldName nombre del campo o propiedad de la columna filtrada.
     * @param filterValue valor ingresado en el filtro de la columna.
     * @param params mapa mutable de parámetros que se aplicará a la consulta.
     * @return condición JPQL para la columna, cadena vacía para omitirla, o
     * {@code null} para aplicar el filtrado estándar.
     */
    public String onGetColumnFilter(String fieldName, Object filterValue, Map<String, Object> params) {
        return null;
    }

    /**
     * Devuelve el formato regional efectivo de la vista/sesión para formatear
     * e interpretar valores en grillas y filtros, o {@code null} si la
     * aplicación no define uno.
     *
     * @return formato regional efectivo, o {@code null}.
     */
    public IRegionalFormat getRegionalFormat() {
        return null;
    }

    /**
     * Devuelve el patrón de fecha (por ejemplo {@code "dd/MM/yyyy"},
     * {@code "MM/dd/yyyy"} o {@code "yyyy-MM-dd"}) usado por
     * {@link LazyDataRows} para interpretar los filtros textuales de columnas
     * de fecha. Por defecto delega en {@link #getRegionalFormat()} o devuelve
     * {@code null}, conservando el parseo estándar del framework.
     *
     * @return patrón de fecha de la vista/sesión, o {@code null} si no se define.
     */
    public String getDateFilterPattern() {
        IRegionalFormat rf = getRegionalFormat();
        return rf != null ? rf.getDatePattern() : null;
    }

    /**
     * Copia los datos del registro actual de la vista al objeto tabla
     *
     * @param <T>
     * @param <K>
     * @param target controller destino donde almacena el objeto mapeado a la
     * tabla
     * @throws Exception
     */
    protected <T extends IDataRow, K extends AbstractDataController> void copyTo(K target) throws Exception {
        target.insertRow();
        T row = (T) target.getRow();
        row.setAction(getRow().getAction());
        row = this.getDAO().getDataService().copyTo(getUserSession().getSessionId(), getRow(), row);
        List<T> dataRows = new ArrayList();
        dataRows.add(row);
        target.setDataRows(dataRows);
        target.moveFirst();
    }

    class CtrlEventLocal implements ICtrlEvents<IDataObject> {
        private IDataObject context;

        /**
         * Constructor por defecto.
         */
        public CtrlEventLocal() {
        }

        /**
         * Crea el manejador de eventos local para el objeto de datos indicado.
         *
         * @param context objeto de datos.
         */
        public CtrlEventLocal(IDataObject context) {
            this.context = context;
        }

        /**
         * Asigna el objeto de datos (contexto) del controlador.
         *
         * @param context objeto de datos.
         */
        @Override
        public void setContext(IDataObject context) {
            this.context = context;
        }

        /**
         * Devuelve el objeto de datos (contexto) del controlador.
         *
         * @return objeto de datos.
         */
        @Override
        public IDataObject getContext() {
            return this.context;
        }

        /**
         * Registro actual
         *
         * @return registro actual
         */
        @Override
        public <X extends IDataRow> X getRow() {
            if (context == null) {
                return null;
            }
            return (X) context.getRow();
        }

        /**
         * Se ejecuta al seleccionar un ítem de una lista/autocompletado.
         *
         * @param fieldName nombre del campo.
         */
        @Override
        public void onItemSelect(String fieldName) {
            throw new UnsupportedOperationException("Not supported yet.");
        }

        /**
         * Se ejecuta al perder el foco un componente (evento Ajax).
         *
         * @param event evento Ajax de pérdida de foco.
         */
        @Override
        public void onBlur(AjaxBehaviorEvent event) {
            throw new UnsupportedOperationException("Not supported yet.");
        }

        /**
         * Se ejecuta al perder el foco un campo indicado por nombre.
         *
         * @param fieldName nombre del campo.
         */
        @Override
        public void onBlur(String fieldName) {
            throw new UnsupportedOperationException("Not supported yet.");
        }

        /**
         * Se ejecuta al seleccionar una fila en la vista.
         *
         * @param event evento de selección.
         */
        @Override
        public void onRowSelect(Object event) {
            int recno = getDataRows()
                    .indexOf((T) ((org.primefaces.event.SelectEvent) event).getObject());
            if (context.goTo(recno)) {
                rowSelected = getRow();
            }
        }

        /**
         * Se ejecuta al aplicar un filtro sobre la vista.
         */
        @Override
        public void onRowFilter() {
            String tableTextFooter = (String) getProperty("tableTextFooter");
            if (Strings.isNullorEmpty(tableTextFooter)) {
                return;
            }
            UIComponent text = facesCtx.findComponent(tableTextFooter);
            if (lazyDataRows != null) {
                text.getAttributes().put("value", lazyDataRows.getRowCount());
            } else if (rowsFiltered == null) {
                text.getAttributes().put("value", getDataRows().size());
            } else {
                text.getAttributes().put("value", rowsFiltered.size());
            }
            FacesContext.getCurrentInstance().getPartialViewContext().getRenderIds().add(tableTextFooter);
        }

        /**
         * Se ejecuta al cambiar el valor de un campo en la vista.
         *
         * @param fieldname nombre del campo.
         */
        @Override
        public void onChange(String fieldname) {
        }

        /**
         * Provee las sugerencias de autocompletado para un texto.
         *
         * @param text texto ingresado.
         * @return lista de registros que coinciden con el texto.
         */
        @Override
        public List<T> onCompleteText(String text) {
            if (text.isEmpty()) {
                setFilter("");
            } else {
                String filter = getCompleteTextFilter(text);
                setFilter(filter);
                // El texto viaja como parámetro, nunca dentro de la sentencia.
                // Se copia a un mapa propio: el que tenía el controlador puede
                // ser inmutable
                Map<String, Object> params = new HashMap<>();
                if (getFilterParams() != null) {
                    params.putAll(getFilterParams());
                }
                params.putAll(getCompleteTextParams(text));
                setFilterParams(params);
            }
            requery();
            List<T> rows = getDataRows();
            return rows;
        }
    }

    /**
     * Punto de extensión ejecutado antes de la carga lazy de filas.
     *
     * @return verdadero para continuar con la carga, falso para cancelarla.
     */
    protected boolean beforeLazyRowsLoad() {
        return true;
    }

    /**
     * Punto de extensión ejecutado después de la carga lazy de filas.
     */
    protected void afterLazyRowsLoad() {
        //Implentar en clases derivadas
    }
    
    /**
     * Aplica un filtro a la tabla indicada.
     *
     * @param table identificador de la tabla.
     * @param filterTag etiqueta del filtro a aplicar.
     */
    public void doFilter(String table, String filterTag) {
        //Implementar en clases derivadas.
    }
}
