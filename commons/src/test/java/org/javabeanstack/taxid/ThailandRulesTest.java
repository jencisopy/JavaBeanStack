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
 * TIN de Tailandia.
 *
 * @author Jorge Enciso
 */
public class ThailandRulesTest {

    private static final String TIN = "0993000123456";

    @Test
    @DisplayName("Devuelve únicamente TIN con nivel de estructura (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("TH");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("THA"));
        TaxIdType tin = types.get(0);
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
        assertEquals("", tin.mask());
        assertEquals("2026-12-25", tin.ruleVersion());
    }

    @Test
    @DisplayName("Valida 13 dígitos y rechaza CHARSET y LENGTH (CA2-02)")
    public void estructura() {
        assertStructure("TH", "TIN", TIN);
        assertRejected(TaxIdCause.CHARSET, "TH", "TIN", "099300012345A");
        assertRejected(TaxIdCause.CHARSET, "TH", "TIN", "099300012345\uff16");
        assertRejected(TaxIdCause.CHARSET, "TH", "TIN", "0993_000123456");
        assertRejected(TaxIdCause.LENGTH, "TH", "TIN", "099300012345");
        assertRejected(TaxIdCause.LENGTH, "TH", "TIN", "09930001234567");
    }

    @Test
    @DisplayName("Quita separadores habituales al normalizar TIN")
    public void separadores() {
        assertEquals(TIN, TaxIds.canonical("TH", "TIN", " 0-9930-00123-45-6 "));
        assertStructure("TH", "TIN", "0-9930-00123-45-6");
    }

    @Test
    @DisplayName("Deduce TIN por formato para 13 dígitos")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("TH", TIN, null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("THA", "0-9930-00123-45-6", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("TH", "123456789012", null));
    }
}
