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
 * TIN y SI de Jersey.
 *
 * @author Jorge Enciso
 */
public class JerseyRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA3-01, CA3-06)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("JE");
        assertEquals(List.of("TIN", "SI"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la ficha de TIN (actual y anterior) y SI válidos (CA3-02)")
    public void validos() {
        assertStructure("JE", "TIN", "100-100-1000");
        assertStructure("JE", "TIN", "1001001000");
        assertStructure("JE", "TIN", "CC00000");
        assertStructure("JE", "TIN", "ab1");
        assertStructure("JE", "SI", "JY000000A");
        assertStructure("JE", "SI", "jy-000000-a");
        assertEquals("1001001000", TaxIds.canonical("JE", "TIN", "100-100-1000"));
        assertEquals("JY000000A", TaxIds.canonical("JE", "SI", " jy 000000 a "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE en TIN y SI (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "JE", "TIN", "100-100-100*");
        assertRejected(TaxIdCause.LENGTH, "JE", "TIN", "CC");
        assertRejected(TaxIdCause.LENGTH, "JE", "TIN", "10010010");
        assertRejected(TaxIdCause.LENGTH, "JE", "TIN", "10010010001");
        assertRejected(TaxIdCause.STRUCTURE, "JE", "TIN", "1234567");
        assertRejected(TaxIdCause.STRUCTURE, "JE", "TIN", "C100000");
        assertRejected(TaxIdCause.STRUCTURE, "JE", "TIN", "100100100A");

        assertRejected(TaxIdCause.CHARSET, "JE", "SI", "JY000000*");
        assertRejected(TaxIdCause.LENGTH, "JE", "SI", "JY00000A");
        assertRejected(TaxIdCause.LENGTH, "JE", "SI", "JY0000000A");
        assertRejected(TaxIdCause.STRUCTURE, "JE", "SI", "1Y000000A");
        assertRejected(TaxIdCause.STRUCTURE, "JE", "SI", "JY0000001");
    }

    @Test
    @DisplayName("Deducción: TIN actual/anterior y SI (PERSON) por forma (CA3-06, DA1)")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("JE", "100-100-1000", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("JEY", "CC00000", null));
        TaxIdDeduction si = TaxIds.deduce("JE", "JY000000A", subject(TaxIdSubject.PERSON));
        assertDeduced("SI", TaxIdDeductionSource.FORMAT, si);
        assertEquals(TaxIdSubject.PERSON, si.type().subject());
    }
}
