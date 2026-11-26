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
 * Importes calculados de un ítem (plan JBSSIF, §7.2.2): lo que el armado deja en {@code TgValorItem} y en
 * {@code TgValorRestaItem} después de generar el DE. Inmutable.
 *
 * <p>Un importe que el armado de hoy no recalcula en ese documento —{@code dPorcDesIt} sin {@code dDescItem},
 * {@code dTotOpeItem} sin rama que lo calcule, {@code dTotOpeGs} sin tipo de cambio por ítem— vale lo que ya tenía
 * el modelo, como hoy. {@code dTotOpeItem} va sin escala: la escala 2 se aplica al escribirlo
 * ({@link Scales#totOpeItem}).</p>
 *
 * @param dTotBruOpeItem E727, precio × cantidad con la escala de {@link Scales#totBruOpeItem}.
 * @param dPorcDesIt     EA003, porcentaje del descuento del ítem.
 * @param dTotOpeItem    EA008, total de la operación del ítem, sin escala.
 * @param dTotOpeGs      EA009, total del ítem en guaraníes.
 */
public record ItemAmounts(BigDecimal dTotBruOpeItem, BigDecimal dPorcDesIt, BigDecimal dTotOpeItem,
                          BigDecimal dTotOpeGs) {
}
