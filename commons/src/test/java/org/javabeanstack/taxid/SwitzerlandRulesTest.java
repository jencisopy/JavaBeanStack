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
 * {@code UID} y {@code AHV} de Suiza ({@code CH}). Usa los modelos de formato
 * de la ficha OCDE ({@code CHE-999.999.999} y {@code 756.1234.5678.97}) y
 * valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class SwitzerlandRulesTest {

    private static final String SYNTHETIC_UID = "999999999";
    private static final String OECD_MODEL_AHV = "7561234567897";
    private static final String SYNTHETIC_AHV = "7560000000000";

    @Test
    @DisplayName("Tipos y orden de Suiza: UID y AHV (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("CH");
        assertEquals(List.of("UID", "AHV"), types.stream().map(TaxIdType::code).toList());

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
    @DisplayName("UID: prefijo CHE y sufijos MWST, TVA e IVA hasta 20 caracteres, y caso M1-01 (CA2-05)")
    public void uidPrefijoCheYSufijos() {
        String formaMaxima20 = "CHE-999.999.999 MWST";
        assertEquals(20, formaMaxima20.length());
        TaxIdResult base = TaxIds.validate("CH", "UID", SYNTHETIC_UID);
        for (String variante : List.of(
                formaMaxima20,
                "CHE-999.999.999 TVA",
                "CHE-999.999.999 IVA",
                "che 999 999 999 mwst",
                "che/999.999.999/tva",
                "CHE999999999IVA",
                "CHE-999.999.999",
                "999.999.999 MWST",
                "999.999.999 TVA",
                "999.999.999 IVA",
                "999.999.999")) {
            TaxIdResult resultado = TaxIds.validate("CH", "UID", variante);
            assertEquals(SYNTHETIC_UID, resultado.canonical(), variante);
            assertEquals(base, resultado, variante);
            assertTrue(TaxIdAssessment.sameNumber("CH", "UID", variante, SYNTHETIC_UID), variante);
            assertTrue(TaxIdAssessment.sameNumber("CH", null, variante, SYNTHETIC_UID), variante);
        }

        //M1-01: prefijo CHE + cuerpo corto de 6 dígitos (3 + 6 = 9) + sufijo MWST conserva ambos afijos
        assertEquals("CHE123456MWST", TaxIds.canonical("CH", "UID", "CHE-123456 MWST"));
        assertRejected(TaxIdCause.CHARSET, "CH", "UID", "CHE-123456 MWST");
    }

    @Test
    @DisplayName("AHV: 13 dígitos comenzando en 756 para personas físicas, sin prefijo CHE")
    public void ahv() {
        assertStructure("CH", "AHV", SYNTHETIC_AHV);
        assertStructure("CH", "AHV", "756.1234.5678.97");
        assertEquals(OECD_MODEL_AHV, TaxIds.canonical("CH", "AHV", " 756.1234.5678.97 "));
        assertRejected(TaxIdCause.CHARSET, "CH", "AHV", "CHE" + SYNTHETIC_AHV);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en UID y AHV (CA2-03)")
    public void rechazos() {
        //UID (solo acepta prefijo CHE, no CH)
        assertRejected(TaxIdCause.CHARSET, "CH", "UID", "CH-999.999.999");
        assertRejected(TaxIdCause.CHARSET, "CH", "UID", "99999999A");
        assertRejected(TaxIdCause.CHARSET, "CH", "UID", "99999999\uff19");
        assertRejected(TaxIdCause.CHARSET, "CH", "UID", "12345 MWST");
        assertRejected(TaxIdCause.CHARSET, "CH", "UID", "CHE-12345");
        assertRejected(TaxIdCause.LENGTH, "CH", "UID", "99999999");
        assertRejected(TaxIdCause.LENGTH, "CH", "UID", "9999999990");

        //AHV
        assertRejected(TaxIdCause.CHARSET, "CH", "AHV", "756000000000A");
        assertRejected(TaxIdCause.CHARSET, "CH", "AHV", "756000000000\uff10");
        assertRejected(TaxIdCause.LENGTH, "CH", "AHV", "756000000000");
        assertRejected(TaxIdCause.LENGTH, "CH", "AHV", "75600000000000");
        assertRejected(TaxIdCause.STRUCTURE, "CH", "AHV", "7550000000000");
        assertRejected(TaxIdCause.STRUCTURE, "CH", "AHV", "0000000000000");
    }

    @Test
    @DisplayName("Deducción entre UID y AHV con código ISO alfa-2 (CH) y alfa-3 (CHE)")
    public void deduccion() {
        assertDeduced("UID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CH", "CHE-999.999.999 MWST", null));
        assertDeduced("UID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CHE", "CHE-999.999.999 TVA", null));
        assertDeduced("UID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CH", SYNTHETIC_UID, null));
        assertDeduced("AHV", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CH", "756.0000.0000.00", null));
        assertDeduced("AHV", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("CHE", SYNTHETIC_AHV, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("CH", "7550000000000", null));
    }
}
