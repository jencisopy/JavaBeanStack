/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.taxid;

import java.util.List;
import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@code DDV} de Eslovenia ({@code SI}). Usa el ejemplo oficial de BMF-AT
 * ({@code 15012557}) y secuencias sintéticas ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class SloveniaRulesTest {

    private static final String OFFICIAL_DDV = "15012557";
    private static final int[] WEIGHTS = {8, 7, 6, 5, 4, 3, 2};

    @Test
    @DisplayName("Tipos y metadatos de Eslovenia: solo DDV (CA4-01, D16)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("SI");
        assertEquals(List.of("DDV"), types.stream().map(TaxIdType::code).toList());
        TaxIdType ddv = types.get(0);
        assertEquals(TaxIdSubject.ANY, ddv.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, ddv.level());
        assertFalse(ddv.checkDigitBlocking());
        assertEquals("", ddv.mask());
        assertEquals("2026-12-25", ddv.ruleVersion());
        assertFalse(ddv.label().isBlank());
        assertFalse(ddv.hint().isBlank());
    }

    @Test
    @DisplayName("DDV: ejemplo oficial BMF-AT, restos 0 (inválido) y 1 (-> 0), y advertencia (CA4-02)")
    public void ddv() {
        TaxIdResult sinPrefijo = TaxIds.validate("SI", "DDV", OFFICIAL_DDV);
        assertChecked("SI", "DDV", OFFICIAL_DDV);

        for (String variante : List.of("SI15012557", "SI 1501 2557", "si-1501.25/57")) {
            TaxIdResult conPrefijo = TaxIds.validate("SI", "DDV", variante);
            assertEquals(OFFICIAL_DDV, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("SI", "DDV", variante, OFFICIAL_DDV));
            assertTrue(TaxIdAssessment.sameNumber("SI", null, variante, OFFICIAL_DDV));
        }

        //Resto 1 -> R = 11 - 1 = 10 -> verificador 0 (1*8 + 1*4 = 12; 12 mod 11 = 1)
        assertChecked("SI", "DDV", "10001000");
        assertWarning("SI", "DDV", "10001001");

        //Resto 0 -> R = 11 - 0 = 11 inválido: advierte con cualquier dígito final (1*8 + 1*3 = 11)
        for (int d = 0; d < 10; d++) {
            assertWarning("SI", "DDV", "1000010" + d);
        }

        for (String alterado : List.of("15012558", "SI 15012558")) {
            assertWarning("SI", "DDV", alterado);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("SI", "DDV", alterado, null);
            assertFalse(evaluacion.isInvalid(), alterado);
            assertTrue(evaluacion.isCheckDigitWarning(), alterado);
        }

        Random random = new Random(386L);
        int casosResto0 = 0;
        int casosResto1 = 0;
        for (int i = 0; i < 1200; i++) {
            char first = (char) ('1' + i % 9);
            String base7 = first + random(random, DIGITS, 6);
            int r = sum(base7, WEIGHTS) % 11;
            if (r == 0) {
                casosResto0++;
            } else if (r == 1) {
                casosResto1++;
            }
            int expected = r == 0 ? -1 : (r == 1 ? 0 : 11 - r);
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("SI", "DDV", base7 + d);
                } else {
                    assertWarning("SI", "DDV", base7 + d);
                }
            }
        }
        assertTrue(casosResto0 > 0);
        assertTrue(casosResto1 > 0);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en DDV (CA4-03)")
    public void rechazos() {
        assertEquals("SI12345", TaxIds.canonical("SI", "DDV", "SI 12345"));
        assertRejected(TaxIdCause.CHARSET, "SI", "DDV", "SI 12345");
        assertRejected(TaxIdCause.CHARSET, "SI", "DDV", "1501255A");
        assertRejected(TaxIdCause.CHARSET, "SI", "DDV", "1501255\uff17");
        assertRejected(TaxIdCause.LENGTH, "SI", "DDV", "1501255");
        assertRejected(TaxIdCause.LENGTH, "SI", "DDV", "150125570");
        assertRejected(TaxIdCause.STRUCTURE, "SI", "DDV", "05012556");
        assertRejected(TaxIdCause.STRUCTURE, "SI", "DDV", "SI 05012556");
    }

    @Test
    @DisplayName("Deducción en Eslovenia")
    public void deduccion() {
        assertDeduced("DDV", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SI", "SI 1501 2557", null));
        assertDeduced("DDV", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SVN", OFFICIAL_DDV, null));
        assertDeduced("DDV", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SI", "15012558", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("SI", "05012556", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("SI", "1234567", null));
    }
}
