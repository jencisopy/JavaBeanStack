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
 * IDNO e IDNP de Moldavia.
 *
 * @author Jorge Enciso
 */
public class MoldovaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("MD");
        assertEquals(List.of("IDNO", "IDNP"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("IDNO empezando con 1 e IDNP empezando con 2")
    public void validos() {
        assertStructure("MD", "IDNO", "1001000000001");
        assertStructure("MD", "IDNP", "2001000000002");
        assertEquals("1001000000001", TaxIds.canonical("MD", "IDNO", " 1001-0000-00001 "));
        assertEquals("2001000000002", TaxIds.canonical("MD", "IDNP", " 2001.0000.00002 "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE (incluyendo inicio con 3) (CA2-02, CA2-05)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "MD", "IDNO", "100100000000A");
        assertRejected(TaxIdCause.LENGTH, "MD", "IDNO", "100100000000");
        assertRejected(TaxIdCause.LENGTH, "MD", "IDNO", "10010000000012");
        assertRejected(TaxIdCause.STRUCTURE, "MD", "IDNO", "2001000000002");
        assertRejected(TaxIdCause.STRUCTURE, "MD", "IDNO", "3001000000003");

        assertRejected(TaxIdCause.CHARSET, "MD", "IDNP", "200100000000A");
        assertRejected(TaxIdCause.LENGTH, "MD", "IDNP", "200100000000");
        assertRejected(TaxIdCause.LENGTH, "MD", "IDNP", "20010000000023");
        assertRejected(TaxIdCause.STRUCTURE, "MD", "IDNP", "1001000000001");
        assertRejected(TaxIdCause.STRUCTURE, "MD", "IDNP", "3001000000003");
    }

    @Test
    @DisplayName("Deducción: 1 -> IDNO (ENTITY), 2 -> IDNP (PERSON), 3 -> sin tipo (CA2-05, DA1)")
    public void deduccion() {
        TaxIdDeduction idno = TaxIds.deduce("MD", "1001000000001", subject(TaxIdSubject.ENTITY));
        assertDeduced("IDNO", TaxIdDeductionSource.FORMAT, idno);
        assertEquals(TaxIdSubject.ENTITY, idno.type().subject());

        TaxIdDeduction idnp = TaxIds.deduce("MDA", "2001000000002", subject(TaxIdSubject.PERSON));
        assertDeduced("IDNP", TaxIdDeductionSource.FORMAT, idnp);
        assertEquals(TaxIdSubject.PERSON, idnp.type().subject());

        TaxIdDeduction invalidPrefix = TaxIds.deduce("MD", "3001000000003", null);
        assertDeduced(null, TaxIdDeductionSource.NONE, invalidPrefix);
        assertTrue(invalidPrefix.candidates().isEmpty());
    }
}
