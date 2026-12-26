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
 * TIN de Sudáfrica.
 *
 * @author Jorge Enciso
 */
public class SouthAfricaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("ZA");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplo de la ficha y primeros dígitos admitidos (CA1-03)")
    public void validos() {
        assertStructure("ZA", "TIN", "0123456789");
        for (String first : List.of("0", "1", "2", "3", "9")) {
            assertStructure("ZA", "TIN", first + "123456789");
        }
        assertEquals("0123456789", TaxIds.canonical("ZA", "TIN", " 0123-456.78/9 "));
    }

    @Test
    @DisplayName("Rechaza caracteres no admitidos, largo y primer dígito fuera de regla (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "ZA", "TIN", "012345678A");
        assertRejected(TaxIdCause.CHARSET, "ZA", "TIN", "012345678\uff19");
        assertRejected(TaxIdCause.LENGTH, "ZA", "TIN", "012345678");
        assertRejected(TaxIdCause.LENGTH, "ZA", "TIN", "01234567890");
        assertRejected(TaxIdCause.LENGTH, "ZA", "TIN", "---");
        for (String first : List.of("4", "5", "6", "7", "8")) {
            assertRejected(TaxIdCause.STRUCTURE, "ZA", "TIN", first + "123456789");
        }
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ZA", "0123456789", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("ZAF", "9123456789", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("ZA", "5123456789", null));
    }
}
