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
 * TIN de Santa Lucía.
 *
 * @author Jorge Enciso
 */
public class SaintLuciaRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("LC");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("TIN"), TaxIds.getTypes("LCA").stream().map(TaxIdType::code).toList());
        TaxIdType tin = types.get(0);
        assertEquals("LC", tin.country());
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
    }

    @Test
    @DisplayName("De 1 a 6 dígitos; quita separadores y conserva ceros (CA2-02)")
    public void validos() {
        for (String value : List.of("1", "12", "123", "1234", "12345", "123456",
                "000001", "12-34", " 12.34/56 ")) {
            assertStructure("LC", "TIN", value);
        }
        assertEquals("0012", TaxIds.canonical("LC", "TIN", " 00-12 "));
        assertEquals("123456", TaxIds.validate("LC", "TIN", "123-456").display());
    }

    @Test
    @DisplayName("Rechaza 0 y 7 dígitos y caracteres no admitidos (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "LC", "TIN", "12345A");
        assertRejected(TaxIdCause.CHARSET, "LC", "TIN", "12_34");
        assertRejected(TaxIdCause.CHARSET, "LC", "TIN", "\u0661234");
        assertRejected(TaxIdCause.CHARSET, "LC", "TIN", "\uff11234");
        assertRejected(TaxIdCause.LENGTH, "LC", "TIN", "-");
        assertRejected(TaxIdCause.LENGTH, "LC", "TIN", " .-/ ");
        assertRejected(TaxIdCause.LENGTH, "LC", "TIN", "1234567");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LC", "1", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("LCA", "1234", subject(TaxIdSubject.PERSON)));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("LC", "123-456", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("LC", "1234567", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("LC", "---", null));
    }
}
