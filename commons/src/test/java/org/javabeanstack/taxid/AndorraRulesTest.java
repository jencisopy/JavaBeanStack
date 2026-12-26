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
 * NRT de Andorra.
 *
 * @author Jorge Enciso
 */
public class AndorraRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AD");
        assertEquals(List.of("NRT"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplo de la ficha con guiones y sin guiones, en mayúsculas o minúsculas (CA3-02)")
    public void validos() {
        assertStructure("AD", "NRT", "F-123456-Z");
        assertStructure("AD", "NRT", "f-123456-z");
        assertStructure("AD", "NRT", "A123456Z");
        assertEquals("F123456Z", TaxIds.canonical("AD", "NRT", " f-123456-z "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "AD", "NRT", "F-123456-*");
        assertRejected(TaxIdCause.LENGTH, "AD", "NRT", "F-12345-Z");
        assertRejected(TaxIdCause.LENGTH, "AD", "NRT", "F-1234567-Z");
        assertRejected(TaxIdCause.STRUCTURE, "AD", "NRT", "1-123456-Z");
        assertRejected(TaxIdCause.STRUCTURE, "AD", "NRT", "F-123456-1");
        assertRejected(TaxIdCause.STRUCTURE, "AD", "NRT", "F-12A456-Z");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("NRT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AD", "F-123456-Z", null));
        assertDeduced("NRT", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("AND", "A123456Z", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AD", "1-123456-Z", null));
    }
}
