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

import org.javabeanstack.sifen.core.types.CMondT;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link Scales} (plan JBSSIF, §7.2.2, encargo 1): el valor de cada escala y el trato de la moneda nula de cada lugar
 * de origen. Las expresiones de origen son las del lado {@code -} del parche de §7.2.2.
 */
public class ScalesTest {

    @Test
    public void fixedScalesKeepTheirValues() {
        Assertions.assertEquals(2, Scales.subtotals());
        Assertions.assertEquals(8, Scales.porcDescTotal());
        Assertions.assertEquals(2, Scales.vat());
        Assertions.assertEquals(3, Scales.vatFactor());
        Assertions.assertEquals(2, Scales.porcDesIt());
        Assertions.assertEquals(2, Scales.sedecoOtherCurrencies());
    }

    /** Las tres escalas por moneda, en todas las monedas, contra la expresión de origen. */
    @Test
    public void currencyScalesMatchTheOriginalExpressionForEveryCurrency() {
        for (CMondT m : CMondT.values()) {
            Assertions.assertEquals(m == CMondT.PYG ? 0 : 2, Scales.totOpe(m), m.name());
            Assertions.assertEquals(m.name().equals("PYG") ? 0 : 2, Scales.totBruOpeItem(m), m.name());
            Assertions.assertEquals(m.name().equals("PYG") ? 2 : 2, Scales.totOpeItem(m), m.name());
        }
        Assertions.assertEquals(0, Scales.totOpe(CMondT.PYG));
        Assertions.assertEquals(2, Scales.totOpe(CMondT.USD));
        Assertions.assertEquals(0, Scales.totBruOpeItem(CMondT.PYG));
        Assertions.assertEquals(2, Scales.totBruOpeItem(CMondT.USD));
        Assertions.assertEquals(2, Scales.totOpeItem(CMondT.PYG));
    }

    /** {@code cMoneOpe.name()} lanzaba con la moneda nula; {@code cMoneOpe == CMondT.PYG} no. */
    @Test
    public void nullCurrencyBehavesAsEachOriginalExpression() {
        Assertions.assertThrows(NullPointerException.class, () -> Scales.totBruOpeItem(null));
        Assertions.assertThrows(NullPointerException.class, () -> Scales.totOpeItem(null));
        Assertions.assertEquals(2, Scales.totOpe(null));
    }
}
