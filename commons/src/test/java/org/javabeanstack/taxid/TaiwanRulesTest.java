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
import java.util.Set;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * UBN de Taiwán.
 *
 * @author Jorge Enciso
 */
public class TaiwanRulesTest {

    @Test
    @DisplayName("Solo UBN de entidad con verificador no bloqueante (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("TW");
        assertEquals(List.of("UBN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("UBN"), TaxIds.getTypes("TWN").stream().map(TaxIdType::code).toList());
        TaxIdType ubn = types.get(0);
        assertEquals("TW", ubn.country());
        assertEquals(TaxIdSubject.ENTITY, ubn.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, ubn.level());
        assertFalse(ubn.checkDigitBlocking());
    }

    @Test
    @DisplayName("Los cinco ejemplos oficiales de FIA-TW validan con verificador (CA2-03)")
    public void ejemplosOficiales() {
        for (String value : List.of("04595257", "04595252", "10458575", "10458574", "10458570",
                " 0459-5257 ", "1045.85/70")) {
            assertChecked("TW", "UBN", value);
        }
        assertEquals("04595257", TaxIds.canonical("TW", "UBN", " 0459-5257 "));
        assertEquals("04595257", TaxIds.validate("TW", "UBN", "0459-5257").display());
    }

    @Test
    @DisplayName("Verificador incorrecto devuelve VALID con causa CHECK_DIGIT y nunca INVALID (CA2-04)")
    public void verificadorIncorrectoSoloAdvierte() {
        for (String value : List.of("04595253", "10458571")) {
            assertWarning("TW", "UBN", value);
            TaxIdAssessment assessment = TaxIdAssessment.of("TW", "UBN", value, null);
            assertFalse(assessment.isInvalid());
            assertTrue(assessment.isCheckDigitWarning());
        }

        // Barrido completo del último dígito sin 7 en la séptima posición (suma parcial = 33)
        Set<Integer> validWithoutSeven = Set.of(2, 7);
        for (int last = 0; last <= 9; last++) {
            String candidate = "0459525" + last;
            if (validWithoutSeven.contains(last)) {
                assertChecked("TW", "UBN", candidate);
            } else {
                assertWarning("TW", "UBN", candidate);
            }
        }

        // Barrido completo del último dígito con 7 en la séptima posición (Z1 parcial = 16, Z2 parcial = 15)
        Set<Integer> validWithSeven = Set.of(0, 4, 5, 9);
        for (int last = 0; last <= 9; last++) {
            String candidate = "1045857" + last;
            if (validWithSeven.contains(last)) {
                assertChecked("TW", "UBN", candidate);
            } else {
                assertWarning("TW", "UBN", candidate);
            }
        }
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud distinta de 8 (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "TW", "UBN", "0459525A");
        assertRejected(TaxIdCause.CHARSET, "TW", "UBN", "0459_5257");
        assertRejected(TaxIdCause.CHARSET, "TW", "UBN", "\u06604595257");
        assertRejected(TaxIdCause.CHARSET, "TW", "UBN", "\uff104595257");
        assertRejected(TaxIdCause.LENGTH, "TW", "UBN", "0459525");
        assertRejected(TaxIdCause.LENGTH, "TW", "UBN", "045952570");
        assertRejected(TaxIdCause.LENGTH, "TW", "UBN", "---");
    }

    @Test
    @DisplayName("No deduce UBN para persona física ni sin dato; sí para persona jurídica")
    public void deduccion() {
        TaxIdDeduction person = TaxIds.deduce("TW", "04595257", subject(TaxIdSubject.PERSON));
        assertDeduced(null, TaxIdDeductionSource.NONE, person);
        assertEquals(List.of("UBN"), person.candidates().stream().map(TaxIdType::code).toList());

        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("TW", "04595257", document("UBN", TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("TW", "04595257", null));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("TW", "04595257", subject(TaxIdSubject.ANY)));

        assertDeduced("UBN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("TWN", "04595257", subject(TaxIdSubject.ENTITY)));
        assertDeduced("UBN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("TW", "04595253", subject(TaxIdSubject.ENTITY)));
        assertDeduced("UBN", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("TW", "04595257", document("UBN", TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("TW", "0459525", subject(TaxIdSubject.ENTITY)));
    }
}
