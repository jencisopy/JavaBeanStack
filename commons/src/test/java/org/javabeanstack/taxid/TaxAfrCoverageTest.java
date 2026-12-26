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
 * Cobertura global del plan TAXAFR: las 29 jurisdicciones incluidas (42 tipos)
 * y las 28 jurisdicciones fuera de alcance.
 *
 * @author Jorge Enciso
 */
public class TaxAfrCoverageTest {

    private static final List<String> INCLUDED = List.of(
            // Tanda 1
            "ZA", "NG", "KE", "GH", "MU", "UG", "SC", "KW", "OM",
            // Tanda 2
            "IS", "LI", "UA", "GE", "AL", "MD", "AM", "AZ",
            // Tanda 3
            "AD", "SM", "RS", "BA", "JE", "GG", "IM", "GL", "MV", "NR", "CK", "MH");

    private static final List<String> EXCLUDED = List.of(
            "MA", "EG", "BD",
            "AO", "TN", "DZ", "SN", "CI", "MZ", "TZ", "RW", "CM", "ET", "BW", "NA", "ZM",
            "JO", "IQ", "IR",
            "ME", "MK", "BY",
            "LK", "NP", "UZ", "FJ", "MN", "KH", "BN", "KG",
            "LB", "GI", "WS", "VU", "BH", "MC", "MO", "FO");

    @Test
    @DisplayName("Las 29 jurisdicciones de TAXAFR tienen reglas (42 tipos, ninguno bloqueante por verificador) (CA3-07)")
    public void incluidas() {
        assertEquals(29, INCLUDED.size());
        int totalTypes = 0;
        int checkDigitTypes = 0;
        for (String iso : INCLUDED) {
            List<TaxIdType> types = TaxIds.getTypes(iso);
            assertFalse(types.isEmpty(), iso + " debe tener reglas");
            for (TaxIdType type : types) {
                assertEquals(iso, type.country(), iso);
                assertFalse(type.checkDigitBlocking(), iso + ":" + type.code() + " no debe bloquear por verificador");
                totalTypes++;
                if (type.level() == TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT) {
                    checkDigitTypes++;
                }
            }
        }
        assertEquals(42, totalTypes);
        assertEquals(2, checkDigitTypes);
    }

    @Test
    @DisplayName("Los países fuera de alcance de TAXAFR siguen sin reglas (CA3-07)")
    public void excluidas() {
        for (String iso : EXCLUDED) {
            assertTrue(TaxIds.getTypes(iso).isEmpty(), iso + " no debe tener reglas en TAXAFR");
        }
    }
}
