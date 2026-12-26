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
 * {@code VAT} y {@code TIN} de Hungría ({@code HU}). Usa los dos ejemplos
 * oficiales de BMF-AT ({@code 10597190} y {@code 21376414}) y valores
 * sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class HungaryRulesTest {

    private static final String OFFICIAL_VAT_ZERO = "10597190";
    private static final String OFFICIAL_VAT_NONZERO = "21376414";
    private static final String SYNTHETIC_ENTITY_TIN = "10597190241";
    private static final String SYNTHETIC_PERSON_TIN = "8123456789";
    private static final int[] WEIGHTS = {9, 7, 3, 1, 9, 7, 3};

    @Test
    @DisplayName("Tipos y orden de Hungría: VAT y TIN (CA3-01, D6)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("HU");
        assertEquals(List.of("VAT", "TIN"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        for (TaxIdType type : types) {
            assertEquals(TaxIdSubject.ANY, type.subject(), type.code());
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("VAT: ejemplos oficiales BMF-AT con pesos 9-7-3-1 y advertencia al alterar verificador (CA3-02)")
    public void vat() {
        TaxIdResult sinPrefijo = TaxIds.validate("HU", "VAT", OFFICIAL_VAT_ZERO);
        assertChecked("HU", "VAT", OFFICIAL_VAT_ZERO);
        assertChecked("HU", "VAT", OFFICIAL_VAT_NONZERO);

        for (String variante : List.of("HU10597190", "HU 1059-7190", "hu.1059/7190")) {
            TaxIdResult conPrefijo = TaxIds.validate("HU", "VAT", variante);
            assertEquals(OFFICIAL_VAT_ZERO, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("HU", "VAT", variante, OFFICIAL_VAT_ZERO));
            assertTrue(TaxIdAssessment.sameNumber("HU", null, variante, OFFICIAL_VAT_ZERO));
        }

        for (String alterado : List.of("10597191", "HU 1059-7191", "21376415")) {
            assertWarning("HU", "VAT", alterado);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("HU", "VAT", alterado, null);
            assertFalse(evaluacion.isInvalid(), alterado);
            assertTrue(evaluacion.isCheckDigitWarning(), alterado);
        }

        Random random = new Random(36L);
        for (int i = 0; i < 1200; i++) {
            String base7 = random(random, DIGITS, 7);
            int expected = (10 - sum(base7, WEIGHTS) % 10) % 10;
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("HU", "VAT", base7 + d);
                } else {
                    assertWarning("HU", "VAT", base7 + d);
                }
            }
        }
    }

    @Test
    @DisplayName("TIN: 11 dígitos (xxxxxxxx-y-zz) o 10 dígitos comenzando con 8, sin prefijo HU")
    public void tin() {
        assertStructure("HU", "TIN", SYNTHETIC_ENTITY_TIN);
        assertStructure("HU", "TIN", "10597190-2-41");
        assertStructure("HU", "TIN", "01234567890");
        assertEquals(SYNTHETIC_ENTITY_TIN, TaxIds.canonical("HU", "TIN", " 10597190-2-41 "));

        assertStructure("HU", "TIN", SYNTHETIC_PERSON_TIN);
        assertStructure("HU", "TIN", "8123 456 789");
        assertEquals(SYNTHETIC_PERSON_TIN, TaxIds.canonical("HU", "TIN", " 8123-456-789 "));

        assertRejected(TaxIdCause.CHARSET, "HU", "TIN", "HU" + SYNTHETIC_ENTITY_TIN);
        assertRejected(TaxIdCause.CHARSET, "HU", "TIN", "HU" + SYNTHETIC_PERSON_TIN);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en VAT y TIN (CA3-03)")
    public void rechazos() {
        //VAT
        assertEquals("HU1234", TaxIds.canonical("HU", "VAT", "HU 1234"));
        assertRejected(TaxIdCause.CHARSET, "HU", "VAT", "HU 1234");
        assertRejected(TaxIdCause.CHARSET, "HU", "VAT", "1059719A");
        assertRejected(TaxIdCause.CHARSET, "HU", "VAT", "1059719\uff10");
        assertRejected(TaxIdCause.LENGTH, "HU", "VAT", "1059719");
        assertRejected(TaxIdCause.LENGTH, "HU", "VAT", "105971900");

        //TIN: caracteres no numéricos dan CHARSET
        assertRejected(TaxIdCause.CHARSET, "HU", "TIN", "812345678A");
        assertRejected(TaxIdCause.CHARSET, "HU", "TIN", "1059719024\uff11");

        //TIN: largos < 10 o > 11 dan LENGTH
        assertRejected(TaxIdCause.LENGTH, "HU", "TIN", "10597190");
        assertRejected(TaxIdCause.LENGTH, "HU", "TIN", "812345678");
        assertRejected(TaxIdCause.LENGTH, "HU", "TIN", "105971902410");

        //TIN: 10 dígitos que no empiezan con '8' dan STRUCTURE
        for (char first : "012345679".toCharArray()) {
            assertRejected(TaxIdCause.STRUCTURE, "HU", "TIN", first + "123456789");
        }
    }

    @Test
    @DisplayName("Deducción entre VAT (8 dígitos) y TIN (11 dígitos o 10 iniciados en 8)")
    public void deduccion() {
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HU", "HU 1059-7190", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HUN", OFFICIAL_VAT_ZERO, null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HU", "10597190-2-41", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HUN", SYNTHETIC_PERSON_TIN, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("HU", "7123456789", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("HU", "123456789", null));
    }
}
