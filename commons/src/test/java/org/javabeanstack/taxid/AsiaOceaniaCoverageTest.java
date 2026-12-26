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
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cobertura global del plan TAXASI: los 17 países incluidos (26 tipos) y los que
 * siguen sin reglas. Taiwán y Vietnam, que este plan dejó fuera, no se comprueban
 * acá: los registra el plan TAXAME.
 *
 * @author Jorge Enciso
 */
public class AsiaOceaniaCoverageTest {

    private static final String[][] INCLUDED = {
        {"JP", "JPN"}, {"AU", "AUS"}, {"NZ", "NZL"}, {"KR", "KOR"}, {"IN", "IND"}, {"SG", "SGP"},
        {"IL", "ISR"}, {"TR", "TUR"}, {"RU", "RUS"}, {"ID", "IDN"}, {"TH", "THA"}, {"HK", "HKG"},
        {"MY", "MYS"}, {"SA", "SAU"}, {"QA", "QAT"}, {"KZ", "KAZ"}, {"PK", "PAK"}
    };

    private static final String[][] EXCLUDED = {
        {"AE", "ARE"}, {"PH", "PHL"}
    };

    @Test
    @DisplayName("Los 17 países de Asia y Oceanía tienen reglas: 26 tipos en total, 2 con verificador y 24 de estructura (CA3-05, DA1)")
    public void paisesIncluidos() {
        int totalTypes = 0;
        int withCheckDigit = 0;
        int structureOnly = 0;

        for (String[] pair : INCLUDED) {
            String alpha2 = pair[0];
            String alpha3 = pair[1];
            List<TaxIdType> types = TaxIds.getTypes(alpha2);
            assertFalse(types.isEmpty(), alpha2);
            assertEquals(types, TaxIds.getTypes(alpha3), alpha3);
            totalTypes += types.size();
            for (TaxIdType type : types) {
                assertEquals(alpha2, type.country());
                assertFalse(TaxIds.isTypeTooLong(type.code()), type.code());
                assertFalse(type.checkDigitBlocking(), alpha2 + ":" + type.code());
                assertEquals("", type.mask(), alpha2 + ":" + type.code());
                assertEquals("2026-12-25", type.ruleVersion(), alpha2 + ":" + type.code());
                if (type.level() == TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT) {
                    withCheckDigit++;
                    assertTrue(("JP".equals(alpha2) && "CN".equals(type.code()))
                            || ("AU".equals(alpha2) && "ABN".equals(type.code())),
                            "Solo JP CN y AU ABN llevan verificador (DA1): " + alpha2 + ":" + type.code());
                } else {
                    assertEquals(TaxIdLevel.STRUCTURE, type.level(), alpha2 + ":" + type.code());
                    structureOnly++;
                }
            }
        }

        assertEquals(26, totalTypes);
        assertEquals(2, withCheckDigit);
        assertEquals(24, structureOnly);
    }

    @Test
    @DisplayName("Emiratos Árabes Unidos y Filipinas siguen sin reglas (CA3-05, I3-01)")
    public void paisesExcluidos() {
        for (String[] pair : EXCLUDED) {
            for (String code : pair) {
                assertTrue(TaxIds.getTypes(code).isEmpty(), code);
                TaxIdResult result = TaxIds.validate(code, null, "12345678");
                assertEquals(TaxIdStatus.UNSUPPORTED, result.status(), code);
                assertEquals(TaxIdCause.COUNTRY_UNSUPPORTED, result.cause(), code);
            }
        }
    }
}
