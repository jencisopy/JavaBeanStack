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
 * TIN de Armenia.
 *
 * @author Jorge Enciso
 */
public class ArmeniaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AM");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ocho dígitos válidos y normalización de separadores")
    public void validos() {
        assertStructure("AM", "TIN", "12345678");
        assertStructure("AM", "TIN", "0012-3456");
        assertEquals("00123456", TaxIds.canonical("AM", "TIN", " 0012.3456 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "AM", "TIN", "1234567A");
        assertRejected(TaxIdCause.CHARSET, "AM", "TIN", "1234567\uff18");
        assertRejected(TaxIdCause.LENGTH, "AM", "TIN", "1234567");
        assertRejected(TaxIdCause.LENGTH, "AM", "TIN", "123456789");
        assertRejected(TaxIdCause.LENGTH, "AM", "TIN", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AM", "12345678", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("ARM", "12345678", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AM", "1234567", null));
    }
}
