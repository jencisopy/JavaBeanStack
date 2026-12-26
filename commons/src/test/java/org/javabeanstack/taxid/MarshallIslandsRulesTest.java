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
 * TIN de Islas Marshall.
 *
 * @author Jorge Enciso
 */
public class MarshallIslandsRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("MH");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la ficha (7 dígitos fin 04 y 8 dígitos inicio 04) válidos (CA3-02)")
    public void validos() {
        assertStructure("MH", "TIN", "08612-04");
        assertStructure("MH", "TIN", "0861204");
        assertStructure("MH", "TIN", "04-086123");
        assertStructure("MH", "TIN", "04086123");
        assertEquals("0861204", TaxIds.canonical("MH", "TIN", " 08612-04 "));
        assertEquals("04086123", TaxIds.canonical("MH", "TIN", " 04-086123 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "MH", "TIN", "0861A-04");
        assertRejected(TaxIdCause.LENGTH, "MH", "TIN", "8612-04");
        assertRejected(TaxIdCause.LENGTH, "MH", "TIN", "04-0861234");
        assertRejected(TaxIdCause.STRUCTURE, "MH", "TIN", "08612-05");
        assertRejected(TaxIdCause.STRUCTURE, "MH", "TIN", "05-086123");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MH", "08612-04", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MHL", "04-086123", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("MH", "05-086123", null));
    }
}
