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
package org.javabeanstack.sifen.internal.calc;

import java.util.List;
import java.util.Optional;

/**
 * Importes calculados de un DE (plan JBSSIF, §7.2.2): los de cada ítem, el IVA de cada ítem y los totales.
 * Inmutable: las listas son copias que no se pueden modificar.
 *
 * @param items  importes de cada ítem, en el orden de {@code gCamItem}.
 * @param vat    IVA de cada ítem, en el mismo orden; vacío si el ítem no tiene {@code gCamIVA}.
 * @param totals totales, o {@code null} en la nota de remisión ({@code iTiDE} 7), que no tiene {@code gTotSub}.
 */
public record DEAmounts(List<ItemAmounts> items, List<Optional<VatAmounts>> vat, DETotals totals) {

    /**
     * Copia las listas.
     *
     * @param items  importes de cada ítem.
     * @param vat    IVA de cada ítem.
     * @param totals totales.
     */
    public DEAmounts {
        items = List.copyOf(items);
        vat = List.copyOf(vat);
    }
}
