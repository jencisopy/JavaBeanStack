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
 * TRN de Jamaica.
 *
 * @author Jorge Enciso
 */
public class JamaicaRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("JM");
        assertEquals(List.of("TRN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("TRN"), TaxIds.getTypes("JAM").stream().map(TaxIdType::code).toList());
        TaxIdType trn = types.get(0);
        assertEquals("JM", trn.country());
        assertEquals(TaxIdSubject.ANY, trn.subject());
        assertEquals(TaxIdLevel.STRUCTURE, trn.level());
        assertFalse(trn.checkDigitBlocking());
    }

    @Test
    @DisplayName("Nueve dígitos sin exigir primer dígito; quita separadores")
    public void validos() {
        for (String value : List.of("000000000", "100000000", "200000000", "987654321",
                "123-456-789", "123 456.789", "012/345/678")) {
            assertStructure("JM", "TRN", value);
        }
        assertEquals("012345678", TaxIds.canonical("JM", "TRN", " 012-345-678 "));
        assertEquals("012345678", TaxIds.validate("JM", "TRN", "012-345-678").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "JM", "TRN", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "JM", "TRN", "123_456789");
        assertRejected(TaxIdCause.CHARSET, "JM", "TRN", "\uff1123456789");
        assertRejected(TaxIdCause.LENGTH, "JM", "TRN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "JM", "TRN", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "JM", "TRN", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("TRN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("JM", "123-456-789", null));
        assertDeduced("TRN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("JAM", "000000001", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("JM", "12345678", null));
    }
}
