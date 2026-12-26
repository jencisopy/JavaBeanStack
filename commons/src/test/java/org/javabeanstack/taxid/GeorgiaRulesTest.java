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
 * TIN y número personal (PN) de Georgia.
 *
 * @author Jorge Enciso
 */
public class GeorgiaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("GE");
        assertEquals(List.of("TIN", "PN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("TIN de 9 dígitos y PN de 11 dígitos válidos")
    public void validos() {
        assertStructure("GE", "TIN", "123456789");
        assertStructure("GE", "PN", "01000000001");
        assertEquals("123456789", TaxIds.canonical("GE", "TIN", " 123-456-789 "));
        assertEquals("01000000001", TaxIds.canonical("GE", "PN", " 010.0000.0001 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH en TIN y PN (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "GE", "TIN", "12345678A");
        assertRejected(TaxIdCause.LENGTH, "GE", "TIN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "GE", "TIN", "1234567890");

        assertRejected(TaxIdCause.CHARSET, "GE", "PN", "0100000000A");
        assertRejected(TaxIdCause.LENGTH, "GE", "PN", "0100000000");
        assertRejected(TaxIdCause.LENGTH, "GE", "PN", "010000000012");
    }

    @Test
    @DisplayName("Deducción: 9 dígitos TIN y 11 dígitos PN (PERSON) (DA1)")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GE", "123456789", null));
        TaxIdDeduction pn = TaxIds.deduce("GEO", "01000000001", subject(TaxIdSubject.PERSON));
        assertDeduced("PN", TaxIdDeductionSource.FORMAT, pn);
        assertEquals(TaxIdSubject.PERSON, pn.type().subject());
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GE", "1234567890", null));
    }
}
