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
 * TIN de Granada.
 *
 * @author Jorge Enciso
 */
public class GrenadaRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("GD");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("TIN"), TaxIds.getTypes("GRD").stream().map(TaxIdType::code).toList());
        TaxIdType tin = types.get(0);
        assertEquals("GD", tin.country());
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
    }

    @Test
    @DisplayName("Seis dígitos; quita separadores y conserva ceros")
    public void validos() {
        for (String value : List.of("123456", "000001", "123-456", " 12.34/56 ")) {
            assertStructure("GD", "TIN", value);
        }
        assertEquals("001234", TaxIds.canonical("GD", "TIN", " 001-234 "));
        assertEquals("001234", TaxIds.validate("GD", "TIN", "001-234").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud distinta de 6 (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "GD", "TIN", "12345A");
        assertRejected(TaxIdCause.CHARSET, "GD", "TIN", "123_456");
        assertRejected(TaxIdCause.CHARSET, "GD", "TIN", "\u066123456");
        assertRejected(TaxIdCause.CHARSET, "GD", "TIN", "\uff1123456");
        assertRejected(TaxIdCause.LENGTH, "GD", "TIN", "12345");
        assertRejected(TaxIdCause.LENGTH, "GD", "TIN", "1234567");
        assertRejected(TaxIdCause.LENGTH, "GD", "TIN", "/");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GD", "123456", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("GRD", "123-456", subject(TaxIdSubject.PERSON)));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("GD", "123456", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GD", "12345", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GD", "1234567", null));
    }
}
