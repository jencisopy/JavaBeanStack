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
 * {@code TVA} y {@code NN} de Bélgica ({@code BE}). Usa el ejemplo oficial de
 * BMF-AT ({@code 0776091951}) y valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class BelgiumRulesTest {

    private static final String OFFICIAL_TVA = "0776091951";
    private static final String SYNTHETIC_NN = "00000000000";

    private static String buildTva(String base8) {
        int check = 97 - Integer.parseInt(base8) % 97;
        return base8 + String.format("%02d", check);
    }

    @Test
    @DisplayName("Tipos y orden de Bélgica: TVA y NN (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("BE");
        assertEquals(List.of("TVA", "NN"), types.stream().map(TaxIdType::code).toList());

        TaxIdType tva = types.get(0);
        assertEquals(TaxIdSubject.ANY, tva.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, tva.level());
        assertFalse(tva.checkDigitBlocking());
        assertEquals("", tva.mask());
        assertEquals("2026-12-25", tva.ruleVersion());
        assertFalse(tva.label().isBlank());
        assertFalse(tva.hint().isBlank());

        TaxIdType nn = types.get(1);
        assertEquals(TaxIdSubject.PERSON, nn.subject());
        assertEquals(TaxIdLevel.STRUCTURE, nn.level());
        assertFalse(nn.checkDigitBlocking());
        assertEquals("", nn.mask());
        assertEquals("2026-12-25", nn.ruleVersion());
        assertFalse(nn.label().isBlank());
        assertFalse(nn.hint().isBlank());
    }

    @Test
    @DisplayName("TVA: ejemplo oficial BMF-AT, primer dígito 0 o 1 y advertencia en verificador alterado (CA2-02)")
    public void tva() {
        TaxIdResult sinPrefijo = TaxIds.validate("BE", "TVA", OFFICIAL_TVA);
        assertChecked("BE", "TVA", OFFICIAL_TVA);
        for (String variante : List.of("BE0776091951", "BE 0776.091.951", "be-0776/091/951")) {
            TaxIdResult conPrefijo = TaxIds.validate("BE", "TVA", variante);
            assertEquals(OFFICIAL_TVA, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("BE", "TVA", variante, OFFICIAL_TVA));
            assertTrue(TaxIdAssessment.sameNumber("BE", null, variante, OFFICIAL_TVA));
        }

        //Regla vigente desde 2020: primer dígito 1, y casos borde resto 0 (-> 97) y resto 96 (-> 01)
        String conUno = buildTva("17760919");
        assertChecked("BE", "TVA", conUno);
        assertChecked("BE", "TVA", "BE " + conUno);
        assertChecked("BE", "TVA", "0000009797");
        assertChecked("BE", "TVA", "0000009601");
        assertWarning("BE", "TVA", "0000009700");

        //Verificador alterado: solo advierte
        assertWarning("BE", "TVA", "0776091952");
        assertWarning("BE", "TVA", "BE 0776091952");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("BE", "TVA", "0776091952", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        Random random = new Random(32L);
        for (int i = 0; i < 1000; i++) {
            char first = (i % 2 == 0) ? '0' : '1';
            String base8 = first + random(random, DIGITS, 7);
            int expected = 97 - Integer.parseInt(base8) % 97;
            assertChecked("BE", "TVA", base8 + String.format("%02d", expected));
            int wrong = (expected + 1) % 100;
            assertWarning("BE", "TVA", base8 + String.format("%02d", wrong));
        }
    }

    @Test
    @DisplayName("NN: 11 dígitos en estructura para personas físicas, sin prefijo BE (D10)")
    public void numeroNational() {
        assertStructure("BE", "NN", SYNTHETIC_NN);
        assertStructure("BE", "NN", "00.00.00-000.00");
        assertEquals(SYNTHETIC_NN, TaxIds.canonical("BE", "NN", "00 00 00/000.00"));
        assertRejected(TaxIdCause.CHARSET, "BE", "NN", "BE" + SYNTHETIC_NN);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en TVA y NN (CA2-03)")
    public void rechazos() {
        //TVA
        assertEquals("BE12345", TaxIds.canonical("BE", "TVA", "BE 12345"));
        assertRejected(TaxIdCause.CHARSET, "BE", "TVA", "BE 12345");
        assertRejected(TaxIdCause.CHARSET, "BE", "TVA", "077609195A");
        assertRejected(TaxIdCause.CHARSET, "BE", "TVA", "077609195\uff11");
        assertRejected(TaxIdCause.LENGTH, "BE", "TVA", "077609195");
        assertRejected(TaxIdCause.LENGTH, "BE", "TVA", "07760919510");
        for (char first = '2'; first <= '9'; first++) {
            assertRejected(TaxIdCause.STRUCTURE, "BE", "TVA", first + "776091951");
            assertRejected(TaxIdCause.STRUCTURE, "BE", "TVA", "BE " + first + "776091951");
        }

        //NN
        assertRejected(TaxIdCause.CHARSET, "BE", "NN", "0000000000A");
        assertRejected(TaxIdCause.CHARSET, "BE", "NN", "0000000000\uff10");
        assertRejected(TaxIdCause.LENGTH, "BE", "NN", "0000000000");
        assertRejected(TaxIdCause.LENGTH, "BE", "NN", "000000000000");
    }

    @Test
    @DisplayName("Deducción entre TVA y NN por formato")
    public void deduccion() {
        assertDeduced("TVA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BE", "BE 0776.091.951", null));
        assertDeduced("TVA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BEL", OFFICIAL_TVA, null));
        assertDeduced("TVA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BE", "1776091900", null));
        assertDeduced("NN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BE", SYNTHETIC_NN, null));
        assertDeduced("NN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("BE", SYNTHETIC_NN, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("BE", "2776091951", null));
    }
}
