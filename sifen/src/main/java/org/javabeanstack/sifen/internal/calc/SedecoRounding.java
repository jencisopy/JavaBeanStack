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
import org.javabeanstack.sifen.core.types.CMondT;

/**
 * Redondeo oficial de la Resolución 314/2014 de la SEDECO (plan JBSSIF, §7.2.2): el cuerpo de
 * {@code core.fields.util.RedondeoUtil}, que queda delegando acá con sus mismas firmas.
 *
 * <p>Guaraníes: múltiplos de 50 ({@code 107.437} redondea 37 y queda {@code 107.400}). Otra moneda: múltiplos de
 * 0,50, hacia arriba o hacia abajo (HALF_UP, I3-34). El resultado es lo que se resta del total, con signo.</p>
 */
public final class SedecoRounding {

    private SedecoRounding() {
    }

    /**
     * Redondeo del total según la moneda: guaraníes si es {@code PYG}; cualquier otra, también la nula, como
     * moneda extranjera.
     *
     * @param cMondT moneda; puede ser {@code null}.
     * @param valor  total a redondear.
     * @return el redondeo con signo (positivo: se resta del total).
     */
    public static BigDecimal rounding(CMondT cMondT, BigDecimal valor) {
        if (cMondT == CMondT.PYG) {
            return guaranies(valor);
        } else {
            return otherCurrencies(valor);
        }
    }

    /**
     * Redondeo en guaraníes: el resto de dividir por 50, con la escala del valor.
     *
     * @param valor total en guaraníes.
     * @return el redondeo.
     */
    public static BigDecimal guaranies(BigDecimal valor) {
        return valor.remainder(BigDecimal.valueOf(50));
    }

    /**
     * Redondeo en moneda extranjera a múltiplos de 0,50 (HALF_UP): la diferencia {@code valor − redondeado}, con
     * la escala de {@link Scales#sedecoOtherCurrencies()} (§4.3, E0-03).
     *
     * @param value total de la operación ({@code dTotOpe}).
     * @return el redondeo con signo (positivo: se resta del total).
     */
    public static BigDecimal otherCurrencies(BigDecimal value) {
        BigDecimal fiftyCents = new BigDecimal("0.5");
        BigDecimal dividedValue = value.divide(fiftyCents, 0, RoundingMode.HALF_UP);
        BigDecimal roundedValue = dividedValue.multiply(fiftyCents);
        return roundedValue.subtract(value).negate().setScale(Scales.sedecoOtherCurrencies(), RoundingMode.HALF_UP);
    }
}
