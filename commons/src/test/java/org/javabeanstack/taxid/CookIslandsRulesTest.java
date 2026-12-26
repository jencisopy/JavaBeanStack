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
 * RMD de Islas Cook.
 *
 * @author Jorge Enciso
 */
public class CookIslandsRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("CK");
        assertEquals(List.of("RMD"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Cinco dígitos válidos y normalización de separadores")
    public void validos() {
        assertStructure("CK", "RMD", "12345");
        assertStructure("CK", "RMD", "00-123");
        assertEquals("00123", TaxIds.canonical("CK", "RMD", " 00.123 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "CK", "RMD", "1234A");
        assertRejected(TaxIdCause.LENGTH, "CK", "RMD", "1234");
        assertRejected(TaxIdCause.LENGTH, "CK", "RMD", "123456");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("RMD", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CK", "12345", null));
        assertDeduced("RMD", TaxIdDeductionSource.FORMAT, TaxIds.deduce("COK", "00123", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("CK", "1234", null));
    }
}
