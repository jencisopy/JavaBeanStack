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
 * {@code TVA} y {@code MATR} de Luxemburgo ({@code LU}). Usa el ejemplo oficial
 * de BMF-AT ({@code 10000356}) y valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class LuxembourgRulesTest {

    private static final String OFFICIAL_TVA = "10000356";
    private static final int[] MATR_WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    @Test
    @DisplayName("Tipos y orden de Luxemburgo: TVA y MATR (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("LU");
        assertEquals(List.of("TVA", "MATR"), types.stream().map(TaxIdType::code).toList());
        for (TaxIdType type : types) {
            assertEquals(TaxIdSubject.ANY, type.subject(), type.code());
            assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, type.level(), type.code());
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("TVA: ejemplo oficial BMF-AT módulo 89 y advertencia al alterar verificador (CA2-02)")
    public void tva() {
        TaxIdResult sinPrefijo = TaxIds.validate("LU", "TVA", OFFICIAL_TVA);
        assertChecked("LU", "TVA", OFFICIAL_TVA);
        for (String variante : List.of("LU10000356", "LU 1000.0356", "lu-1000/0356")) {
            TaxIdResult conPrefijo = TaxIds.validate("LU", "TVA", variante);
            assertEquals(OFFICIAL_TVA, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("LU", "TVA", variante, OFFICIAL_TVA));
            assertTrue(TaxIdAssessment.sameNumber("LU", null, variante, OFFICIAL_TVA));
        }

        //Caso resto 0 y sufijos >= 89 que nunca pueden ser resto módulo 89
        assertChecked("LU", "TVA", "00008900");
        assertWarning("LU", "TVA", "00008989");
        assertWarning("LU", "TVA", "10000357");
        assertWarning("LU", "TVA", "LU 10000357");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("LU", "TVA", "10000357", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        Random random = new Random(352L);
        for (int i = 0; i < 1000; i++) {
            String base6 = random(random, DIGITS, 6);
            int expected = Integer.parseInt(base6) % 89;
            assertChecked("LU", "TVA", base6 + String.format("%02d", expected));
            int wrong = (expected + 1) % 100;
            assertWarning("LU", "TVA", base6 + String.format("%02d", wrong));
        }
    }

    @Test
    @DisplayName("MATR: 11 dígitos con verificador módulo 11 (OCDE) y 13 dígitos solo en estructura (CA2-02)")
    public void matricule11Y13() {
        //Calculado a mano con la ficha OCDE (M1-02):
        //1*5+2*4+3*3+4*2+5*7+6*6+7*5+8*4+9*3+0*2 = 195, resto 8, 11-8 = 3
        assertChecked("LU", "MATR", "12345678903");
        assertWarning("LU", "MATR", "12345678908");

        //Resto 0 -> verificador 0 (ficha OCDE)
        assertChecked("LU", "MATR", "00000000000");
        assertWarning("LU", "MATR", "00000000001");

        //Resto 1 (4*3 + 0*2 = 12 -> 12 mod 11 = 1): no se asigna según la ficha OCDE -> advierte con 0..9
        for (int d = 0; d < 10; d++) {
            assertWarning("LU", "MATR", "0000000040" + d);
        }

        Random random = new Random(3520L);
        int casosResto0 = 0;
        int casosResto1 = 0;
        for (int i = 0; i < 1200; i++) {
            String base10 = random(random, DIGITS, 10);
            int r = sum(base10, MATR_WEIGHTS) % 11;
            if (r == 0) {
                casosResto0++;
            } else if (r == 1) {
                casosResto1++;
            }
            for (int d = 0; d < 10; d++) {
                boolean validDv = r != 1 && d == (r == 0 ? 0 : 11 - r);
                if (validDv) {
                    assertChecked("LU", "MATR", base10 + d);
                } else {
                    assertWarning("LU", "MATR", base10 + d);
                }
            }
        }
        assertTrue(casosResto0 > 0);
        assertTrue(casosResto1 > 0);

        //13 dígitos (personas físicas): hasCheckDigit falso -> valida solo estructura con cualquier final
        for (int d = 0; d < 10; d++) {
            String trece = "100000000000" + d;
            assertStructure("LU", "MATR", trece);
            TaxIdAssessment evaluacion13 = TaxIdAssessment.of("LU", "MATR", trece, null);
            assertFalse(evaluacion13.isInvalid());
            assertFalse(evaluacion13.isCheckDigitWarning());
        }
        assertStructure("LU", "MATR", "1000 0000 0000 0");

        //No acepta prefijo LU
        assertRejected(TaxIdCause.CHARSET, "LU", "MATR", "LU00000000000");
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH, incluido el largo intermedio no admitido de 12 dígitos (CA2-03)")
    public void rechazos() {
        //TVA
        assertEquals("LU1234", TaxIds.canonical("LU", "TVA", "LU 1234"));
        assertRejected(TaxIdCause.CHARSET, "LU", "TVA", "LU 1234");
        assertRejected(TaxIdCause.CHARSET, "LU", "TVA", "1000035A");
        assertRejected(TaxIdCause.CHARSET, "LU", "TVA", "1000035\uff16");
        assertRejected(TaxIdCause.LENGTH, "LU", "TVA", "1000035");
        assertRejected(TaxIdCause.LENGTH, "LU", "TVA", "100003560");

        //MATR (solo 11 o 13 dígitos; 10, 12 y 14 dan LENGTH)
        assertRejected(TaxIdCause.CHARSET, "LU", "MATR", "0000000000A");
        assertRejected(TaxIdCause.CHARSET, "LU", "MATR", "00000000000A");
        assertRejected(TaxIdCause.CHARSET, "LU", "MATR", "000000000000\uff10");
        assertRejected(TaxIdCause.LENGTH, "LU", "MATR", "0000000000");
        assertRejected(TaxIdCause.LENGTH, "LU", "MATR", "000000000000");
        assertRejected(TaxIdCause.LENGTH, "LU", "MATR", "00000000000000");
    }

    @Test
    @DisplayName("Deducción entre TVA (8 dígitos) y MATR (11 o 13 dígitos)")
    public void deduccion() {
        assertDeduced("TVA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LU", "LU 10000356", null));
        assertDeduced("TVA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LUX", OFFICIAL_TVA, null));
        assertDeduced("MATR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LU", "00000000000", null));
        assertDeduced("MATR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LU", "0000000000000", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("LU", "000000000000", null));
    }
}
