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
import java.util.function.Predicate;

/**
 * Regla única de los separadores de un menú armado a partir de una lista de
 * elementos en la que algunos se ocultan: un separador se dibuja solo si
 * separa dos elementos visibles. Se descarta el que queda al principio, al
 * final o seguido de otro separador.
 *
 * <p>Es genérica sobre el tipo de elemento para que la usen tanto los menús de
 * PrimeFaces como cualquier lista paralela que haya que mantener alineada con
 * ellos (por ejemplo, el nombre del nodo XML de cada ítem).</p>
 *
 * @author Jorge Enciso
 */
public final class MenuSeparators {

    private MenuSeparators() {
    }

    /**
     * Devuelve los elementos con los separadores que quedan entre dos elementos
     * que no son separadores; el orden se conserva.
     *
     * @param <T> tipo del elemento.
     * @param items elementos ya sin los ocultos; nula, lista vacía.
     * @param isSeparator dice si un elemento es separador.
     * @return lista nueva, sin separadores al principio, al final ni dos
     * seguidos.
     */
    public static <T> List<T> compact(List<T> items, Predicate<? super T> isSeparator) {
        List<T> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        T pending = null;
        for (T item : items) {
            if (isSeparator.test(item)) {
                if (!out.isEmpty() && pending == null) {
                    pending = item;
                }
                continue;
            }
            if (pending != null) {
                out.add(pending);
                pending = null;
            }
            out.add(item);
        }
        return out;
    }
}
