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
 * CVR y CPR de Groenlandia.
 *
 * @author Jorge Enciso
 */
public class GreenlandRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA3-01, CA3-06)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("GL");
        assertEquals(List.of("CVR", "CPR"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("CVR de 8 dígitos y CPR de 10 dígitos con y sin guion")
    public void validos() {
        assertStructure("GL", "CVR", "12345678");
        assertStructure("GL", "CPR", "010190-1234");
        assertStructure("GL", "CPR", "0101901234");
        assertEquals("0101901234", TaxIds.canonical("GL", "CPR", "010190-1234"));
        assertEquals(TaxIds.canonical("GL", "CPR", "010190-1234"),
                TaxIds.canonical("GL", "CPR", "0101901234"));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH en CVR y CPR (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "GL", "CVR", "1234567A");
        assertRejected(TaxIdCause.LENGTH, "GL", "CVR", "1234567");
        assertRejected(TaxIdCause.LENGTH, "GL", "CVR", "123456789");

        assertRejected(TaxIdCause.CHARSET, "GL", "CPR", "010190-123A");
        assertRejected(TaxIdCause.LENGTH, "GL", "CPR", "010190-123");
        assertRejected(TaxIdCause.LENGTH, "GL", "CPR", "010190-12345");
    }

    @Test
    @DisplayName("Deducción: 8 dígitos CVR (ENTITY) y 10 dígitos CPR (PERSON) (CA3-05, CA3-06, DA1)")
    public void deduccion() {
        TaxIdDeduction cvr = TaxIds.deduce("GL", "12345678", subject(TaxIdSubject.ENTITY));
        assertDeduced("CVR", TaxIdDeductionSource.FORMAT, cvr);
        assertEquals(TaxIdSubject.ENTITY, cvr.type().subject());

        TaxIdDeduction cpr = TaxIds.deduce("GRL", "010190-1234", subject(TaxIdSubject.PERSON));
        assertDeduced("CPR", TaxIdDeductionSource.FORMAT, cpr);
        assertEquals(TaxIdSubject.PERSON, cpr.type().subject());

        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GL", "123456789", null));
    }
}
