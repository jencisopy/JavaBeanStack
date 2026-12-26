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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de la evaluación de un identificador con y sin tipo.
 *
 * @author Jorge Enciso
 */
class TaxIdAssessmentTest {

    /** CUIT sintético: base de un solo dígito repetido. */
    private static final String CUIT_BASE = "2099999998";

    private static String withDigit(String base, boolean valid) {
        for (char digit = '0'; digit <= '9'; digit++) {
            boolean matches = TaxIds.validate("AR", "CUIT", base + digit).status() == TaxIdStatus.VALID;
            if (matches == valid) {
                return base + digit;
            }
        }
        throw new IllegalStateException(base);
    }

    @Test
    void informedTypeRules() {
        TaxIdAssessment result = TaxIdAssessment.of("AR", " CUIL ", withDigit(CUIT_BASE, false), null);
        assertEquals("CUIL", result.typeCode());
        assertFalse(result.deduced());
        assertTrue(result.isInvalid());
        assertEquals(TaxIdCause.CHECK_DIGIT, result.result().cause());
    }

    @Test
    void typeWithoutRulesIsKeptAndNotEvaluated() {
        TaxIdAssessment result = TaxIdAssessment.of("AR", "OT", "abc", null);
        assertEquals("OT", result.typeCode());
        assertFalse(result.isInvalid());
        assertEquals(TaxIdCause.TYPE_UNKNOWN, result.result().cause());
    }

    @Test
    void missingTypeIsDeduced() {
        TaxIdAssessment result = TaxIdAssessment.of("AR", null, withDigit(CUIT_BASE, true),
                new TaxIdHints(null, TaxIdSubject.PERSON, true, "CUIT"));
        assertEquals("CUIT", result.typeCode());
        assertTrue(result.deduced());
        assertFalse(result.isInvalid());
    }

    @Test
    void severalCandidatesValidateWhatTheyShare() {
        TaxIdAssessment valid = TaxIdAssessment.of("AR", "", withDigit(CUIT_BASE, true), null);
        assertNull(valid.typeCode());
        assertEquals(TaxIdStatus.VALID, valid.result().status());
        TaxIdAssessment invalid = TaxIdAssessment.of("AR", "", withDigit(CUIT_BASE, false), null);
        assertNull(invalid.typeCode());
        assertTrue(invalid.isInvalid());
        assertEquals(TaxIdCause.CHECK_DIGIT, invalid.result().cause());
    }

    @Test
    void withoutCandidatesOnlyCharactersAreRejected() {
        assertFalse(TaxIdAssessment.of("AR", null, "99999999", null).isInvalid());
        TaxIdAssessment letters = TaxIdAssessment.of("AR", null, "ABC123", null);
        assertTrue(letters.isInvalid());
        assertEquals(TaxIdCause.CHARSET, letters.result().cause());
    }

    @Test
    void changedNumberWithoutTypeIsCheckedAgainstThePreviousOne() {
        TaxIdAssessment stored = TaxIdAssessment.of("BR", null, "99999999000100", null);
        assertEquals("CNPJ", stored.typeCode());
        TaxIdAssessment short13 = TaxIdAssessment.of("BR", null, "9999999900010", null);
        assertFalse(short13.isInvalid(), "un alta sin tipo no se rechaza");
        TaxIdAssessment changed = short13.orPreviousType(stored);
        assertTrue(changed.isInvalid());
        assertNull(changed.typeCode(), "la sigla anterior no se graba");
        assertEquals("CNPJ", changed.result().type().code());
        assertEquals("9999999900010", changed.value());
        //El tipo que regía también puede ser el guardado, aunque se haya vaciado
        assertTrue(short13.orPreviousType(TaxIdAssessment.of("BR", "CNPJ", "1", null)).isInvalid());
    }

    @Test
    void changedNumberMustFitOneOfThePreviousTypes() {
        //CUIT o CUIL: el anterior no deducía uno solo, tenga o no correcto el verificador
        for (boolean valid : new boolean[]{true, false}) {
            TaxIdAssessment stored = TaxIdAssessment.of("AR", null, withDigit(CUIT_BASE, valid), null);
            assertNull(stored.typeCode());
            TaxIdAssessment shorter = TaxIdAssessment.of("AR", null, CUIT_BASE, null);
            assertFalse(shorter.isInvalid());
            TaxIdAssessment changed = shorter.orPreviousType(stored);
            assertTrue(changed.isInvalid());
            assertNull(changed.typeCode());
            assertEquals("CUIT", changed.result().type().code());
            TaxIdAssessment other = TaxIdAssessment.of("AR", null, withDigit("2099999997", true), null);
            assertSame(other, other.orPreviousType(stored), "válido para alguno");
        }
        //Un solo tipo posible sin deducir no alcanza: puede ser un documento que no es fiscal
        TaxIdAssessment undetermined = TaxIdAssessment.of("US", null, "123456789", null);
        assertNull(undetermined.typeCode());
        TaxIdAssessment shorter = TaxIdAssessment.of("US", null, "12345678", null);
        assertSame(shorter, shorter.orPreviousType(undetermined));
    }

    @Test
    void previousTypeDoesNotApply() {
        TaxIdAssessment short13 = TaxIdAssessment.of("BR", null, "9999999900010", null);
        assertSame(short13, short13.orPreviousType(null));
        assertSame(short13, short13.orPreviousType(TaxIdAssessment.of("BR", null, "123", null)), "tampoco tenía tipo");
        assertSame(short13, short13.orPreviousType(TaxIdAssessment.of("BR", "CNPJ", " 9999999900010 ", null)), "no cambió");
        assertSame(short13, short13.orPreviousType(TaxIdAssessment.of("BR", "OT", "1", null)), "no se evalúa");
        TaxIdAssessment other = TaxIdAssessment.of("BR", "OT", "9999999900010", null);
        assertSame(other, other.orPreviousType(TaxIdAssessment.of("BR", "CNPJ", "1", null)), "rige el elegido");
        TaxIdAssessment empty = TaxIdAssessment.of("BR", null, " ", null);
        assertSame(empty, empty.orPreviousType(TaxIdAssessment.of("BR", "CNPJ", "1", null)));
        //RUT de Uruguay y de Chile son siglas iguales de países distintos
        TaxIdAssessment chile = TaxIdAssessment.of("CL", null, "9999999999999", null);
        assertNull(chile.typeCode());
        assertSame(chile, chile.orPreviousType(TaxIdAssessment.of("UY", "RUT", "219999990011", null)));
    }

    @Test
    void typeIsMissingWhenTheChangeLeavesNone() {
        String cuit = withDigit("3099999999", true);
        TaxIdAssessment argentina = TaxIdAssessment.of("AR", "CUIT", cuit, null);
        for (String country : new String[]{"CL", "UY"}) {
            assertTrue(TaxIdAssessment.of(country, null, cuit, null).isTypeMissingAfter(argentina), country);
            assertFalse(TaxIdAssessment.of(country, "OT", cuit, null).isTypeMissingAfter(argentina), "elegido");
        }
        TaxIdAssessment short13 = TaxIdAssessment.of("BR", null, "9999999900010", null);
        for (String type : new String[]{"CNPJ", "OT"}) {
            assertTrue(short13.isTypeMissingAfter(TaxIdAssessment.of("BR", type, "9999999900010", null)), type);
        }
        assertTrue(short13.isTypeMissingAfter(TaxIdAssessment.of("AQ", null, "9999999900010", null)), "sin reglas");
        assertTrue(short13.isTypeMissingAfter(TaxIdAssessment.of("BR", "OT", "1", null)), "cambian los dos");
    }

    @Test
    void typeIsNotMissing() {
        String cuit = withDigit("3099999999", true);
        TaxIdAssessment short13 = TaxIdAssessment.of("BR", null, "9999999900010", null);
        assertFalse(short13.isTypeMissingAfter(null), "un alta");
        assertFalse(short13.isTypeMissingAfter(short13), "ya estaba así");
        assertFalse(short13.isTypeMissingAfter(TaxIdAssessment.of("BR", null, "123", null)), "tampoco tenía tipo");
        assertFalse(short13.isTypeMissingAfter(TaxIdAssessment.of("BR", "CNPJ", "99999999000100", null)),
                "se rechaza contra el que regía");
        TaxIdAssessment cnpj = TaxIdAssessment.of("BR", "CNPJ", "99999999000100", null);
        assertFalse(TaxIdAssessment.of("BR", null, "99999999000100", null).isTypeMissingAfter(cnpj), "se deduce");
        assertFalse(TaxIdAssessment.of("BR", null, " ", null).isTypeMissingAfter(cnpj), "sin número");
        TaxIdAssessment argentina = TaxIdAssessment.of("AR", "CUIT", cuit, null);
        assertFalse(TaxIdAssessment.of("AQ", null, cuit, null).isTypeMissingAfter(argentina), "país sin reglas");
        String person = withDigit("2099999998", true);
        assertFalse(TaxIdAssessment.of("AR", null, person, null)
                .isTypeMissingAfter(TaxIdAssessment.of("AR", "CUIT", person, null)), "sirve para CUIT y CUIL");
    }

    @Test
    void emptyValueOrUnsupportedCountryIsNeverInvalid() {
        assertEquals(TaxIdCause.EMPTY, TaxIdAssessment.of("AR", null, " ", null).result().cause());
        assertEquals(TaxIdStatus.UNSUPPORTED, TaxIdAssessment.of("AQ", null, "x", null).result().status());
        assertEquals(TaxIdStatus.UNSUPPORTED, TaxIdAssessment.of(null, null, "x", null).result().status());
    }

    @Test
    void checkDigitWarningIsNotInvalid() {
        int warnings = 0;
        for (char digit = '0'; digit <= '9'; digit++) {
            TaxIdAssessment result = TaxIdAssessment.of("UY", "RUT", "21999999001" + digit, null);
            assertFalse(result.isInvalid());
            warnings += result.isCheckDigitWarning() ? 1 : 0;
        }
        assertTrue(warnings >= 9, "advertencias: " + warnings);
    }

    @Test
    void informingTheDeducedTypeIsNotAChange() {
        String value = withDigit(CUIT_BASE, false);
        TaxIdHints company = new TaxIdHints(null, TaxIdSubject.ENTITY, null, null);
        TaxIdAssessment stored = TaxIdAssessment.of("AR", null, value + " ", company);
        assertTrue(stored.deduced());
        assertTrue(TaxIdAssessment.of("ARG", "CUIT", value, company).isSameAs(stored));
        assertFalse(TaxIdAssessment.of("AR", "CUIL", value, company).isSameAs(stored));
        assertFalse(TaxIdAssessment.of("BR", "CUIT", value, company).isSameAs(stored));
        assertFalse(TaxIdAssessment.of("AR", "CUIT", withDigit(CUIT_BASE, true), company).isSameAs(stored));
        assertFalse(stored.isSameAs(null));
    }

    @Test
    void sameNumberIgnoresPunctuationOfTheType() {
        String plain = withDigit(CUIT_BASE, true);
        String masked = plain.substring(0, 2) + "-" + plain.substring(2, 10) + "-" + plain.substring(10);
        assertTrue(TaxIdAssessment.sameNumber("AR", "CUIT", masked, plain));
        assertTrue(TaxIdAssessment.sameNumber("AR", null, masked, plain));
        assertFalse(TaxIdAssessment.sameNumber("AR", "OT", masked, plain));
        assertTrue(TaxIdAssessment.sameNumber("AQ", null, " ab1 ", "AB1"));
    }

    @Test
    void paraguayanRucAndIdCardDiffer() {
        assertFalse(TaxIdAssessment.sameNumber("PY", "RUC", "9999999-1", "9999999"));
        assertFalse(TaxIdAssessment.sameNumber("PY", null, "9999999-1", "99999991"));
    }
}
