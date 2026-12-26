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
 * {@code KMKR}, {@code RK} e {@code IK} de Estonia ({@code EE}). Usa el ejemplo
 * oficial de BMF-AT ({@code 100207415}) y secuencias sintéticas ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class EstoniaRulesTest {

    private static final String OFFICIAL_KMKR = "100207415";
    private static final int[] KMKR_WEIGHTS = {3, 7, 1, 3, 7, 1, 3, 7};

    @Test
    @DisplayName("Tipos y orden de Estonia: KMKR, RK e IK (CA4-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("EE");
        assertEquals(List.of("KMKR", "RK", "IK"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertEquals(TaxIdSubject.ENTITY, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertEquals(TaxIdSubject.PERSON, types.get(2).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(2).level());
        for (TaxIdType type : types) {
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("KMKR (pesos 3-7-1), RK (8 dígitos) e IK (11 dígitos) (CA4-02)")
    public void kmkrRkIk() {
        TaxIdResult sinPrefijo = TaxIds.validate("EE", "KMKR", OFFICIAL_KMKR);
        assertChecked("EE", "KMKR", OFFICIAL_KMKR);

        for (String variante : List.of("EE100207415", "EE 100 207 415", "ee-100.207/415")) {
            TaxIdResult conPrefijo = TaxIds.validate("EE", "KMKR", variante);
            assertEquals(OFFICIAL_KMKR, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("EE", "KMKR", variante, OFFICIAL_KMKR));
            assertTrue(TaxIdAssessment.sameNumber("EE", null, variante, OFFICIAL_KMKR));
        }

        //Suma múltiplo de 10 (3*1 + 7*1 = 10 -> CEIL(10;10) - 10 = 0)
        assertChecked("EE", "KMKR", "100010000");
        assertWarning("EE", "KMKR", "100010001");

        for (String alterado : List.of("100207416", "EE 100207416")) {
            assertWarning("EE", "KMKR", alterado);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("EE", "KMKR", alterado, null);
            assertFalse(evaluacion.isInvalid(), alterado);
            assertTrue(evaluacion.isCheckDigitWarning(), alterado);
        }

        Random random = new Random(372L);
        for (int i = 0; i < 1200; i++) {
            String base8 = "10" + random(random, DIGITS, 6);
            int a1 = sum(base8, KMKR_WEIGHTS);
            int expected = (10 - a1 % 10) % 10;
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("EE", "KMKR", base8 + d);
                } else {
                    assertWarning("EE", "KMKR", base8 + d);
                }
            }
        }

        //RK: 8 dígitos sin prefijo, estructura permisiva en la primera cifra (D11)
        assertStructure("EE", "RK", "12345678");
        assertStructure("EE", "RK", " 8001-2345 ");
        assertStructure("EE", "RK", "01234567");
        assertEquals("80012345", TaxIds.canonical("EE", "RK", " 8001-2345 "));
        assertRejected(TaxIdCause.CHARSET, "EE", "RK", "EE12345678");

        //IK: 11 dígitos sin prefijo, solo estructura (D10)
        assertStructure("EE", "IK", "30101010000");
        assertStructure("EE", "IK", " 5000101-0001 ");
        assertEquals("50001010001", TaxIds.canonical("EE", "IK", " 5000101-0001 "));
        assertRejected(TaxIdCause.CHARSET, "EE", "IK", "EE30101010000");
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en KMKR, RK e IK (CA4-03)")
    public void rechazos() {
        //KMKR
        assertEquals("EE12345", TaxIds.canonical("EE", "KMKR", "EE 12345"));
        assertRejected(TaxIdCause.CHARSET, "EE", "KMKR", "EE 12345");
        assertRejected(TaxIdCause.CHARSET, "EE", "KMKR", "10020741A");
        assertRejected(TaxIdCause.CHARSET, "EE", "KMKR", "10020741\uff15");
        assertRejected(TaxIdCause.LENGTH, "EE", "KMKR", "10020741");
        assertRejected(TaxIdCause.LENGTH, "EE", "KMKR", "1002074150");
        assertRejected(TaxIdCause.STRUCTURE, "EE", "KMKR", "110207415");
        assertRejected(TaxIdCause.STRUCTURE, "EE", "KMKR", "200207415");
        assertRejected(TaxIdCause.STRUCTURE, "EE", "KMKR", "EE 200207415");

        //RK
        assertRejected(TaxIdCause.CHARSET, "EE", "RK", "1234567A");
        assertRejected(TaxIdCause.CHARSET, "EE", "RK", "1234567\uff18");
        assertRejected(TaxIdCause.LENGTH, "EE", "RK", "1234567");
        assertRejected(TaxIdCause.LENGTH, "EE", "RK", "123456789");

        //IK
        assertRejected(TaxIdCause.CHARSET, "EE", "IK", "3010101000A");
        assertRejected(TaxIdCause.CHARSET, "EE", "IK", "3010101000\uff11");
        assertRejected(TaxIdCause.LENGTH, "EE", "IK", "3010101000");
        assertRejected(TaxIdCause.LENGTH, "EE", "IK", "301010100001");
    }

    @Test
    @DisplayName("Deducción por formato entre KMKR (9), RK (8) e IK (11)")
    public void deduccion() {
        assertDeduced("KMKR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("EE", "EE 100207415", null));
        assertDeduced("KMKR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("EST", OFFICIAL_KMKR, null));
        assertDeduced("KMKR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("EE", "100207416", null));
        assertDeduced("RK", TaxIdDeductionSource.FORMAT, TaxIds.deduce("EE", "12345678", null));
        assertDeduced("IK", TaxIdDeductionSource.FORMAT, TaxIds.deduce("EE", "30101010000", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("EE", "200207415", null));
    }
}
