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
 * RUC de Ecuador.
 *
 * @author Jorge Enciso
 */
public class EcuadorRulesTest {

    /** Suma de las cifras del doble de cada dígito, por valor del dígito. */
    private static final int[] DOUBLED = {0, 2, 4, 6, 8, 1, 3, 5, 7, 9};

    private static int checkDigit(String base) {
        int total = 0;
        for (int i = 0; i < 9; i++) {
            int digit = Character.digit(base.charAt(i), 10);
            total += i == 1 || i == 3 || i == 5 || i == 7 ? digit : DOUBLED[digit];
        }
        return total % 10 == 0 ? 0 : 10 - total % 10;
    }

    @Test
    @DisplayName("Ejemplos de la ficha: persona natural y sociedad (CA3-01)")
    public void ficha() {
        assertChecked("EC", "RUC", "1700000001001");
        assertStructure("EC", "RUC", "1790000001001");
    }

    @Test
    @DisplayName("Persona natural: el verificador solo advierte. Tercer dígito 6 a 9: no se calcula (CA3-01)")
    public void verificador() {
        Random random = new Random(22L);
        for (int i = 0; i < 5000; i++) {
            int third = i % 10;
            String base = random(random, DIGITS, 2) + third + random(random, DIGITS, 6);
            for (int d = 0; d < 10; d++) {
                String value = base + d + "001";
                if (third > 5) {
                    assertStructure("EC", "RUC", value);
                } else if (d == checkDigit(base)) {
                    assertChecked("EC", "RUC", value);
                } else {
                    assertWarning("EC", "RUC", value);
                }
            }
        }
        assertFalse(TaxIds.getTypes("EC").get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("13 dígitos terminados en 001")
    public void estructura() {
        assertEquals("1700000001001", TaxIds.canonical("EC", "RUC", " 1700000001-001 "));
        assertRejected(TaxIdCause.STRUCTURE, "EC", "RUC", "1700000001002");
        assertRejected(TaxIdCause.LENGTH, "EC", "RUC", "1700000001");
        assertRejected(TaxIdCause.LENGTH, "EC", "RUC", "17000000010010");
        assertRejected(TaxIdCause.CHARSET, "EC", "RUC", "170000000100A");
        assertRejected(TaxIdCause.CHARSET, "EC", "RUC", "1700000001.001");
    }

    @Test
    @DisplayName("Deducción: 13 dígitos es RUC; la cédula queda sin tipo")
    public void deduccion() {
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("EC", "1700000001001", null));
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ECU", "1790000001001", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("EC", "1700000001", null));
    }
}
