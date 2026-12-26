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
 * BRN y CRN de Corea del Sur.
 *
 * @author Jorge Enciso
 */
public class SouthKoreaRulesTest {

    private static final String BRN = "1234567890";
    private static final String CRN = "1101111234567";

    @Test
    @DisplayName("Devuelve BRN y CRN en orden; no ofrece RRN como tipo fiscal (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("KR");
        assertEquals(List.of("BRN", "CRN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("KOR"));
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.ENTITY, types.get(1).subject());
        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE, type.level());
            assertFalse(type.checkDigitBlocking());
            assertEquals("", type.mask());
            assertEquals("2026-12-25", type.ruleVersion());
        }
    }

    @Test
    @DisplayName("Valida 10 dígitos en BRN y 13 en CRN; rechaza CHARSET y LENGTH (CA1-03)")
    public void estructura() {
        assertStructure("KR", "BRN", BRN);
        assertRejected(TaxIdCause.CHARSET, "KR", "BRN", "123456789A");
        assertRejected(TaxIdCause.CHARSET, "KR", "BRN", "123_4567890");
        assertRejected(TaxIdCause.LENGTH, "KR", "BRN", "123456789");
        assertRejected(TaxIdCause.LENGTH, "KR", "BRN", "12345678901");

        assertStructure("KR", "CRN", CRN);
        assertRejected(TaxIdCause.CHARSET, "KR", "CRN", "110111123456A");
        assertRejected(TaxIdCause.CHARSET, "KR", "CRN", "110111123456\uff17");
        assertRejected(TaxIdCause.LENGTH, "KR", "CRN", "110111123456");
        assertRejected(TaxIdCause.LENGTH, "KR", "CRN", "11011112345678");
    }

    @Test
    @DisplayName("Quita guiones y separadores habituales en BRN y CRN (CA1-04)")
    public void separadores() {
        assertEquals(BRN, TaxIds.canonical("KR", "BRN", "123-45-67890"));
        assertEquals(CRN, TaxIds.canonical("KR", "CRN", "110111-1234567"));
        assertStructure("KR", "BRN", " 123-45-67890 ");
        assertStructure("KR", "CRN", " 110111-1234567 ");
    }

    @Test
    @DisplayName("Deduce BRN por formato y CRN solo para personas jurídicas (CA1-05)")
    public void deduccion() {
        assertDeduced("BRN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("KR", "123-45-67890", null));
        assertDeduced("CRN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("KR", "110111-1234567", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("KR", "110111-1234567", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("KOR", "110111-1234567", null));
    }
}
