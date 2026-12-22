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

import java.util.Collection;

/**
 * Implementación estándar serializable de {@link IKpiCardModel} con valores por omisión
 * seguros ({@code severity = "neutral"}, {@code active = false} e interactividad
 * explícita o derivada automáticamente de {@code filter}/{@code action}).
 *
 * @author Jorge Enciso
 */
public class KpiCardModel implements IKpiCardModel {

    private static final long serialVersionUID = 1L;

    /** Severidad visual por omisión cuando no se especifica otra. */
    public static final String DEFAULT_SEVERITY = "neutral";

    /**
     * Clase CSS de la fila de tarjetas que dice cuántas tiene, para que la hoja de
     * estilos decida si las opcionales entran en una línea: el prefijo seguido de
     * la cantidad de tarjetas, solo si alguna es opcional
     * ({@link IKpiCardModel#isOptional()}). La misma regla para la fila armada
     * desde el XML y para la lista que arma un controller.
     *
     * @param cards tarjetas de la fila, en el orden en que se dibujan; nulo o
     * vacío, ninguna.
     * @param classPrefix prefijo de la clase; el nombre lo decide la aplicación.
     * @return el prefijo seguido de la cantidad, o cadena vacía si ninguna
     * tarjeta es opcional o falta el prefijo.
     */
    public static String rowStyleClass(Collection<? extends IKpiCardModel> cards, String classPrefix) {
        if (cards == null || cards.isEmpty() || classPrefix == null || classPrefix.isBlank()) {
            return "";
        }
        for (IKpiCardModel card : cards) {
            if (card != null && card.isOptional()) {
                return classPrefix.trim() + cards.size();
            }
        }
        return "";
    }

    private String id;
    private String title;
    private String value;
    private String subtitle;
    private String icon;
    private String severity = DEFAULT_SEVERITY;
    private String badgeText;
    private String filter;
    private String action;
    private boolean active = false;
    private Boolean clickable;
    private String refine;
    private boolean optional = false;

    /**
     * Constructor por omisión.
     */
    public KpiCardModel() {
    }

    /**
     * Construye una tarjeta KPI con sus atributos principales de visualización.
     *
     * @param id identificador único de la tarjeta.
     * @param title título breve de la tarjeta.
     * @param value valor principal formateado.
     * @param severity severidad semántica ({@code neutral}, {@code primary}, {@code info},
     *                 {@code success}, {@code warn}, {@code danger}).
     */
    public KpiCardModel(String id, String title, String value, String severity) {
        this.id = id;
        this.title = title;
        this.value = value;
        setSeverity(severity);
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
    public String getValue() {
        return value;
    }

    /** {@inheritDoc} */
    @Override
    public void setValue(String value) {
        this.value = value;
    }

    /** {@inheritDoc} */
    @Override
    public String getSubtitle() {
        return subtitle;
    }

    /** {@inheritDoc} */
    @Override
    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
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
    public String getSeverity() {
        return severity;
    }

    /** {@inheritDoc} */
    @Override
    public void setSeverity(String severity) {
        this.severity = (severity != null && !severity.isBlank()) ? severity : DEFAULT_SEVERITY;
    }

    /** {@inheritDoc} */
    @Override
    public String getBadgeText() {
        return badgeText;
    }

    /** {@inheritDoc} */
    @Override
    public void setBadgeText(String badgeText) {
        this.badgeText = badgeText;
    }

    /** {@inheritDoc} */
    @Override
    public String getFilter() {
        return filter;
    }

    /** {@inheritDoc} */
    @Override
    public void setFilter(String filter) {
        this.filter = filter;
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
    public boolean isActive() {
        return active;
    }

    /** {@inheritDoc} */
    @Override
    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Si se fijó un valor explícito mediante {@link #setClickable(boolean)},
     * prevalece dicho valor; de lo contrario, la tarjeta es clicable cuando tiene
     * un {@code filter} o un {@code action} no vacío, o cuando declara
     * {@code refine} (también vacío: es la tarjeta que suelta la elegida).</p>
     */
    @Override
    public boolean isClickable() {
        if (clickable != null) {
            return clickable;
        }
        return (filter != null && !filter.isBlank()) || (action != null && !action.isBlank())
                || refine != null;
    }

    /** {@inheritDoc} */
    @Override
    public void setClickable(boolean clickable) {
        this.clickable = clickable;
    }
    /** {@inheritDoc} */
    @Override
    public String getRefine() {
        return refine;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Se guarda sin espacios a los lados; {@code null} quita el refinamiento.</p>
     */
    @Override
    public void setRefine(String refine) {
        this.refine = refine == null ? null : refine.trim();
    }

    /** {@inheritDoc} */
    @Override
    public boolean isOptional() {
        return optional;
    }

    /** {@inheritDoc} */
    @Override
    public void setOptional(boolean optional) {
        this.optional = optional;
    }
}
