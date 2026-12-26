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
 * TIN (EDRPOU / STS) y RNOKPP de Ucrania.
 *
 * @author Jorge Enciso
 */
public class UkraineRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("UA");
        assertEquals(List.of("TIN", "RNOK"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("TIN de 8 o 9 dígitos y RNOK de 10 dígitos válidos")
    public void validos() {
        assertStructure("UA", "TIN", "12345678");
        assertStructure("UA", "TIN", "770000001");
        assertStructure("UA", "RNOK", "1234567890");
        assertEquals("12345678", TaxIds.canonical("UA", "TIN", " 1234-5678 "));
        assertEquals("1234567890", TaxIds.canonical("UA", "RNOK", " 12345.67890 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH en TIN y RNOK (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "UA", "TIN", "1234567A");
        assertRejected(TaxIdCause.LENGTH, "UA", "TIN", "1234567");
        assertRejected(TaxIdCause.LENGTH, "UA", "TIN", "1234567890");

        assertRejected(TaxIdCause.CHARSET, "UA", "RNOK", "123456789A");
        assertRejected(TaxIdCause.LENGTH, "UA", "RNOK", "123456789");
        assertRejected(TaxIdCause.LENGTH, "UA", "RNOK", "12345678901");
    }

    @Test
    @DisplayName("Deducción: 8 y 9 dígitos TIN (ENTITY); 10 dígitos RNOK (PERSON) (CA2-05, DA1)")
    public void deduccion() {
        TaxIdDeduction tin8 = TaxIds.deduce("UA", "12345678", subject(TaxIdSubject.ENTITY));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, tin8);
        assertEquals(TaxIdSubject.ENTITY, tin8.type().subject());

        TaxIdDeduction tin9 = TaxIds.deduce("UKR", "770000001", null);
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, tin9);
        assertEquals(TaxIdSubject.ENTITY, tin9.type().subject());

        TaxIdDeduction rnok = TaxIds.deduce("UA", "1234567890", subject(TaxIdSubject.PERSON));
        assertDeduced("RNOK", TaxIdDeductionSource.FORMAT, rnok);
        assertEquals(TaxIdSubject.PERSON, rnok.type().subject());

        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("UA", "1234567", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("UA", "12345678901", null));
    }
}
