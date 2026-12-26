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
 * TIN (Persoonsnummer) de Aruba.
 *
 * @author Jorge Enciso
 */
public class ArubaRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AW");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("TIN"), TaxIds.getTypes("ABW").stream().map(TaxIdType::code).toList());
        TaxIdType tin = types.get(0);
        assertEquals("AW", tin.country());
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
    }

    @Test
    @DisplayName("Ocho dígitos; quita separadores y conserva ceros")
    public void validos() {
        for (String value : List.of("12345678", "00000001", "1234-5678",
                " 12.34 56/78 ", "0012-3456")) {
            assertStructure("AW", "TIN", value);
        }
        assertEquals("00123456", TaxIds.canonical("AW", "TIN", " 0012-3456 "));
        assertEquals("00123456", TaxIds.validate("AW", "TIN", "0012-3456").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud distinta de 8 (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "AW", "TIN", "1234567A");
        assertRejected(TaxIdCause.CHARSET, "AW", "TIN", "1234_5678");
        assertRejected(TaxIdCause.CHARSET, "AW", "TIN", "\u06612345678");
        assertRejected(TaxIdCause.CHARSET, "AW", "TIN", "\uff112345678");
        assertRejected(TaxIdCause.LENGTH, "AW", "TIN", "1234567");
        assertRejected(TaxIdCause.LENGTH, "AW", "TIN", "123456789");
        assertRejected(TaxIdCause.LENGTH, "AW", "TIN", "-.-");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AW", "12345678", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("ABW", "1234-5678", subject(TaxIdSubject.PERSON)));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("AW", "12345678", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AW", "1234567", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AW", "123456789", null));
    }
}
