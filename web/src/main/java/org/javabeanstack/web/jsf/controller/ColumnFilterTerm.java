/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2018 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.web.jsf.controller;

import java.io.Serializable;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Condición que un filtro de columna activo aportó a la consulta de una grilla
 * lazy. {@link LazyDataRows} registra una por columna filtrada en el mismo
 * recorrido en que arma el {@code WHERE}, para que otros componentes puedan
 * describir los filtros vigentes sin interpretar el JPQL (ver
 * {@link LazyDataRows#getColumnFilterTerms()}).
 *
 * @param fieldName nombre del campo filtrado, tal como lo informa el dataTable
 * (el atributo {@code filter} de la columna, que puede no coincidir con su
 * nombre).
 * @param value valor crudo ingresado en el filtro, sin máscara ni conversión.
 * El de un filtro de selección múltiple (colección o arreglo) se guarda como una
 * copia en una {@link List} no modificable.
 * @param expression fragmento JPQL que se agregó al {@code WHERE}, sin el
 * {@code and} que lo separa del anterior. Es {@code 1 = 0} si el valor no se
 * pudo convertir al tipo del campo.
 * @param custom verdadero si la condición la produjo
 * {@link AbstractDataController#onGetColumnFilter}; falso si es la condición
 * estándar de la columna.
 *
 * @author Jorge Enciso
 */
public record ColumnFilterTerm(String fieldName, Object value, String expression, boolean custom)
        implements Serializable {

    /**
     * Copia el valor si es una colección o un arreglo, para que el término no
     * cambie si quien puso el filtro lo modifica después.
     */
    public ColumnFilterTerm {
        if (value instanceof Collection<?> items) {
            value = Collections.unmodifiableList(new ArrayList<>(items));
        } else if (value != null && value.getClass().isArray()) {
            List<Object> items = new ArrayList<>();
            for (int i = 0; i < Array.getLength(value); i++) {
                items.add(Array.get(value, i));
            }
            value = Collections.unmodifiableList(items);
        }
    }
}
