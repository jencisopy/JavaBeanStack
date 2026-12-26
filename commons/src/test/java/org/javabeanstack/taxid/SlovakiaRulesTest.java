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
 * {@code DIC} y {@code RC} de Eslovaquia ({@code SK}). Usa los ejemplos
 * oficiales de BMF-AT ({@code 4030000007} y {@code 5407062531}) y valores
 * sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class SlovakiaRulesTest {

    private static final String OFFICIAL_DIC = "4030000007";
    private static final String OFFICIAL_INVALID_DIC = "5407062531";

    @Test
    @DisplayName("Tipos y orden de Eslovaquia: DIC y RC (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("SK");
        assertEquals(List.of("DIC", "RC"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        for (TaxIdType type : types) {
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("DIC (divisible por 11 sin overflow de int) y RC (9 o 10 dígitos con barra '/') (CA3-02)")
    public void dicYRc() {
        TaxIdResult sinPrefijo = TaxIds.validate("SK", "DIC", OFFICIAL_DIC);
        assertChecked("SK", "DIC", OFFICIAL_DIC);
        //Valores > Integer.MAX_VALUE y sin restricción de C3 (D11)
        assertChecked("SK", "DIC", "9999999999");
        assertChecked("SK", "DIC", "1000000001");

        for (String variante : List.of("SK4030000007", "SK 4030 000 007", "sk-40300.000/07")) {
            TaxIdResult conPrefijo = TaxIds.validate("SK", "DIC", variante);
            assertEquals(OFFICIAL_DIC, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("SK", "DIC", variante, OFFICIAL_DIC));
            assertTrue(TaxIdAssessment.sameNumber("SK", null, variante, OFFICIAL_DIC));
        }

        for (String noDivisible : List.of("4030000008", "SK 4030000008", OFFICIAL_INVALID_DIC)) {
            assertWarning("SK", "DIC", noDivisible);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("SK", "DIC", noDivisible, null);
            assertFalse(evaluacion.isInvalid(), noDivisible);
            assertTrue(evaluacion.isCheckDigitWarning(), noDivisible);
        }

        Random random = new Random(421L);
        for (int i = 0; i < 1200; i++) {
            char first = (char) ('1' + i % 9);
            String base9 = first + random(random, DIGITS, 8);
            for (int d = 0; d < 10; d++) {
                String candidate = base9 + d;
                if (Long.parseLong(candidate) % 11 == 0) {
                    assertChecked("SK", "DIC", candidate);
                } else {
                    assertWarning("SK", "DIC", candidate);
                }
            }
        }

        //RC: 9 o 10 dígitos, admite barra '/' y también inicio con '0'
        assertStructure("SK", "RC", "123456/789");
        assertEquals("123456789", TaxIds.canonical("SK", "RC", " 123456/789 "));
        assertStructure("SK", "RC", "010101/1234");
        assertEquals("0101011234", TaxIds.canonical("SK", "RC", " 010101/1234 "));
        assertRejected(TaxIdCause.CHARSET, "SK", "RC", "SK4030000007");
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en DIC y RC (CA3-03)")
    public void rechazos() {
        //DIC
        assertEquals("SK12345", TaxIds.canonical("SK", "DIC", "SK 12345"));
        assertRejected(TaxIdCause.CHARSET, "SK", "DIC", "SK 12345");
        assertRejected(TaxIdCause.CHARSET, "SK", "DIC", "403000000A");
        assertRejected(TaxIdCause.CHARSET, "SK", "DIC", "403000000\uff17");
        assertRejected(TaxIdCause.LENGTH, "SK", "DIC", "403000000");
        assertRejected(TaxIdCause.LENGTH, "SK", "DIC", "40300000070");
        assertRejected(TaxIdCause.STRUCTURE, "SK", "DIC", "0030000011");
        assertRejected(TaxIdCause.STRUCTURE, "SK", "DIC", "SK 0030000011");

        //RC
        assertRejected(TaxIdCause.CHARSET, "SK", "RC", "123456/78A");
        assertRejected(TaxIdCause.CHARSET, "SK", "RC", "123456789\uff10");
        assertRejected(TaxIdCause.LENGTH, "SK", "RC", "12345678");
        assertRejected(TaxIdCause.LENGTH, "SK", "RC", "12345678901");
    }

    @Test
    @DisplayName("Deducción en Eslovaquia con 10 dígitos divisibles y no divisibles por 11 (CA3-05, DA2)")
    public void deduccion() {
        //Con prefijo SK -> DIC (FORMAT)
        assertDeduced("DIC", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("SK", "SK4030000007", new TaxIdHints(null, TaxIdSubject.PERSON, false, "DIC")));
        assertDeduced("DIC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SVK", "SK 4030000008", null));

        //9 dígitos o 10 dígitos comenzando en '0' -> exclusivo de RC (FORMAT)
        assertDeduced("RC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SK", "123456/789", null));
        assertDeduced("RC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SK", "010101/1234", null));

        //10 dígitos sin prefijo iniciados en 1..9: TANTO múltiplo de 11 (4030000007) COMO no múltiplo (4030000008)
        for (String diezDigitos : List.of(OFFICIAL_DIC, "403000/0007", "4030000008")) {
            //1) Persona jurídica -> DIC (SUBJECT)
            assertDeduced("DIC", TaxIdDeductionSource.SUBJECT,
                    TaxIds.deduce("SK", diezDigitos, subject(TaxIdSubject.ENTITY)));
            assertDeduced("DIC", TaxIdDeductionSource.SUBJECT,
                    TaxIds.deduce("SK", diezDigitos, new TaxIdHints(null, TaxIdSubject.ENTITY, false, "DIC")));

            //2) Persona física contribuyente (pais.taxid_label = "DIC") -> DIC (TAXPAYER)
            assertDeduced("DIC", TaxIdDeductionSource.TAXPAYER,
                    TaxIds.deduce("SK", diezDigitos, new TaxIdHints(null, TaxIdSubject.PERSON, true, "DIC")));

            //3) Persona física no contribuyente -> sin tipo (NONE), nunca desempatado por CHECK_DIGIT (DA2 / I0-02)
            TaxIdDeduction noContribuyente = TaxIds.deduce("SK", diezDigitos,
                    new TaxIdHints(null, TaxIdSubject.PERSON, false, "DIC"));
            assertDeduced(null, TaxIdDeductionSource.NONE, noContribuyente);
            assertEquals(List.of("DIC", "RC"),
                    noContribuyente.candidates().stream().map(TaxIdType::code).toList());

            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("SK", diezDigitos, subject(TaxIdSubject.PERSON)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("SK", diezDigitos, null));

            //Con documentType = "RC" -> RC (DOCUMENT_TYPE)
            assertDeduced("RC", TaxIdDeductionSource.DOCUMENT_TYPE,
                    TaxIds.deduce("SK", diezDigitos, new TaxIdHints("RC", TaxIdSubject.PERSON, false, "DIC")));
        }
    }
}
