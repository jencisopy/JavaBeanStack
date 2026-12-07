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
package org.javabeanstack.sifen.internal.facade;

import java.util.List;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.internal.calc.DEAmounts;
import org.javabeanstack.sifen.internal.calc.DECalculator;

/**
 * Completa el monto del pago de {@code contadoEfectivo()} (plan JBSENT, §3.4; diseño, «Contado en efectivo», D21,
 * D36): el total general de la operación, comisión incluida, calculado con {@link DECalculator#compute}, que no
 * modifica el documento y usa los calculadores del armado. Es el único paso de la entrada neutra que calcula: el
 * conversor no lo hace (D9, CA3-05).
 *
 * <p><b>Nunca lanza</b> (RF7, D36): el pago queda sin monto, y lo informa la validación (JBS-E-32), si</p>
 * <ul>
 *   <li>la lista de ítems está vacía (DA11): no hay operación que sumar. Es la única condición propia: un documento con
 *       ítems que suma cero lleva el pago en cero, como dice D36, y eso lo informa JBS-E-33;</li>
 *   <li>el cálculo lanza cualquier {@code RuntimeException} (un dato que falta, {@code FieldRuleException} con
 *       descuento global y base cero…);</li>
 *   <li>no devuelve totales (la remisión, que además no lleva condición de pago: E600a).</li>
 * </ul>
 *
 * <p>Un importe con exponente enorme no llega acá: la entrada no lo carga (cota de DA9, en {@code build()}).</p>
 */
final class EntradaDECashPayment {

    private EntradaDECashPayment() {
    }

    /**
     * Pone en {@code dMonTiPag} del primer pago el total general de la operación, si se puede calcular.
     *
     * @param documento el documento que armó el conversor, con el pago de {@code contadoEfectivo()} primero en la
     *                  lista; no se modifica nada más.
     */
    static void complete(DocumentoElectronico documento) {
        TgPaConEIni pago = pagoEfectivo(documento);
        List<TgCamItem> items = documento.getgDtipDE() == null ? null : documento.getgDtipDE().getgCamItemList();
        if (pago == null || items == null || items.isEmpty()) {
            return; // DA11: sin ítems, sin monto
        }
        try {
            DEAmounts importes = DECalculator.compute(documento);
            if (importes.totals() != null && importes.totals().dTotGralOpe() != null) {
                pago.setdMonTiPag(importes.totals().dTotGralOpe());
            }
        } catch (RuntimeException e) {
            // documento incompleto o que no se puede calcular: el pago queda sin monto y lo informa la validación
        }
    }

    /** El pago que armó el conversor para {@code contadoEfectivo()}: el único de la lista de la condición. */
    private static TgPaConEIni pagoEfectivo(DocumentoElectronico documento) {
        if (documento.getgDtipDE() == null || documento.getgDtipDE().getgCamCond() == null) {
            return null;
        }
        List<TgPaConEIni> pagos = documento.getgDtipDE().getgCamCond().getgPaConEIniList();
        return pagos == null || pagos.isEmpty() ? null : pagos.get(0);
    }
}
