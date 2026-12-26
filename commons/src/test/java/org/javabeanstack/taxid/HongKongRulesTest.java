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
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BRN y HKID de Hong Kong.
 *
 * @author Jorge Enciso
 */
public class HongKongRulesTest {

    private static final String BRN = "12345678";
    private static final String HKID_2_LETTERS = "AB1234567";
    private static final String HKID_1_LETTER_A = "A123456A";

    @Test
    @DisplayName("Devuelve BRN (entidad) y HKID (persona) en el orden de la ficha (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("HK");
        assertEquals(List.of("BRN", "HKID"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("HKG"));
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE, type.level());
            assertFalse(type.checkDigitBlocking());
            assertEquals("", type.mask());
            assertEquals("2026-12-25", type.ruleVersion());
        }
    }

    @Test
    @DisplayName("Valida BRN y HKID y rechaza CHARSET, LENGTH y STRUCTURE (CA2-02)")
    public void estructura() {
        assertStructure("HK", "BRN", BRN);
        assertRejected(TaxIdCause.CHARSET, "HK", "BRN", "1234567A");
        assertRejected(TaxIdCause.CHARSET, "HK", "BRN", "1234567\uff18");
        assertRejected(TaxIdCause.LENGTH, "HK", "BRN", "1234567");
        assertRejected(TaxIdCause.LENGTH, "HK", "BRN", "123456789");
        // Número de certificado completo: la ayuda aclara que son solo sus 8 primeros números (M2-01).
        assertRejected(TaxIdCause.LENGTH, "HK", "BRN", "12345678-000-01-26-0");
        assertTrue(TaxIds.getTypes("HK").get(0).hint().contains("8 primeros del certificado"));

        assertStructure("HK", "HKID", HKID_2_LETTERS);
        assertStructure("HK", "HKID", HKID_1_LETTER_A);
        assertRejected(TaxIdCause.CHARSET, "HK", "HKID", "AB123456[7]");
        assertRejected(TaxIdCause.CHARSET, "HK", "HKID", "A123456\u0131");
        assertRejected(TaxIdCause.LENGTH, "HK", "HKID", "A123456");
        assertRejected(TaxIdCause.LENGTH, "HK", "HKID", "AB12345678");

        // Posiciones fijas incumplidas: carácter de control distinto de 0-9 o A, sin letras iniciales, o letra en medio.
        assertRejected(TaxIdCause.STRUCTURE, "HK", "HKID", "A123456(B)");
        assertRejected(TaxIdCause.STRUCTURE, "HK", "HKID", "AB123456(Z)");
        assertRejected(TaxIdCause.STRUCTURE, "HK", "HKID", "12345678");
        assertRejected(TaxIdCause.STRUCTURE, "HK", "HKID", "ABC123456");
        assertRejected(TaxIdCause.STRUCTURE, "HK", "HKID", "A12B4567");
    }

    @Test
    @DisplayName("HKID con y sin paréntesis da la misma forma canónica y pasa a mayúsculas ASCII (CA2-04)")
    public void separadoresYParentesis() {
        assertEquals(HKID_2_LETTERS, TaxIds.canonical("HK", "HKID", "AB123456(7)"));
        assertEquals(HKID_2_LETTERS, TaxIds.canonical("HK", "HKID", "ab 123456 (7)"));
        assertEquals(HKID_1_LETTER_A, TaxIds.canonical("HK", "HKID", "A123456(A)"));
        assertEquals(HKID_1_LETTER_A, TaxIds.canonical("HK", "HKID", "a123456(a)"));
        assertStructure("HK", "HKID", "AB123456(7)");
        assertStructure("HK", "HKID", "A123456(A)");

        assertEquals(BRN, TaxIds.canonical("HK", "BRN", " 1234-5678 "));
        assertStructure("HK", "BRN", "1234 5678");
    }

    @Test
    @DisplayName("Deduce BRN y HKID por forma sin ambigüedad")
    public void deduccion() {
        assertDeduced("BRN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HK", BRN, null));
        assertDeduced("HKID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HK", "AB123456(7)", null));
        assertDeduced("HKID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HKG", "A123456(A)", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("HK", "1234567", null));
    }
}
