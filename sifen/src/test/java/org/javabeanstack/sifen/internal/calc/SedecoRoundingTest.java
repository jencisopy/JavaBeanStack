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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.javabeanstack.sifen.core.fields.util.RedondeoUtil;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.internal.calc.PreviousCode.Outcome;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link SedecoRounding} ≡ {@code RedondeoUtil} (plan JBSSIF, §7.2.2, encargo 2). Como {@code RedondeoUtil} ahora
 * delega en {@link SedecoRounding}, la equivalencia con el código anterior se prueba contra su cuerpo de antes,
 * copiado en {@link PreviousCode}; la delegación pública se comprueba aparte. Se compara con {@code equals}, que
 * mira la escala.
 */
public class SedecoRoundingTest {

    private static final List<CMondT> MONEDAS = Arrays.asList(CMondT.PYG, CMondT.USD, CMondT.EUR, CMondT.BRL, null);

    /** Guaraníes y otra moneda, escala 0, 2 y 3, negativos, múltiplos exactos, medios y cero. */
    static List<BigDecimal> valores() {
        List<BigDecimal> v = new ArrayList<>();
        for (String s : new String[] {"0", "0.00", "0.000", "50", "100", "107437", "107400", "107425", "107475",
                "49", "51", "25", "-25", "-107437", "-50", "1", "0.25", "0.24", "0.26", "0.75", "1.50", "1.49",
                "1.51", "12.345", "12.355", "12.250", "12.750", "-12.345", "-0.25", "-0.75", "1000000.01",
                "999999999999.99", "0.001", "-0.001", "33.3", "7000000", "110000", "0.5", "-0.5"}) {
            v.add(new BigDecimal(s));
        }
        Random r = new Random(20261126L);
        for (int i = 0; i < 300; i++) {
            int escala = new int[] {0, 2, 3}[i % 3];
            long n = r.nextLong() % 100_000_000_000L;
            v.add(BigDecimal.valueOf(n, escala));
        }
        return v;
    }

    @Test
    public void roundingMatchesPreviousCodeForEveryCurrencyAndValue() {
        int compared = 0;
        for (CMondT m : MONEDAS) {
            for (BigDecimal v : valores()) {
                Outcome previous = Outcome.of(() -> PreviousCode.redondeoOficialSET(m, v));
                Outcome calc = Outcome.of(() -> SedecoRounding.rounding(m, v));
                Outcome delegated = Outcome.of(() -> RedondeoUtil.redondeoOficialSET(m, v));
                Assertions.assertEquals(previous, calc, m + " " + v);
                Assertions.assertEquals(previous, delegated, m + " " + v);
                compared++;
            }
        }
        Assertions.assertEquals(MONEDAS.size() * valores().size(), compared);
    }

    @Test
    public void guaraniesAndOtherCurrenciesMatchPreviousCode() {
        for (BigDecimal v : valores()) {
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.redondeoOficialGuaranies(v)),
                    Outcome.of(() -> SedecoRounding.guaranies(v)), v.toPlainString());
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.redondeoOficialGuaranies(v)),
                    Outcome.of(() -> RedondeoUtil.redondeoOficialGuaranies(v)), v.toPlainString());
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.redondeoOficialOtrasMonedas(v)),
                    Outcome.of(() -> SedecoRounding.otherCurrencies(v)), v.toPlainString());
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.redondeoOficialOtrasMonedas(v)),
                    Outcome.of(() -> RedondeoUtil.redondeoOficialOtrasMonedas(v)), v.toPlainString());
        }
    }

    /** Valores conocidos: el resto de 50 con la escala del valor; en otra moneda, 2 decimales y con signo. */
    @Test
    public void knownValues() {
        Assertions.assertEquals(new BigDecimal("37"), SedecoRounding.rounding(CMondT.PYG, new BigDecimal("107437")));
        Assertions.assertEquals(new BigDecimal("37.000"), SedecoRounding.rounding(CMondT.PYG, new BigDecimal("107437.000")));
        Assertions.assertEquals(new BigDecimal("0"), SedecoRounding.rounding(CMondT.PYG, new BigDecimal("107400")));
        Assertions.assertEquals(new BigDecimal("-37"), SedecoRounding.rounding(CMondT.PYG, new BigDecimal("-107437")));
        Assertions.assertEquals(new BigDecimal("0.00"), SedecoRounding.rounding(CMondT.USD, new BigDecimal("1.50")));
        Assertions.assertEquals(new BigDecimal("-0.01"), SedecoRounding.rounding(CMondT.USD, new BigDecimal("1.49")));
        Assertions.assertEquals(new BigDecimal("0.01"), SedecoRounding.rounding(CMondT.USD, new BigDecimal("1.51")));
        // HALF_UP en el cociente: 0,25 / 0,5 = 0,5 → 1 → 0,50
        Assertions.assertEquals(new BigDecimal("-0.25"), SedecoRounding.rounding(CMondT.USD, new BigDecimal("0.25")));
        // la moneda nula se trata como extranjera, sin lanzar
        Assertions.assertEquals(SedecoRounding.otherCurrencies(new BigDecimal("12.345")),
                SedecoRounding.rounding(null, new BigDecimal("12.345")));
    }

    @Test
    public void nullValueThrowsAsBefore() {
        for (CMondT m : MONEDAS) {
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.redondeoOficialSET(m, null)),
                    Outcome.of(() -> SedecoRounding.rounding(m, null)), String.valueOf(m));
            Assertions.assertThrows(NullPointerException.class, () -> SedecoRounding.rounding(m, null));
        }
    }
}
