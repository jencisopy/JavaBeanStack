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
 * TIN de Seychelles.
 *
 * @author Jorge Enciso
 */
public class SeychellesRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("SC");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Nueve dígitos válidos y normalización de separadores")
    public void validos() {
        assertStructure("SC", "TIN", "123456789");
        assertStructure("SC", "TIN", "123-456-789");
        assertEquals("123456789", TaxIds.canonical("SC", "TIN", " 123.456/789 "));
    }

    @Test
    @DisplayName("Rechaza caracteres no admitidos y longitudes distintas de 9 (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "SC", "TIN", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "SC", "TIN", "12345678\uff19");
        assertRejected(TaxIdCause.LENGTH, "SC", "TIN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "SC", "TIN", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "SC", "TIN", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SC", "123456789", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("SYC", "123456789", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("SC", "12345678", null));
    }
}
