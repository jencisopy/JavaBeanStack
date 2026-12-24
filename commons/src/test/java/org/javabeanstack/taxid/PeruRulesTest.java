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
 * RUC de Perú.
 *
 * @author Jorge Enciso
 */
public class PeruRulesTest {

    private static final int[] WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private static int checkDigit(String base) {
        int digit = 11 - sum(base, WEIGHTS) % 11;
        return digit == 10 ? 0 : digit == 11 ? 1 : digit;
    }

    @Test
    @DisplayName("Cualquier prefijo, incluido el histórico 17; el verificador solo advierte (CA2-02)")
    public void prefijosYVerificador() {
        assertChecked("PE", "RUC", "20000000001");
        assertChecked("PE", "RUC", "1700000000" + checkDigit("1700000000"));
        Random random = new Random(13L);
        for (int i = 0; i < 5000; i++) {
            String base = String.format("%02d", i % 100) + random(random, DIGITS, 8);
            for (int d = 0; d < 10; d++) {
                if (d == checkDigit(base)) {
                    assertChecked("PE", "RUC", base + d);
                } else {
                    assertWarning("PE", "RUC", base + d);
                }
            }
        }
        assertFalse(TaxIds.getTypes("PE").get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Quita espacios y guiones; el punto no se admite")
    public void estructura() {
        assertEquals("20000000001", TaxIds.canonical("PE", "RUC", " 20-00000000-1 "));
        assertRejected(TaxIdCause.CHARSET, "PE", "RUC", "20.000000001");
        assertRejected(TaxIdCause.CHARSET, "PE", "RUC", "2000000000A");
        assertRejected(TaxIdCause.LENGTH, "PE", "RUC", "2000000000");
        assertRejected(TaxIdCause.LENGTH, "PE", "RUC", "200000000011");
    }

    @Test
    @DisplayName("Deducción: 11 dígitos es RUC; el DNI queda sin tipo")
    public void deduccion() {
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PE", "20000000001", null));
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PER", "17000000000", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PE", "10000000", null));
    }
}
