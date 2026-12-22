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
import java.util.List;

/**
 * Contrato del modelo declarativo de un grupo de botones propios
 * ({@code CUSTOMBUTTONS/GROUP}) que la barra de herramientas de una grilla
 * dibuja como un botón con menú desplegable.
 *
 * <p>Los ítems del grupo son {@link IToolbarButtonModel}; un ítem con
 * {@link IToolbarButtonModel#isSeparator()} verdadero es un separador entre
 * tareas del mismo menú.</p>
 *
 * @author Jorge Enciso
 */
public interface IToolbarButtonGroupModel extends Serializable {

    /**
     * Devuelve el identificador único del grupo dentro del conjunto declarativo.
     *
     * @return identificador del grupo.
     */
    String getId();

    /**
     * Asigna el identificador único del grupo dentro del conjunto declarativo.
     *
     * @param id identificador del grupo.
     */
    void setId(String id);

    /**
     * Devuelve el texto visible (etiqueta) del botón del grupo.
     *
     * @return etiqueta del grupo.
     */
    String getLabel();

    /**
     * Establece el texto visible (etiqueta) del botón del grupo.
     *
     * @param label etiqueta del grupo.
     */
    void setLabel(String label);

    /**
     * Devuelve el texto descriptivo (tooltip) del botón del grupo.
     *
     * @return descripción emergente del grupo.
     */
    String getTitle();

    /**
     * Establece el texto descriptivo (tooltip) del botón del grupo.
     *
     * @param title descripción emergente del grupo.
     */
    void setTitle(String title);

    /**
     * Devuelve la clase CSS del ícono del botón del grupo (por ejemplo {@code "pi pi-send"}).
     *
     * @return clase de ícono del grupo.
     */
    String getIcon();

    /**
     * Establece la clase CSS del ícono del botón del grupo.
     *
     * @param icon clase de ícono del grupo.
     */
    void setIcon(String icon);

    /**
     * Devuelve los ítems del grupo en el orden declarado, separadores incluidos.
     *
     * @return ítems del grupo; nunca {@code null}.
     */
    List<IToolbarButtonModel> getItems();
}
