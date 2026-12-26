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
 * GRA TIN y Ghanacard PIN de Ghana.
 *
 * @author Jorge Enciso
 */
public class GhanaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("GH");
        assertEquals(List.of("TIN", "GHA"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("TIN de 11 caracteres sin exigir prefijos y GHA de 12 o 13 con guiones")
    public void validos() {
        assertStructure("GH", "TIN", "P0012345678");
        assertStructure("GH", "TIN", "C001234567A");
        assertStructure("GH", "TIN", "x9900000001");
        assertStructure("GH", "GHA", "GHA-123456789-0");
        assertStructure("GH", "GHA", "GHA-12345678-A");
        assertStructure("GH", "GHA", "gha123456789x");
        assertEquals("GHA1234567890", TaxIds.canonical("GH", "GHA", " gha-123456789-0 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE en TIN y GHA (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "GH", "TIN", "P001234567*");
        assertRejected(TaxIdCause.LENGTH, "GH", "TIN", "P001234567");
        assertRejected(TaxIdCause.LENGTH, "GH", "TIN", "P00123456789");
        assertRejected(TaxIdCause.STRUCTURE, "GH", "TIN", "00012345678");

        assertRejected(TaxIdCause.CHARSET, "GH", "GHA", "GHA-123456789-*");
        assertRejected(TaxIdCause.LENGTH, "GH", "GHA", "GHA-1234567-0");
        assertRejected(TaxIdCause.LENGTH, "GH", "GHA", "GHA-1234567890-0");
        assertRejected(TaxIdCause.STRUCTURE, "GH", "GHA", "GH1-123456789-0");
        assertRejected(TaxIdCause.STRUCTURE, "GH", "GHA", "GHA-1234A6789-0");
    }

    @Test
    @DisplayName("Deducción: distingue TIN de GHA por la forma; GHA declara sujeto PERSON (CA1-04, DA1)")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GH", "C0012345678", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("GHA", "P0012345678", subject(TaxIdSubject.ENTITY)));
        TaxIdDeduction gha = TaxIds.deduce("GH", "GHA-123456789-0", subject(TaxIdSubject.PERSON));
        assertDeduced("GHA", TaxIdDeductionSource.FORMAT, gha);
        assertEquals(TaxIdSubject.PERSON, gha.type().subject());
        assertDeduced("GHA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GH", "GHA-12345678-A", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GH", "00012345678", null));
    }
}
