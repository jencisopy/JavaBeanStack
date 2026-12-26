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
 * {@code CVR} y {@code CPR} de Dinamarca ({@code DK}). Usa el ejemplo oficial
 * de BMF-AT ({@code 88146328}) y valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class DenmarkRulesTest {

    private static final String OFFICIAL_CVR = "88146328";
    private static final String SYNTHETIC_CPR = "0101011234";
    private static final int[] WEIGHTS = {2, 7, 6, 5, 4, 3, 2, 1};

    @Test
    @DisplayName("Tipos y orden de Dinamarca: CVR y CPR (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("DK");
        assertEquals(List.of("CVR", "CPR"), types.stream().map(TaxIdType::code).toList());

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
    @DisplayName("CVR: ejemplo oficial BMF-AT divisible por 11 y advertencia al alterar verificador (CA3-02)")
    public void cvr() {
        TaxIdResult sinPrefijo = TaxIds.validate("DK", "CVR", OFFICIAL_CVR);
        assertChecked("DK", "CVR", OFFICIAL_CVR);
        for (String variante : List.of("DK88146328", "DK 88 14 63 28", "dk-88.14/6328")) {
            TaxIdResult conPrefijo = TaxIds.validate("DK", "CVR", variante);
            assertEquals(OFFICIAL_CVR, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("DK", "CVR", variante, OFFICIAL_CVR));
            assertTrue(TaxIdAssessment.sameNumber("DK", null, variante, OFFICIAL_CVR));
        }

        assertWarning("DK", "CVR", "88146329");
        assertWarning("DK", "CVR", "DK 88146329");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("DK", "CVR", "88146329", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        Random random = new Random(45L);
        for (int i = 0; i < 1200; i++) {
            char first = (char) ('1' + i % 9);
            String base7 = first + random(random, DIGITS, 6);
            for (int d = 0; d < 10; d++) {
                String candidate = base7 + d;
                if (sum(candidate, WEIGHTS) % 11 == 0) {
                    assertChecked("DK", "CVR", candidate);
                } else {
                    assertWarning("DK", "CVR", candidate);
                }
            }
        }
    }

    @Test
    @DisplayName("CPR: 10 dígitos solo en estructura para personas físicas, sin prefijo DK")
    public void cpr() {
        assertStructure("DK", "CPR", SYNTHETIC_CPR);
        assertStructure("DK", "CPR", "010101-1234");
        assertEquals(SYNTHETIC_CPR, TaxIds.canonical("DK", "CPR", " 010101-1234 "));
        assertRejected(TaxIdCause.CHARSET, "DK", "CPR", "DK" + SYNTHETIC_CPR);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en CVR y CPR (CA3-03)")
    public void rechazos() {
        //CVR
        assertEquals("DK1234", TaxIds.canonical("DK", "CVR", "DK 1234"));
        assertRejected(TaxIdCause.CHARSET, "DK", "CVR", "DK 1234");
        assertRejected(TaxIdCause.CHARSET, "DK", "CVR", "8814632A");
        assertRejected(TaxIdCause.CHARSET, "DK", "CVR", "8814632\uff18");
        assertRejected(TaxIdCause.LENGTH, "DK", "CVR", "8814632");
        assertRejected(TaxIdCause.LENGTH, "DK", "CVR", "881463280");
        assertRejected(TaxIdCause.STRUCTURE, "DK", "CVR", "08146328");
        assertRejected(TaxIdCause.STRUCTURE, "DK", "CVR", "00000051");
        assertRejected(TaxIdCause.STRUCTURE, "DK", "CVR", "DK 08146328");

        //CPR
        assertRejected(TaxIdCause.CHARSET, "DK", "CPR", "010101123A");
        assertRejected(TaxIdCause.CHARSET, "DK", "CPR", "010101123\uff14");
        assertRejected(TaxIdCause.LENGTH, "DK", "CPR", "010101123");
        assertRejected(TaxIdCause.LENGTH, "DK", "CPR", "01010112345");
    }

    @Test
    @DisplayName("Deducción entre CVR (8 dígitos) y CPR (10 dígitos)")
    public void deduccion() {
        assertDeduced("CVR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DK", "DK 88 14 63 28", null));
        assertDeduced("CVR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DNK", OFFICIAL_CVR, null));
        assertDeduced("CVR", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DK", "88146329", subject(TaxIdSubject.PERSON)));
        assertDeduced("CPR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DK", "010101-1234", null));
        assertDeduced("CPR", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DNK", SYNTHETIC_CPR, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("DK", "08146328", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("DK", "123456789", null));
    }
}
