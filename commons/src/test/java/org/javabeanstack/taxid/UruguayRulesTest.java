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
 * RUT de Uruguay.
 *
 * @author Jorge Enciso
 */
public class UruguayRulesTest {

    private static final int[] WEIGHTS = {4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    @Test
    @DisplayName("Cualquier prefijo, incluidos los anteriores y el 22; el verificador solo advierte (CA2-01)")
    public void prefijosYVerificador() {
        assertChecked("UY", "RUT", "210000010014");
        Random random = new Random(12L);
        int sinVerificador = 0;
        for (int i = 0; i < 5000; i++) {
            String base = String.format("%02d", i % 100) + random(random, DIGITS, 9);
            int digit = 11 - sum(base, WEIGHTS) % 11;
            sinVerificador += digit == 10 ? 1 : 0;
            for (int d = 0; d < 10; d++) {
                if (digit != 10 && d == digit % 11) {
                    assertChecked("UY", "RUT", base + d);
                } else {
                    assertWarning("UY", "RUT", base + d);
                }
            }
        }
        assertTrue(sinVerificador > 0);
        assertFalse(TaxIds.getTypes("UY").get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Quita espacios, puntos y guiones")
    public void formas() {
        assertEquals("210000010014", TaxIds.canonical("UY", "RUT", " 21-000001.0014 "));
        assertEquals("210000010014", TaxIds.validate("UY", "RUT", "21 000001 0014").display());
    }

    @Test
    @DisplayName("Rechaza por longitud y caracteres")
    public void estructura() {
        assertRejected(TaxIdCause.LENGTH, "UY", "RUT", "21000001001");
        assertRejected(TaxIdCause.LENGTH, "UY", "RUT", "2100000100140");
        assertRejected(TaxIdCause.LENGTH, "UY", "RUT", "--");
        assertRejected(TaxIdCause.CHARSET, "UY", "RUT", "21000001001A");
        assertRejected(TaxIdCause.CHARSET, "UY", "RUT", "21/0000010014");
    }

    @Test
    @DisplayName("Deducción: 12 dígitos es RUT; cédula y NIE quedan sin tipo")
    public void deduccion() {
        assertDeduced("RUT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("UY", "210000010014", null));
        assertDeduced("RUT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("URY", "220000010019", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("UY", "1.000.000-0", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("UY", "900000000", null));
    }
}
