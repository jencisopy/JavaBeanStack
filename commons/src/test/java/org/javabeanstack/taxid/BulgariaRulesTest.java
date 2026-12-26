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
 * {@code EIK} y {@code EGN} de Bulgaria ({@code BG}). Usa únicamente valores
 * sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class BulgariaRulesTest {

    private static final String SYNTHETIC_EIK_9 = "123456789";
    private static final String SYNTHETIC_10 = "1234567890";

    @Test
    @DisplayName("Tipos y orden de Bulgaria: EIK y EGN (CA4-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("BG");
        assertEquals(List.of("EIK", "EGN"), types.stream().map(TaxIdType::code).toList());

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
    @DisplayName("EIK (9 o 10 dígitos con prefijo BG opcional) y EGN (10 dígitos)")
    public void eikYEgn() {
        TaxIdResult sinPrefijo9 = TaxIds.validate("BG", "EIK", SYNTHETIC_EIK_9);
        assertStructure("BG", "EIK", SYNTHETIC_EIK_9);
        assertStructure("BG", "EIK", "012345678");
        assertStructure("BG", "EIK", SYNTHETIC_10);

        for (String variante : List.of("BG123456789", "BG 123 456 789", "bg-123.456/789")) {
            TaxIdResult conPrefijo = TaxIds.validate("BG", "EIK", variante);
            assertEquals(SYNTHETIC_EIK_9, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo9, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("BG", "EIK", variante, SYNTHETIC_EIK_9));
            assertTrue(TaxIdAssessment.sameNumber("BG", null, variante, SYNTHETIC_EIK_9));
        }
        assertEquals(SYNTHETIC_10, TaxIds.canonical("BG", "EIK", "BG 12345-67890"));
        assertTrue(TaxIdAssessment.sameNumber("BG", "EIK", "BG1234567890", SYNTHETIC_10));

        //EGN: 10 dígitos sin prefijo, estructura permisiva (D10)
        assertStructure("BG", "EGN", "0101011234");
        assertEquals("0101011234", TaxIds.canonical("BG", "EGN", " 010101-1234 "));
        assertRejected(TaxIdCause.CHARSET, "BG", "EGN", "BG0101011234");
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH en EIK y EGN (CA4-03)")
    public void rechazos() {
        //EIK
        assertEquals("BG12345", TaxIds.canonical("BG", "EIK", "BG 12345"));
        assertRejected(TaxIdCause.CHARSET, "BG", "EIK", "BG 12345");
        assertRejected(TaxIdCause.CHARSET, "BG", "EIK", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "BG", "EIK", "12345678\uff19");
        assertRejected(TaxIdCause.LENGTH, "BG", "EIK", "12345678");
        assertRejected(TaxIdCause.LENGTH, "BG", "EIK", "12345678901");

        //EGN
        assertRejected(TaxIdCause.CHARSET, "BG", "EGN", "010101123A");
        assertRejected(TaxIdCause.CHARSET, "BG", "EGN", "010101123\uff14");
        assertRejected(TaxIdCause.LENGTH, "BG", "EGN", "010101123");
        assertRejected(TaxIdCause.LENGTH, "BG", "EGN", "01010112345");
    }

    @Test
    @DisplayName("Deducción en Bulgaria: 9 dígitos, prefijo BG y desempate de 10 dígitos sin prefijo")
    public void deduccion() {
        //Con prefijo BG -> EIK (FORMAT)
        assertDeduced("EIK", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("BG", "BG1234567890", new TaxIdHints(null, TaxIdSubject.PERSON, false, "EIK")));
        assertDeduced("EIK", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BGR", "BG 123456789", null));

        //9 dígitos sin prefijo -> exclusivo de EIK (FORMAT)
        assertDeduced("EIK", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("BG", SYNTHETIC_EIK_9, subject(TaxIdSubject.PERSON)));

        //10 dígitos sin prefijo: comparten formato EIK (ANY) y EGN (PERSON)
        //1) Persona jurídica -> EIK (SUBJECT)
        assertDeduced("EIK", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("BG", SYNTHETIC_10, subject(TaxIdSubject.ENTITY)));

        //2) Persona física contribuyente (pais.taxid_label = "EIK") -> EIK (TAXPAYER)
        assertDeduced("EIK", TaxIdDeductionSource.TAXPAYER,
                TaxIds.deduce("BG", SYNTHETIC_10, new TaxIdHints(null, TaxIdSubject.PERSON, true, "EIK")));

        //3) Persona física no contribuyente -> sin tipo (NONE)
        TaxIdDeduction noContribuyente = TaxIds.deduce("BG", SYNTHETIC_10,
                new TaxIdHints(null, TaxIdSubject.PERSON, false, "EIK"));
        assertDeduced(null, TaxIdDeductionSource.NONE, noContribuyente);
        assertEquals(List.of("EIK", "EGN"),
                noContribuyente.candidates().stream().map(TaxIdType::code).toList());

        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("BG", SYNTHETIC_10, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("BG", SYNTHETIC_10, null));

        //Con documentType = "EGN" -> EGN (DOCUMENT_TYPE)
        assertDeduced("EGN", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("BG", SYNTHETIC_10, new TaxIdHints("EGN", TaxIdSubject.PERSON, false, "EIK")));
    }
}
