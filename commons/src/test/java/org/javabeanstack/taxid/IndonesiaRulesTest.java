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
 * NPWP de Indonesia.
 *
 * @author Jorge Enciso
 */
public class IndonesiaRulesTest {

    private static final String NPWP_15_MASKED = "99.999.999.9-999.999";
    private static final String NPWP_15 = "999999999999999";
    private static final String NPWP_16 = "0999999999999999";

    @Test
    @DisplayName("Devuelve únicamente NPWP con nivel de estructura (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("ID");
        assertEquals(List.of("NPWP"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("IDN"));
        TaxIdType npwp = types.get(0);
        assertEquals(TaxIdSubject.ANY, npwp.subject());
        assertEquals(TaxIdLevel.STRUCTURE, npwp.level());
        assertFalse(npwp.checkDigitBlocking());
        assertEquals("", npwp.mask());
        assertEquals("2026-12-25", npwp.ruleVersion());
    }

    @Test
    @DisplayName("Acepta 15 y 16 dígitos y rechaza CHARSET y LENGTH (CA2-02, CA2-04)")
    public void estructura() {
        assertStructure("ID", "NPWP", NPWP_15);
        assertStructure("ID", "NPWP", NPWP_15_MASKED);
        assertStructure("ID", "NPWP", NPWP_16);
        assertRejected(TaxIdCause.CHARSET, "ID", "NPWP", "99999999999999A");
        assertRejected(TaxIdCause.CHARSET, "ID", "NPWP", "099999999999999\uff19");
        assertRejected(TaxIdCause.CHARSET, "ID", "NPWP", "99_9999999999999");
        assertRejected(TaxIdCause.LENGTH, "ID", "NPWP", "99999999999999");
        assertRejected(TaxIdCause.LENGTH, "ID", "NPWP", "09999999999999990");
    }

    @Test
    @DisplayName("Quita puntos, guiones, espacios y barras al normalizar NPWP (CA2-04)")
    public void separadores() {
        assertEquals(NPWP_15, TaxIds.canonical("ID", "NPWP", NPWP_15_MASKED));
        assertEquals(NPWP_16, TaxIds.canonical("ID", "NPWP", " 0999 9999 9999 9999 "));
        assertStructure("ID", "NPWP", "0999-9999-9999-9999");
    }

    @Test
    @DisplayName("Deduce NPWP para 15 o 16 dígitos")
    public void deduccion() {
        assertDeduced("NPWP", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ID", NPWP_15_MASKED, null));
        assertDeduced("NPWP", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IDN", NPWP_16, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("ID", "1234567890", null));
    }
}
