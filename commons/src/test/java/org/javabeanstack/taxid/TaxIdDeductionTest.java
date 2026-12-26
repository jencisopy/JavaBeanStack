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
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Deducción del tipo en Paraguay, Brasil y Argentina, y caminos comunes del motor
 * con reglas de prueba. Los demás países prueban la suya en su propio test.
 *
 * @author Jorge Enciso
 */
public class TaxIdDeductionTest {

    private static final String CUIT_20 = "20-00000001-9";
    private static final String CUIT_30 = "30-00000001-5";

    private static TaxIdHints hints(String documentType, TaxIdSubject subject, Boolean taxpayer, String label) {
        return new TaxIdHints(documentType, subject, taxpayer, label);
    }

    private static void assertDeduced(String type, TaxIdDeductionSource source, TaxIdDeduction result) {
        assertEquals(type, result.type() == null ? null : result.type().code());
        assertEquals(source, result.source());
    }

    @Test
    @DisplayName("Paraguay: por formato, aunque el verificador no coincida")
    public void paraguay() {
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PY", "50000001-8", null));
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PY", "50000001-7", null));
        assertDeduced("CED", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PRY", "1234567", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PY", "50.000.001", null));
    }

    @Test
    @DisplayName("Brasil: por formato")
    public void brasil() {
        assertDeduced("CNPJ", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BR", "12.ABC.345/01DE-35", null));
        assertDeduced("CNPJ", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BR", "12.ABC.345/01DE-35",
                hints("CNPJ", TaxIdSubject.PERSON, null, null)));
        assertDeduced("CPF", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BR", "11144477735", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("BR", "123", null));
    }

    @Test
    @DisplayName("Argentina: documento, persona jurídica o prefijo, contribuyente; si no, sin tipo")
    public void argentina() {
        TaxIdDeduction none = TaxIds.deduce("AR", CUIT_20, null);
        assertDeduced(null, TaxIdDeductionSource.NONE, none);
        assertEquals(List.of("CUIT", "CUIL"), none.candidates().stream().map(TaxIdType::code).toList());
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("AR", CUIT_20, hints("DNI", TaxIdSubject.PERSON, false, "CUIT")));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("AR", CUIT_20, hints(null, TaxIdSubject.ANY, true, null)));

        assertDeduced("CUIL", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("AR", CUIT_20, hints("CUIL ", TaxIdSubject.PERSON, true, "CUIT")));
        assertDeduced("CUIT", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("AR", CUIT_20, hints(null, TaxIdSubject.ENTITY, false, null)));
        assertDeduced("CUIT", TaxIdDeductionSource.SUBJECT, TaxIds.deduce("AR", CUIT_30, null));
        assertDeduced("CUIT", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("AR", "33-00000001-0", hints(null, TaxIdSubject.PERSON, false, null)));
        assertDeduced("CUIT", TaxIdDeductionSource.TAXPAYER,
                TaxIds.deduce("AR", CUIT_20, hints(null, TaxIdSubject.PERSON, true, "CUIT")));
    }

    @Test
    @DisplayName("Sin valor o sin reglas del país: sin tipo ni candidatos")
    public void sinDatos() {
        for (TaxIdDeduction result : List.of(TaxIds.deduce("BR", null, null), TaxIds.deduce("BR", " ", null),
                TaxIds.deduce("DE", "123", null), TaxIds.deduce(null, "123", null))) {
            assertDeduced(null, TaxIdDeductionSource.NONE, result);
            assertTrue(result.candidates().isEmpty());
        }
    }

    /** Regla de prueba: dos dígitos, donde el segundo repite al primero o es cero. */
    private static final class TestRule extends TaxIdRule {

        private final boolean repeats;
        private final boolean conclusive;

        TestRule(String code, boolean repeats, boolean blocking, boolean conclusive) {
            this(code, TaxIdSubject.ANY, repeats, blocking, conclusive);
        }

        TestRule(String code, TaxIdSubject subject, boolean repeats, boolean blocking, boolean conclusive) {
            super(new TaxIdType("XX", code, code, subject, "", "",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, blocking, "test"));
            this.repeats = repeats;
            this.conclusive = conclusive;
        }

        @Override
        String normalize(String value) {
            return value.trim();
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            return canonical.matches("[0-9]{2}") ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            return canonical.charAt(1) == (repeats ? canonical.charAt(0) : '0');
        }

        @Override
        boolean isConclusive(String value) {
            return conclusive;
        }
    }

    @Test
    @DisplayName("Un verificador no bloqueante que no coincide solo advierte")
    public void verificadorNoBloqueante() {
        TaxIdResult result = new TestRule("A", true, false, true).validate("12");
        assertEquals(TaxIdStatus.VALID, result.status());
        assertEquals(TaxIdLevel.STRUCTURE, result.level());
        assertEquals(TaxIdCause.CHECK_DIGIT, result.cause());
        assertEquals(TaxIdStatus.INVALID, new TestRule("A", true, true, true).validate("12").status());
    }

    @Test
    @DisplayName("Con formato compartido decide el verificador si coincide en un solo tipo")
    public void porVerificador() {
        CountryRules rules = new CountryRules("XX",
                new TestRule("A", true, true, true), new TestRule("B", false, true, true));
        assertDeduced("A", TaxIdDeductionSource.CHECK_DIGIT, rules.deduce("11", null));
        assertDeduced("B", TaxIdDeductionSource.CHECK_DIGIT, rules.deduce("10", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, rules.deduce("00", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, rules.deduce("12", null));
    }

    @Test
    @DisplayName("Un formato no concluyente queda sin tipo y con su candidato")
    public void noConcluyente() {
        CountryRules rules = new CountryRules("XX", new TestRule("A", true, true, false));
        TaxIdDeduction result = rules.deduce("11", hints(null, TaxIdSubject.PERSON, true, "A"));
        assertDeduced(null, TaxIdDeductionSource.NONE, result);
        assertEquals(1, result.candidates().size());
        assertDeduced("A", TaxIdDeductionSource.SUBJECT,
                rules.deduce("11", hints(null, TaxIdSubject.ENTITY, null, null)));
        assertDeduced("A", TaxIdDeductionSource.DOCUMENT_TYPE,
                rules.deduce("11", hints("A", TaxIdSubject.ENTITY, null, null)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                rules.deduce("11", hints("A", null, true, "A")));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                rules.deduce("11", hints("A", TaxIdSubject.PERSON, true, "A")));
    }

    @Test
    @DisplayName("Un formato no concluyente de un tipo de persona física solo se deduce en persona física (DA1)")
    public void noConcluyenteDePersona() {
        CountryRules rules = new CountryRules("XX",
                new TestRule("A", TaxIdSubject.PERSON, true, true, false));
        assertDeduced("A", TaxIdDeductionSource.SUBJECT,
                rules.deduce("11", hints(null, TaxIdSubject.PERSON, null, null)));
        assertDeduced("A", TaxIdDeductionSource.DOCUMENT_TYPE,
                rules.deduce("11", hints("A", TaxIdSubject.PERSON, null, null)));
        for (TaxIdSubject subject : new TaxIdSubject[]{TaxIdSubject.ENTITY, TaxIdSubject.ANY, null}) {
            TaxIdDeduction result = rules.deduce("11", hints("A", subject, true, "A"));
            assertDeduced(null, TaxIdDeductionSource.NONE, result);
            assertEquals(1, result.candidates().size());
        }
    }
}
