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
 * TIN de Nauru.
 *
 * @author Jorge Enciso
 */
public class NauruRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("NR");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplo de la ficha con guiones y sin guiones (CA3-02)")
    public void validos() {
        assertStructure("NR", "TIN", "123-456-789");
        assertStructure("NR", "TIN", "123456789");
        assertEquals("123456789", TaxIds.canonical("NR", "TIN", " 123-456-789 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "NR", "TIN", "123-456-78A");
        assertRejected(TaxIdCause.LENGTH, "NR", "TIN", "123-456-78");
        assertRejected(TaxIdCause.LENGTH, "NR", "TIN", "123-456-7890");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NR", "123-456-789", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NRU", "123456789", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("NR", "12345678", null));
    }
}
