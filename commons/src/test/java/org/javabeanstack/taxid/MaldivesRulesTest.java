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
 * TIN de Maldivas.
 *
 * @author Jorge Enciso
 */
public class MaldivesRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("MV");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la ficha de 7 y 13 caracteres válidos (CA3-02)")
    public void validos() {
        assertStructure("MV", "TIN", "1000001");
        assertStructure("MV", "TIN", "1000001GST501");
        assertStructure("MV", "TIN", "1000001gst501");
        assertEquals("1000001GST501", TaxIds.canonical("MV", "TIN", " 1000001-gst-501 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "MV", "TIN", "1000001GST50*");
        assertRejected(TaxIdCause.LENGTH, "MV", "TIN", "100000");
        assertRejected(TaxIdCause.LENGTH, "MV", "TIN", "1000001GST");
        assertRejected(TaxIdCause.LENGTH, "MV", "TIN", "1000001GST5012");
        assertRejected(TaxIdCause.STRUCTURE, "MV", "TIN", "100000A");
        assertRejected(TaxIdCause.STRUCTURE, "MV", "TIN", "1000001123501");
        assertRejected(TaxIdCause.STRUCTURE, "MV", "TIN", "1000001GST50A");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MV", "1000001", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MDV", "1000001GST501", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("MV", "1000001123501", null));
    }
}
