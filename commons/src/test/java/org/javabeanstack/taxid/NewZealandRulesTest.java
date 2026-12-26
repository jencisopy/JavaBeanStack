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
 * IRD number de Nueva Zelanda.
 *
 * @author Jorge Enciso
 */
public class NewZealandRulesTest {

    @Test
    @DisplayName("Devuelve únicamente IRD con nivel de estructura (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("NZ");
        assertEquals(List.of("IRD"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("NZL"));
        TaxIdType ird = types.get(0);
        assertEquals(TaxIdSubject.ANY, ird.subject());
        assertEquals(TaxIdLevel.STRUCTURE, ird.level());
        assertFalse(ird.checkDigitBlocking());
        assertEquals("", ird.mask());
        assertEquals("2026-12-25", ird.ruleVersion());
    }

    @Test
    @DisplayName("Acepta 8 o 9 dígitos y rechaza por CHARSET y LENGTH (CA1-03)")
    public void estructura() {
        assertStructure("NZ", "IRD", "12345678");
        assertStructure("NZ", "IRD", "012345678");
        assertRejected(TaxIdCause.CHARSET, "NZ", "IRD", "1234567A");
        assertRejected(TaxIdCause.CHARSET, "NZ", "IRD", "1234567\uff18");
        assertRejected(TaxIdCause.CHARSET, "NZ", "IRD", "12_345678");
        assertRejected(TaxIdCause.LENGTH, "NZ", "IRD", "1234567");
        assertRejected(TaxIdCause.LENGTH, "NZ", "IRD", "1234567890");
    }

    @Test
    @DisplayName("Quita guiones, espacios, puntos y barras al normalizar (CA1-04)")
    public void separadores() {
        assertEquals("12345678", TaxIds.canonical("NZ", "IRD", "12-345-678"));
        assertEquals("012345678", TaxIds.canonical("NZ", "IRD", " 012 345.678 "));
        assertStructure("NZ", "IRD", "12-345-678");
        assertStructure("NZ", "IRD", "012/345/678");
    }

    @Test
    @DisplayName("Deduce IRD por formato para 8 o 9 dígitos (CA1-05)")
    public void deduccion() {
        assertDeduced("IRD", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NZ", "12-345-678", null));
        assertDeduced("IRD", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NZL", "012-345-678", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("NZ", "1234567", null));
    }
}
