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
 * {@code TIC} de Chipre ({@code CY}). Usa únicamente valores sintéticos
 * ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class CyprusRulesTest {

    private static final String SYNTHETIC_TIC = "12345678A";

    @Test
    @DisplayName("Tipos y metadatos de Chipre: solo TIC (CA4-01, D16)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("CY");
        assertEquals(List.of("TIC"), types.stream().map(TaxIdType::code).toList());
        TaxIdType tic = types.get(0);
        assertEquals(TaxIdSubject.ANY, tic.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tic.level());
        assertFalse(tic.checkDigitBlocking());
        assertEquals("", tic.mask());
        assertEquals("2026-12-25", tic.ruleVersion());
        assertFalse(tic.label().isBlank());
        assertFalse(tic.hint().isBlank());
    }

    @Test
    @DisplayName("TIC: 8 dígitos y 1 letra con y sin prefijo CY")
    public void tic() {
        TaxIdResult sinPrefijo = TaxIds.validate("CY", "TIC", SYNTHETIC_TIC);
        assertStructure("CY", "TIC", SYNTHETIC_TIC);
        assertStructure("CY", "TIC", "00123456Z");
        assertStructure("CY", "TIC", "60000000b");
        assertEquals("60000000B", TaxIds.canonical("CY", "TIC", "60000000b"));

        for (String variante : List.of("CY12345678A", "CY 1234 5678 A", "cy-1234.5678/a")) {
            TaxIdResult conPrefijo = TaxIds.validate("CY", "TIC", variante);
            assertEquals(SYNTHETIC_TIC, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("CY", "TIC", variante, SYNTHETIC_TIC));
            assertTrue(TaxIdAssessment.sameNumber("CY", null, variante, SYNTHETIC_TIC));
        }
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en TIC (CA4-03)")
    public void rechazos() {
        assertRejected(TaxIdCause.CHARSET, "CY", "TIC", "12345678$");
        assertRejected(TaxIdCause.CHARSET, "CY", "TIC", "1234567\uff18A");

        assertRejected(TaxIdCause.LENGTH, "CY", "TIC", "1234567A");
        assertRejected(TaxIdCause.LENGTH, "CY", "TIC", "12345678AB");
        assertEquals("CY12345A", TaxIds.canonical("CY", "TIC", "CY 12345A"));
        assertRejected(TaxIdCause.LENGTH, "CY", "TIC", "CY 12345A");

        assertRejected(TaxIdCause.STRUCTURE, "CY", "TIC", "123456789");
        assertRejected(TaxIdCause.STRUCTURE, "CY", "TIC", "A12345678");
        assertRejected(TaxIdCause.STRUCTURE, "CY", "TIC", "1234567AB");
        assertEquals("CY123456A", TaxIds.canonical("CY", "TIC", "CY123456A"));
        assertRejected(TaxIdCause.STRUCTURE, "CY", "TIC", "CY123456A");
    }

    @Test
    @DisplayName("Deducción en Chipre")
    public void deduccion() {
        assertDeduced("TIC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CY", "CY 12345678A", null));
        assertDeduced("TIC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CYP", SYNTHETIC_TIC, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("CY", "123456789", null));
    }
}
