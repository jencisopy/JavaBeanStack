/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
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
package org.javabeanstack.taxid;

import java.util.List;

/**
 * Tipo propuesto para un identificador fiscal que no lo tiene.
 *
 * @param type tipo deducido; nulo si no hay un único tipo posible.
 * @param source criterio que lo decidió.
 * @param candidates tipos cuyo formato cumple el valor; vacía si ninguno.
 *
 * @author Jorge Enciso
 */
public record TaxIdDeduction(TaxIdType type, TaxIdDeductionSource source, List<TaxIdType> candidates) {

    /** Copia la lista de candidatos para que el resultado sea inmutable. */
    public TaxIdDeduction {
        candidates = List.copyOf(candidates);
    }
}
