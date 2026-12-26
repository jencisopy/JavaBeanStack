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
 * ABN y TFN de Australia.
 *
 * @author Jorge Enciso
 */
public class AustraliaRulesTest {

    /** Ejemplo oficial de ABR-AU (Format of the ABN). */
    private static final String OFFICIAL_ABN = "51824753556";
    private static final String OFFICIAL_ABN_SPACED = "51 824 753 556";
    private static final int[] ABN_WEIGHTS = {10, 1, 3, 5, 7, 9, 11, 13, 15, 17, 19};

    /** Arma un ABN sintético válido a partir de 9 dígitos base (prefijo 10..99). */
    private static String syntheticAbn(String base9) {
        int[] baseWeights = {3, 5, 7, 9, 11, 13, 15, 17, 19};
        int baseSum = sum(base9, baseWeights);
        int remainder = baseSum % 89;
        int prefixMinus10 = (89 - remainder) % 89;
        int prefix = prefixMinus10 + 10;
        String candidate = String.format("%02d%s", prefix, base9);
        int adjustedFirst = (candidate.charAt(0) - '0') - 1;
        String adjusted = adjustedFirst + candidate.substring(1);
        assertEquals(0, sum(adjusted, ABN_WEIGHTS) % 89);
        return candidate;
    }

    @Test
    @DisplayName("Devuelve ABN y TFN en el orden de la ficha y sin bloqueo por verificador (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AU");
        assertEquals(List.of("ABN", "TFN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("AUS"));
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        for (TaxIdType type : types) {
            assertEquals(TaxIdSubject.ANY, type.subject());
            assertFalse(type.checkDigitBlocking());
            assertEquals("", type.mask());
            assertEquals("2026-12-25", type.ruleVersion());
        }
    }

    @Test
    @DisplayName("ABN oficial y sintéticos validan módulo 89 y solo advierten al alterarlos (CA1-02)")
    public void verificadorAbn() {
        assertChecked("AU", "ABN", OFFICIAL_ABN);
        assertChecked("AU", "ABN", OFFICIAL_ABN_SPACED);
        assertWarning("AU", "ABN", "51824753557");
        assertWarning("AU", "ABN", "41824753556");
        // Primer dígito 0 no permite restar 1 para obtener un dígito válido (evita falso positivo -10+5+75+19=89).
        assertWarning("AU", "ABN", "05000000501");

        Random random = new Random(102L);
        for (int i = 0; i < 500; i++) {
            String abn = syntheticAbn(random(random, DIGITS, 9));
            assertChecked("AU", "ABN", abn);
            int last = abn.charAt(10) - '0';
            String altered = abn.substring(0, 10) + (last + 1) % 10;
            assertWarning("AU", "ABN", altered);
        }
    }

    @Test
    @DisplayName("Rechaza caracteres inválidos y largos fuera de rango en ABN y TFN (CA1-03)")
    public void estructura() {
        assertRejected(TaxIdCause.CHARSET, "AU", "ABN", "5182475355A");
        assertRejected(TaxIdCause.CHARSET, "AU", "ABN", "5182475355\uff16");
        assertRejected(TaxIdCause.LENGTH, "AU", "ABN", "5182475355");
        assertRejected(TaxIdCause.LENGTH, "AU", "ABN", "518247535560");

        assertStructure("AU", "TFN", "12345678");
        assertStructure("AU", "TFN", "123456789");
        assertRejected(TaxIdCause.CHARSET, "AU", "TFN", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "AU", "TFN", "123_45678");
        assertRejected(TaxIdCause.LENGTH, "AU", "TFN", "1234567");
        assertRejected(TaxIdCause.LENGTH, "AU", "TFN", "1234567890");
    }

    @Test
    @DisplayName("Quita espacios, guiones, puntos y barras en ABN y TFN (CA1-04)")
    public void separadores() {
        assertEquals(OFFICIAL_ABN, TaxIds.canonical("AU", "ABN", OFFICIAL_ABN_SPACED));
        assertEquals(OFFICIAL_ABN, TaxIds.canonical("AU", "ABN", " 51-824.753/556 "));
        assertEquals("123456789", TaxIds.canonical("AU", "TFN", "123 456 789"));
        assertStructure("AU", "TFN", "123-456-789");
    }

    @Test
    @DisplayName("Deduce ABN (11) y TFN (8 o 9) por largo (CA1-05)")
    public void deduccion() {
        assertDeduced("ABN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AU", OFFICIAL_ABN_SPACED, null));
        assertDeduced("TFN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AU", "12345678", null));
        assertDeduced("TFN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AUS", "123 456 789", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AU", "1234567890", null));
    }
}
