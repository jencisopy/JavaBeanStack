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
 * BIN e IIN de Kazajistán.
 *
 * @author Jorge Enciso
 */
public class KazakhstanRulesTest {

    private static final String NUMBER = "123456789012";

    @Test
    @DisplayName("Devuelve BIN (entidad) e IIN (persona) en el orden de la ficha, ambos en nivel STRUCTURE (CA3-01, CA3-03, DA1)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("KZ");
        assertEquals(List.of("BIN", "IIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("KAZ"));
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
    @DisplayName("Valida 12 dígitos en BIN e IIN (bajo DA1) y rechaza CHARSET y LENGTH (CA3-02, CA3-03)")
    public void estructura() {
        for (String code : List.of("BIN", "IIN")) {
            assertStructure("KZ", code, NUMBER);
            assertStructure("KZ", code, "000000000000");
            assertRejected(TaxIdCause.CHARSET, "KZ", code, "12345678901A");
            assertRejected(TaxIdCause.CHARSET, "KZ", code, "12345678901\uff12");
            assertRejected(TaxIdCause.CHARSET, "KZ", code, "1234_56789012");
            assertRejected(TaxIdCause.LENGTH, "KZ", code, "12345678901");
            assertRejected(TaxIdCause.LENGTH, "KZ", code, "1234567890123");
        }
    }

    @Test
    @DisplayName("Quita separadores habituales al normalizar BIN e IIN")
    public void separadores() {
        assertEquals(NUMBER, TaxIds.canonical("KZ", "BIN", " 1234-5678.9012 "));
        assertEquals(NUMBER, TaxIds.canonical("KZ", "IIN", "1234 5678 9012"));
        assertStructure("KZ", "BIN", "1234-5678-9012");
        assertStructure("KZ", "IIN", "1234/5678/9012");
    }

    @Test
    @DisplayName("Deduce BIN en persona jurídica, IIN en persona física y sin tipo sin clase de sujeto (CA3-04)")
    public void deduccion() {
        assertDeduced("BIN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("KZ", NUMBER, subject(TaxIdSubject.ENTITY)));
        assertDeduced("IIN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("KAZ", NUMBER, subject(TaxIdSubject.PERSON)));

        TaxIdDeduction withoutSubject = TaxIds.deduce("KZ", NUMBER, null);
        assertDeduced(null, TaxIdDeductionSource.NONE, withoutSubject);
        assertEquals(List.of("BIN", "IIN"), withoutSubject.candidates().stream().map(TaxIdType::code).toList());

        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("KZ", NUMBER, subject(TaxIdSubject.ANY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("KZ", "12345678901", subject(TaxIdSubject.ENTITY)));
    }
}
