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
 * TIN de Omán.
 *
 * @author Jorge Enciso
 */
public class OmanRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("OM");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("De 1 a 7 dígitos válidos y normalización de separadores")
    public void validos() {
        for (int length = 1; length <= 7; length++) {
            assertStructure("OM", "TIN", "1".repeat(length));
        }
        assertEquals("0012345", TaxIds.canonical("OM", "TIN", " 00-123.45 "));
    }

    @Test
    @DisplayName("Rechaza caracteres no admitidos y longitudes fuera de 1 a 7 (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "OM", "TIN", "123456A");
        assertRejected(TaxIdCause.CHARSET, "OM", "TIN", "123456\uff17");
        assertRejected(TaxIdCause.LENGTH, "OM", "TIN", "-");
        assertRejected(TaxIdCause.LENGTH, "OM", "TIN", "12345678");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("OM", "1234567", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("OMN", "1", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("OM", "12345678", null));
    }
}
