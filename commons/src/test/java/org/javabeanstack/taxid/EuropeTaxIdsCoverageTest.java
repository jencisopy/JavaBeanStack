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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cobertura global del motor tras completar las cuatro tandas europeas del plan
 * {@code TAXEUR} ({@code CA4-06}): 30 países europeos (58 tipos: 24 con
 * verificador no bloqueante y 34 de estructura) más los 13 países originales de
 * {@code TAXID}.
 *
 * @author Jorge Enciso
 */
public class EuropeTaxIdsCoverageTest {

    private static final Map<String, List<String>> EXPECTED_EUROPE_TYPES = expectedEuropeTypes();

    private static final List<String> ORIGINAL_TAXID_COUNTRIES = List.of(
            "PY", "BR", "AR", "CL", "UY", "BO", "PE", "CO", "EC", "MX", "CR", "US", "CN");

    private static final Set<String> RESERVED_IDENTITY_CODES = Set.of("PAS", "CAR", "DIP", "CEE", "OT");

    private static Map<String, List<String>> expectedEuropeTypes() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        //Tanda 1
        map.put("ES", List.of("NIF"));
        map.put("PT", List.of("NIF"));
        map.put("IT", List.of("PIVA", "CF"));
        map.put("DE", List.of("USTID", "IDNR"));
        map.put("FR", List.of("VAT", "SIREN", "SPI"));
        //Tanda 2
        map.put("NL", List.of("BTW", "BSN"));
        map.put("BE", List.of("TVA", "NN"));
        map.put("LU", List.of("TVA", "MATR"));
        map.put("AT", List.of("UID", "STNR"));
        map.put("IE", List.of("VAT", "CHY"));
        map.put("GB", List.of("VAT"));
        map.put("CH", List.of("UID", "AHV"));
        //Tanda 3
        map.put("DK", List.of("CVR", "CPR"));
        map.put("SE", List.of("VAT", "ORGNR", "PNR"));
        map.put("FI", List.of("ALV", "HETU"));
        map.put("NO", List.of("ORGNR", "FNR"));
        map.put("PL", List.of("NIP", "PESEL"));
        map.put("CZ", List.of("DIC", "RC"));
        map.put("SK", List.of("DIC", "RC"));
        map.put("HU", List.of("VAT", "TIN"));
        //Tanda 4
        map.put("SI", List.of("DDV"));
        map.put("HR", List.of("OIB"));
        map.put("EE", List.of("KMKR", "RK", "IK"));
        map.put("LV", List.of("PVN", "PK"));
        map.put("LT", List.of("PVM", "JAK", "AK"));
        map.put("GR", List.of("AFM"));
        map.put("CY", List.of("TIC"));
        map.put("MT", List.of("VAT", "ID", "TIN"));
        map.put("RO", List.of("CUI", "CNP"));
        map.put("BG", List.of("EIK", "EGN"));
        return Map.copyOf(map);
    }

    @Test
    @DisplayName("30 países europeos con 58 tipos (24 con verificador + 34 de estructura), sin EL/XI y preservando los 13 originales (CA4-06)")
    public void coberturaCompletaEuropaYOriginales() {
        assertEquals(30, EXPECTED_EUROPE_TYPES.size());

        int totalTypes = 0;
        int withCheckDigit = 0;
        int structureOnly = 0;

        for (Map.Entry<String, List<String>> entry : EXPECTED_EUROPE_TYPES.entrySet()) {
            String iso2 = entry.getKey();
            String iso3 = Locale.of("", iso2).getISO3Country();

            List<TaxIdType> types = TaxIds.getTypes(iso2);
            assertFalse(types.isEmpty(), iso2);
            assertEquals(types, TaxIds.getTypes(iso3), iso3);
            assertEquals(entry.getValue(), types.stream().map(TaxIdType::code).toList(), iso2);

            for (TaxIdType type : types) {
                totalTypes++;
                assertEquals(iso2, type.country(), iso2 + ":" + type.code());
                assertTrue(type.code().length() <= TaxIds.MAX_TYPE_LENGTH, type.code());
                assertFalse(RESERVED_IDENTITY_CODES.contains(type.code()), type.code());
                assertFalse(type.checkDigitBlocking(), iso2 + ":" + type.code());
                assertEquals("", type.mask(), iso2 + ":" + type.code());
                assertEquals("2026-12-25", type.ruleVersion(), iso2 + ":" + type.code());
                assertFalse(type.label().isBlank(), iso2 + ":" + type.code());
                assertFalse(type.hint().isBlank(), iso2 + ":" + type.code());

                if (type.level() == TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT) {
                    withCheckDigit++;
                } else if (type.level() == TaxIdLevel.STRUCTURE) {
                    structureOnly++;
                } else {
                    fail("Nivel inesperado en " + iso2 + ":" + type.code() + " -> " + type.level());
                }
            }
        }

        assertEquals(58, totalTypes);
        assertEquals(24, withCheckDigit);
        assertEquals(34, structureOnly);

        //Prefijos europeos no ISO no se registran como códigos de país (D8, CA4-04)
        assertTrue(TaxIds.getTypes("EL").isEmpty());
        assertTrue(TaxIds.getTypes("XI").isEmpty());

        //Los 13 países originales de TAXID siguen presentes
        assertEquals(13, ORIGINAL_TAXID_COUNTRIES.size());
        for (String originalIso : ORIGINAL_TAXID_COUNTRIES) {
            assertFalse(TaxIds.getTypes(originalIso).isEmpty(), originalIso);
        }
    }
}
