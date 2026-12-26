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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cobertura global del plan TAXAME: los 15 países incluidos y los países
 * excluidos que deben seguir sin reglas (CA2-06).
 *
 * @author Jorge Enciso
 */
public class TaxameCoverageTest {

    @Test
    @DisplayName("Los 15 países de TAXAME tienen reglas registradas y ningún tipo bloquea por DV (CA2-06)")
    public void paisesIncluidos() {
        Map<String, List<String>> expectedByAlpha2 = new LinkedHashMap<>();
        expectedByAlpha2.put("PA", List.of("RUC"));
        expectedByAlpha2.put("CA", List.of("BN"));
        expectedByAlpha2.put("JM", List.of("TRN"));
        expectedByAlpha2.put("BB", List.of("TIN"));
        expectedByAlpha2.put("DO", List.of("RNC"));
        expectedByAlpha2.put("TT", List.of("BIR"));
        expectedByAlpha2.put("PR", List.of("EIN"));
        expectedByAlpha2.put("BZ", List.of("TIN"));
        expectedByAlpha2.put("AW", List.of("TIN"));
        expectedByAlpha2.put("GD", List.of("TIN"));
        expectedByAlpha2.put("AI", List.of("TIN"));
        expectedByAlpha2.put("DM", List.of("TIN"));
        expectedByAlpha2.put("LC", List.of("TIN"));
        expectedByAlpha2.put("TW", List.of("UBN"));
        expectedByAlpha2.put("VN", List.of("MST", "CCCD"));

        assertEquals(15, expectedByAlpha2.size());
        for (Map.Entry<String, List<String>> entry : expectedByAlpha2.entrySet()) {
            String iso = entry.getKey();
            List<TaxIdType> types = TaxIds.getTypes(iso);
            assertFalse(types.isEmpty(), "Se esperaban reglas para " + iso);
            assertEquals(entry.getValue(), types.stream().map(TaxIdType::code).toList(), iso);
            for (TaxIdType type : types) {
                assertFalse(type.checkDigitBlocking(), iso + "/" + type.code());
            }
        }

        for (String alpha3 : List.of("PAN", "CAN", "JAM", "BRB", "DOM", "TTO", "PRI",
                "BLZ", "ABW", "GRD", "AIA", "DMA", "LCA", "TWN", "VNM")) {
            assertFalse(TaxIds.getTypes(alpha3).isEmpty(), "Se esperaban reglas para " + alpha3);
        }
    }

    @Test
    @DisplayName("Los países excluidos (GT, VE, AE, PH) siguen sin reglas (CA2-06)")
    public void paisesExcluidos() {
        for (String iso : List.of("GT", "GTM", "VE", "VEN", "AE", "ARE", "PH", "PHL")) {
            assertTrue(TaxIds.getTypes(iso).isEmpty(), "No se esperaban reglas para " + iso);
            TaxIdResult result = TaxIds.validate(iso, "TIN", "12345678");
            assertEquals(TaxIdStatus.UNSUPPORTED, result.status(), iso);
            assertEquals(TaxIdCause.COUNTRY_UNSUPPORTED, result.cause(), iso);
        }
    }
}
