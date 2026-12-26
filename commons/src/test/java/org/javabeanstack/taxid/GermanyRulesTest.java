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
 * {@code USTID} e {@code IDNR} de Alemania ({@code DE}). Usa el ejemplo oficial
 * de BMF-AT ({@code 111111125}) y valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class GermanyRulesTest {

    private static final String OFFICIAL_USTID = "111111125";
    private static final String SYNTHETIC_IDNR = "12345678901";

    private static int checkDigit(String base8) {
        int p = 10;
        for (int i = 0; i < 8; i++) {
            int s = (base8.charAt(i) - '0') + p;
            int m = s % 10;
            if (m == 0) {
                m = 10;
            }
            p = (2 * m) % 11;
        }
        int r = 11 - p;
        return r == 10 ? 0 : r;
    }

    @Test
    @DisplayName("Tipos y orden de Alemania: USTID e IDNR (CA1-03)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("DE");
        assertEquals(List.of("USTID", "IDNR"), types.stream().map(TaxIdType::code).toList());

        TaxIdType ustid = types.get(0);
        assertEquals(TaxIdSubject.ANY, ustid.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, ustid.level());
        assertFalse(ustid.checkDigitBlocking());
        assertEquals("", ustid.mask());
        assertEquals("2026-12-25", ustid.ruleVersion());

        TaxIdType idnr = types.get(1);
        assertEquals(TaxIdSubject.PERSON, idnr.subject());
        assertEquals(TaxIdLevel.STRUCTURE, idnr.level());
        assertFalse(idnr.checkDigitBlocking());
        assertEquals("", idnr.mask());
        assertEquals("2026-12-25", idnr.ruleVersion());
    }

    @Test
    @DisplayName("USTID: ejemplo oficial BMF-AT con y sin prefijo, casos M=0/R=10 y advertencia (CA1-01, CA1-04)")
    public void ustIdNr() {
        TaxIdResult sinPrefijo = TaxIds.validate("DE", "USTID", OFFICIAL_USTID);
        assertChecked("DE", "USTID", OFFICIAL_USTID);
        for (String variante : List.of("DE111111125", "DE 111 111 125", "de-111.111/125")) {
            TaxIdResult conPrefijo = TaxIds.validate("DE", "USTID", variante);
            assertEquals(OFFICIAL_USTID, conPrefijo.canonical());
            assertEquals(sinPrefijo, conPrefijo);
            assertTrue(TaxIdAssessment.sameNumber("DE", "USTID", variante, OFFICIAL_USTID));
            assertTrue(TaxIdAssessment.sameNumber("DE", null, variante, OFFICIAL_USTID));
        }

        //Rama R = 10 -> verificador 0 (base 11111115 -> P final 1 -> R = 10 -> C9 = 0)
        assertChecked("DE", "USTID", "111111150");
        //Rama M = 0 -> M = 10 (C1=1 -> P=2; C2=8 -> S=10 -> M=10)
        String baseConM0 = "18000000";
        assertChecked("DE", "USTID", baseConM0 + checkDigit(baseConM0));

        assertWarning("DE", "USTID", "111111126");
        assertWarning("DE", "USTID", "DE 111 111 126");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("DE", "USTID", "111111126", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        Random random = new Random(49L);
        int casosR10 = 0;
        for (int i = 0; i < 2000; i++) {
            char first = (char) ('1' + i % 9);
            String base = first + random(random, DIGITS, 7);
            int expected = checkDigit(base);
            if (expected == 0) {
                casosR10++;
            }
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("DE", "USTID", base + d);
                } else {
                    assertWarning("DE", "USTID", base + d);
                }
            }
        }
        assertTrue(casosR10 > 0);
    }

    @Test
    @DisplayName("IDNR: 11 dígitos en estructura, sin prefijo DE (CA1-05)")
    public void idNr() {
        assertStructure("DE", "IDNR", SYNTHETIC_IDNR);
        assertStructure("DE", "IDNR", " 12 345 678 901 ");
        assertEquals(SYNTHETIC_IDNR, TaxIds.canonical("DE", "IDNR", "12 345 678 901"));
        assertRejected(TaxIdCause.CHARSET, "DE", "IDNR", "DE" + SYNTHETIC_IDNR);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en ambos tipos (CA1-02, CA1-05)")
    public void rechazos() {
        assertEquals("DE12345", TaxIds.canonical("DE", "USTID", "DE 12345"));
        assertRejected(TaxIdCause.CHARSET, "DE", "USTID", "DE 12345");
        assertRejected(TaxIdCause.CHARSET, "DE", "USTID", "11111112A");
        assertRejected(TaxIdCause.CHARSET, "DE", "USTID", "11111112\uff15");
        assertRejected(TaxIdCause.LENGTH, "DE", "USTID", "11111112");
        assertRejected(TaxIdCause.LENGTH, "DE", "USTID", "1111111250");
        assertRejected(TaxIdCause.STRUCTURE, "DE", "USTID", "011111125");
        assertRejected(TaxIdCause.STRUCTURE, "DE", "USTID", "DE 011111125");

        assertRejected(TaxIdCause.CHARSET, "DE", "IDNR", "1234567890A");
        assertRejected(TaxIdCause.CHARSET, "DE", "IDNR", "1234567890\uff11");
        assertRejected(TaxIdCause.LENGTH, "DE", "IDNR", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "DE", "IDNR", "123456789012");
    }

    @Test
    @DisplayName("Deducción con prefijo y por largo (CA1-07)")
    public void deduccion() {
        assertDeduced("USTID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DE", "DE 111 111 125", null));
        assertDeduced("USTID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DEU", OFFICIAL_USTID, null));
        assertDeduced("USTID", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DE", "111111126", subject(TaxIdSubject.PERSON)));
        assertDeduced("IDNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DE", SYNTHETIC_IDNR, null));
        assertDeduced("IDNR", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DE", SYNTHETIC_IDNR, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("DE", "011111125", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("DE", "1234567890", null));
    }
}
