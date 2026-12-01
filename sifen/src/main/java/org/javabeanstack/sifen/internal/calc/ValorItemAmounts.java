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

import java.math.BigDecimal;

/**
 * Lo calculado del grupo E720 {@code gValorItem} que el modelo no guarda en un campo propio (plan JBSSIF, Fase 7, paso
 * (c0) de §7.2.3): lo guarda {@code TgValorItem} en la base interna ({@code SifenObjectBase.internalDerived}) y su
 * getter lee de acá. Inmutable. A diferencia de {@link ItemAmounts}, no junta valores de dos grupos.
 *
 * @param dTotBruOpeItem E727, precio × cantidad con la escala de {@link Scales#totBruOpeItem}.
 */
public record ValorItemAmounts(BigDecimal dTotBruOpeItem) {
}
