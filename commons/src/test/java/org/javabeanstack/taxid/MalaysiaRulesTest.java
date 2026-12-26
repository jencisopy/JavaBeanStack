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
 * TIN y NRIC de Malasia.
 *
 * @author Jorge Enciso
 */
public class MalaysiaRulesTest {

    /** Ejemplos oficiales de la ficha OCDE de Malasia. */
    private static final String OFFICIAL_INDIVIDUAL_TIN = "IG115002000";
    private static final String OFFICIAL_ENTITY_TIN = "C20880050010";
    private static final String SYNTHETIC_NRIC = "900101141234";

    @Test
    @DisplayName("Devuelve TIN y NRIC (persona) en el orden de la ficha (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("MY");
        assertEquals(List.of("TIN", "NRIC"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("MYS"));
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE, type.level());
            assertFalse(type.checkDigitBlocking());
            assertEquals("", type.mask());
            assertEquals("2026-12-25", type.ruleVersion());
        }
    }

    @Test
    @DisplayName("Acepta los ejemplos oficiales de TIN y rechaza CHARSET, LENGTH y STRUCTURE (CA3-02)")
    public void estructura() {
        assertStructure("MY", "TIN", OFFICIAL_INDIVIDUAL_TIN);
        assertStructure("MY", "TIN", OFFICIAL_ENTITY_TIN);
        assertStructure("MY", "TIN", "IG56003500070");
        assertStructure("MY", "TIN", "D480099002");

        assertRejected(TaxIdCause.CHARSET, "MY", "TIN", "IG11500200$");
        assertRejected(TaxIdCause.CHARSET, "MY", "TIN", "IG11500200\u0131");
        assertRejected(TaxIdCause.LENGTH, "MY", "TIN", "A12345678");
        assertRejected(TaxIdCause.LENGTH, "MY", "TIN", "IG123456789012");
        assertRejected(TaxIdCause.STRUCTURE, "MY", "TIN", "ABC123456789");
        assertRejected(TaxIdCause.STRUCTURE, "MY", "TIN", "1234567890");
        assertRejected(TaxIdCause.STRUCTURE, "MY", "TIN", "IG11500200A");

        assertStructure("MY", "NRIC", SYNTHETIC_NRIC);
        assertRejected(TaxIdCause.CHARSET, "MY", "NRIC", "90010114123A");
        assertRejected(TaxIdCause.CHARSET, "MY", "NRIC", "90010114123\uff14");
        assertRejected(TaxIdCause.LENGTH, "MY", "NRIC", "90010114123");
        assertRejected(TaxIdCause.LENGTH, "MY", "NRIC", "9001011412345");
    }

    @Test
    @DisplayName("Quita guiones y separadores habituales en TIN y NRIC y pasa a mayúsculas ASCII")
    public void separadores() {
        assertEquals(OFFICIAL_INDIVIDUAL_TIN, TaxIds.canonical("MY", "TIN", " ig 115002000 "));
        assertEquals(SYNTHETIC_NRIC, TaxIds.canonical("MY", "NRIC", "900101-14-1234"));
        assertStructure("MY", "TIN", "c-20880050010");
        assertStructure("MY", "NRIC", "900101-14-1234");
    }

    @Test
    @DisplayName("Deduce TIN y NRIC por forma sin ambigüedad")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MY", OFFICIAL_INDIVIDUAL_TIN, null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MYS", OFFICIAL_ENTITY_TIN, null));
        assertDeduced("NRIC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MY", "900101-14-1234", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("MY", "1234567890", null));
    }
}
