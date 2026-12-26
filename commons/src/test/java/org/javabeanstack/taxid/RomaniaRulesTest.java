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
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@code CUI} y {@code CNP} de Rumanía ({@code RO}). Usa los ejemplos de
 * estructura de la ficha OCDE ({@code 1010100012345} y {@code 9000123456789}) y
 * valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class RomaniaRulesTest {

    private static final String OFFICIAL_CNP_SAMPLE = "1010100012345";
    private static final String OFFICIAL_NIF_SAMPLE = "9000123456789";

    @Test
    @DisplayName("Tipos y orden de Rumanía: CUI y CNP (CA4-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("RO");
        assertEquals(List.of("CUI", "CNP"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE, type.level(), type.code());
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("CUI (2 a 10 dígitos sin cero inicial) y CNP (13 dígitos)")
    public void cuiYCnp() {
        for (int len = 2; len <= 10; len++) {
            String digits = "1234567890".substring(0, len);
            TaxIdResult sinPrefijo = TaxIds.validate("RO", "CUI", digits);
            assertStructure("RO", "CUI", digits);
            TaxIdResult conPrefijo = TaxIds.validate("RO", "CUI", "RO " + digits);
            assertEquals(digits, conPrefijo.canonical());
            assertEquals(sinPrefijo, conPrefijo);
            assertTrue(TaxIdAssessment.sameNumber("RO", "CUI", "ro-" + digits, digits));
            assertTrue(TaxIdAssessment.sameNumber("RO", null, "RO" + digits, digits));
        }

        //CNP / NIF: 13 dígitos sin prefijo, estructura permisiva (D10, D11)
        assertStructure("RO", "CNP", OFFICIAL_CNP_SAMPLE);
        assertStructure("RO", "CNP", OFFICIAL_NIF_SAMPLE);
        assertStructure("RO", "CNP", "0000000000000");
        assertEquals(OFFICIAL_CNP_SAMPLE, TaxIds.canonical("RO", "CNP", " 1010100-012345 "));
        assertRejected(TaxIdCause.CHARSET, "RO", "CNP", "RO" + OFFICIAL_CNP_SAMPLE);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en CUI y CNP (CA4-03)")
    public void rechazos() {
        //CUI: 2..10 dígitos, sin cero inicial
        assertEquals("RO1", TaxIds.canonical("RO", "CUI", "RO 1"));
        assertRejected(TaxIdCause.CHARSET, "RO", "CUI", "RO 1");
        assertEquals("RO12345678901", TaxIds.canonical("RO", "CUI", "RO 12345678901"));
        assertRejected(TaxIdCause.CHARSET, "RO", "CUI", "RO 12345678901");
        assertRejected(TaxIdCause.CHARSET, "RO", "CUI", "12345A");
        assertRejected(TaxIdCause.CHARSET, "RO", "CUI", "12345\uff16");
        assertRejected(TaxIdCause.LENGTH, "RO", "CUI", "1");
        assertRejected(TaxIdCause.LENGTH, "RO", "CUI", "12345678901");
        assertRejected(TaxIdCause.STRUCTURE, "RO", "CUI", "01");
        assertRejected(TaxIdCause.STRUCTURE, "RO", "CUI", "0123456789");
        assertRejected(TaxIdCause.STRUCTURE, "RO", "CUI", "RO 012345");

        //CNP
        assertRejected(TaxIdCause.CHARSET, "RO", "CNP", "101010001234A");
        assertRejected(TaxIdCause.CHARSET, "RO", "CNP", "101010001234\uff15");
        assertRejected(TaxIdCause.LENGTH, "RO", "CNP", "101010001234");
        assertRejected(TaxIdCause.LENGTH, "RO", "CNP", "10101000123456");
    }

    @Test
    @DisplayName("Deducción por formato entre CUI (2..10 dígitos) y CNP (13 dígitos)")
    public void deduccion() {
        assertDeduced("CUI", TaxIdDeductionSource.FORMAT, TaxIds.deduce("RO", "RO 12", null));
        assertDeduced("CUI", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ROU", "1234567890", null));
        assertDeduced("CNP", TaxIdDeductionSource.FORMAT, TaxIds.deduce("RO", OFFICIAL_CNP_SAMPLE, null));
        assertDeduced("CNP", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ROU", OFFICIAL_NIF_SAMPLE, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("RO", "012345", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("RO", "12345678901", null));
    }
}
