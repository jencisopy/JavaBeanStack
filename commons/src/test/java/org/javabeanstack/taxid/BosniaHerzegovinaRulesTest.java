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
 * JIB de Bosnia y Herzegovina.
 *
 * @author Jorge Enciso
 */
public class BosniaHerzegovinaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("BA");
        assertEquals(List.of("JIB"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("13 dígitos con 4 y 12 dígitos sin el 4 dan la misma forma canónica (CA3-03)")
    public void validosYCanonica() {
        assertStructure("BA", "JIB", "4200000000001");
        assertStructure("BA", "JIB", "200000000001");
        assertStructure("BA", "JIB", "4200-0000-00001");
        assertEquals("4200000000001", TaxIds.canonical("BA", "JIB", "4200000000001"));
        assertEquals("4200000000001", TaxIds.canonical("BA", "JIB", "200000000001"));
        assertEquals(TaxIds.canonical("BA", "JIB", "4200000000001"),
                TaxIds.canonical("BA", "JIB", "200000000001"));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y 13 dígitos que no empiezan con 4 -> STRUCTURE (CA3-02, CA3-03)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "BA", "JIB", "420000000000A");
        assertRejected(TaxIdCause.CHARSET, "BA", "JIB", "20000000000A");
        assertRejected(TaxIdCause.LENGTH, "BA", "JIB", "20000000001");
        assertRejected(TaxIdCause.LENGTH, "BA", "JIB", "42000000000012");
        assertRejected(TaxIdCause.STRUCTURE, "BA", "JIB", "5200000000001");
        assertRejected(TaxIdCause.STRUCTURE, "BA", "JIB", "1200000000001");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("JIB", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BA", "4200000000001", null));
        assertDeduced("JIB", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("BIH", "200000000001", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("BA", "5200000000001", null));
    }
}
