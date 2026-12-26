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
 * {@code PVN} y {@code PK} de Letonia ({@code LV}). Usa únicamente valores
 * sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class LatviaRulesTest {

    private static final String SYNTHETIC_PVN = "40001234567";

    @Test
    @DisplayName("Tipos y orden de Letonia: PVN y PK (CA4-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("LV");
        assertEquals(List.of("PVN", "PK"), types.stream().map(TaxIdType::code).toList());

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
    @DisplayName("PVN (prefijo LV opcional) y PK (11 dígitos con guion opcional)")
    public void pvnYPk() {
        TaxIdResult sinPrefijo = TaxIds.validate("LV", "PVN", SYNTHETIC_PVN);
        assertStructure("LV", "PVN", SYNTHETIC_PVN);

        for (String variante : List.of("LV40001234567", "LV 4000 1234 567", "lv-4000.1234/567")) {
            TaxIdResult conPrefijo = TaxIds.validate("LV", "PVN", variante);
            assertEquals(SYNTHETIC_PVN, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("LV", "PVN", variante, SYNTHETIC_PVN));
            assertTrue(TaxIdAssessment.sameNumber("LV", null, variante, SYNTHETIC_PVN));
        }

        //PK: 11 dígitos con o sin guion entre el 6.º y el 7.º dígito (CE, OCDE)
        assertStructure("LV", "PK", "010101-12345");
        assertEquals("01010112345", TaxIds.canonical("LV", "PK", " 010101-12345 "));
        assertStructure("LV", "PK", "320000-12345");
        assertEquals("32000012345", TaxIds.canonical("LV", "PK", "320000-12345"));
        assertRejected(TaxIdCause.CHARSET, "LV", "PK", "LV01010112345");
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH en PVN y PK (CA4-03)")
    public void rechazos() {
        //PVN
        assertEquals("LV12345", TaxIds.canonical("LV", "PVN", "LV 12345"));
        assertRejected(TaxIdCause.CHARSET, "LV", "PVN", "LV 12345");
        assertRejected(TaxIdCause.CHARSET, "LV", "PVN", "4000123456A");
        assertRejected(TaxIdCause.CHARSET, "LV", "PVN", "4000123456\uff17");
        assertRejected(TaxIdCause.LENGTH, "LV", "PVN", "4000123456");
        assertRejected(TaxIdCause.LENGTH, "LV", "PVN", "400012345678");

        //PK
        assertRejected(TaxIdCause.CHARSET, "LV", "PK", "010101-1234A");
        assertRejected(TaxIdCause.CHARSET, "LV", "PK", "0101011234\uff15");
        assertRejected(TaxIdCause.LENGTH, "LV", "PK", "010101-1234");
        assertRejected(TaxIdCause.LENGTH, "LV", "PK", "010101-123456");
    }

    @Test
    @DisplayName("Deducción en Letonia para 11 dígitos con y sin prefijo")
    public void deduccion() {
        //Con prefijo LV -> PVN (FORMAT)
        assertDeduced("PVN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("LV", "LV40001234567", new TaxIdHints(null, TaxIdSubject.PERSON, false, "PVN")));
        assertDeduced("PVN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LVA", "LV 010101-12345", null));

        //11 dígitos sin prefijo: comparten formato PVN (ANY) y PK (PERSON)
        for (String onceDigitos : List.of(SYNTHETIC_PVN, "010101-12345")) {
            //1) Persona jurídica -> PVN (SUBJECT)
            assertDeduced("PVN", TaxIdDeductionSource.SUBJECT,
                    TaxIds.deduce("LV", onceDigitos, subject(TaxIdSubject.ENTITY)));

            //2) Persona física contribuyente (pais.taxid_label = "PVN") -> PVN (TAXPAYER)
            assertDeduced("PVN", TaxIdDeductionSource.TAXPAYER,
                    TaxIds.deduce("LV", onceDigitos, new TaxIdHints(null, TaxIdSubject.PERSON, true, "PVN")));

            //3) Persona física no contribuyente -> sin tipo (NONE)
            TaxIdDeduction noContribuyente = TaxIds.deduce("LV", onceDigitos,
                    new TaxIdHints(null, TaxIdSubject.PERSON, false, "PVN"));
            assertDeduced(null, TaxIdDeductionSource.NONE, noContribuyente);
            assertEquals(List.of("PVN", "PK"),
                    noContribuyente.candidates().stream().map(TaxIdType::code).toList());

            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("LV", onceDigitos, subject(TaxIdSubject.PERSON)));
            assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("LV", onceDigitos, null));

            //Con documentType = "PK" -> PK (DOCUMENT_TYPE)
            assertDeduced("PK", TaxIdDeductionSource.DOCUMENT_TYPE,
                    TaxIds.deduce("LV", onceDigitos, new TaxIdHints("PK", TaxIdSubject.PERSON, false, "PVN")));
        }
    }
}
