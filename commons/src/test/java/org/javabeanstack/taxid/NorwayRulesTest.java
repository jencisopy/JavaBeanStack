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
 * {@code ORGNR} y {@code FNR} de Noruega ({@code NO}). Usa valores sintéticos y
 * el modelo estructural de la ficha OCDE ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class NorwayRulesTest {

    private static final String SYNTHETIC_ORGNR = "987654325";
    private static final String SYNTHETIC_FNR = "01010100000";
    private static final int[] WEIGHTS = {3, 2, 7, 6, 5, 4, 3, 2};

    @Test
    @DisplayName("Tipos y orden de Noruega: ORGNR y FNR (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("NO");
        assertEquals(List.of("ORGNR", "FNR"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        for (TaxIdType type : types) {
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("ORGNR: prefijo NO, sufijo MVA, módulo 11 de la ficha OCDE y advertencia al alterar verificador (CA3-02)")
    public void orgnr() {
        TaxIdResult base = TaxIds.validate("NO", "ORGNR", SYNTHETIC_ORGNR);
        assertChecked("NO", "ORGNR", SYNTHETIC_ORGNR);
        for (String variante : List.of(
                "NO987654325",
                "987654325MVA",
                "987 654 325 MVA",
                "NO 987 654 325 MVA",
                "no-987.654.325/mva")) {
            assertTrue(variante.length() <= 20, variante);
            TaxIdResult resultado = TaxIds.validate("NO", "ORGNR", variante);
            assertEquals(SYNTHETIC_ORGNR, resultado.canonical(), variante);
            assertEquals(base, resultado, variante);
            assertTrue(TaxIdAssessment.sameNumber("NO", "ORGNR", variante, SYNTHETIC_ORGNR), variante);
            assertTrue(TaxIdAssessment.sameNumber("NO", null, variante, SYNTHETIC_ORGNR), variante);
        }

        //Calculado a mano con la ficha OCDE (M1-02): 9*3+1*2+2*7+3*6+4*5+5*4+6*3+8*2 = 135, resto 3, 11-3 = 8
        assertChecked("NO", "ORGNR", "912345688");
        assertWarning("NO", "ORGNR", "912345683");

        //Primer dígito '8' y caso resto 0 (3*8 + 3*3 = 33 -> resto 0 -> verificador 0)
        assertChecked("NO", "ORGNR", "800000300");
        assertWarning("NO", "ORGNR", "800000301");

        //Resto 1 (3*8 + 3*7 = 45 -> 45 mod 11 = 1 -> 11 - 1 = 10 no asignable): advierte con 0..9
        for (int d = 0; d < 10; d++) {
            assertWarning("NO", "ORGNR", "80000070" + d);
        }

        assertWarning("NO", "ORGNR", "987654326");
        assertWarning("NO", "ORGNR", "NO 987 654 326 MVA");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("NO", "ORGNR", "987654326", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        //M1-01: prefijo NO + cuerpo corto de 7 dígitos (2 + 7 = 9) + sufijo MVA conserva ambos afijos
        assertEquals("NO1234567MVA", TaxIds.canonical("NO", "ORGNR", "NO 1234567 MVA"));
        assertRejected(TaxIdCause.CHARSET, "NO", "ORGNR", "NO 1234567 MVA");

        Random random = new Random(47L);
        int casosResto0 = 0;
        int casosResto1 = 0;
        for (int i = 0; i < 1200; i++) {
            char first = i % 2 == 0 ? '8' : '9';
            String base8 = first + random(random, DIGITS, 7);
            int r = sum(base8, WEIGHTS) % 11;
            if (r == 0) {
                casosResto0++;
            } else if (r == 1) {
                casosResto1++;
            }
            for (int d = 0; d < 10; d++) {
                boolean validDv = r != 1 && d == (r == 0 ? 0 : 11 - r);
                if (validDv) {
                    assertChecked("NO", "ORGNR", base8 + d);
                } else {
                    assertWarning("NO", "ORGNR", base8 + d);
                }
            }
        }
        assertTrue(casosResto0 > 0);
        assertTrue(casosResto1 > 0);
    }

    @Test
    @DisplayName("FNR: 11 dígitos solo en estructura para personas físicas, sin prefijo NO")
    public void fnr() {
        assertStructure("NO", "FNR", SYNTHETIC_FNR);
        assertStructure("NO", "FNR", "410101 00000");
        assertStructure("NO", "FNR", "01 12 99 551 31");
        assertEquals(SYNTHETIC_FNR, TaxIds.canonical("NO", "FNR", " 010101-00000 "));
        assertRejected(TaxIdCause.CHARSET, "NO", "FNR", "NO" + SYNTHETIC_FNR);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en ORGNR y FNR (CA3-03)")
    public void rechazos() {
        //ORGNR
        assertRejected(TaxIdCause.CHARSET, "NO", "ORGNR", "NO 12345");
        assertRejected(TaxIdCause.CHARSET, "NO", "ORGNR", "12345 MVA");
        assertRejected(TaxIdCause.CHARSET, "NO", "ORGNR", "98765432A");
        assertRejected(TaxIdCause.CHARSET, "NO", "ORGNR", "98765432\uff15");
        assertRejected(TaxIdCause.LENGTH, "NO", "ORGNR", "98765432");
        assertRejected(TaxIdCause.LENGTH, "NO", "ORGNR", "9876543250");
        for (char first = '0'; first <= '7'; first++) {
            assertRejected(TaxIdCause.STRUCTURE, "NO", "ORGNR", first + "87654325");
        }
        assertRejected(TaxIdCause.STRUCTURE, "NO", "ORGNR", "NO 787654325 MVA");

        //FNR
        assertRejected(TaxIdCause.CHARSET, "NO", "FNR", "0101010000A");
        assertRejected(TaxIdCause.CHARSET, "NO", "FNR", "0101010000\uff10");
        assertRejected(TaxIdCause.LENGTH, "NO", "FNR", "0101010000");
        assertRejected(TaxIdCause.LENGTH, "NO", "FNR", "010101000000");
    }

    @Test
    @DisplayName("Deducción entre ORGNR (9 dígitos con 8 o 9) y FNR (11 dígitos)")
    public void deduccion() {
        assertDeduced("ORGNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NO", "NO 987 654 325 MVA", null));
        assertDeduced("ORGNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NOR", "987 654 325 MVA", null));
        assertDeduced("ORGNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NO", SYNTHETIC_ORGNR, null));
        assertDeduced("FNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NO", SYNTHETIC_FNR, null));
        assertDeduced("FNR", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("NOR", SYNTHETIC_FNR, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("NO", "787654325", null));
    }
}
