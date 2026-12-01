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
import java.math.RoundingMode;
import org.javabeanstack.sifen.core.types.TiAfecIVA;

/**
 * IVA de un ítem (grupo E730 {@code gCamIVA}; plan JBSSIF, §7.2.2): las fórmulas que estaban en
 * {@code TgCamIVA.setupSOAPElements}, sin cambios.
 *
 * <p>Base gravada {@code dTotOpeItem / (1 + dTasaIVA/100 × dPropIVA/100)} con el factor a 3 decimales y los
 * importes a 2 en todas las monedas (D38 a, I3-41, M3-41). El armado calcula la base gravada y el IVA antes de
 * escribirlos y la base exenta después: por eso son dos métodos, {@link #taxed} y {@link #exemptBase}, que el
 * armado llama en los mismos puntos que antes. {@link #compute} los junta.</p>
 */
public final class VatCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private VatCalculator() {
    }

    /**
     * Base gravada e IVA liquidado de un ítem.
     *
     * @param dBasGravIVA E735.
     * @param dLiqIVAItem E736.
     */
    public record Taxed(BigDecimal dBasGravIVA, BigDecimal dLiqIVAItem) {
    }

    /**
     * Base gravada y IVA liquidado: con afectación 1 o 4, la base y la diferencia con el total (una base 0 da los
     * dos en 0); con otra afectación, los dos en 0. El factor se arma siempre, también con afectación 2 o 3.
     *
     * @param iAfecIVA    afectación (E731).
     * @param dPropIVA    proporción gravada (E733).
     * @param dTasaIVA    tasa (E734).
     * @param dTotOpeItem total del ítem (EA008), sin escala.
     * @return la base gravada y el IVA.
     * @throws NullPointerException si falta el total, la proporción, la tasa o la afectación, como hoy.
     * @throws ArithmeticException  si el factor da 0 con afectación 1 o 4 (división por cero), lo que pasa con una
     *         tasa negativa: por ejemplo, tasa −100 y proporción 100. Ya pasaba en {@code TgCamIVA}.
     */
    public static Taxed taxed(TiAfecIVA iAfecIVA, BigDecimal dPropIVA, BigDecimal dTasaIVA, BigDecimal dTotOpeItem) {
        int scale = Scales.vat();
        dTotOpeItem = dTotOpeItem.setScale(scale, RoundingMode.HALF_UP);

        BigDecimal propIVA = dPropIVA.divide(HUNDRED, Scales.vatFactor(), RoundingMode.HALF_UP);
        BigDecimal factor = dTasaIVA.divide(HUNDRED, Scales.vatFactor(), RoundingMode.HALF_UP).multiply(propIVA).add(BigDecimal.ONE);
        BigDecimal base;
        BigDecimal dBasGravIVA;
        BigDecimal dLiqIVAItem;
        if (iAfecIVA.getVal() == 1 || iAfecIVA.getVal() == 4) {
            base = dTotOpeItem.divide(factor, scale, RoundingMode.HALF_UP);
            if (base.compareTo(BigDecimal.ZERO) == 0) {
                dBasGravIVA = BigDecimal.ZERO;
                dLiqIVAItem = BigDecimal.ZERO;
            } else {
                dLiqIVAItem = dTotOpeItem.subtract(base).setScale(scale, RoundingMode.HALF_UP);
                dBasGravIVA = base.multiply(propIVA).setScale(scale, RoundingMode.HALF_UP);
            }
        } else {
            dBasGravIVA = BigDecimal.ZERO;
            dLiqIVAItem = BigDecimal.ZERO;
        }
        return new Taxed(dBasGravIVA, dLiqIVAItem);
    }

    /**
     * Base exenta (E737, NT 013): con afectación 4,
     * {@code [100 × EA008 × (100 − E733)] / [10000 + (E734 × E733)]} a 2 decimales (HALF_UP), con el total a 2
     * decimales; con otra afectación, 0.
     *
     * @param iAfecIVA    afectación.
     * @param dPropIVA    proporción gravada.
     * @param dTasaIVA    tasa.
     * @param dTotOpeItem total del ítem, sin escala.
     * @return la base exenta.
     * @throws NullPointerException si falta un dato que usa la fórmula, como hoy.
     * @throws ArithmeticException  si el divisor da 0 con afectación 4 (división por cero), lo que pasa con una
     *         tasa negativa: por ejemplo, tasa −3200 y proporción 3,125. Ya pasaba en {@code TgCamIVA}.
     */
    public static BigDecimal exemptBase(TiAfecIVA iAfecIVA, BigDecimal dPropIVA, BigDecimal dTasaIVA, BigDecimal dTotOpeItem) {
        int scale = Scales.vat();
        dTotOpeItem = dTotOpeItem.setScale(scale, RoundingMode.HALF_UP);
        if (iAfecIVA.getVal() == 4) {
            // E737 = [100 * EA008 * (100 – E733)] / [10000 + (E734 * E733)]
            return (dTotOpeItem.multiply(HUNDRED.subtract(dPropIVA)).multiply(HUNDRED)).divide((dTasaIVA.multiply(dPropIVA)).add(BigDecimal.valueOf(10000)), scale, RoundingMode.HALF_UP);
        } else {
            return BigDecimal.valueOf(0);
        }
    }

    /**
     * El IVA de un ítem como lo deja el armado: {@link #taxed} y después {@link #exemptBase}.
     *
     * @param iAfecIVA    afectación.
     * @param dPropIVA    proporción gravada.
     * @param dTasaIVA    tasa.
     * @param dTotOpeItem total del ítem, sin escala.
     * @return el IVA del ítem.
     * @throws NullPointerException si falta un dato, como hoy.
     * @throws ArithmeticException  en los casos de {@link #taxed} y de {@link #exemptBase}; el de
     *         {@link #exemptBase} sale después de que {@link #taxed} terminó bien, como en el armado.
     */
    public static VatAmounts compute(TiAfecIVA iAfecIVA, BigDecimal dPropIVA, BigDecimal dTasaIVA, BigDecimal dTotOpeItem) {
        Taxed t = taxed(iAfecIVA, dPropIVA, dTasaIVA, dTotOpeItem);
        return new VatAmounts(t.dBasGravIVA(), t.dLiqIVAItem(), exemptBase(iAfecIVA, dPropIVA, dTasaIVA, dTotOpeItem));
    }
}
