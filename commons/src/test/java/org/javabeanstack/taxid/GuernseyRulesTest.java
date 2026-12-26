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
 * TIN y SI de Guernsey.
 *
 * @author Jorge Enciso
 */
public class GuernseyRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA3-01, CA3-06)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("GG");
        assertEquals(List.of("TIN", "SI"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("Todas las formas de TIN de la ficha y SI GY + 6 dígitos válidos (CA3-02)")
    public void validos() {
        assertStructure("GG", "TIN", "1");
        assertStructure("GG", "TIN", "123456");
        assertStructure("GG", "TIN", "1C 123456 / O");
        assertStructure("GG", "TIN", "1C123456");
        assertStructure("GG", "TIN", "1PP 123456 / F");
        assertStructure("GG", "TIN", "1PP123456");
        assertStructure("GG", "TIN", "CH1");
        assertStructure("GG", "TIN", "CH123");
        assertStructure("GG", "TIN", "NP99");
        assertStructure("GG", "SI", "GY123456");
        assertStructure("GG", "SI", "gy-123456");
        assertEquals("1C123456O", TaxIds.canonical("GG", "TIN", "1C 123456 / O"));
        assertEquals("1PP123456F", TaxIds.canonical("GG", "TIN", "1PP 123456 / F"));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE en TIN y SI (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "GG", "TIN", "1C 123456 * O");
        assertRejected(TaxIdCause.LENGTH, "GG", "TIN", "-");
        assertRejected(TaxIdCause.LENGTH, "GG", "TIN", "1PP1234567F");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "TIN", "1234567");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "TIN", "AB123");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "TIN", "CH1234");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "TIN", "GY123456");

        assertRejected(TaxIdCause.CHARSET, "GG", "SI", "GY12345*");
        assertRejected(TaxIdCause.LENGTH, "GG", "SI", "GY12345");
        assertRejected(TaxIdCause.LENGTH, "GG", "SI", "JY1234567A");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "SI", "GY1234567");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "SI", "GY123456A");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "SI", "AB123456E");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "SI", "AB123456");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "SI", "JY123456");
        assertRejected(TaxIdCause.STRUCTURE, "GG", "SI", "GY12345A");
    }

    @Test
    @DisplayName("SI anterior a 1979: número de Jersey o del Reino Unido que la ficha da por válido (I3-03)")
    public void siDeJerseyYReinoUnido() {
        //Ficha OCDE: "JY 123456 A" y "QQ 12 34 56 A" (letra final A, B, C o D)
        for (String value : List.of("JY 123456 A", "JY123456Z", "QQ 12 34 56 A", "AB123456C", "ab123456d")) {
            assertStructure("GG", "SI", value);
            assertDeduced("SI", TaxIdDeductionSource.FORMAT,
                    TaxIds.deduce("GG", value, subject(TaxIdSubject.PERSON)));
        }
        assertEquals("QQ123456A", TaxIds.canonical("GG", "SI", "QQ 12 34 56 A"));
    }

    @Test
    @DisplayName("Deducción: GY + 6 dígitos -> SI (PERSON); resto -> TIN (ENTITY) (CA3-05, CA3-06, DA1)")
    public void deduccion() {
        TaxIdDeduction si = TaxIds.deduce("GG", "GY123456", subject(TaxIdSubject.PERSON));
        assertDeduced("SI", TaxIdDeductionSource.FORMAT, si);
        assertEquals(TaxIdSubject.PERSON, si.type().subject());

        for (String tin : List.of("123456", "1C 123456 / O", "1PP 123456 / F", "CH123", "NP12")) {
            TaxIdDeduction deduced = TaxIds.deduce("GGY", tin, subject(TaxIdSubject.ENTITY));
            assertDeduced("TIN", TaxIdDeductionSource.FORMAT, deduced);
            assertEquals(TaxIdSubject.ENTITY, deduced.type().subject());
        }
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GG", "AB123", null));
    }
}
