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
 * Contrato del modelo de una tarjeta de indicador clave ({@code KPI Card}) reutilizable
 * en grillas de datos ({@code IDatatable}) y paneles operativos o analíticos.
 *
 * @author Jorge Enciso
 */
public interface IKpiCardModel extends Serializable {

    /**
     * Devuelve el identificador único de la tarjeta KPI dentro de su grupo.
     *
     * @return identificador de la tarjeta.
     */
    String getId();

    /**
     * Establece el identificador único de la tarjeta KPI dentro de su grupo.
     *
     * @param id identificador de la tarjeta.
     */
    void setId(String id);

    /**
     * Devuelve el título o encabezado breve de la tarjeta KPI.
     *
     * @return título de la tarjeta.
     */
    String getTitle();

    /**
     * Establece el título o encabezado breve de la tarjeta KPI.
     *
     * @param title título de la tarjeta.
     */
    void setTitle(String title);

    /**
     * Devuelve el valor principal formateado que exhibe la tarjeta KPI.
     *
     * @return valor principal formateado.
     */
    String getValue();

    /**
     * Establece el valor principal formateado que exhibe la tarjeta KPI.
     *
     * @param value valor principal formateado.
     */
    void setValue(String value);

    /**
     * Devuelve el subtítulo o nota complementaria inferior de la tarjeta KPI.
     *
     * @return subtítulo o detalle secundario.
     */
    String getSubtitle();

    /**
     * Establece el subtítulo o nota complementaria inferior de la tarjeta KPI.
     *
     * @param subtitle subtítulo o detalle secundario.
     */
    void setSubtitle(String subtitle);

    /**
     * Devuelve la clase CSS del ícono representativo de la tarjeta
     * (por ejemplo {@code "pi pi-check-circle"}).
     *
     * @return clase CSS del ícono.
     */
    String getIcon();

    /**
     * Establece la clase CSS del ícono representativo de la tarjeta.
     *
     * @param icon clase CSS del ícono.
     */
    void setIcon(String icon);

    /**
     * Devuelve la severidad semántica de la tarjeta
     * ({@code "neutral"}, {@code "primary"}, {@code "info"}, {@code "success"},
     * {@code "warn"} o {@code "danger"}).
     *
     * @return severidad semántica.
     */
    String getSeverity();

    /**
     * Establece la severidad semántica de la tarjeta.
     *
     * @param severity severidad semántica.
     */
    void setSeverity(String severity);

    /**
     * Devuelve el texto opcional de insignia (badge) auxiliar de la tarjeta.
     *
     * @return texto de la insignia o {@code null} si no aplica.
     */
    String getBadgeText();

    /**
     * Establece el texto opcional de insignia (badge) auxiliar de la tarjeta.
     *
     * @param badgeText texto de la insignia.
     */
    void setBadgeText(String badgeText);

    /**
     * Devuelve la clave del nodo de filtro ({@code BUTTONSBAR/FILTER}) vinculada
     * al clic de la tarjeta cuando opera acoplada a una grilla.
     *
     * @return identificador del nodo de filtro o {@code null}.
     */
    String getFilter();

    /**
     * Establece la clave del nodo de filtro vinculada al clic de la tarjeta.
     *
     * @param filter identificador del nodo de filtro.
     */
    void setFilter(String filter);

    /**
     * Devuelve el nombre lógico de acción personalizada vinculada al clic de la tarjeta.
     *
     * @return nombre de la acción o {@code null}.
     */
    String getAction();

    /**
     * Establece el nombre lógico de acción personalizada vinculada al clic de la tarjeta.
     *
     * @param action nombre de la acción.
     */
    void setAction(String action);

    /**
     * Indica si la tarjeta se encuentra actualmente activa o seleccionada
     * (por ejemplo, cuando su filtro rápido coincide con el filtro vigente).
     *
     * @return {@code true} si la tarjeta está activa; {@code false} en caso contrario.
     */
    boolean isActive();

    /**
     * Establece si la tarjeta se encuentra actualmente activa o seleccionada.
     *
     * @param active {@code true} para marcarla activa.
     */
    void setActive(boolean active);

    /**
     * Indica si la tarjeta admite interacción por clic del usuario.
     *
     * @return {@code true} si la tarjeta es clicable; {@code false} si es solo informativa.
     */
    boolean isClickable();

    /**
     * Establece explícitamente si la tarjeta admite interacción por clic del usuario.
     *
     * @param clickable {@code true} para habilitar clic; {@code false} para deshabilitarlo.
     */
    void setClickable(boolean clickable);

    /**
     * Devuelve la condición que la tarjeta suma al filtro vigente de la grilla
     * cuando se la elige (tarjeta que refina).
     *
     * <p>{@code null} significa que la tarjeta no refina (se comporta según
     * {@link #getFilter()} o {@link #getAction()}). La cadena vacía declara la
     * tarjeta que suelta la que esté elegida (por ejemplo «Todos»). Quién
     * traduce la condición a la sentencia de la consulta lo decide el
     * controlador de la grilla.</p>
     *
     * @return condición de refinamiento, cadena vacía o {@code null}.
     */
    default String getRefine() {
        return null;
    }

    /**
     * Establece la condición que la tarjeta suma al filtro vigente de la grilla.
     *
     * <p>Las implementaciones que guardan el valor lo redefinen; por omisión no
     * se admite.</p>
     *
     * @param refine condición, cadena vacía (suelta la elegida) o {@code null}.
     * @throws UnsupportedOperationException si la implementación no lo admite.
     */
    default void setRefine(String refine) {
        throw new UnsupportedOperationException("setRefine");
    }

    /**
     * Indica si la tarjeta es opcional: se muestra solo cuando todas las
     * tarjetas de la fila entran en una línea. Lo decide la hoja de estilos
     * con el ancho real de la fila; una tarjeta opcional elegida no se oculta.
     *
     * @return {@code false} por omisión.
     */
    default boolean isOptional() {
        return false;
    }

    /**
     * Establece si la tarjeta es opcional.
     *
     * <p>Las implementaciones que guardan el valor lo redefinen; por omisión no
     * se admite.</p>
     *
     * @param optional {@code true} para una tarjeta opcional.
     * @throws UnsupportedOperationException si la implementación no lo admite.
     */
    default void setOptional(boolean optional) {
        throw new UnsupportedOperationException("setOptional");
    }
}
