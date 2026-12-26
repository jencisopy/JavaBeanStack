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
 * Número corporativo (CN) de Japón.
 *
 * @author Jorge Enciso
 */
public class JapanRulesTest {

    /** Ejemplo oficial de NTA-JP (checkdigit.pdf). */
    private static final String OFFICIAL_CN = "8700110005901";

    /** Algoritmo independiente de NTA-JP: pesos alternos 2 y 1 desde el extremo izquierdo de la base de 12. */
    private static int expectedCheckDigit(String base12) {
        int[] weights = {2, 1, 2, 1, 2, 1, 2, 1, 2, 1, 2, 1};
        int total = sum(base12, weights);
        return 9 - total % 9;
    }

    @Test
    @DisplayName("Devuelve únicamente CN para entidades y sin bloqueo por verificador (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("JP");
        assertEquals(List.of("CN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("JPN"));
        TaxIdType cn = types.get(0);
        assertEquals(TaxIdSubject.ENTITY, cn.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, cn.level());
        assertFalse(cn.checkDigitBlocking());
        assertEquals("", cn.mask());
        assertEquals("2026-12-25", cn.ruleVersion());
    }

    @Test
    @DisplayName("Ejemplo oficial y números sintéticos validan verificador y solo advierten al alterarlo (CA1-02)")
    public void verificador() {
        assertChecked("JP", "CN", OFFICIAL_CN);
        assertWarning("JP", "CN", "7700110005901");
        assertChecked("JP", "CN", "9000000000000");

        Random random = new Random(101L);
        for (int i = 0; i < 500; i++) {
            String base = random(random, DIGITS, 12);
            int expected = expectedCheckDigit(base);
            assertChecked("JP", "CN", expected + base);
            for (int d = 1; d <= 9; d++) {
                if (d != expected) {
                    assertWarning("JP", "CN", d + base);
                }
            }
        }
    }

    @Test
    @DisplayName("Rechaza por CHARSET, LENGTH y STRUCTURE cuando el primer dígito es 0 (CA1-03)")
    public void estructura() {
        assertRejected(TaxIdCause.CHARSET, "JP", "CN", "870011000590A");
        assertRejected(TaxIdCause.CHARSET, "JP", "CN", "870011000590\uff11");
        assertRejected(TaxIdCause.CHARSET, "JP", "CN", "870011_005901");
        assertRejected(TaxIdCause.LENGTH, "JP", "CN", "870011000590");
        assertRejected(TaxIdCause.LENGTH, "JP", "CN", "87001100059012");
        assertRejected(TaxIdCause.STRUCTURE, "JP", "CN", "0700110005901");
    }

    @Test
    @DisplayName("Quita los separadores habituales al normalizar (CA1-04)")
    public void separadores() {
        assertEquals(OFFICIAL_CN, TaxIds.canonical("JP", "CN", " 8-7001-1000-5901 "));
        assertEquals(OFFICIAL_CN, TaxIds.canonical("JP", "CN", "8 7001.1000/5901"));
        assertChecked("JP", "CN", "8-7001-1000-5901");
    }

    @Test
    @DisplayName("Deduce CN solo para personas jurídicas; nunca para personas físicas ni sin dato (CA1-05)")
    public void deduccion() {
        assertDeduced("CN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("JP", OFFICIAL_CN, subject(TaxIdSubject.ENTITY)));
        assertDeduced("CN", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("JPN", OFFICIAL_CN, document("CN", TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("JP", OFFICIAL_CN, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("JP", OFFICIAL_CN, null));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("JP", "123456789012", subject(TaxIdSubject.ENTITY)));
    }
}
