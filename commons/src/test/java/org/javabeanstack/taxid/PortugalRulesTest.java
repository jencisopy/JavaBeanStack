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
 * NIF de Portugal ({@code PT}). Usa el ejemplo oficial de BMF-AT
 * ({@code 502757191}) y bases sintéticas ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class PortugalRulesTest {

    private static final String OFFICIAL_SAMPLE = "502757191";
    private static final int[] WEIGHTS = {9, 8, 7, 6, 5, 4, 3, 2};

    private static int checkDigit(String base8) {
        int r = 11 - sum(base8, WEIGHTS) % 11;
        return r >= 10 ? 0 : r;
    }

    @Test
    @DisplayName("Tipos y metadatos de Portugal: solo NIF (CA1-03)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("PT");
        assertEquals(List.of("NIF"), types.stream().map(TaxIdType::code).toList());
        TaxIdType nif = types.get(0);
        assertEquals(TaxIdSubject.ANY, nif.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, nif.level());
        assertFalse(nif.checkDigitBlocking());
        assertEquals("", nif.mask());
        assertEquals("2026-12-25", nif.ruleVersion());
        assertFalse(nif.label().isBlank());
        assertFalse(nif.hint().isBlank());
    }

    @Test
    @DisplayName("Ejemplo oficial BMF-AT con y sin prefijo, y verificador alterado solo advierte (CA1-01, CA1-04)")
    public void ejemploOficialYVerificador() {
        TaxIdResult sinPrefijo = TaxIds.validate("PT", "NIF", OFFICIAL_SAMPLE);
        assertChecked("PT", "NIF", OFFICIAL_SAMPLE);
        for (String conPrefijo : List.of("PT502757191", "PT 502757191", "pt-502.757/191")) {
            TaxIdResult resultado = TaxIds.validate("PT", "NIF", conPrefijo);
            assertEquals(OFFICIAL_SAMPLE, resultado.canonical());
            assertEquals(sinPrefijo, resultado);
            assertTrue(TaxIdAssessment.sameNumber("PT", "NIF", conPrefijo, OFFICIAL_SAMPLE));
            assertTrue(TaxIdAssessment.sameNumber("PT", null, conPrefijo, OFFICIAL_SAMPLE));
        }

        //Último dígito alterado: VALID con causa CHECK_DIGIT y advertencia en TaxIdAssessment
        assertWarning("PT", "NIF", "502757192");
        assertWarning("PT", "NIF", "PT 502757192");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("PT", "NIF", "502757192", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        //Barrido sintético independiente incluyendo restos que dan R=10 y R=11
        Random random = new Random(351L);
        int cerosPorResto0o1 = 0;
        for (int i = 0; i < 2000; i++) {
            char first = (char) ('1' + i % 9);
            String base = first + random(random, DIGITS, 7);
            int remainder = sum(base, WEIGHTS) % 11;
            if (remainder <= 1) {
                cerosPorResto0o1++;
            }
            int expected = checkDigit(base);
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("PT", "NIF", base + d);
                } else {
                    assertWarning("PT", "NIF", base + d);
                }
            }
        }
        assertTrue(cerosPorResto0o1 > 0);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE, y prefijo sin largo admitido (CA1-02, CA1-05)")
    public void rechazos() {
        assertEquals("PT12345", TaxIds.canonical("PT", "NIF", "PT 12345"));
        assertRejected(TaxIdCause.CHARSET, "PT", "NIF", "PT 12345");
        assertRejected(TaxIdCause.CHARSET, "PT", "NIF", "50275719A");
        assertRejected(TaxIdCause.CHARSET, "PT", "NIF", "50275719\uff11");

        assertRejected(TaxIdCause.LENGTH, "PT", "NIF", "50275719");
        assertRejected(TaxIdCause.LENGTH, "PT", "NIF", "5027571910");

        //Primer dígito 0: rechazado por estructura con o sin prefijo
        assertRejected(TaxIdCause.STRUCTURE, "PT", "NIF", "002757191");
        assertRejected(TaxIdCause.STRUCTURE, "PT", "NIF", "PT 002757191");
    }

    @Test
    @DisplayName("Deducción con y sin prefijo (CA1-07)")
    public void deduccion() {
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PT", "PT 502757191", null));
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PRT", OFFICIAL_SAMPLE, null));
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("PT", "502757192", subject(TaxIdSubject.PERSON)));
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("PT", OFFICIAL_SAMPLE, subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PT", "002757191", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PT", "12345", null));
    }
}
