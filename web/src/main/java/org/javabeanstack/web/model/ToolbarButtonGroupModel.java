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

import java.util.ArrayList;
import java.util.List;

/**
 * Implementación estándar serializable de {@link IToolbarButtonGroupModel}: un
 * grupo de botones propios que la barra de herramientas dibuja como un botón
 * con menú desplegable.
 *
 * @author Jorge Enciso
 */
public class ToolbarButtonGroupModel implements IToolbarButtonGroupModel {

    private static final long serialVersionUID = 1L;

    private String id;
    private String label;
    private String title;
    private String icon;
    private final List<IToolbarButtonModel> items = new ArrayList<>();

    /**
     * Constructor por omisión.
     */
    public ToolbarButtonGroupModel() {
    }

    /**
     * Construye un grupo con identificador, etiqueta e ícono.
     *
     * @param id identificador único del grupo.
     * @param label etiqueta visible del grupo.
     * @param icon clase de ícono del grupo (por ejemplo {@code "pi pi-send"}).
     */
    public ToolbarButtonGroupModel(String id, String label, String icon) {
        this.id = id;
        this.label = label;
        this.icon = icon;
    }

    /** {@inheritDoc} */
    @Override
    public String getId() {
        return id;
    }

    /** {@inheritDoc} */
    @Override
    public void setId(String id) {
        this.id = id;
    }

    /** {@inheritDoc} */
    @Override
    public String getLabel() {
        return label;
    }

    /** {@inheritDoc} */
    @Override
    public void setLabel(String label) {
        this.label = label;
    }

    /** {@inheritDoc} */
    @Override
    public String getTitle() {
        return title;
    }

    /** {@inheritDoc} */
    @Override
    public void setTitle(String title) {
        this.title = title;
    }

    /** {@inheritDoc} */
    @Override
    public String getIcon() {
        return icon;
    }

    /** {@inheritDoc} */
    @Override
    public void setIcon(String icon) {
        this.icon = icon;
    }

    /**
     * {@inheritDoc}
     *
     * <p>La lista es modificable: quien arma el grupo agrega los ítems en el
     * orden declarado.</p>
     */
    @Override
    public List<IToolbarButtonModel> getItems() {
        return items;
    }
}
