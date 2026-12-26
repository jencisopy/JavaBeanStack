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
 * TIN de Dominica.
 *
 * @author Jorge Enciso
 */
public class DominicaRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("DM");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("TIN"), TaxIds.getTypes("DMA").stream().map(TaxIdType::code).toList());
        TaxIdType tin = types.get(0);
        assertEquals("DM", tin.country());
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
    }

    @Test
    @DisplayName("De uno a siete dígitos (E2-01); quita separadores y conserva ceros")
    public void validos() {
        //Ficha OCDE: "a maximum of six (6) digits and one (1) check digit"
        for (String value : List.of("1", "12345", "1234-5", "123456", "000001", "1234567", "123-456",
                " 123 456-7 ", "12.345/67")) {
            assertStructure("DM", "TIN", value);
        }
        assertEquals("001234", TaxIds.canonical("DM", "TIN", " 001-234 "));
        assertEquals("1234567", TaxIds.canonical("DM", "TIN", "123456-7"));
        assertEquals("1234567", TaxIds.validate("DM", "TIN", "123456-7").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud fuera de 1 a 7 (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "DM", "TIN", "12345A");
        assertRejected(TaxIdCause.CHARSET, "DM", "TIN", "123_456");
        assertRejected(TaxIdCause.CHARSET, "DM", "TIN", "\u066123456");
        assertRejected(TaxIdCause.CHARSET, "DM", "TIN", "\uff1123456");
        assertRejected(TaxIdCause.LENGTH, "DM", "TIN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "DM", "TIN", "---");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DM", "123456", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DMA", "123456-7", subject(TaxIdSubject.PERSON)));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DM", "1234567", subject(TaxIdSubject.ENTITY)));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DM", "12345", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("DM", "12345678", null));
    }
}
