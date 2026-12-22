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

import java.util.Locale;

/**
 * Implementación estándar serializable de {@link IToolbarButtonModel} con valores
 * por omisión seguros para la barra de botones declarativa de una grilla.
 *
 * @author Jorge Enciso
 */
public class ToolbarButtonModel implements IToolbarButtonModel {

    private static final long serialVersionUID = 1L;

    /** Clase CSS por omisión para botones secundarios de barra de herramientas. */
    public static final String DEFAULT_STYLE_CLASS = "ui-button-secondary";
    /** Ámbito JSF {@code process} por omisión. */
    public static final String DEFAULT_PROCESS = "@this";
    /** Destino JSF {@code update} por omisión para notificaciones globales. */
    public static final String DEFAULT_UPDATE = ":f_message:g_message";

    private String id;
    private boolean visible = true;
    private String label;
    private String title;
    private String icon;
    private String action;
    private String permission;
    private boolean requireRow = false;
    private String styleClass = DEFAULT_STYLE_CLASS;
    private String process = DEFAULT_PROCESS;
    private String update = DEFAULT_UPDATE;
    private String selection;
    private boolean ajax = true;
    private String group;
    private boolean separator = false;

    /**
     * Constructor por omisión con valores seguros ({@code visible = true},
     * {@code requireRow = false}, {@code process = "@this"},
     * {@code update = ":f_message:g_message"}, {@code styleClass = "ui-button-secondary"}).
     */
    public ToolbarButtonModel() {
    }

    /**
     * Construye un modelo de botón con identificador, etiqueta y acción.
     *
     * @param id identificador único del botón.
     * @param label etiqueta visible del botón.
     * @param action acción lógica a despachar.
     */
    public ToolbarButtonModel(String id, String label, String action) {
        this.id = id;
        this.label = label;
        this.action = action;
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
    public boolean isVisible() {
        return visible;
    }

    /** {@inheritDoc} */
    @Override
    public void setVisible(boolean visible) {
        this.visible = visible;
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

    /** {@inheritDoc} */
    @Override
    public String getAction() {
        return action;
    }

    /** {@inheritDoc} */
    @Override
    public void setAction(String action) {
        this.action = action;
    }

    /** {@inheritDoc} */
    @Override
    public String getPermission() {
        return permission;
    }

    /** {@inheritDoc} */
    @Override
    public void setPermission(String permission) {
        this.permission = permission;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isRequireRow() {
        return requireRow;
    }

    /** {@inheritDoc} */
    @Override
    public void setRequireRow(boolean requireRow) {
        this.requireRow = requireRow;
    }

    /** {@inheritDoc} */
    @Override
    public String getStyleClass() {
        return styleClass;
    }

    /** {@inheritDoc} */
    @Override
    public void setStyleClass(String styleClass) {
        this.styleClass = styleClass != null ? styleClass : DEFAULT_STYLE_CLASS;
    }

    /** {@inheritDoc} */
    @Override
    public String getProcess() {
        return process;
    }

    /** {@inheritDoc} */
    @Override
    public void setProcess(String process) {
        this.process = (process != null && !process.isBlank()) ? process : DEFAULT_PROCESS;
    }

    /** {@inheritDoc} */
    @Override
    public String getUpdate() {
        return update;
    }

    /** {@inheritDoc} */
    @Override
    public void setUpdate(String update) {
        this.update = (update != null && !update.isBlank()) ? update : DEFAULT_UPDATE;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Si no se fijó con {@link #setSelection(String)}, se deriva de
     * {@link #isRequireRow()}.</p>
     */
    @Override
    public String getSelection() {
        if (selection != null) {
            return selection;
        }
        return isRequireRow() ? SELECTION_ONE : SELECTION_NONE;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Acepta {@code "none"}, {@code "one"} o {@code "many"} (sin distinguir
     * mayúsculas); {@code null} o cualquier otro valor vuelve a derivar la
     * selección de {@link #isRequireRow()}.</p>
     */
    @Override
    public void setSelection(String selection) {
        String normalized = selection == null ? null : selection.trim().toLowerCase(Locale.ROOT);
        if (SELECTION_NONE.equals(normalized) || SELECTION_ONE.equals(normalized)
                || SELECTION_MANY.equals(normalized)) {
            this.selection = normalized;
        } else {
            this.selection = null;
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean isAjax() {
        return ajax;
    }

    /** {@inheritDoc} */
    @Override
    public void setAjax(boolean ajax) {
        this.ajax = ajax;
    }

    /** {@inheritDoc} */
    @Override
    public String getGroup() {
        return group;
    }

    /** {@inheritDoc} */
    @Override
    public void setGroup(String group) {
        this.group = (group != null && !group.isBlank()) ? group : null;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isSeparator() {
        return separator;
    }

    /** {@inheritDoc} */
    @Override
    public void setSeparator(boolean separator) {
        this.separator = separator;
    }
}
