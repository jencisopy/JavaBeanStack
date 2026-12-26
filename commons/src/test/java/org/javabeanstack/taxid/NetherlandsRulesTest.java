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

import java.math.BigInteger;
import java.util.List;
import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@code BTW} y {@code BSN} de los Países Bajos ({@code NL}). Usa los dos
 * ejemplos oficiales de BMF-AT ({@code 010000446B01} y {@code NL123456789B13})
 * y secuencias sintéticas ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class NetherlandsRulesTest {

    private static final String OFFICIAL_MOD11_BTW = "010000446B01";
    private static final String OFFICIAL_MOD97_BTW = "123456789B13";
    private static final String OFFICIAL_MOD11_BASE_BSN = "010000446";
    private static final int[] WEIGHTS = {9, 8, 7, 6, 5, 4, 3, 2};

    private static boolean expectedElevenTest(String digits9) {
        int r = sum(digits9.substring(0, 8), WEIGHTS) % 11;
        return r < 10 && r == digits9.charAt(8) - '0';
    }

    private static boolean expectedMod97(String canonical12) {
        int suffix = Integer.parseInt(canonical12.substring(10, 12));
        if (suffix < 2 || suffix > 98) {
            return false;
        }
        String numeric = "2321" + canonical12.substring(0, 9) + "11" + canonical12.substring(10, 12);
        return new BigInteger(numeric).mod(BigInteger.valueOf(97)).intValue() == 1;
    }

    @Test
    @DisplayName("Tipos y orden de Países Bajos: BTW y BSN (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("NL");
        assertEquals(List.of("BTW", "BSN"), types.stream().map(TaxIdType::code).toList());
        for (TaxIdType type : types) {
            assertEquals(TaxIdSubject.ANY, type.subject(), type.code());
            assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, type.level(), type.code());
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("BTW: ejemplos oficiales BMF-AT (módulo 11 y módulo 97) y advertencia si ninguno cierra (CA2-02, CA2-04)")
    public void btwModulo11YModulo97() {
        //1) Ejemplo oficial BMF-AT que cumple módulo 11 y no módulo 97
        assertTrue(expectedElevenTest(OFFICIAL_MOD11_BTW.substring(0, 9)));
        assertFalse(expectedMod97(OFFICIAL_MOD11_BTW));
        TaxIdResult mod11SinPrefijo = TaxIds.validate("NL", "BTW", OFFICIAL_MOD11_BTW);
        assertChecked("NL", "BTW", OFFICIAL_MOD11_BTW);
        for (String variante : List.of(
                "NL010000446B01",
                "NL 0100.00.446.B.01",
                "nl-010000446/b01")) {
            assertTrue(variante.length() <= 20, variante);
            TaxIdResult conPrefijo = TaxIds.validate("NL", "BTW", variante);
            assertEquals(OFFICIAL_MOD11_BTW, conPrefijo.canonical(), variante);
            assertEquals(mod11SinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("NL", "BTW", variante, OFFICIAL_MOD11_BTW));
            assertTrue(TaxIdAssessment.sameNumber("NL", null, variante, OFFICIAL_MOD11_BTW));
        }

        //2) Ejemplo oficial BMF-AT que NO cumple módulo 11 pero SÍ módulo 97 (CA2-04)
        assertFalse(expectedElevenTest(OFFICIAL_MOD97_BTW.substring(0, 9)));
        assertTrue(expectedMod97(OFFICIAL_MOD97_BTW));
        TaxIdResult mod97SinPrefijo = TaxIds.validate("NL", "BTW", OFFICIAL_MOD97_BTW);
        assertChecked("NL", "BTW", OFFICIAL_MOD97_BTW);
        for (String variante : List.of("NL123456789B13", "NL 1234.56.789.B.13", "nl-123456789-b13")) {
            TaxIdResult conPrefijo = TaxIds.validate("NL", "BTW", variante);
            assertEquals(OFFICIAL_MOD97_BTW, conPrefijo.canonical(), variante);
            assertEquals(mod97SinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("NL", "BTW", variante, OFFICIAL_MOD97_BTW));
        }

        //3) Ninguno de los dos algoritmos cierra: advierte sin bloquear (CA2-02, CA2-04)
        for (String invalidoDv : List.of(
                "010000447B01",
                "NL 010000447B01",
                "123456789B14",
                "NL123456789B14",
                "010000446B00",
                "000000220B01")) {
            assertWarning("NL", "BTW", invalidoDv);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("NL", "BTW", invalidoDv, null);
            assertFalse(evaluacion.isInvalid(), invalidoDv);
            assertTrue(evaluacion.isCheckDigitWarning(), invalidoDv);
        }

        //En módulo 97 el sufijo [C13 C14] debe estar en 02..98 (00, 01 y 99 no cierran mod 97)
        assertChecked("NL", "BTW", "010000446B31");
        assertWarning("NL", "BTW", "100000078B00");
        assertChecked("NL", "BTW", "100000078B97");
        assertWarning("NL", "BTW", "100000024B01");
        assertChecked("NL", "BTW", "100000024B98");
        assertWarning("NL", "BTW", "100000067B99");
        assertChecked("NL", "BTW", "100000067B02");

        Random random = new Random(31L);
        for (int i = 0; i < 1500; i++) {
            String base9 = random(random, DIGITS, 9);
            int sub = random.nextInt(100);
            String candidate = base9 + String.format("B%02d", sub);
            boolean mod11 = sub > 0 && expectedElevenTest(base9);
            boolean mod97 = expectedMod97(candidate);
            if (mod11 || mod97) {
                assertChecked("NL", "BTW", candidate);
            } else {
                assertWarning("NL", "BTW", candidate);
            }
        }
    }

    @Test
    @DisplayName("BSN / RSIN: módulo 11 de la ficha OCDE, resto 10 inválido y sin prefijo NL (CA2-02)")
    public void bsn() {
        assertChecked("NL", "BSN", OFFICIAL_MOD11_BASE_BSN);
        assertChecked("NL", "BSN", "0100.00.446");
        assertWarning("NL", "BSN", "010000447");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("NL", "BSN", "010000447", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        //Calculado a mano con la ficha OCDE (M1-02): 1*9+2*8+3*7+4*6+5*5+6*4+7*3+8*2 = 156, resto 2
        assertChecked("NL", "BSN", "123456782");
        assertWarning("NL", "BSN", "123456789");

        //Cuando la suma ponderada da resto 10 (p. ej. 00000022d: 2*3 + 2*2 = 10), ningún dígito final cierra
        for (int d = 0; d < 10; d++) {
            assertWarning("NL", "BSN", "00000022" + d);
        }

        //No acepta prefijo de país
        assertRejected(TaxIdCause.CHARSET, "NL", "BSN", "NL" + OFFICIAL_MOD11_BASE_BSN);

        Random random = new Random(310L);
        for (int i = 0; i < 1000; i++) {
            String base8 = random(random, DIGITS, 8);
            int r = sum(base8, WEIGHTS) % 11;
            for (int d = 0; d < 10; d++) {
                if (r < 10 && d == r) {
                    assertChecked("NL", "BSN", base8 + d);
                } else {
                    assertWarning("NL", "BSN", base8 + d);
                }
            }
        }
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en BTW y BSN (CA2-03)")
    public void rechazos() {
        //BTW
        assertEquals("NL12345", TaxIds.canonical("NL", "BTW", "NL 12345"));
        assertRejected(TaxIdCause.LENGTH, "NL", "BTW", "NL 12345");
        assertRejected(TaxIdCause.CHARSET, "NL", "BTW", "010000446B0$");
        assertRejected(TaxIdCause.CHARSET, "NL", "BTW", "010000446B0\uff11");
        assertRejected(TaxIdCause.LENGTH, "NL", "BTW", "010000446B0");
        assertRejected(TaxIdCause.LENGTH, "NL", "BTW", "010000446B012");
        assertRejected(TaxIdCause.STRUCTURE, "NL", "BTW", "010000446A01");
        assertRejected(TaxIdCause.STRUCTURE, "NL", "BTW", "A10000446B01");
        assertRejected(TaxIdCause.STRUCTURE, "NL", "BTW", "010000446BB1");
        assertRejected(TaxIdCause.STRUCTURE, "NL", "BTW", "NL 010000446A01");

        //BSN
        assertRejected(TaxIdCause.CHARSET, "NL", "BSN", "01000044A");
        assertRejected(TaxIdCause.CHARSET, "NL", "BSN", "01000044\uff16");
        assertRejected(TaxIdCause.LENGTH, "NL", "BSN", "01000044");
        assertRejected(TaxIdCause.LENGTH, "NL", "BSN", "0100004460");
    }

    @Test
    @DisplayName("Deducción entre BTW y BSN por formato")
    public void deduccion() {
        assertDeduced("BTW", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NL", "NL123456789B13", null));
        assertDeduced("BTW", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NLD", OFFICIAL_MOD11_BTW, null));
        assertDeduced("BSN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NL", OFFICIAL_MOD11_BASE_BSN, null));
        assertDeduced("BSN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("NL", "010000447", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("NL", "12345", null));
    }
}
