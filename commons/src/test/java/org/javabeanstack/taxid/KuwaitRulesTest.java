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
 * TIN y Civil ID de Kuwait.
 *
 * @author Jorge Enciso
 */
public class KuwaitRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos restrictivos y nivel (CA1-01, DA1)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("KW");
        assertEquals(List.of("TIN", "CID"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("TIN de 6 dígitos y CID de 12 dígitos válidos")
    public void validos() {
        assertStructure("KW", "TIN", "123456");
        assertStructure("KW", "TIN", "12-3456");
        assertStructure("KW", "CID", "123456789012");
        assertStructure("KW", "CID", "1234-5678-9012");
        assertEquals("123456", TaxIds.canonical("KW", "TIN", " 123 456 "));
        assertEquals("123456789012", TaxIds.canonical("KW", "CID", " 1234.5678/9012 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH en TIN y CID (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "KW", "TIN", "12345A");
        assertRejected(TaxIdCause.LENGTH, "KW", "TIN", "12345");
        assertRejected(TaxIdCause.LENGTH, "KW", "TIN", "1234567");

        assertRejected(TaxIdCause.CHARSET, "KW", "CID", "12345678901A");
        assertRejected(TaxIdCause.LENGTH, "KW", "CID", "12345678901");
        assertRejected(TaxIdCause.LENGTH, "KW", "CID", "1234567890123");
    }

    @Test
    @DisplayName("Deducción por forma: 6 dígitos TIN (ENTITY) y 12 dígitos CID (PERSON) (CA1-04, DA1)")
    public void deduccion() {
        TaxIdDeduction tin = TaxIds.deduce("KW", "123456", subject(TaxIdSubject.ENTITY));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, tin);
        assertEquals(TaxIdSubject.ENTITY, tin.type().subject());

        TaxIdDeduction cid = TaxIds.deduce("KWT", "123456789012", subject(TaxIdSubject.PERSON));
        assertDeduced("CID", TaxIdDeductionSource.FORMAT, cid);
        assertEquals(TaxIdSubject.PERSON, cid.type().subject());

        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("KW", "123456", null));
        assertDeduced("CID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("KW", "123456789012", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("KW", "123456789", null));
    }
}
