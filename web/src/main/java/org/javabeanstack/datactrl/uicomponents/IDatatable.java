/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*        jenciso@javabeanstack.org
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
package org.javabeanstack.datactrl.uicomponents;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.javabeanstack.data.IDataRow;
import org.javabeanstack.datactrl.IDataObject;
import org.javabeanstack.web.jsf.controller.LazyDataRows;
import org.javabeanstack.web.model.IColumnModel;
import org.javabeanstack.web.model.IKpiCardModel;
import org.javabeanstack.web.model.IToolbarButtonGroupModel;
import org.javabeanstack.web.model.IToolbarButtonModel;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.menu.MenuModel;

/**
 *
 * Contrato del componente de UI datatable: expone las filas, la selección, las
 * columnas, los hijos y los eventos de una tabla de datos (PrimeFaces) enlazada
 * a un objeto de datos ({@link org.javabeanstack.datactrl.IDataObject}).
 *
 * @author Jorge Enciso
 * @param <O> tipo del objeto de datos (contexto) asociado al datatable.
 * @param <T> tipo de la fila de datos administrada por el datatable.
 */
public interface IDatatable <O extends IDataObject,T extends IDataRow>{
    /**
     * Devuelve la cantidad de filas por grilla.
     *
     * @return filas por grilla.
     */
    Integer getRowsPerGrid();
    /**
     * Asigna la cantidad de filas por grilla.
     *
     * @param rowsPerGrid filas por grilla.
     */
    void setRowsPerGrid(Integer rowsPerGrid);
    
    /**
     * Devuelve el identificador del datatable.
     *
     * @return identificador.
     */
    String getId();
    /**
     * Asigna el identificador del datatable.
     *
     * @param id identificador.
     */
    void setId(String id);
    
    /**
     * Devuelve el conjunto XML de configuración del datatable.
     *
     * @return conjunto XML.
     */
    String getXmlSet();
    /**
     * Asigna el conjunto XML de configuración del datatable.
     *
     * @param xmlSet conjunto XML.
     */
    void setXmlSet(String xmlSet);
    
    /**
     * Devuelve el objeto de datos (contexto) del datatable.
     *
     * @return objeto de datos.
     */
    O getContext();
    /**
     * Asigna el objeto de datos (contexto) del datatable.
     *
     * @param context objeto de datos.
     */
    void setContext(O context);
    
    /**
     * Devuelve los datatables hijos.
     *
     * @param <K> tipo de los hijos.
     * @return mapa de datatables hijos.
     */
    <K extends IDatatable> Map<String, K> getChildren();
    /**
     * Agrega un datatable hijo.
     *
     * @param <K> tipo del hijo.
     * @param child datatable hijo.
     */
    <K extends IDatatable> void setChild(K child);
    /**
     * Refresca el datatable hijo indicado.
     *
     * @param id identificador del hijo.
     */
    void refreshChild(String id);
    /**
     * Refresca todos los datatables hijos.
     */
    void refreshChildren();
    
    /**
     * Refresca el datatable.
     */
    void refresh();
    
    /**
     * Devuelve una propiedad del datatable.
     *
     * @param key clave de la propiedad.
     * @return valor de la propiedad.
     */
    Object getProperty(String key);
    /**
     * Asigna una propiedad del datatable.
     *
     * @param key clave.
     * @param value valor.
     */
    void setProperty(String key, Object value);

    /**
     * Devuelve el título de la vista de datos actual.
     *
     * @return título de la vista.
     */
    String getDataViewTitle();
    /**
     * Devuelve el título de la vista de datos indicada.
     *
     * @param view identificador de la vista.
     * @return título de la vista.
     */
    String getDataViewTitle(String view);
    
    /**
     * Devuelve las filas de datos del datatable.
     *
     * @return lista de filas.
     */
    List<T> getDataRows();
    /**
     * Devuelve el modelo de carga lazy de filas.
     *
     * @return modelo lazy.
     */
    LazyDataRows<T> getLazyDataRows();
    /**
     * Devuelve las filas seleccionadas.
     *
     * @return filas seleccionadas.
     */
    T[] getRowsSelected();
    /**
     * Devuelve la fila seleccionada.
     *
     * @return fila seleccionada.
     */
    T getRowSelected();
    /**
     * Devuelve las filas filtradas.
     *
     * @return filas filtradas.
     */
    List<T> getRowsFiltered();    
    /**
     * Devuelve la acción en curso sobre la fila.
     *
     * @return código de acción.
     */
    int getRowAction();    
    
    /**
     * Asigna las filas seleccionadas.
     *
     * @param rowsSelected filas seleccionadas.
     */
    void setRowsSelected(T[] rowsSelected);    
    /**
     * Asigna la fila seleccionada.
     *
     * @param rowSelected fila seleccionada.
     */
    void setRowSelected(T rowSelected);
    /**
     * Asigna las filas filtradas.
     *
     * @param rowsFiltered filas filtradas.
     */
    void setRowsFiltered(List<T> rowsFiltered);   
    /**
     * Asigna el recolector de datos externo del datatable.
     *
     * @param dataCollector recolector de datos.
     */
    void setDataCollector(IDataCollector dataCollector);
    
    /**
     * Devuelve la vista de formulario seleccionada.
     *
     * @return vista seleccionada.
     */
    String getFormViewSelected();    
    /**
     * Asigna la vista de formulario seleccionada.
     *
     * @param formView vista de formulario.
     */
    void setFormViewSelected(String formView);
    /**
     * Devuelve las columnas por vista de formulario.
     *
     * @return mapa vista → columnas.
     */
    Map<String, List<IColumnModel>> getFormViewsColumns();    
    
    /**
     * Devuelve los campos editables.
     *
     * @return campos editables.
     */
    String[] getEditables();
    /**
     * Asigna los campos editables.
     *
     * @param editables campos editables.
     */
    void setEditables(String[] editables);

    /**
     * Devuelve las columnas del datatable.
     *
     * @return lista de columnas.
     */
    List<IColumnModel> getColumns();
    /**
     * Devuelve las columnas de la vista de formulario indicada.
     *
     * @param formView vista de formulario.
     * @return lista de columnas.
     */
    List<IColumnModel> getColumns(String formView);
    /**
     * Devuelve el estilo CSS de una celda.
     *
     * @param row fila.
     * @param columnName nombre de la columna.
     * @return estilo CSS.
     */
    String getColumnStyle(Object row, String columnName);
    /**
     * Devuelve el enlace (href) de una celda.
     *
     * @param row fila.
     * @param column columna.
     * @return enlace.
     */
    String getColumnHref(Object row, IColumnModel column);
    /**
     * Devuelve el título (tooltip) de una celda.
     *
     * @param row fila.
     * @param column columna.
     * @return título.
     */
    String getColumnTitle(Object row, IColumnModel column);
    /**
     * Devuelve el valor de una celda aplicando su máscara de formato.
     *
     * @param row fila.
     * @param column columna.
     * @return valor formateado.
     */
    String getColumnValueWithMask(Object row, IColumnModel column);
    /**
     * Indica si la celda indicada debe renderizarse como una etiqueta visual
     * ({@code p:tag}) en lugar de texto plano.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return {@code true} si la celda debe mostrarse como tag; {@code false} en
     *         caso contrario.
     */
    default boolean isColumnTag(Object row, IColumnModel column) {
        return false;
    }
    /**
     * Devuelve la severidad nativa de PrimeFaces ({@code info}, {@code success},
     * {@code warning}, {@code danger}) para la etiqueta visual de una celda, o
     * cadena vacía ({@code ""}) cuando corresponde el estilo base o secundario.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return severidad de {@code p:tag}, o cadena vacía si no aplica severidad
     *         nativa.
     */
    default String getColumnTagSeverity(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Devuelve las clases CSS aplicables a la etiqueta visual ({@code p:tag}) de
     * una celda (por defecto {@code mk-tag-grid}, añadiendo
     * {@code mk-tag-secondary} cuando la severidad resuelta es secundaria).
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return clases CSS para el atributo {@code styleClass} de {@code p:tag}.
     */
    default String getColumnTagStyleClass(Object row, IColumnModel column) {
        return "mk-tag-grid";
    }
    /**
     * Devuelve el tipo de renderizado que corresponde a la celda indicada
     * ({@code "link"}, {@code "avatar"}, {@code "progress"}, {@code "tag"},
     * {@code "icon"}, {@code "checkbox"} o {@code "text"}).
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return nombre de la rama de renderizado; por defecto {@code "text"}.
     */
    default String getColumnRenderType(Object row, IColumnModel column) {
        return "text";
    }
    /**
     * Devuelve la clase de ícono PrimeIcons ({@code "pi pi-..."}) asociada a la
     * etiqueta visual ({@code p:tag}) de una celda, o cadena vacía si no lleva
     * ícono.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return clase de ícono para el atributo {@code icon} de {@code p:tag}, o
     *         cadena vacía.
     */
    default String getColumnTagIcon(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Devuelve las clases CSS del ícono PrimeIcons para una celda renderizada
     * como ícono (incluyendo {@code mk-col-icon} y, si aplica, la clase de
     * severidad {@code mk-col-sev-*}).
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return clases CSS del elemento {@code <i>}, o cadena vacía si no aplica.
     */
    default String getColumnIconClass(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Devuelve el valor porcentual entero (acotado entre {@code 0} y
     * {@code 100}) para una celda renderizada como barra de progreso
     * ({@code p:progressBar}).
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return porcentaje entre {@code 0} y {@code 100}; por defecto {@code 0}.
     */
    default Integer getColumnProgressValue(Object row, IColumnModel column) {
        return 0;
    }
    /**
     * Devuelve la severidad nativa de PrimeFaces ({@code info}, {@code success},
     * {@code warning}, {@code danger}) para una barra de progreso, o cadena
     * vacía cuando aplica el estilo base o secundario.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return severidad de {@code p:progressBar}, o cadena vacía.
     */
    default String getColumnProgressSeverity(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Devuelve las clases CSS aplicables a una celda renderizada como barra de
     * progreso ({@code p:progressBar}).
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return clases CSS; por defecto {@code "mk-col-progress"}.
     */
    default String getColumnProgressStyleClass(Object row, IColumnModel column) {
        return "mk-col-progress";
    }
    /**
     * Devuelve la clase CSS de color condicional ({@code mk-col-sev-*}) para
     * una celda de texto o número, o cadena vacía si no aplica.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return clase CSS semántica de color, o cadena vacía.
     */
    default String getColumnColorClass(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Indica si la celda indicada debe mostrar el botón de copia al
     * portapapeles.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return {@code true} si corresponde mostrar el botón de copia.
     */
    default boolean isColumnCopy(Object row, IColumnModel column) {
        return false;
    }
    /**
     * Devuelve el texto recortado que se copiará al portapapeles desde la celda
     * indicada.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return texto a copiar, o cadena vacía si no hay valor.
     */
    default String getColumnCopyValue(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Devuelve la URL o data URI segura de imagen para una celda renderizada
     * como avatar ({@code p:avatar}), o cadena vacía si debe dibujarse con
     * iniciales.
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return URL segura de imagen, o cadena vacía.
     */
    default String getColumnAvatarImage(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Devuelve la etiqueta base para calcular las iniciales y el color
     * determinista de una celda renderizada como avatar ({@code p:avatar}).
     *
     * @param row fila de datos.
     * @param column columna del datatable.
     * @return etiqueta del avatar, o cadena vacía si no hay valor.
     */
    default String getColumnAvatarLabel(Object row, IColumnModel column) {
        return "";
    }
    /**
     * Aplica una máscara de formato a un valor.
     *
     * @param value valor.
     * @param mask máscara.
     * @return valor formateado.
     */
    String getMask(Object value, String mask);

    /**
     * Indica si un campo de una fila es editable.
     *
     * @param row fila.
     * @param fieldName nombre del campo.
     * @return verdadero si es editable.
     */
    boolean isAllowEditField(Object row, String fieldName);
    
    /**
     * Se ejecuta antes de seleccionar una fila.
     *
     * @param event evento de selección.
     */
    void beforeRowSelect(SelectEvent event);
    /**
     * Se ejecuta al seleccionar una fila.
     *
     * @param event evento de selección.
     */
    void onRowSelect(SelectEvent event);
    /**
     * Se ejecuta después de seleccionar una fila.
     *
     * @param event evento de selección.
     */
    void afterRowSelect(SelectEvent event);
    /**
     * Se ejecuta al cambiar la vista de columnas.
     *
     * @param formName nombre del formulario.
     * @param viewName nombre de la vista.
     */
    void onColumnSetView(String formName, String viewName);    
    /**
     * Se ejecuta al reordenar las columnas.
     *
     * @param event evento de reordenamiento.
     */
    void onColumnReorder(Object event);
    /**
     * Se ejecuta al mostrar/ocultar una columna.
     *
     * @param pToggleEvent evento de conmutación.
     */
    void onColumnToggle(Object pToggleEvent);
    /**
     * Se ejecuta al cambiar el valor de un campo de una fila.
     *
     * @param row fila.
     * @param fieldName nombre del campo.
     */
    void onChange(Object row, String fieldName);
    
    /**
     * Devuelve el recolector de datos externo del datatable.
     *
     * @return recolector de datos.
     */
    IDataCollector getDataCollector();
    /**
     * Devuelve la plantilla de la barra de botones de la tabla indicada.
     *
     * @param table identificador de la tabla.
     * @return plantilla de la barra de botones.
     */
    String getTableButtonsBarTemplate(String table);
    /**
     * Devuelve la plantilla de la barra de botones.
     *
     * @return plantilla de la barra de botones.
     */
    String getTableButtonsBarTemplate();
    /**
     * Devuelve la plantilla del reporte de página actual de la tabla indicada.
     *
     * @param table identificador de la tabla.
     * @return plantilla del reporte de página.
     */
    String getTableCurrentPageReportTemplate(String table);
    /**
     * Devuelve la plantilla del reporte de página actual.
     *
     * @return plantilla del reporte de página.
     */
    String getTableCurrentPageReportTemplate();
    /**
     * Devuelve la plantilla del paginador de la tabla indicada.
     *
     * @param table identificador de la tabla.
     * @return plantilla del paginador.
     */
    String getTablePaginatorTemplate(String table);
    /**
     * Devuelve la plantilla del paginador.
     *
     * @return plantilla del paginador.
     */
    String getTablePaginatorTemplate();
    
    /**
     * Devuelve el modelo de menú de filtros de la tabla indicada.
     *
     * @param table identificador de la tabla.
     * @return modelo de menú de filtros.
     */
    MenuModel getMenuFilterModel(String table);
    /**
     * Construye el menú de filtros de la tabla indicada.
     *
     * @param table identificador de la tabla.
     */
    void createMenuFilter(String table);
    
    /**
     * Indica si la acción está permitida sobre la tabla indicada.
     *
     * @param table identificador de la tabla.
     * @param action acción.
     * @return verdadero si está permitida.
     */
    boolean isAllowTableAction(String table, String action);
    /**
     * Indica si la acción está permitida sobre la tabla principal.
     *
     * @param action acción.
     * @return verdadero si está permitida.
     */
    boolean isAllowTableAction(String action);
    /**
     * Indica si la tabla indicada usa carga lazy.
     *
     * @param table identificador de la tabla.
     * @return verdadero si es lazy.
     */
    boolean isTableLazy(String table);
    /**
     * Indica si la tabla principal usa carga lazy.
     *
     * @return verdadero si es lazy.
     */
    boolean isTableLazy();
    /**
     * Indica si la tabla indicada es visible.
     *
     * @param table identificador de la tabla.
     * @return verdadero si es visible.
     */
    boolean isTableVisible(String table);
    /**
     * Indica si la tabla principal es visible.
     *
     * @return verdadero si es visible.
     */
    boolean isTableVisible();
    /**
     * Indica si hay tablas visibles.
     *
     * @return verdadero si hay tablas visibles.
     */
    boolean isTablesVisible();
    
    /**
     * Define la visibilidad de una tabla.
     *
     * @param table identificador de la tabla.
     * @param visible visibilidad.
     */
    void setTableVisible(String table, boolean visible);
    
    /**
     * Ejecuta una acción sobre el datatable.
     *
     * @param action acción a ejecutar.
     * @return verdadero si tuvo éxito.
     */
    boolean doAction(String action);
    /**
     * Revierte los cambios no confirmados del datatable.
     *
     * @return verdadero si tuvo éxito.
     */
    boolean revert();
    
    /**
     * Reinicia el estado del datatable.
     */
    void reset();

    /**
     * Devuelve la lista de botones propios activos ({@code CUSTOMBUTTONS}) para el
     * conjunto XML indicado, ya filtrados por visibilidad y permisos en servidor.
     *
     * @param xmlSet conjunto XML del datatable (por ejemplo {@code "DEFAULT"}).
     * @return lista inmutable de botones activos; vacía por omisión.
     */
    default List<IToolbarButtonModel> getCustomButtons(String xmlSet) {
        return Collections.emptyList();
    }

    /**
     * Devuelve el modelo del botón propio asignado al slot estático directo
     * {@code slotIndex} ({@code 0..2}) del conjunto XML indicado, o {@code null}
     * si no existe un botón activo en dicha posición.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0}, {@code 1} o {@code 2}).
     * @return modelo del botón en el slot, o {@code null}.
     */
    default IToolbarButtonModel getCustomButtonSlot(String xmlSet, int slotIndex) {
        List<IToolbarButtonModel> active = getCustomButtons(xmlSet);
        return (active != null && slotIndex >= 0 && slotIndex < 3 && slotIndex < active.size())
                ? active.get(slotIndex) : null;
    }

    /**
     * Indica si el slot estático directo {@code slotIndex} ({@code 0..2}) debe
     * renderizarse en la barra de botones del conjunto XML indicado.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0}, {@code 1} o {@code 2}).
     * @return {@code true} si hay un botón activo asignado al slot; {@code false} en caso contrario.
     */
    default boolean isCustomButtonSlotRendered(String xmlSet, int slotIndex) {
        return getCustomButtonSlot(xmlSet, slotIndex) != null;
    }

    /**
     * Indica si el botón ubicado en el slot estático {@code slotIndex} ({@code 0..2})
     * debe mostrarse deshabilitado (por ejemplo cuando {@code requireRow} es {@code true}
     * y no hay fila seleccionada).
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0}, {@code 1} o {@code 2}).
     * @return {@code true} si el botón está deshabilitado; {@code false} por omisión.
     */
    default boolean isCustomButtonSlotDisabled(String xmlSet, int slotIndex) {
        return false;
    }

    /**
     * Devuelve la etiqueta visible del botón ubicado en el slot {@code slotIndex}.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     * @return etiqueta del botón o cadena vacía.
     */
    default String getCustomButtonLabel(String xmlSet, int slotIndex) {
        IToolbarButtonModel btn = getCustomButtonSlot(xmlSet, slotIndex);
        return btn != null && btn.getLabel() != null ? btn.getLabel() : "";
    }

    /**
     * Devuelve el texto descriptivo (tooltip) del botón ubicado en el slot {@code slotIndex}.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     * @return descripción emergente o cadena vacía.
     */
    default String getCustomButtonTitle(String xmlSet, int slotIndex) {
        IToolbarButtonModel btn = getCustomButtonSlot(xmlSet, slotIndex);
        return btn != null && btn.getTitle() != null ? btn.getTitle() : "";
    }

    /**
     * Devuelve la clase CSS del ícono del botón ubicado en el slot {@code slotIndex}.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     * @return clase de ícono (por ejemplo {@code "pi pi-sync"}) o cadena vacía.
     */
    default String getCustomButtonIcon(String xmlSet, int slotIndex) {
        IToolbarButtonModel btn = getCustomButtonSlot(xmlSet, slotIndex);
        return btn != null && btn.getIcon() != null ? btn.getIcon() : "";
    }

    /**
     * Devuelve las clases CSS adicionales del botón ubicado en el slot {@code slotIndex}.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     * @return clases CSS del botón o cadena vacía.
     */
    default String getCustomButtonStyleClass(String xmlSet, int slotIndex) {
        IToolbarButtonModel btn = getCustomButtonSlot(xmlSet, slotIndex);
        return btn != null && btn.getStyleClass() != null ? btn.getStyleClass() : "";
    }

    /**
     * Devuelve la expresión JSF {@code process} del botón ubicado en el slot {@code slotIndex}.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     * @return expresión {@code process} (por omisión {@code "@this"}).
     */
    default String getCustomButtonProcess(String xmlSet, int slotIndex) {
        IToolbarButtonModel btn = getCustomButtonSlot(xmlSet, slotIndex);
        return btn != null && btn.getProcess() != null ? btn.getProcess() : "@this";
    }

    /**
     * Devuelve la expresión JSF {@code update} del botón ubicado en el slot {@code slotIndex}.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     * @return expresión {@code update} (por omisión {@code ":f_message:g_message"}).
     */
    default String getCustomButtonUpdate(String xmlSet, int slotIndex) {
        IToolbarButtonModel btn = getCustomButtonSlot(xmlSet, slotIndex);
        return btn != null && btn.getUpdate() != null ? btn.getUpdate() : ":f_message:g_message";
    }

    /**
     * Ejecuta en servidor la acción asociada al botón ubicado en el slot {@code slotIndex},
     * revalidando visibilidad, permisos y estado habilitado.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     */
    default void executeCustomButtonSlot(String xmlSet, int slotIndex) {
        // no-op por defecto
    }

    /**
     * Indica si debe renderizarse el botón desplegable de desborde ({@code > 3} botones
     * propios activos) en la barra de herramientas del conjunto XML indicado.
     *
     * @param xmlSet conjunto XML del datatable.
     * @return {@code true} cuando existen 4 o más botones activos; {@code false} en caso contrario.
     */
    default boolean isCustomButtonsOverflowRendered(String xmlSet) {
        List<IToolbarButtonModel> active = getCustomButtons(xmlSet);
        return active != null && active.size() > 3;
    }

    /**
     * Devuelve el {@link MenuModel} de PrimeFaces con las acciones de desborde
     * (posiciones {@code 3..N-1}) cuando hay más de 3 botones propios activos.
     *
     * @param xmlSet conjunto XML del datatable.
     * @return modelo del menú desplegable o {@code null} si no hay desborde.
     */
    default MenuModel getCustomButtonsOverflowModel(String xmlSet) {
        return null;
    }

    /**
     * Devuelve la lista de tarjetas de indicadores clave ({@code KPICARDS}) asociadas
     * al conjunto XML indicado.
     *
     * @param xmlSet conjunto XML del datatable.
     * @return lista de tarjetas KPI; vacía por omisión.
     */
    default List<IKpiCardModel> getKpiCards(String xmlSet) {
        return Collections.emptyList();
    }

    /**
     * Indica si el bloque de tarjetas KPI debe renderizarse para el conjunto XML indicado.
     *
     * @param xmlSet conjunto XML del datatable.
     * @return {@code true} si existen tarjetas KPI configuradas; {@code false} en caso contrario.
     */
    default boolean isKpiCardsVisible(String xmlSet) {
        List<IKpiCardModel> cards = getKpiCards(xmlSet);
        return cards != null && !cards.isEmpty();
    }

    /**
     * Procesa el clic del usuario sobre la tarjeta KPI identificada por {@code cardId}
     * en el conjunto XML indicado.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param cardId identificador de la tarjeta KPI pulsada.
     */
    default void onKpiCardClick(String xmlSet, String cardId) {
        // no-op por defecto
    }

    /** Cantidad de grupos de botones propios ({@code CUSTOMBUTTONS/GROUP}) que admite la barra. */
    int MAX_CUSTOM_BUTTON_GROUPS = 2;

    /**
     * Devuelve los grupos de botones propios ({@code CUSTOMBUTTONS/GROUP}) que la
     * barra dibuja para el conjunto XML indicado, en el orden declarado y como
     * máximo {@link #MAX_CUSTOM_BUTTON_GROUPS}. Un grupo sin ningún ítem a la
     * vista (por permisos o disponibilidad, resueltos en servidor) no se incluye.
     *
     * @param xmlSet conjunto XML del datatable.
     * @return lista inmutable de grupos a la vista; vacía por omisión.
     */
    default List<IToolbarButtonGroupModel> getCustomButtonGroups(String xmlSet) {
        return Collections.emptyList();
    }

    /**
     * Devuelve el grupo de botones propios asignado al hueco fijo {@code slotIndex}
     * ({@code 0} o {@code 1}) de la barra, o {@code null} si no hay grupo en esa
     * posición.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del hueco ({@code 0} o {@code 1}).
     * @return grupo en el hueco o {@code null}.
     */
    default IToolbarButtonGroupModel getCustomButtonGroupSlot(String xmlSet, int slotIndex) {
        List<IToolbarButtonGroupModel> groups = getCustomButtonGroups(xmlSet);
        return (groups != null && slotIndex >= 0 && slotIndex < MAX_CUSTOM_BUTTON_GROUPS
                && slotIndex < groups.size()) ? groups.get(slotIndex) : null;
    }

    /**
     * Indica si el hueco fijo {@code slotIndex} ({@code 0} o {@code 1}) de grupos
     * de botones propios debe dibujarse en la barra.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del hueco ({@code 0} o {@code 1}).
     * @return {@code true} si hay un grupo a la vista en esa posición.
     */
    default boolean isCustomButtonGroupSlotRendered(String xmlSet, int slotIndex) {
        return getCustomButtonGroupSlot(xmlSet, slotIndex) != null;
    }

    /**
     * Devuelve el {@link MenuModel} de PrimeFaces del grupo de botones propios
     * indicado. La instancia se conserva entre pedidos mientras no cambie la
     * declaración, y en cada acceso se actualiza qué ítems se ven y cuáles están
     * deshabilitados.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param groupId identificador del grupo.
     * @return modelo del menú, o {@code null} si el grupo no existe.
     */
    default MenuModel getCustomButtonGroupModel(String xmlSet, String groupId) {
        return null;
    }

    /**
     * Devuelve el motivo por el que el botón propio indicado está deshabilitado
     * (por ejemplo, porque pide una sola fila elegida y hay varias), o cadena
     * vacía si está habilitado o no hay motivo que mostrar.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param buttonId identificador del botón propio.
     * @return motivo del deshabilitado o cadena vacía.
     */
    default String getCustomButtonDisabledReason(String xmlSet, String buttonId) {
        return "";
    }

    /**
     * Devuelve, en una línea, los ítems deshabilitados del grupo indicado con su
     * motivo, para mostrarla fuera del menú (un ítem deshabilitado no recibe el
     * ratón y su {@code title} no se ve). Cadena vacía si no hay ninguno.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param groupId identificador del grupo.
     * @return resumen de los ítems deshabilitados o cadena vacía.
     */
    default String getCustomButtonGroupDisabledSummary(String xmlSet, String groupId) {
        return "";
    }

    /**
     * Indica si la acción del botón propio ubicado en el slot {@code slotIndex}
     * ({@code 0..2}) se envía por AJAX; {@code false} para un botón que descarga un
     * archivo ({@code ajax="false"}).
     *
     * @param xmlSet conjunto XML del datatable.
     * @param slotIndex índice del slot directo ({@code 0..2}).
     * @return {@code true} por omisión o si no hay botón en el slot.
     */
    default boolean isCustomButtonSlotAjax(String xmlSet, int slotIndex) {
        IToolbarButtonModel btn = getCustomButtonSlot(xmlSet, slotIndex);
        return btn == null || btn.isAjax();
    }

    /**
     * Devuelve el identificador de la tarjeta que refina ({@code refine}) elegida
     * en el conjunto XML indicado, o {@code null} si no hay ninguna elegida.
     *
     * @param xmlSet conjunto XML del datatable.
     * @return identificador de la tarjeta elegida o {@code null}.
     */
    default String getActiveKpiRefine(String xmlSet) {
        return null;
    }

    /**
     * Alterna la tarjeta que refina indicada: si no estaba elegida, la elige y
     * suma su condición al filtro vigente; si ya lo estaba, o si es la tarjeta
     * que suelta ({@code refine} vacío), deja la grilla sin tarjeta elegida.
     *
     * @param xmlSet conjunto XML del datatable.
     * @param cardId identificador de la tarjeta.
     */
    default void toggleKpiRefine(String xmlSet, String cardId) {
        // no-op por defecto
    }

    /**
     * Suelta la tarjeta que refina elegida en el conjunto XML indicado, si la hay,
     * y quita su condición del filtro.
     *
     * @param xmlSet conjunto XML del datatable.
     */
    default void clearKpiRefine(String xmlSet) {
        // no-op por defecto
    }

    /**
     * Devuelve las clases CSS adicionales de la fila de tarjetas KPI del conjunto
     * XML indicado: cuando la fila tiene alguna tarjeta opcional, una clase que
     * indica cuántas tarjetas tiene la fila (su nombre lo decide la aplicación);
     * si no, cadena vacía. La regla común está en
     * {@link org.javabeanstack.web.model.KpiCardModel#rowStyleClass(java.util.Collection, String)}.
     *
     * @param xmlSet conjunto XML del datatable.
     * @return clases CSS de la fila o cadena vacía.
     */
    default String getKpiCardsStyleClass(String xmlSet) {
        return "";
    }
}

