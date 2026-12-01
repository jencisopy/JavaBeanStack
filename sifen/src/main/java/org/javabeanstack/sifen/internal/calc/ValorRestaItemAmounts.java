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
 * Lo calculado del grupo EA001 {@code gValorRestaItem} que el modelo no guarda en campos propios (plan JBSSIF, Fase 7,
 * paso (c0) de §7.2.3): lo guarda {@code TgValorRestaItem} en la base interna ({@code SifenObjectBase.internalDerived})
 * y sus getters leen de acá. Inmutable. El armado y la lectura del XML cargan de a un valor: cada vez se arma uno
 * nuevo con los otros dos que ya tenía el grupo. A diferencia de {@link ItemAmounts}, no junta valores de dos grupos.
 *
 * @param dPorcDesIt  EA003, porcentaje del descuento del ítem.
 * @param dTotOpeItem EA008, total de la operación del ítem, sin escala (la escala 2 se aplica al escribirlo,
 *                    {@link Scales#totOpeItem}).
 * @param dTotOpeGs   EA009, total del ítem en guaraníes.
 */
public record ValorRestaItemAmounts(BigDecimal dPorcDesIt, BigDecimal dTotOpeItem, BigDecimal dTotOpeGs) {
}
