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
 * PEID de Liechtenstein.
 *
 * @author Jorge Enciso
 */
public class LiechtensteinRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("LI");
        assertEquals(List.of("PEID"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("De 1 a 12 dígitos válidos y normalización de separadores")
    public void validos() {
        for (int length = 1; length <= 12; length++) {
            assertStructure("LI", "PEID", "1".repeat(length));
        }
        assertEquals("000123456789", TaxIds.canonical("LI", "PEID", " 000.123-456 789 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "LI", "PEID", "123456A");
        assertRejected(TaxIdCause.CHARSET, "LI", "PEID", "12345\uff16");
        assertRejected(TaxIdCause.LENGTH, "LI", "PEID", "-");
        assertRejected(TaxIdCause.LENGTH, "LI", "PEID", "1234567890123");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("PEID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LI", "1234567", null));
        assertDeduced("PEID", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("LIE", "123456789012", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("LI", "1234567890123", null));
    }
}
