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
 * VKN y TCKN de Turquía.
 *
 * @author Jorge Enciso
 */
public class TurkeyRulesTest {

    /** Ejemplo oficial de la ficha OCDE de Turquía. */
    private static final String OFFICIAL_VKN = "1230005284";
    private static final String SYNTHETIC_TCKN = "12345678901";

    @Test
    @DisplayName("Devuelve VKN y TCKN en el orden de la ficha (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("TR");
        assertEquals(List.of("VKN", "TCKN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("TUR"));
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
    @DisplayName("Valida 10 dígitos en VKN y 11 en TCKN; rechaza CHARSET y LENGTH (CA2-02)")
    public void estructura() {
        assertStructure("TR", "VKN", OFFICIAL_VKN);
        assertRejected(TaxIdCause.CHARSET, "TR", "VKN", "123000528A");
        assertRejected(TaxIdCause.CHARSET, "TR", "VKN", "123000528\uff14");
        assertRejected(TaxIdCause.LENGTH, "TR", "VKN", "123000528");
        assertRejected(TaxIdCause.LENGTH, "TR", "VKN", "12300052840");

        assertStructure("TR", "TCKN", SYNTHETIC_TCKN);
        assertRejected(TaxIdCause.CHARSET, "TR", "TCKN", "1234567890A");
        assertRejected(TaxIdCause.CHARSET, "TR", "TCKN", "123_45678901");
        assertRejected(TaxIdCause.LENGTH, "TR", "TCKN", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "TR", "TCKN", "123456789012");
    }

    @Test
    @DisplayName("Quita separadores habituales al normalizar VKN y TCKN")
    public void separadores() {
        assertEquals(OFFICIAL_VKN, TaxIds.canonical("TR", "VKN", " 123-000.528/4 "));
        assertEquals(SYNTHETIC_TCKN, TaxIds.canonical("TR", "TCKN", "123 456 789 01"));
        assertStructure("TR", "VKN", "123 000 5284");
        assertStructure("TR", "TCKN", "123-456-78901");
    }

    @Test
    @DisplayName("Deduce VKN (10) y TCKN (11) por longitud")
    public void deduccion() {
        assertDeduced("VKN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("TR", OFFICIAL_VKN, null));
        assertDeduced("TCKN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("TUR", SYNTHETIC_TCKN, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("TR", "123456789", null));
    }
}
