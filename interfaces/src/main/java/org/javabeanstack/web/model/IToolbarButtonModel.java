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
package org.javabeanstack.web.model;

import java.io.Serializable;

/**
 * Contrato del modelo declarativo de un botón propio de barra de herramientas
 * ({@code CUSTOMBUTTONS}) asociado a un componente de grilla o formulario web.
 *
 * @author Jorge Enciso
 */
public interface IToolbarButtonModel extends Serializable {

    /**
     * Devuelve el identificador único del botón dentro del conjunto declarativo.
     *
     * @return identificador del botón.
     */
    String getId();

    /**
     * Asigna el identificador único del botón dentro del conjunto declarativo.
     *
     * @param id identificador del botón.
     */
    void setId(String id);

    /**
     * Indica si el botón se encuentra habilitado/visible en la configuración declarativa.
     *
     * @return {@code true} si el botón está visible; {@code false} en caso contrario.
     */
    boolean isVisible();

    /**
     * Establece si el botón se encuentra habilitado/visible en la configuración declarativa.
     *
     * @param visible {@code true} para habilitar la visibilidad; {@code false} para ocultarlo.
     */
    void setVisible(boolean visible);

    /**
     * Devuelve el texto visible (etiqueta) del botón.
     *
     * @return etiqueta del botón.
     */
    String getLabel();

    /**
     * Establece el texto visible (etiqueta) del botón.
     *
     * @param label etiqueta del botón.
     */
    void setLabel(String label);

    /**
     * Devuelve el texto descriptivo (tooltip) del botón.
     *
     * @return descripción emergente del botón.
     */
    String getTitle();

    /**
     * Establece el texto descriptivo (tooltip) del botón.
     *
     * @param title descripción emergente del botón.
     */
    void setTitle(String title);

    /**
     * Devuelve la clase CSS del ícono del botón (por ejemplo {@code "pi pi-sync"}).
     *
     * @return clase de ícono del botón.
     */
    String getIcon();

    /**
     * Establece la clase CSS del ícono del botón.
     *
     * @param icon clase de ícono del botón.
     */
    void setIcon(String icon);

    /**
     * Devuelve el nombre lógico de la acción a despachar en el controlador cuando se pulsa el botón.
     *
     * @return nombre de la acción.
     */
    String getAction();

    /**
     * Establece el nombre lógico de la acción a despachar en el controlador.
     *
     * @param action nombre de la acción.
     */
    void setAction(String action);

    /**
     * Devuelve el permiso requerido sobre el objeto de aplicación activo
     * (por ejemplo {@code "read"}, {@code "insert"}, {@code "update"}, {@code "delete"},
     * {@code "print"}, {@code "export"}, {@code "import"} o vacío si no exige permiso específico).
     *
     * @return permiso requerido o cadena vacía/nula.
     */
    String getPermission();

    /**
     * Establece el permiso requerido sobre el objeto de aplicación activo.
     *
     * @param permission permiso requerido.
     */
    void setPermission(String permission);

    /**
     * Indica si el botón exige que exista una fila seleccionada en la grilla para habilitarse.
     *
     * @return {@code true} si requiere fila seleccionada; {@code false} en caso contrario.
     */
    boolean isRequireRow();

    /**
     * Establece si el botón exige que exista una fila seleccionada en la grilla para habilitarse.
     *
     * @param requireRow {@code true} para exigir fila seleccionada.
     */
    void setRequireRow(boolean requireRow);

    /**
     * Devuelve las clases CSS adicionales de estilo del botón
     * (por ejemplo {@code "ui-button-secondary"}).
     *
     * @return clases CSS del botón.
     */
    String getStyleClass();

    /**
     * Establece las clases CSS adicionales de estilo del botón.
     *
     * @param styleClass clases CSS del botón.
     */
    void setStyleClass(String styleClass);

    /**
     * Devuelve el ámbito JSF {@code process} de la petición AJAX del botón
     * (por defecto {@code "@this"}).
     *
     * @return expresión {@code process} de JSF.
     */
    String getProcess();

    /**
     * Establece el ámbito JSF {@code process} de la petición AJAX del botón.
     *
     * @param process expresión {@code process} de JSF.
     */
    void setProcess(String process);

    /**
     * Devuelve los identificadores JSF {@code update} a refrescar tras ejecutar la acción del botón.
     *
     * @return expresión {@code update} de JSF.
     */
    String getUpdate();

    /**
     * Establece los identificadores JSF {@code update} a refrescar tras ejecutar la acción del botón.
     *
     * @param update expresión {@code update} de JSF.
     */
    void setUpdate(String update);
}
