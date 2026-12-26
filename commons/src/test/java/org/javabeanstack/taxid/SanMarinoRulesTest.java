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
 * COE e ISS de San Marino.
 *
 * @author Jorge Enciso
 */
public class SanMarinoRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA3-01, CA3-06)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("SM");
        assertEquals(List.of("COE", "ISS"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("COE con y sin prefijo SM da la misma forma canónica; ISS de 1 a 9 dígitos (CA3-03)")
    public void validos() {
        assertStructure("SM", "COE", "SM12345");
        assertStructure("SM", "COE", "sm-12345");
        assertStructure("SM", "COE", "12345");
        assertEquals("12345", TaxIds.canonical("SM", "COE", "SM12345"));
        assertEquals(TaxIds.canonical("SM", "COE", "SM12345"), TaxIds.canonical("SM", "COE", "12345"));

        for (int length = 1; length <= 9; length++) {
            assertStructure("SM", "ISS", "1".repeat(length));
        }
    }

    @Test
    @DisplayName("COE sin los ceros iniciales que la ficha permite omitir: mismo número que con ellos (I3-02)")
    public void coeSinCerosIniciales() {
        for (String value : List.of("SM123", "sm 123", "123", "00123", "SM00123")) {
            assertStructure("SM", "COE", value);
            assertEquals("00123", TaxIds.canonical("SM", "COE", value), value);
        }
        assertStructure("SM", "COE", "SM1");
        assertStructure("SM", "COE", "1234");

        assertDeduced("COE", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SM", "SM123", null));
        assertDeduced("COE", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SM", "123", subject(TaxIdSubject.ENTITY)));
        assertDeduced("ISS", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SM", "123", subject(TaxIdSubject.PERSON)));
        TaxIdDeduction sinClase = TaxIds.deduce("SM", "123", null);
        assertDeduced(null, TaxIdDeductionSource.NONE, sinClase);
        assertEquals(List.of("COE", "ISS"), sinClase.candidates().stream().map(TaxIdType::code).toList());
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH en COE e ISS (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "SM", "COE", "XX12345");
        assertRejected(TaxIdCause.CHARSET, "SM", "COE", "SM1234A");
        assertRejected(TaxIdCause.LENGTH, "SM", "COE", "SM");
        assertRejected(TaxIdCause.LENGTH, "SM", "COE", "-");
        assertRejected(TaxIdCause.CHARSET, "SM", "COE", "SM12A");
        assertRejected(TaxIdCause.LENGTH, "SM", "COE", "SM123456");

        assertRejected(TaxIdCause.CHARSET, "SM", "ISS", "12345A");
        assertRejected(TaxIdCause.LENGTH, "SM", "ISS", "-");
        assertRejected(TaxIdCause.LENGTH, "SM", "ISS", "1234567890");
    }

    @Test
    @DisplayName("Deducción: SM12345 -> COE; 5 dígitos en ENTITY -> COE (no ISS); 7 dígitos -> ISS (CA3-06, DA1)")
    public void deduccion() {
        assertDeduced("COE", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SM", "SM12345", null));
        assertDeduced("COE", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SMR", "12345", subject(TaxIdSubject.ENTITY)));
        assertDeduced("ISS", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SM", "12345", subject(TaxIdSubject.PERSON)));
        TaxIdDeduction iss7 = TaxIds.deduce("SM", "1234567", subject(TaxIdSubject.PERSON));
        assertDeduced("ISS", TaxIdDeductionSource.FORMAT, iss7);
        assertEquals(TaxIdSubject.PERSON, iss7.type().subject());
    }
}
