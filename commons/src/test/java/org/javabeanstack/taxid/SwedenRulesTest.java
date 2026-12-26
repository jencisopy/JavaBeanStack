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
 * {@code VAT}, {@code ORGNR} y {@code PNR} de Suecia ({@code SE}). Usa el
 * ejemplo oficial de BMF-AT ({@code 556188840401}) y valores sintéticos
 * ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class SwedenRulesTest {

    private static final String OFFICIAL_VAT = "556188840401";
    private static final String OFFICIAL_BASE_ORGNR = "5561888404";
    private static final String SYNTHETIC_PNR = "0101011234";

    private static int expectedC10(String base9) {
        int total = 0;
        for (int i = 0; i < 9; i++) {
            int d = base9.charAt(i) - '0';
            total += i % 2 == 0 ? d / 5 + (d * 2) % 10 : d;
        }
        return (10 - total % 10) % 10;
    }

    @Test
    @DisplayName("Tipos y orden de Suecia: VAT, ORGNR y PNR (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("SE");
        assertEquals(List.of("VAT", "ORGNR", "PNR"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertEquals(TaxIdSubject.ENTITY, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertEquals(TaxIdSubject.PERSON, types.get(2).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(2).level());
        for (TaxIdType type : types) {
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("VAT: ejemplo oficial BMF-AT (C10 módulo 10 y [C11 C12] en 01..94), estructura permisiva y advertencia (CA3-02)")
    public void vat() {
        TaxIdResult sinPrefijo = TaxIds.validate("SE", "VAT", OFFICIAL_VAT);
        assertChecked("SE", "VAT", OFFICIAL_VAT);
        for (String variante : List.of("SE556188840401", "SE 556188-8404 01", "se-5561.8884/0401")) {
            TaxIdResult conPrefijo = TaxIds.validate("SE", "VAT", variante);
            assertEquals(OFFICIAL_VAT, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("SE", "VAT", variante, OFFICIAL_VAT));
            assertTrue(TaxIdAssessment.sameNumber("SE", null, variante, OFFICIAL_VAT));
        }

        //Sufijos [C11 C12] válidos dentro de 01..94
        assertChecked("SE", "VAT", "556188840402");
        assertChecked("SE", "VAT", "556188840494");

        //C10 alterado o [C11 C12] fuera de 01..94 (00, 95..99): estructura permisiva (D11), solo advierte (RF3)
        for (String conAdvertencia : List.of(
                "556188840501",
                "SE 556188840501",
                "556188840400",
                "556188840495",
                "556188840499")) {
            assertWarning("SE", "VAT", conAdvertencia);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("SE", "VAT", conAdvertencia, null);
            assertFalse(evaluacion.isInvalid(), conAdvertencia);
            assertTrue(evaluacion.isCheckDigitWarning(), conAdvertencia);
        }

        Random random = new Random(46L);
        for (int i = 0; i < 1200; i++) {
            String base9 = random(random, DIGITS, 9);
            int c10 = expectedC10(base9);
            int unit = random.nextInt(100);
            String suffix = String.format("%02d", unit);
            for (int d = 0; d < 10; d++) {
                String candidate = base9 + d + suffix;
                if (d == c10 && unit >= 1 && unit <= 94) {
                    assertChecked("SE", "VAT", candidate);
                } else {
                    assertWarning("SE", "VAT", candidate);
                }
            }
        }
    }

    @Test
    @DisplayName("ORGNR y PNR: 10 dígitos en estructura; PNR admite y quita '-' y '+'")
    public void orgnrYPnr() {
        assertStructure("SE", "ORGNR", OFFICIAL_BASE_ORGNR);
        assertStructure("SE", "ORGNR", "556188-8404");
        assertEquals(OFFICIAL_BASE_ORGNR, TaxIds.canonical("SE", "ORGNR", " 556188-8404 "));
        assertRejected(TaxIdCause.CHARSET, "SE", "ORGNR", "556188+8404");
        assertRejected(TaxIdCause.CHARSET, "SE", "ORGNR", "SE" + OFFICIAL_BASE_ORGNR);

        for (String variante : List.of(SYNTHETIC_PNR, "010101-1234", "010101+1234", " 010101 + 1234 ")) {
            assertStructure("SE", "PNR", variante);
            assertEquals(SYNTHETIC_PNR, TaxIds.canonical("SE", "PNR", variante), variante);
        }
        assertRejected(TaxIdCause.CHARSET, "SE", "PNR", "SE" + SYNTHETIC_PNR);
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH en VAT, ORGNR y PNR (CA3-03)")
    public void rechazos() {
        //VAT
        assertEquals("SE12345", TaxIds.canonical("SE", "VAT", "SE 12345"));
        assertRejected(TaxIdCause.CHARSET, "SE", "VAT", "SE 12345");
        assertRejected(TaxIdCause.CHARSET, "SE", "VAT", "55618884040A");
        assertRejected(TaxIdCause.CHARSET, "SE", "VAT", "55618884040\uff11");
        assertRejected(TaxIdCause.LENGTH, "SE", "VAT", "55618884040");
        assertRejected(TaxIdCause.LENGTH, "SE", "VAT", "5561888404010");

        //ORGNR
        assertRejected(TaxIdCause.CHARSET, "SE", "ORGNR", "556188840A");
        assertRejected(TaxIdCause.CHARSET, "SE", "ORGNR", "556188840\uff14");
        assertRejected(TaxIdCause.LENGTH, "SE", "ORGNR", "556188840");
        assertRejected(TaxIdCause.LENGTH, "SE", "ORGNR", "55618884040");

        //PNR
        assertRejected(TaxIdCause.CHARSET, "SE", "PNR", "010101123A");
        assertRejected(TaxIdCause.CHARSET, "SE", "PNR", "010101123\uff14");
        assertRejected(TaxIdCause.LENGTH, "SE", "PNR", "010101-123");
        assertRejected(TaxIdCause.LENGTH, "SE", "PNR", "010101+12345");
    }

    @Test
    @DisplayName("Deducción en Suecia: VAT por formato, '+' exclusivo de PNR y desempate ORGNR/PNR por sujeto")
    public void deduccion() {
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SE", "SE 556188-8404 01", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SWE", OFFICIAL_VAT, null));
        assertDeduced("PNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SE", "010101+1234", null));

        //10 dígitos sin '+': desempata por clase de sujeto (ENTITY -> ORGNR, PERSON -> PNR)
        assertDeduced("ORGNR", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SE", "556188-8404", subject(TaxIdSubject.ENTITY)));
        assertDeduced("PNR", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SE", "010101-1234", subject(TaxIdSubject.PERSON)));
        assertDeduced("PNR", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("SE", "010101-1234", document("PNR", null)));

        TaxIdDeduction sinSujeto = TaxIds.deduce("SE", "556188-8404", null);
        assertDeduced(null, TaxIdDeductionSource.NONE, sinSujeto);
        assertEquals(List.of("ORGNR", "PNR"),
                sinSujeto.candidates().stream().map(TaxIdType::code).toList());
    }
}
