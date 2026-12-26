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
 * NTN y CNIC de Pakistán.
 *
 * @author Jorge Enciso
 */
public class PakistanRulesTest {

    private static final String NTN = "1234567";
    private static final String CNIC = "1234512345671";

    @Test
    @DisplayName("Devuelve NTN (entidad) y CNIC (persona) en el orden de la ficha (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("PK");
        assertEquals(List.of("NTN", "CNIC"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("PAK"));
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
    @DisplayName("Valida 7 dígitos en NTN y 13 en CNIC; rechaza CHARSET y LENGTH (CA3-02)")
    public void estructura() {
        assertStructure("PK", "NTN", NTN);
        assertRejected(TaxIdCause.CHARSET, "PK", "NTN", "123456A");
        assertRejected(TaxIdCause.CHARSET, "PK", "NTN", "123456\uff17");
        assertRejected(TaxIdCause.LENGTH, "PK", "NTN", "123456");
        assertRejected(TaxIdCause.LENGTH, "PK", "NTN", "12345678");

        assertStructure("PK", "CNIC", CNIC);
        assertRejected(TaxIdCause.CHARSET, "PK", "CNIC", "123451234567A");
        assertRejected(TaxIdCause.CHARSET, "PK", "CNIC", "12345_12345671");
        assertRejected(TaxIdCause.LENGTH, "PK", "CNIC", "123451234567");
        assertRejected(TaxIdCause.LENGTH, "PK", "CNIC", "12345123456712");
    }

    @Test
    @DisplayName("Quita guiones y separadores habituales en NTN y CNIC")
    public void separadores() {
        assertEquals(NTN, TaxIds.canonical("PK", "NTN", " 1234-567 "));
        assertEquals(CNIC, TaxIds.canonical("PK", "CNIC", "12345-1234567-1"));
        assertStructure("PK", "NTN", "123 4567");
        assertStructure("PK", "CNIC", "12345-1234567-1");
    }

    @Test
    @DisplayName("Deduce NTN (7) y CNIC (13) por longitud")
    public void deduccion() {
        assertDeduced("NTN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PK", NTN, null));
        assertDeduced("CNIC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PAK", "12345-1234567-1", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PK", "1234567890", null));
    }
}
