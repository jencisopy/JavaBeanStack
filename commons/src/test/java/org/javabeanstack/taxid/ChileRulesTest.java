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

import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RUT de Chile.
 *
 * @author Jorge Enciso
 */
public class ChileRulesTest {

    /** Pesos para ocho dígitos, de izquierda a derecha. */
    private static final int[] WEIGHTS = {3, 2, 7, 6, 5, 4, 3, 2};

    private static char checkDigit(String base) {
        String padded = "0".repeat(8 - base.length()) + base;
        int digit = 11 - sum(padded, WEIGHTS) % 11;
        return digit == 11 ? '0' : digit == 10 ? 'K' : (char) ('0' + digit);
    }

    @Test
    @DisplayName("Ejemplos de la ficha: 1-9 y 6-K válidos, 6-0 no (CA2-01)")
    public void ficha() {
        assertChecked("CL", "RUT", "1-9");
        assertChecked("CL", "RUT", "6-K");
        assertChecked("CL", "RUT", "6-k");
        assertResult(TaxIdStatus.INVALID, TaxIdLevel.STRUCTURE, TaxIdCause.CHECK_DIGIT, "CL", "RUT", "6-0");
    }

    @Test
    @DisplayName("El verificador bloquea, de 1 a 8 dígitos, con y sin guion, incluidos K y 0")
    public void verificador() {
        Random random = new Random(11L);
        int k = 0;
        int zero = 0;
        for (int i = 0; i < 8000; i++) {
            String base = random(random, DIGITS, 1 + i % 8);
            char digit = checkDigit(base);
            k += digit == 'K' ? 1 : 0;
            zero += digit == '0' ? 1 : 0;
            for (char other : "0123456789K".toCharArray()) {
                if (other == digit) {
                    assertChecked("CL", "RUT", base + "-" + other);
                    assertChecked("CL", "RUT", base + other);
                } else {
                    assertResult(TaxIdStatus.INVALID, TaxIdLevel.STRUCTURE, TaxIdCause.CHECK_DIGIT,
                            "CL", "RUT", base + "-" + other);
                }
            }
        }
        assertTrue(k > 0 && zero > 0);
    }

    @Test
    @DisplayName("Con o sin puntuación es el mismo número; conserva los ceros a la izquierda")
    public void formas() {
        assertEquals("12345678" + checkDigit("12345678"),
                TaxIds.canonical("CL", "RUT", " 12.345.678-" + checkDigit("12345678")));
        assertEquals("6K", TaxIds.canonical("CL", "RUT", "6-k"));
        assertEquals("6K", TaxIds.canonical("CL", "RUT", "6k"));
        assertEquals("019", TaxIds.canonical("CL", "RUT", "01-9"));
        assertEquals("6-K", TaxIds.validate("CL", "RUT", "6k").display());
        assertEquals("123.456-" + checkDigit("123456"),
                TaxIds.validate("CL", "RUT", "123456" + checkDigit("123456")).display());
        assertEquals("12.345.678-" + checkDigit("12345678"),
                TaxIds.validate("CL", "RUT", "12345678" + checkDigit("12345678")).display());
    }

    @Test
    @DisplayName("Rechaza por caracteres, forma y longitud")
    public void estructura() {
        assertRejected(TaxIdCause.CHARSET, "CL", "RUT", "6-A");
        assertRejected(TaxIdCause.CHARSET, "CL", "RUT", "1 234-5");
        assertRejected(TaxIdCause.CHARSET, "CL", "RUT", "\u0661-9");
        assertRejected(TaxIdCause.STRUCTURE, "CL", "RUT", "K-1");
        assertRejected(TaxIdCause.STRUCTURE, "CL", "RUT", "-9");
        assertRejected(TaxIdCause.STRUCTURE, "CL", "RUT", "9");
        assertRejected(TaxIdCause.STRUCTURE, "CL", "RUT", "12-345");
        assertRejected(TaxIdCause.STRUCTURE, "CL", "RUT", "1--9");
        assertRejected(TaxIdCause.LENGTH, "CL", "RUT", "123456789-0");
    }

    @Test
    @DisplayName("Deducción: tipo único, en personas físicas y jurídicas")
    public void deduccion() {
        assertDeduced("RUT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CL", "6-K", null));
        assertDeduced("RUT", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("CHL", "6-0", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("CL", "ABC", null));
    }
}
