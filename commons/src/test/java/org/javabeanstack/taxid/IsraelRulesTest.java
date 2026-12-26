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
 * HP y TZ de Israel.
 *
 * @author Jorge Enciso
 */
public class IsraelRulesTest {

    private static final String NUMBER = "123456789";

    @Test
    @DisplayName("Devuelve HP (entidad) y TZ (persona) en el orden de la ficha (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("IL");
        assertEquals(List.of("HP", "TZ"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("ISR"));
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
    @DisplayName("Valida 9 dígitos y rechaza CHARSET y LENGTH en HP y TZ (CA2-02)")
    public void estructura() {
        for (String code : List.of("HP", "TZ")) {
            assertStructure("IL", code, NUMBER);
            assertRejected(TaxIdCause.CHARSET, "IL", code, "12345678A");
            assertRejected(TaxIdCause.CHARSET, "IL", code, "12345678\uff19");
            assertRejected(TaxIdCause.CHARSET, "IL", code, "123_456789");
            assertRejected(TaxIdCause.LENGTH, "IL", code, "12345678");
            assertRejected(TaxIdCause.LENGTH, "IL", code, "1234567890");
        }
    }

    @Test
    @DisplayName("Quita los separadores habituales al normalizar HP y TZ")
    public void separadores() {
        assertEquals(NUMBER, TaxIds.canonical("IL", "HP", " 12-345.678/9 "));
        assertEquals(NUMBER, TaxIds.canonical("IL", "TZ", "123 456 789"));
        assertStructure("IL", "HP", "12-345-6789");
        assertStructure("IL", "TZ", "123 456 789");
    }

    @Test
    @DisplayName("Deduce HP en persona jurídica, TZ en persona física y sin tipo sin clase de sujeto (CA2-03)")
    public void deduccion() {
        assertDeduced("HP", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("IL", NUMBER, subject(TaxIdSubject.ENTITY)));
        assertDeduced("TZ", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("ISR", NUMBER, subject(TaxIdSubject.PERSON)));

        TaxIdDeduction withoutSubject = TaxIds.deduce("IL", NUMBER, null);
        assertDeduced(null, TaxIdDeductionSource.NONE, withoutSubject);
        assertEquals(List.of("HP", "TZ"), withoutSubject.candidates().stream().map(TaxIdType::code).toList());

        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("IL", NUMBER, subject(TaxIdSubject.ANY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("IL", "12345678", subject(TaxIdSubject.ENTITY)));
    }
}
