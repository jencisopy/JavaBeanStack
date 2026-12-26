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
 * TIN de Anguila.
 *
 * @author Jorge Enciso
 */
public class AnguillaRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AI");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("TIN"), TaxIds.getTypes("AIA").stream().map(TaxIdType::code).toList());
        TaxIdType tin = types.get(0);
        assertEquals("AI", tin.country());
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
    }

    @Test
    @DisplayName("Diez dígitos empezando con 1 o 2; quita separadores (CA2-02)")
    public void validos() {
        for (String value : List.of("1000000000", "2000000000", "1999999999", "2999999999",
                "1-000-000-000", " 2000 000.000/ ", "20-0000-0001")) {
            assertStructure("AI", "TIN", value);
        }
        assertEquals("1000000000", TaxIds.canonical("AI", "TIN", " 1-000-000-000 "));
        assertEquals("2000000001", TaxIds.validate("AI", "TIN", "20-0000-0001").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres, longitud y primer dígito distinto de 1 o 2 (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "AI", "TIN", "100000000A");
        assertRejected(TaxIdCause.CHARSET, "AI", "TIN", "300000000A");
        assertRejected(TaxIdCause.CHARSET, "AI", "TIN", "1000_000000");
        assertRejected(TaxIdCause.CHARSET, "AI", "TIN", "\uff11000000000");
        assertRejected(TaxIdCause.LENGTH, "AI", "TIN", "100000000");
        assertRejected(TaxIdCause.LENGTH, "AI", "TIN", "300000000");
        assertRejected(TaxIdCause.LENGTH, "AI", "TIN", "10000000000");
        assertRejected(TaxIdCause.LENGTH, "AI", "TIN", "-");
        for (char prefix : new char[]{'0', '3', '4', '5', '6', '7', '8', '9'}) {
            assertRejected(TaxIdCause.STRUCTURE, "AI", "TIN", prefix + "000000000");
        }
    }

    @Test
    @DisplayName("Deducción: tipo único sin rechazar por clase de persona")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AI", "1000000000", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("AIA", "1000000000", subject(TaxIdSubject.ENTITY)));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("AI", "2000000000", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AI", "3000000000", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AI", "100000000", null));
    }
}
