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
import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RFC de México.
 *
 * @author Jorge Enciso
 */
public class MexicoRulesTest {

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ\u00d1&";
    private static final String SYMBOLS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** Tabla de valores por carácter, escrita por tramos. */
    private static int value(char c) {
        if (c <= '9' && c >= '0') {
            return c - '0';
        }
        return switch (c) {
            case '&' -> 24;
            case ' ' -> 37;
            case '\u00d1' -> 38;
            default -> c <= 'N' ? c - 'A' + 10 : c - 'O' + 25;
        };
    }

    private static char checkDigit(String base) {
        String padded = base.length() == 11 ? " " + base : base;
        int total = 0;
        int weight = 13;
        for (char c : padded.toCharArray()) {
            total += value(c) * weight--;
        }
        int digit = 11 - total % 11;
        return digit == 11 ? '0' : digit == 10 ? 'A' : (char) ('0' + digit);
    }

    @Test
    @DisplayName("Ejemplos de la ficha: 12 y 13 posiciones, un solo tipo (CA3-02)")
    public void ficha() {
        assertChecked("MX", "RFC", "ABC010203AB9");
        assertChecked("MX", "RFC", "ABCD010203AB8");
        assertEquals(1, TaxIds.getTypes("MX").size());
        assertEquals(12, TaxIds.canonical("MX", "RFC", "ABC-010203-AB9").length());
        assertEquals(13, TaxIds.canonical("MX", "RFC", "ABCD-010203-AB8").length());
    }

    @Test
    @DisplayName("El verificador solo advierte, en los dos largos y con \u00d1 y &")
    public void verificador() {
        Random random = new Random(23L);
        for (int i = 0; i < 4000; i++) {
            String base = random(random, LETTERS, 3 + i % 2)
                    + String.format("%02d%02d%02d", random.nextInt(100), 1 + random.nextInt(12), 1 + random.nextInt(31))
                    + random(random, SYMBOLS, 2);
            for (char c : SYMBOLS.toCharArray()) {
                if (c == checkDigit(base)) {
                    assertChecked("MX", "RFC", base + c);
                } else {
                    assertWarning("MX", "RFC", base + c);
                }
            }
        }
        assertFalse(TaxIds.getTypes("MX").get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Las claves genéricas pasan sin comprobar el verificador (DA13)")
    public void genericas() {
        for (String value : List.of("XAXX010101000", "XEXX010101000")) {
            assertStructure("MX", "RFC", value);
        }
    }

    @Test
    @DisplayName("Quita espacios y guiones y pasa a mayúsculas, también la \u00f1")
    public void formas() {
        assertEquals("\u00d1&C010203AB1", TaxIds.canonical("MX", "RFC", " \u00f1&c 010203-ab1 "));
    }

    @Test
    @DisplayName("Rechaza por caracteres, longitud y patrón")
    public void estructura() {
        assertRejected(TaxIdCause.CHARSET, "MX", "RFC", "\u00c1BC010203AB9");
        assertRejected(TaxIdCause.CHARSET, "MX", "RFC", "ABC.010203AB9");
        assertRejected(TaxIdCause.LENGTH, "MX", "RFC", "AB010203AB9");
        assertRejected(TaxIdCause.LENGTH, "MX", "RFC", "ABCDE010203AB9");
        for (String value : List.of("ABC011303AB9", "ABC010003AB9", "ABC010232AB9", "ABC010200AB9",
                "A1C010203AB9", "ABC01O203AB9", "ABC010203A&9", "ABC010203\u00d1B9")) {
            assertRejected(TaxIdCause.STRUCTURE, "MX", "RFC", value);
        }
    }

    @Test
    @DisplayName("Deducción: 12 o 13 posiciones con el patrón; la CURP queda sin tipo")
    public void deduccion() {
        assertDeduced("RFC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MX", "ABC010203AB9", null));
        assertDeduced("RFC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MEX", "ABCD010203AB8", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("MX", "ABCD010203HXXYYY09", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("MX", "ABC991399AB9", null));
    }
}
