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
 * {@code ALV} y {@code HETU} de Finlandia ({@code FI}). Usa el ejemplo oficial
 * de BMF-AT ({@code 09853608}) y valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class FinlandRulesTest {

    private static final String OFFICIAL_ALV = "09853608";
    private static final int[] WEIGHTS = {7, 9, 10, 5, 8, 4, 2};
    private static final String CENTURY_SIGNS = "+-YXWVUABCDEF";

    @Test
    @DisplayName("Tipos y orden de Finlandia: ALV y HETU (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("FI");
        assertEquals(List.of("ALV", "HETU"), types.stream().map(TaxIdType::code).toList());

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
    @DisplayName("ALV: ejemplo oficial BMF-AT módulo 11, casos resto 0/1 y advertencia al alterar verificador (CA3-02)")
    public void alv() {
        TaxIdResult sinPrefijo = TaxIds.validate("FI", "ALV", OFFICIAL_ALV);
        assertChecked("FI", "ALV", OFFICIAL_ALV);
        for (String variante : List.of("FI09853608", "FI 0985360-8", "0985360-8", "fi.0985/3608")) {
            TaxIdResult resultado = TaxIds.validate("FI", "ALV", variante);
            assertEquals(OFFICIAL_ALV, resultado.canonical(), variante);
            assertEquals(sinPrefijo, resultado, variante);
            assertTrue(TaxIdAssessment.sameNumber("FI", "ALV", variante, OFFICIAL_ALV));
            assertTrue(TaxIdAssessment.sameNumber("FI", null, variante, OFFICIAL_ALV));
        }

        //Resto 0 (7*1 + 4*1 = 11 -> R = 11 -> C8 = 0)
        assertChecked("FI", "ALV", "10000100");
        assertWarning("FI", "ALV", "10000101");

        //Resto 1 (2*6 = 12 -> 12 mod 11 = 1 -> R = 10 inválido en BMF-AT): advierte con 0..9
        for (int d = 0; d < 10; d++) {
            assertWarning("FI", "ALV", "0000006" + d);
        }

        assertWarning("FI", "ALV", "09853609");
        assertWarning("FI", "ALV", "FI 0985360-9");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("FI", "ALV", "09853609", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        Random random = new Random(358L);
        int casosResto0 = 0;
        int casosResto1 = 0;
        for (int i = 0; i < 1200; i++) {
            String base7 = random(random, DIGITS, 7);
            int r = sum(base7, WEIGHTS) % 11;
            if (r == 0) {
                casosResto0++;
            } else if (r == 1) {
                casosResto1++;
            }
            for (int d = 0; d < 10; d++) {
                boolean validDv = r != 1 && d == (r == 0 ? 0 : 11 - r);
                if (validDv) {
                    assertChecked("FI", "ALV", base7 + d);
                } else {
                    assertWarning("FI", "ALV", base7 + d);
                }
            }
        }
        assertTrue(casosResto0 > 0);
        assertTrue(casosResto1 > 0);
    }

    @Test
    @DisplayName("HETU: conserva el signo de siglo ('-', '+' o letra) y rechaza el valor sin él con LENGTH (CA3-04)")
    public void hetuConservaSignoDeSiglo() {
        TaxIdResult conGuion = TaxIds.validate("FI", "HETU", "010101-123X");
        assertStructure("FI", "HETU", "010101-123X");
        assertEquals("010101-123X", conGuion.canonical());
        assertEquals("010101-123X", conGuion.display());
        assertEquals("010101-123X", TaxIds.canonical("FI", "HETU", " 010101 - 123x "));

        //Los 13 signos de siglo autorizados por CE y OCDE (+, -, Y, X, W, V, U, A, B, C, D, E, F)
        for (char sign : CENTURY_SIGNS.toCharArray()) {
            String upper = "010101" + sign + "123X";
            assertStructure("FI", "HETU", upper);
            assertEquals(upper, TaxIds.canonical("FI", "HETU", upper));

            String lower = "010101" + Character.toLowerCase(sign) + "1230";
            String expectedCanonical = "010101" + sign + "1230";
            assertStructure("FI", "HETU", lower);
            assertEquals(expectedCanonical, TaxIds.canonical("FI", "HETU", lower));
        }

        //Sin el signo de siglo (10 caracteres): rechazo obligatorio con LENGTH (CA3-04)
        assertRejected(TaxIdCause.LENGTH, "FI", "HETU", "010101123X");
        assertRejected(TaxIdCause.LENGTH, "FI", "HETU", "0101011234");
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en ALV y HETU (CA3-03, CA3-04)")
    public void rechazos() {
        //ALV
        assertEquals("FI1234", TaxIds.canonical("FI", "ALV", "FI 1234"));
        assertRejected(TaxIdCause.CHARSET, "FI", "ALV", "FI 1234");
        assertRejected(TaxIdCause.CHARSET, "FI", "ALV", "0985360A");
        assertRejected(TaxIdCause.CHARSET, "FI", "ALV", "0985360\uff18");
        assertRejected(TaxIdCause.LENGTH, "FI", "ALV", "0985360");
        assertRejected(TaxIdCause.LENGTH, "FI", "ALV", "098536080");

        //HETU: punto, barra y símbolos fuera de [0-9A-Z+-] dan CHARSET
        assertRejected(TaxIdCause.CHARSET, "FI", "HETU", "010101/123X");
        assertRejected(TaxIdCause.CHARSET, "FI", "HETU", "010101.123X");
        assertRejected(TaxIdCause.CHARSET, "FI", "HETU", "010101*123X");
        assertRejected(TaxIdCause.CHARSET, "FI", "HETU", "010101-123\uff10");

        //HETU: 10 caracteres (sin signo) o 12 caracteres dan LENGTH
        assertRejected(TaxIdCause.LENGTH, "FI", "HETU", "010101123X");
        assertRejected(TaxIdCause.LENGTH, "FI", "HETU", "010101-1234X");
        assertRejected(TaxIdCause.LENGTH, "FI", "HETU", "FI010101-123X");

        //HETU: dígitos o letras no autorizadas en la 7.ª posición o signos fuera de lugar dan STRUCTURE
        for (char invalidSign : "0123456789GHIJKLMNOPQRSTZ".toCharArray()) {
            assertRejected(TaxIdCause.STRUCTURE, "FI", "HETU", "010101" + invalidSign + "123X");
        }
        assertRejected(TaxIdCause.STRUCTURE, "FI", "HETU", "A10101-123X");
        assertRejected(TaxIdCause.STRUCTURE, "FI", "HETU", "010101-12AX");
        assertRejected(TaxIdCause.STRUCTURE, "FI", "HETU", "010101-123-");
        assertRejected(TaxIdCause.STRUCTURE, "FI", "HETU", "010101-123+");
    }

    @Test
    @DisplayName("Deducción entre ALV (8 dígitos) y HETU (11 caracteres con signo de siglo)")
    public void deduccion() {
        assertDeduced("ALV", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FI", "FI 0985360-8", null));
        assertDeduced("ALV", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FIN", OFFICIAL_ALV, null));
        assertDeduced("HETU", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FI", "010101-123X", null));
        assertDeduced("HETU", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("FIN", "010101A1230", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("FI", "010101123X", null));
    }
}
