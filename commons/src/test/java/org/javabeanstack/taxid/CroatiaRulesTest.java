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
 * {@code OIB} de Croacia ({@code HR}). Usa únicamente valores sintéticos
 * ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class CroatiaRulesTest {

    private static final String SYNTHETIC_OIB = "12345678901";

    @Test
    @DisplayName("Tipos y metadatos de Croacia: solo OIB (CA4-01, D16)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("HR");
        assertEquals(List.of("OIB"), types.stream().map(TaxIdType::code).toList());
        TaxIdType oib = types.get(0);
        assertEquals(TaxIdSubject.ANY, oib.subject());
        assertEquals(TaxIdLevel.STRUCTURE, oib.level());
        assertFalse(oib.checkDigitBlocking());
        assertEquals("", oib.mask());
        assertEquals("2026-12-25", oib.ruleVersion());
        assertFalse(oib.label().isBlank());
        assertFalse(oib.hint().isBlank());
    }

    @Test
    @DisplayName("OIB: 11 dígitos con y sin prefijo HR")
    public void oib() {
        TaxIdResult sinPrefijo = TaxIds.validate("HR", "OIB", SYNTHETIC_OIB);
        assertStructure("HR", "OIB", SYNTHETIC_OIB);
        assertStructure("HR", "OIB", "01234567890");

        for (String variante : List.of("HR12345678901", "HR 1234 5678 901", "hr-123.456.789/01")) {
            TaxIdResult conPrefijo = TaxIds.validate("HR", "OIB", variante);
            assertEquals(SYNTHETIC_OIB, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("HR", "OIB", variante, SYNTHETIC_OIB));
            assertTrue(TaxIdAssessment.sameNumber("HR", null, variante, SYNTHETIC_OIB));
        }
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH en OIB (CA4-03)")
    public void rechazos() {
        assertEquals("HR12345", TaxIds.canonical("HR", "OIB", "HR 12345"));
        assertRejected(TaxIdCause.CHARSET, "HR", "OIB", "HR 12345");
        assertRejected(TaxIdCause.CHARSET, "HR", "OIB", "1234567890A");
        assertRejected(TaxIdCause.CHARSET, "HR", "OIB", "1234567890\uff11");
        assertRejected(TaxIdCause.LENGTH, "HR", "OIB", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "HR", "OIB", "123456789012");
    }

    @Test
    @DisplayName("Deducción en Croacia")
    public void deduccion() {
        assertDeduced("OIB", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HR", "HR 12345678901", null));
        assertDeduced("OIB", TaxIdDeductionSource.FORMAT, TaxIds.deduce("HRV", SYNTHETIC_OIB, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("HR", "1234567890", null));
    }
}
