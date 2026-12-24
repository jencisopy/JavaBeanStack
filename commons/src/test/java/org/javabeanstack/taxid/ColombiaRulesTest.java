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
 * NIT de Colombia.
 *
 * @author Jorge Enciso
 */
public class ColombiaRulesTest {

    /** Pesos para trece dígitos, de izquierda a derecha. */
    private static final int[] WEIGHTS = {59, 53, 47, 43, 41, 37, 29, 23, 19, 17, 13, 7, 3};

    private static int checkDigit(String base) {
        int remainder = sum("0".repeat(13 - base.length()) + base, WEIGHTS) % 11;
        return remainder < 2 ? remainder : 11 - remainder;
    }

    @Test
    @DisplayName("Ejemplos de la ficha: jurídica, natural de 10 dígitos y sin verificador (CA3-01)")
    public void ficha() {
        assertChecked("CO", "NIT", "900000001-2");
        assertChecked("CO", "NIT", "1000000001-9");
        assertStructure("CO", "NIT", "900000001");
    }

    @Test
    @DisplayName("De 1 a 13 dígitos, sin límite por clase de contribuyente; el verificador solo advierte (CA3-01)")
    public void longitudYVerificador() {
        Random random = new Random(21L);
        for (int i = 0; i < 6500; i++) {
            String base = random(random, DIGITS, 1 + i % 13);
            assertStructure("CO", "NIT", base);
            for (int d = 0; d < 10; d++) {
                if (d == checkDigit(base)) {
                    assertChecked("CO", "NIT", base + "-" + d);
                } else {
                    assertWarning("CO", "NIT", base + "-" + d);
                }
            }
        }
        assertFalse(TaxIds.getTypes("CO").get(0).checkDigitBlocking());
        assertEquals(1, TaxIds.getTypes("CO").size());
    }

    @Test
    @DisplayName("Quita puntos y espacios; el guion separa el verificador y se conserva")
    public void formas() {
        assertEquals("900000001-2", TaxIds.canonical("CO", "NIT", " 900.000.001 - 2 "));
        assertEquals("0012", TaxIds.canonical("CO", "NIT", "0012"));
    }

    @Test
    @DisplayName("Rechaza por caracteres, forma y longitud")
    public void estructura() {
        assertRejected(TaxIdCause.CHARSET, "CO", "NIT", "90000000A-2");
        for (String value : List.of("-2", "900000001-", "900000001-22", "900-000001-2", "900000001--2")) {
            assertRejected(TaxIdCause.STRUCTURE, "CO", "NIT", value);
        }
        assertRejected(TaxIdCause.LENGTH, "CO", "NIT", "12345678901234");
        assertRejected(TaxIdCause.LENGTH, "CO", "NIT", "12345678901234-1");
        assertRejected(TaxIdCause.LENGTH, "CO", "NIT", ".");
    }

    @Test
    @DisplayName("Deducción: tipo único, en personas naturales y jurídicas")
    public void deduccion() {
        assertDeduced("NIT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CO", "900000001-2", null));
        assertDeduced("NIT", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("COL", "1000000001", subject(TaxIdSubject.PERSON)));
    }
}
