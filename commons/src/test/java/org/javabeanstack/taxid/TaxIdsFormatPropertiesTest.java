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
import java.util.Locale;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Propiedades generales de {@link TaxIds#format}: nunca cambia el número, nunca
 * agrega nada en Paraguay y no toca lo incompleto. Complementa los ejemplos de
 * {@link TaxIdsFormatTest} con entradas generadas para los tipos de todos los países.
 */
@DisplayName("TAXFMT: propiedades generales de TaxIds.format")
public class TaxIdsFormatPropertiesTest {

    private static final String SYMBOLS = "0123456789012345678901234567890123456789ABKVabkv-./ ";

    static Stream<Arguments> everyType() {
        return Stream.of(Locale.getISOCountries())
                .flatMap(iso -> TaxIds.getTypes(iso).stream().map(type -> Arguments.of(iso, type.code())));
    }

    private static String randomText(Random random) {
        int length = 1 + random.nextInt(18);
        StringBuilder text = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            text.append(SYMBOLS.charAt(random.nextInt(SYMBOLS.length())));
        }
        return text.toString();
    }

    private static String randomDigits(Random random, int length) {
        StringBuilder text = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            text.append((char) ('0' + random.nextInt(10)));
        }
        return text.toString();
    }

    @ParameterizedTest(name = "{0}:{1}")
    @MethodSource("everyType")
    @DisplayName("Given any text, when formatted, then it is the same number: only separators and case may change")
    public void neverChangesTheNumber(String country, String type) {
        Random random = new Random((country + type).hashCode());
        for (int i = 0; i < 2000; i++) {
            String value = i % 2 == 0 ? randomText(random) : randomDigits(random, 1 + i / 2 % 18);
            String formatted = TaxIds.format(country, type, value);
            assertEquals(TaxIds.compact(value), TaxIds.compact(formatted), value);
            assertEquals(formatted, TaxIds.format(country, type, formatted), value);
        }
    }

    @ParameterizedTest(name = "{0}:{1}")
    @MethodSource("everyType")
    @DisplayName("Given a text that is not structurally valid, when the type has a mask, then it is only trimmed")
    public void maskedTypesLeaveIncompleteTextAlone(String country, String type) {
        boolean masked = TaxIds.getTypes(country).stream()
                .anyMatch(item -> item.code().equals(type) && !item.mask().isEmpty());
        //Chile limpia espacios al escribir el guion (D9): se prueba aparte
        if (!masked || "CL".equals(country)) {
            return;
        }
        Random random = new Random((type + country).hashCode());
        for (int i = 0; i < 2000; i++) {
            String value = i % 2 == 0 ? randomText(random) : randomDigits(random, 1 + i / 2 % 18);
            TaxIdResult result = TaxIds.validate(country, type, value);
            if (result.status() == TaxIdStatus.INVALID && result.cause() != TaxIdCause.CHECK_DIGIT) {
                assertEquals(value.trim(), TaxIds.format(country, type, value), value);
            }
        }
    }

    @Test
    @DisplayName("D3: in Paraguay the result is the typed text, or the typed text without dots and spaces; nothing is added")
    public void paraguayOnlyRemovesDotsAndSpaces() {
        Random random = new Random(20261226L);
        for (String type : new String[]{null, "", "RUC", "CED", "PAS", "CAR", "DIP", "CEE"}) {
            for (int i = 0; i < 5000; i++) {
                String value = i % 2 == 0 ? randomText(random)
                        : randomDigits(random, 1 + random.nextInt(8)) + (i % 4 == 1 ? "-" + random.nextInt(10) : "");
                String trimmed = value.trim();
                String formatted = TaxIds.format("PY", type, value);
                String expectedCleaned = trimmed.replace(".", "").replace(" ", "");
                assertTrue(formatted.equalsIgnoreCase(trimmed) || formatted.equals(expectedCleaned),
                        type + " [" + value + "] -> [" + formatted + "]");
                if (trimmed.indexOf('-') < 0) {
                    assertTrue(formatted.indexOf('-') < 0, "agregó el guion: " + formatted);
                }
            }
        }
    }

    @Test
    @DisplayName("Given a CNPJ or CUIT being typed, then no prefix is altered until it is complete")
    public void typingPrefixes() {
        for (String[] item : List.of(new String[]{"BR", "CNPJ", "11222333000181", "11.222.333/0001-81"},
                new String[]{"BRA", "cnpj", "11222333000181", "11.222.333/0001-81"},
                new String[]{"BR", "CPF", "52998224725", "529.982.247-25"},
                new String[]{"AR", "CUIT", "20123456786", "20-12345678-6"})) {
            for (int i = 1; i < item[2].length(); i++) {
                String prefix = item[2].substring(0, i);
                assertEquals(prefix, TaxIds.format(item[0], item[1], prefix));
            }
            assertEquals(item[3], TaxIds.format(item[0], item[1], item[2]));
        }
    }
}
