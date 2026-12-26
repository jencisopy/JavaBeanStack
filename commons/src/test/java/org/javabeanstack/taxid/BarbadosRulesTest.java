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
 * TIN de Barbados.
 *
 * @author Jorge Enciso
 */
public class BarbadosRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("BB");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("TIN"), TaxIds.getTypes("BRB").stream().map(TaxIdType::code).toList());
        TaxIdType tin = types.get(0);
        assertEquals("BB", tin.country());
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
    }

    @Test
    @DisplayName("Trece dígitos empezando con 1; quita separadores")
    public void validos() {
        for (String value : List.of("1000000000000", "1999999999999",
                "1-000-000-000-000", " 1000 0000.0000/0 ")) {
            assertStructure("BB", "TIN", value);
        }
        assertEquals("1000000000000", TaxIds.canonical("BB", "TIN", " 1-000-000-000-000 "));
        assertEquals("1000000000000", TaxIds.validate("BB", "TIN", "1-000-000-000-000").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres, longitud y primer dígito distinto de 1 (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "BB", "TIN", "100000000000A");
        assertRejected(TaxIdCause.CHARSET, "BB", "TIN", "200000000000A");
        assertRejected(TaxIdCause.CHARSET, "BB", "TIN", "1000_000000000");
        assertRejected(TaxIdCause.CHARSET, "BB", "TIN", "\uff11000000000000");
        assertRejected(TaxIdCause.LENGTH, "BB", "TIN", "100000000000");
        assertRejected(TaxIdCause.LENGTH, "BB", "TIN", "200000000000");
        assertRejected(TaxIdCause.LENGTH, "BB", "TIN", "10000000000000");
        assertRejected(TaxIdCause.LENGTH, "BB", "TIN", "-");
        assertRejected(TaxIdCause.STRUCTURE, "BB", "TIN", "0000000000000");
        assertRejected(TaxIdCause.STRUCTURE, "BB", "TIN", "2000000000000");
        assertRejected(TaxIdCause.STRUCTURE, "BB", "TIN", "9000000000000");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BB", "1000000000000", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("BRB", "1000000000001", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("BB", "2000000000000", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("BB", "100000000000", null));
    }
}
