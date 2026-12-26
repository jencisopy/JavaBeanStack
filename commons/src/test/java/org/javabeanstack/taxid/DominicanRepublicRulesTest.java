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
 * RNC de República Dominicana.
 *
 * @author Jorge Enciso
 */
public class DominicanRepublicRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("DO");
        assertEquals(List.of("RNC"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("RNC"), TaxIds.getTypes("DOM").stream().map(TaxIdType::code).toList());
        TaxIdType rnc = types.get(0);
        assertEquals("DO", rnc.country());
        assertEquals(TaxIdSubject.ANY, rnc.subject());
        assertEquals(TaxIdLevel.STRUCTURE, rnc.level());
        assertFalse(rnc.checkDigitBlocking());
    }

    @Test
    @DisplayName("Acepta 9, 10 y 11 dígitos y quita guiones y separadores (CA1-04)")
    public void validos() {
        for (String value : List.of("130-999999", "1-30-99999-9", "130999999",
                "1234567890", "12-3456789-0", "001-0000000-1", "00100000001", " 130.999/999 ")) {
            assertStructure("DO", "RNC", value);
        }
        assertEquals("130999999", TaxIds.canonical("DO", "RNC", "130-999999"));
        assertEquals("00100000001", TaxIds.canonical("DO", "RNC", "001-0000000-1"));
        assertEquals("130999999", TaxIds.validate("DO", "RNC", "130-999999").display());
    }

    @Test
    @DisplayName("Rechaza 8 y 12 dígitos y caracteres no admitidos (CA1-02, CA1-04)")
    public void negativos() {
        assertRejected(TaxIdCause.LENGTH, "DO", "RNC", "12345678");
        assertRejected(TaxIdCause.LENGTH, "DO", "RNC", "12-345678");
        assertRejected(TaxIdCause.LENGTH, "DO", "RNC", "123456789012");
        assertRejected(TaxIdCause.LENGTH, "DO", "RNC", "-");
        assertRejected(TaxIdCause.CHARSET, "DO", "RNC", "130-99999A");
        assertRejected(TaxIdCause.CHARSET, "DO", "RNC", "130_999999");
        assertRejected(TaxIdCause.CHARSET, "DO", "RNC", "\u066130999999");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("RNC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("DO", "130-999999", null));
        assertDeduced("RNC", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DOM", "001-0000000-1", subject(TaxIdSubject.PERSON)));
        assertDeduced("RNC", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("DO", "1234567890", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("DO", "12345678", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("DO", "123456789012", null));
    }
}
