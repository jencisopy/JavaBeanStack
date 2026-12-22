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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Modelo de una lista de selección múltiple con «todos» (por ejemplo, la de un
 * {@code p:selectCheckboxMenu}): las opciones, las elegidas, si están todas o
 * ninguna, y una etiqueta resumida para el control cerrado: «Todos (n)» con
 * todas elegidas, el nombre de la opción con una sola, «n elegidos» con
 * varias y «Ninguno» sin ninguna.
 *
 * <p>Las elegidas se guardan siempre en el orden de las opciones y solo con
 * valores que son opciones: lo que llega del pedido y no es una opción se
 * descarta, así que el modelo nunca devuelve un valor que no ofreció. Los
 * textos de la etiqueta se pueden cambiar con
 * {@link #setLabels(String, String, String)}.</p>
 *
 * @param <T> tipo del valor de cada opción.
 * @author Jorge Enciso
 */
public class MultiSelectModel<T extends Serializable> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Texto por omisión con todas elegidas; {@code {0}} es la cantidad de opciones. */
    public static final String DEFAULT_ALL_LABEL = "Todos ({0})";
    /** Texto por omisión con varias elegidas; {@code {0}} es la cantidad de elegidas. */
    public static final String DEFAULT_SOME_LABEL = "{0} elegidos";
    /** Texto por omisión sin ninguna elegida. */
    public static final String DEFAULT_NONE_LABEL = "Ninguno";

    /**
     * Una opción de la lista.
     *
     * @param <V> tipo del valor.
     * @param value valor de la opción (no nulo).
     * @param label texto que ve el usuario.
     */
    public record Option<V extends Serializable>(V value, String label) implements Serializable {

        /**
         * Valida la opción.
         *
         * @param value valor de la opción.
         * @param label texto que ve el usuario; nulo equivale al valor.
         */
        public Option {
            Objects.requireNonNull(value, "value");
            label = label == null ? String.valueOf(value) : label;
        }
    }

    private final List<Option<T>> options;
    private List<T> selected = new ArrayList<>();
    private String allLabel = DEFAULT_ALL_LABEL;
    private String someLabel = DEFAULT_SOME_LABEL;
    private String noneLabel = DEFAULT_NONE_LABEL;

    /**
     * Crea el modelo con todas las opciones elegidas.
     *
     * @param options opciones, en el orden en que se muestran; nula o vacía,
     * ninguna. Una opción repetida (mismo valor) se toma una vez.
     */
    public MultiSelectModel(Collection<Option<T>> options) {
        List<Option<T>> list = new ArrayList<>();
        Set<T> values = new LinkedHashSet<>();
        if (options != null) {
            for (Option<T> option : options) {
                if (option != null && values.add(option.value())) {
                    list.add(option);
                }
            }
        }
        this.options = Collections.unmodifiableList(list);
        selectAll();
    }

    /**
     * Las opciones, en el orden en que se muestran.
     *
     * @return lista inmutable.
     */
    public List<Option<T>> getOptions() {
        return options;
    }

    /**
     * Los valores elegidos, en el orden de las opciones.
     *
     * @return una copia; vacía si no hay ninguno.
     */
    public List<T> getSelected() {
        return new ArrayList<>(selected);
    }

    /**
     * Fija los valores elegidos. Se descartan los nulos, los repetidos y los
     * que no son opciones; el resultado queda en el orden de las opciones.
     *
     * @param values valores elegidos; nulo equivale a ninguno.
     */
    public void setSelected(Collection<T> values) {
        Set<T> wanted = new LinkedHashSet<>();
        if (values != null) {
            for (T value : values) {
                if (value != null) {
                    wanted.add(value);
                }
            }
        }
        List<T> out = new ArrayList<>();
        for (Option<T> option : options) {
            if (wanted.contains(option.value())) {
                out.add(option.value());
            }
        }
        selected = out;
    }

    /** Elige todas las opciones. */
    public final void selectAll() {
        List<T> out = new ArrayList<>();
        for (Option<T> option : options) {
            out.add(option.value());
        }
        selected = out;
    }

    /** Deja sin ninguna elegida. */
    public void clear() {
        selected = new ArrayList<>();
    }

    /**
     * Si el valor está elegido.
     *
     * @param value valor.
     * @return verdadero si está elegido.
     */
    public boolean isSelected(T value) {
        return value != null && selected.contains(value);
    }

    /**
     * Si están elegidas todas las opciones (y hay al menos una).
     *
     * @return verdadero con todas elegidas.
     */
    public boolean isAllSelected() {
        return !options.isEmpty() && selected.size() == options.size();
    }

    /**
     * Si no hay ninguna elegida.
     *
     * @return verdadero sin elegidas.
     */
    public boolean isNoneSelected() {
        return selected.isEmpty();
    }

    /**
     * El valor elegido si hay exactamente uno.
     *
     * @return el valor, o {@code null} con ninguno o con varios.
     */
    public T getSingleSelected() {
        return selected.size() == 1 ? selected.get(0) : null;
    }

    /**
     * El texto de la opción de un valor.
     *
     * @param value valor.
     * @return el texto, o {@code null} si el valor no es una opción.
     */
    public String labelOf(T value) {
        for (Option<T> option : options) {
            if (option.value().equals(value)) {
                return option.label();
            }
        }
        return null;
    }

    /**
     * Etiqueta resumida de lo elegido, para el control cerrado: «Todos (n)»,
     * el texto de la opción si hay una sola, «n elegidos» o «Ninguno». Con una
     * sola opción en la lista y elegida, dice el texto de esa opción.
     *
     * @return la etiqueta.
     */
    public String getLabel() {
        if (selected.isEmpty()) {
            return noneLabel;
        }
        if (selected.size() == 1) {
            return labelOf(selected.get(0));
        }
        if (isAllSelected()) {
            return allLabel.replace("{0}", String.valueOf(options.size()));
        }
        return someLabel.replace("{0}", String.valueOf(selected.size()));
    }

    /**
     * Cambia los textos de la etiqueta resumida. Un texto nulo deja el que
     * estaba.
     *
     * @param all con todas elegidas; {@code {0}} es la cantidad de opciones.
     * @param some con varias elegidas; {@code {0}} es la cantidad de elegidas.
     * @param none sin ninguna elegida.
     */
    public void setLabels(String all, String some, String none) {
        if (all != null) {
            this.allLabel = all;
        }
        if (some != null) {
            this.someLabel = some;
        }
        if (none != null) {
            this.noneLabel = none;
        }
    }
}
