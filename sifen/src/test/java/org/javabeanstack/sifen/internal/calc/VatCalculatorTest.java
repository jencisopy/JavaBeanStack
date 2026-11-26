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
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.internal.calc.PreviousCode.Outcome;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link VatCalculator} (plan JBSSIF, §7.2.2, encargo 5): el IVA del ítem contra el cálculo de antes de
 * {@code TgCamIVA} ({@link PreviousCode#vat}), y {@code compute} ≡ {@code taxed} + {@code exemptBase}.
 */
public class VatCalculatorTest {

    private static final List<TiAfecIVA> AFECTACIONES = Arrays.asList(TiAfecIVA.GRAVADO, TiAfecIVA.EXONERADO,
            TiAfecIVA.EXENTO, TiAfecIVA.GRAVADO_PARCIAL, null);
    private static final BigDecimal[] PROPORCIONES = {null, BigDecimal.ZERO, new BigDecimal("30"), new BigDecimal("50"),
        new BigDecimal("100"), new BigDecimal("33.333")};
    private static final BigDecimal[] TASAS = {null, BigDecimal.ZERO, new BigDecimal("5"), new BigDecimal("10"),
        new BigDecimal("10.00"), new BigDecimal("7")};
    private static final BigDecimal[] TOTALES = {null, BigDecimal.ZERO, new BigDecimal("1"), new BigDecimal("1100"),
        new BigDecimal("47790"), new BigDecimal("30.8625"), new BigDecimal("-500"), new BigDecimal("0.004"),
        new BigDecimal("0.005"), new BigDecimal("99999999.995"), new BigDecimal("1050")};

    @Test
    public void vatMatchesPreviousCodeOnTheFullGrid() {
        int ok = 0;
        int errors = 0;
        for (TiAfecIVA a : AFECTACIONES) {
            for (BigDecimal p : PROPORCIONES) {
                for (BigDecimal t : TASAS) {
                    for (BigDecimal tot : TOTALES) {
                        Outcome previous = Outcome.of(() -> PreviousCode.vat(a, p, t, tot));
                        Outcome calc = Outcome.of(() -> VatCalculator.compute(a, p, t, tot));
                        Assertions.assertEquals(previous, calc, a + " prop=" + p + " tasa=" + t + " total=" + tot);
                        if (calc.ok()) {
                            ok++;
                            VatCalculator.Taxed taxed = VatCalculator.taxed(a, p, t, tot);
                            VatAmounts v = (VatAmounts) calc.value();
                            Assertions.assertEquals(taxed.dBasGravIVA(), v.dBasGravIVA());
                            Assertions.assertEquals(taxed.dLiqIVAItem(), v.dLiqIVAItem());
                            Assertions.assertEquals(VatCalculator.exemptBase(a, p, t, tot), v.dBasExe());
                        } else {
                            errors++;
                        }
                    }
                }
            }
        }
        System.out.println("VatCalculatorTest: " + (ok + errors) + " casos, " + ok + " con IVA y " + errors + " con excepción, iguales al código anterior");
        Assertions.assertTrue(ok > 500 && errors > 500, ok + "/" + errors);
    }

    @Test
    public void vatMatchesPreviousCodeOnSeededRandomAmounts() {
        Random r = new Random(20261126L);
        for (int i = 0; i < 20000; i++) {
            TiAfecIVA a = AFECTACIONES.get(r.nextInt(4));
            BigDecimal p = BigDecimal.valueOf(r.nextInt(101));
            BigDecimal t = new BigDecimal[] {BigDecimal.valueOf(5), BigDecimal.valueOf(10), BigDecimal.ZERO}[r.nextInt(3)];
            BigDecimal tot = BigDecimal.valueOf(r.nextLong() % 10_000_000_000L, r.nextInt(5));
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.vat(a, p, t, tot)), Outcome.of(() -> VatCalculator.compute(a, p, t, tot)),
                    a + " prop=" + p + " tasa=" + t + " total=" + tot);
        }
    }

    @Test
    public void knownValues() {
        // 1100 al 10 %: base 1000.00, IVA 100.00
        VatAmounts v = VatCalculator.compute(TiAfecIVA.GRAVADO, new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("1100"));
        Assertions.assertEquals(new VatAmounts(new BigDecimal("1000.00"), new BigDecimal("100.00"), BigDecimal.valueOf(0)), v);
        // base 0: los dos en BigDecimal.ZERO (escala 0)
        VatAmounts cero = VatCalculator.compute(TiAfecIVA.GRAVADO, new BigDecimal("100"), new BigDecimal("10"), BigDecimal.ZERO);
        Assertions.assertEquals(new VatAmounts(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.valueOf(0)), cero);
        // exento y exonerado: ceros sin escala, aunque el factor se arme
        Assertions.assertEquals(new VatAmounts(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.valueOf(0)),
                VatCalculator.compute(TiAfecIVA.EXENTO, new BigDecimal("0"), new BigDecimal("0"), new BigDecimal("1100")));
        // gravado parcial (NT 013): 50 % al 10 %, 1050 → base exenta 500.00
        VatAmounts parcial = VatCalculator.compute(TiAfecIVA.GRAVADO_PARCIAL, new BigDecimal("50"), new BigDecimal("10"), new BigDecimal("1050"));
        Assertions.assertEquals(new BigDecimal("500.00"), parcial.dBasExe());
        Assertions.assertEquals(new BigDecimal("500.00"), parcial.dBasGravIVA());
        Assertions.assertEquals(new BigDecimal("50.00"), parcial.dLiqIVAItem());
    }

    /** El factor se arma siempre: con afectación 2 o 3 y sin tasa sigue lanzando, como hoy. */
    @Test
    public void throwsNullPointerExceptionWhereTheBuildDoes() {
        BigDecimal cien = new BigDecimal("100");
        Assertions.assertThrows(NullPointerException.class, () -> VatCalculator.taxed(TiAfecIVA.EXENTO, cien, null, cien));
        Assertions.assertThrows(NullPointerException.class, () -> VatCalculator.taxed(TiAfecIVA.EXENTO, null, cien, cien));
        Assertions.assertThrows(NullPointerException.class, () -> VatCalculator.taxed(TiAfecIVA.GRAVADO, cien, cien, null));
        Assertions.assertThrows(NullPointerException.class, () -> VatCalculator.taxed(null, cien, cien, cien));
        Assertions.assertThrows(NullPointerException.class, () -> VatCalculator.exemptBase(null, cien, cien, cien));
        Assertions.assertThrows(NullPointerException.class, () -> VatCalculator.exemptBase(TiAfecIVA.EXENTO, cien, cien, null));
        // exemptBase con otra afectación no lee la proporción ni la tasa
        Assertions.assertEquals(BigDecimal.valueOf(0), VatCalculator.exemptBase(TiAfecIVA.GRAVADO, null, null, cien));
        Assertions.assertThrows(NullPointerException.class, () -> VatCalculator.exemptBase(TiAfecIVA.GRAVADO_PARCIAL, null, cien, cien));
    }
}
