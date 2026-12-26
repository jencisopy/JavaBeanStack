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
 * {@code DIC} y {@code RC} de la República Checa ({@code CZ}). Usa únicamente
 * números sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class CzechiaRulesTest {

    private static final String SYNTHETIC_DIC8 = "12345678";
    private static final String SYNTHETIC_9 = "123456789";
    private static final String SYNTHETIC_10 = "1234567890";

    @Test
    @DisplayName("Tipos y orden de República Checa: DIC y RC (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("CZ");
        assertEquals(List.of("DIC", "RC"), types.stream().map(TaxIdType::code).toList());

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
    @DisplayName("DIC (8 a 10 dígitos con prefijo CZ opcional) y RC (9 o 10 dígitos con barra '/' opcional)")
    public void dicYRc() {
        for (String base : List.of(SYNTHETIC_DIC8, SYNTHETIC_9, SYNTHETIC_10)) {
            TaxIdResult sinPrefijo = TaxIds.validate("CZ", "DIC", base);
            assertStructure("CZ", "DIC", base);
            for (String variante : List.of("CZ" + base, "CZ " + base, "cz-" + base)) {
                TaxIdResult conPrefijo = TaxIds.validate("CZ", "DIC", variante);
                assertEquals(base, conPrefijo.canonical(), variante);
                assertEquals(sinPrefijo, conPrefijo, variante);
                assertTrue(TaxIdAssessment.sameNumber("CZ", "DIC", variante, base));
                assertTrue(TaxIdAssessment.sameNumber("CZ", null, variante, base));
            }
        }

        assertStructure("CZ", "RC", "123456/789");
        assertEquals(SYNTHETIC_9, TaxIds.canonical("CZ", "RC", " 123456/789 "));
        assertStructure("CZ", "RC", "123456/7890");
        assertEquals(SYNTHETIC_10, TaxIds.canonical("CZ", "RC", " 123456/7890 "));
        assertRejected(TaxIdCause.CHARSET, "CZ", "RC", "CZ" + SYNTHETIC_10);
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH en DIC y RC (CA3-03)")
    public void rechazos() {
        //DIC
        assertEquals("CZ12345", TaxIds.canonical("CZ", "DIC", "CZ 12345"));
        assertRejected(TaxIdCause.CHARSET, "CZ", "DIC", "CZ 12345");
        assertRejected(TaxIdCause.CHARSET, "CZ", "DIC", "1234567A");
        assertRejected(TaxIdCause.CHARSET, "CZ", "DIC", "123456789\uff10");
        assertRejected(TaxIdCause.LENGTH, "CZ", "DIC", "1234567");
        assertRejected(TaxIdCause.LENGTH, "CZ", "DIC", "12345678901");

        //RC
        assertRejected(TaxIdCause.CHARSET, "CZ", "RC", "123456/78A");
        assertRejected(TaxIdCause.CHARSET, "CZ", "RC", "123456789\uff10");
        assertRejected(TaxIdCause.LENGTH, "CZ", "RC", "12345678");
        assertRejected(TaxIdCause.LENGTH, "CZ", "RC", "12345678901");
    }

    @Test
    @DisplayName("Deducción en República Checa para 10 dígitos sin prefijo según sujeto y condición fiscal (CA3-05)")
    public void deduccion() {
        //Con prefijo CZ o con 8 dígitos: formato exclusivo de DIC
        assertDeduced("DIC", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("CZ", "CZ1234567890", new TaxIdHints(null, TaxIdSubject.PERSON, false, "DIC")));
        assertDeduced("DIC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("CZE", SYNTHETIC_DIC8, null));

        //9 y 10 dígitos sin prefijo: comparten formato DIC y RC (CA3-05)
        for (String compartido : List.of(SYNTHETIC_10, "123456/7890", SYNTHETIC_9)) {
            //1) Persona jurídica -> DIC (SUBJECT)
            assertDeduced("DIC", TaxIdDeductionSource.SUBJECT,
                    TaxIds.deduce("CZ", compartido, subject(TaxIdSubject.ENTITY)));
            assertDeduced("DIC", TaxIdDeductionSource.SUBJECT,
                    TaxIds.deduce("CZ", compartido, new TaxIdHints(null, TaxIdSubject.ENTITY, false, "DIC")));

            //2) Persona física contribuyente (pais.taxid_label = "DIC") -> DIC (TAXPAYER)
            assertDeduced("DIC", TaxIdDeductionSource.TAXPAYER,
                    TaxIds.deduce("CZ", compartido, new TaxIdHints(null, TaxIdSubject.PERSON, true, "DIC")));

            //3) Persona física no contribuyente -> sin tipo (NONE), candidatos [DIC, RC]
            TaxIdDeduction noContribuyente = TaxIds.deduce("CZ", compartido,
                    new TaxIdHints(null, TaxIdSubject.PERSON, false, "DIC"));
            assertDeduced(null, TaxIdDeductionSource.NONE, noContribuyente);
            assertEquals(List.of("DIC", "RC"),
                    noContribuyente.candidates().stream().map(TaxIdType::code).toList());

            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CZ", compartido, subject(TaxIdSubject.PERSON)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CZ", compartido, null));

            //Si ya trae documentType coincidente, desempata por DOCUMENT_TYPE
            assertDeduced("RC", TaxIdDeductionSource.DOCUMENT_TYPE,
                    TaxIds.deduce("CZ", compartido, new TaxIdHints("RC", TaxIdSubject.PERSON, false, "DIC")));
        }
    }
}
