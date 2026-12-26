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
 * TAN de Mauricio.
 *
 * @author Jorge Enciso
 */
public class MauritiusRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("MU");
        assertEquals(List.of("TAN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Primeros dígitos admitidos sin distinguir clase de persona")
    public void validos() {
        for (String first : List.of("1", "2", "3", "5", "7", "8")) {
            assertStructure("MU", "TAN", first + "2345678");
        }
        assertEquals("22345678", TaxIds.canonical("MU", "TAN", " 2234-5678 "));
    }

    @Test
    @DisplayName("Rechaza caracteres no admitidos, largo y primer dígito fuera de regla (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "MU", "TAN", "1234567A");
        assertRejected(TaxIdCause.CHARSET, "MU", "TAN", "1234567\uff18");
        assertRejected(TaxIdCause.LENGTH, "MU", "TAN", "1234567");
        assertRejected(TaxIdCause.LENGTH, "MU", "TAN", "123456789");
        for (String first : List.of("0", "4", "6", "9")) {
            assertRejected(TaxIdCause.STRUCTURE, "MU", "TAN", first + "2345678");
        }
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TAN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MU", "12345678", null));
        assertDeduced("TAN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("MUS", "22345678", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("MU", "42345678", null));
    }
}
