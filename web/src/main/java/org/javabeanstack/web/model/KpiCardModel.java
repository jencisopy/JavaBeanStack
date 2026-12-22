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

    /**
     * Rango de una tarjeta: el de {@link #getOptionalRank()} si la tarjeta es
     * de esta clase; si no, {@code 1} si es opcional y {@code 0} si no lo es.
     *
     * @param card tarjeta; nula, {@code 0}.
     * @return el rango.
     */
    static int rankOf(IKpiCardModel card) {
        if (card == null) {
            return 0;
        }
        if (card instanceof KpiCardModel model) {
            return model.getOptionalRank();
        }
        return card.isOptional() ? 1 : 0;
    }

    /**
     * Calcula y fija en cada tarjeta de la fila su
     * {@link #getOptionalOffset() desplazamiento}: cuántas tarjetas opcionales
     * de la misma fila tienen un rango mayor que el suyo (las que se ocultan
     * antes). La tarjeta con desplazamiento {@code 0} se oculta cuando las N
     * de la fila no entran en una línea; la de desplazamiento {@code d}, cuando
     * no entran N - d. Con una sola opcional (o con todas del mismo rango) el
     * desplazamiento es {@code 0} y la fila se dibuja como antes.
     *
     * <p>Solo cambia las tarjetas de esta clase; las demás implementaciones de
     * {@link IKpiCardModel} quedan con desplazamiento {@code 0}.</p>
     *
     * @param cards tarjetas de la fila, en el orden en que se dibujan; nulo o
     * vacío, no hace nada.
     */
    public static void applyOptionalOffsets(Collection<? extends IKpiCardModel> cards) {
        if (cards == null || cards.isEmpty()) {
            return;
        }
        for (IKpiCardModel card : cards) {
            if (!(card instanceof KpiCardModel model)) {
                continue;
            }
            int rank = rankOf(card);
            int offset = 0;
            if (rank > 0) {
                for (IKpiCardModel other : cards) {
                    if (rankOf(other) > rank) {
                        offset++;
                    }
                }
            }
            model.setOptionalOffset(offset);
        }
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
    private int optionalRank = 0;
    private int optionalOffset = 0;
    private String hint;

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

    /**
     * {@inheritDoc}
     *
     * <p>Es opcional si su {@link #getOptionalRank() rango} es mayor que cero.</p>
     */
    @Override
    public boolean isOptional() {
        return optionalRank > 0;
    }

    /**
     * {@inheritDoc}
     *
     * <p>{@code true} equivale al rango {@code 1} y {@code false} al {@code 0}.</p>
     */
    @Override
    public void setOptional(boolean optional) {
        this.optionalRank = optional ? 1 : 0;
    }

    /**
     * Rango de la tarjeta opcional: {@code 0} si no es opcional; entre las
     * opcionales de una fila, la de rango menor es la que se muestra primero y
     * la de rango mayor, la primera que se oculta cuando falta ancho.
     *
     * @return el rango, {@code 0} o mayor.
     */
    public int getOptionalRank() {
        return optionalRank;
    }

    /**
     * Fija el rango de la tarjeta opcional; un valor negativo vale {@code 0}.
     *
     * @param optionalRank rango ({@code 0}: no es opcional).
     */
    public void setOptionalRank(int optionalRank) {
        this.optionalRank = Math.max(0, optionalRank);
    }

    /**
     * Desplazamiento de la tarjeta opcional en su fila: cuántas opcionales de
     * rango mayor la acompañan. Lo calcula {@link #applyOptionalOffsets(Collection)}
     * cuando se arma la fila; la hoja de estilos lo usa para ocultar la
     * tarjeta cuando no entran las N de la fila menos ese número.
     *
     * @return el desplazamiento, {@code 0} por omisión.
     */
    public int getOptionalOffset() {
        return optionalOffset;
    }

    /**
     * Fija el desplazamiento de la tarjeta opcional; un valor negativo vale
     * {@code 0}.
     *
     * @param optionalOffset desplazamiento.
     */
    public void setOptionalOffset(int optionalOffset) {
        this.optionalOffset = Math.max(0, optionalOffset);
    }

    /**
     * Ayuda de la tarjeta: el texto que se muestra al pasar el cursor
     * ({@code title}) y que completa su nombre accesible
     * ({@link #getAccessibleLabel()}).
     *
     * @return la ayuda, o {@code null} si no tiene.
     */
    public String getHint() {
        return hint;
    }

    /**
     * Fija la ayuda de la tarjeta; vacía o solo con espacios equivale a
     * {@code null} (la tarjeta queda sin ayuda).
     *
     * @param hint ayuda.
     */
    public void setHint(String hint) {
        this.hint = hint == null || hint.isBlank() ? null : hint.trim();
    }

    /**
     * Nombre accesible de una tarjeta con ayuda, para {@code aria-label}: el
     * título, la cantidad y la ayuda, en ese orden («Rechazados: 1. texto de la
     * ayuda»). Así el nombre accesible y la ayuda dicen lo mismo.
     *
     * @return el nombre accesible, o {@code null} si la tarjeta no tiene ayuda
     * (queda el nombre accesible de siempre, el texto de la tarjeta).
     */
    public String getAccessibleLabel() {
        if (hint == null) {
            return null;
        }
        StringBuilder label = new StringBuilder();
        if (title != null && !title.isBlank()) {
            label.append(title.trim());
        }
        if (value != null && !value.isBlank()) {
            label.append(label.length() > 0 ? ": " : "").append(value.trim());
        }
        if (label.length() > 0) {
            label.append(". ");
        }
        return label.append(hint).toString();
    }
}
