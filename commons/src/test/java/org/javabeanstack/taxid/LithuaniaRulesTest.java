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
 * {@code PVM}, {@code JAK} y {@code AK} de Lituania ({@code LT}). Usa los
 * ejemplos oficiales de BMF-AT ({@code 213179412} y {@code 290061371314}) y de
 * la ficha OCDE ({@code 10101010005} y {@code 33309240064}), junto con
 * secuencias sintéticas ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class LithuaniaRulesTest {

    private static final String OFFICIAL_PVM_9 = "213179412";
    private static final String OFFICIAL_PVM_12 = "290061371314";
    private static final String OFFICIAL_AK_PASS_1 = "10101010005";
    private static final String OFFICIAL_AK_PASS_2 = "33309240064";

    private static final int[] W8_P1 = {1, 2, 3, 4, 5, 6, 7, 8};
    private static final int[] W8_P2 = {3, 4, 5, 6, 7, 8, 9, 1};
    private static final int[] W10_P1 = {1, 2, 3, 4, 5, 6, 7, 8, 9, 1};
    private static final int[] W10_P2 = {3, 4, 5, 6, 7, 8, 9, 1, 2, 3};
    private static final int[] W11_P1 = {1, 2, 3, 4, 5, 6, 7, 8, 9, 1, 2};
    private static final int[] W11_P2 = {3, 4, 5, 6, 7, 8, 9, 1, 2, 3, 4};

    @Test
    @DisplayName("Tipos y orden de Lituania: PVM, JAK y AK (CA4-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("LT");
        assertEquals(List.of("PVM", "JAK", "AK"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.ENTITY, types.get(1).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(2).subject());
        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, type.level(), type.code());
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("PVM de 9 y 12 dígitos: ejemplos oficiales BMF-AT, dos pasadas, R2=10->0 y C8/C11=1 solo advierte (CA4-02)")
    public void pvm() {
        //1) Ejemplo oficial BMF-AT de 9 dígitos (R1 = 10 -> segunda pasada R2 = 2)
        TaxIdResult sinPrefijo9 = TaxIds.validate("LT", "PVM", OFFICIAL_PVM_9);
        assertChecked("LT", "PVM", OFFICIAL_PVM_9);
        for (String variante : List.of("LT213179412", "LT 213 179 412", "lt-213.179/412")) {
            TaxIdResult conPrefijo = TaxIds.validate("LT", "PVM", variante);
            assertEquals(OFFICIAL_PVM_9, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo9, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("LT", "PVM", variante, OFFICIAL_PVM_9));
            assertTrue(TaxIdAssessment.sameNumber("LT", null, variante, OFFICIAL_PVM_9));
        }

        //2) Ejemplo oficial BMF-AT de 12 dígitos (primera pasada R1 = 4)
        TaxIdResult sinPrefijo12 = TaxIds.validate("LT", "PVM", OFFICIAL_PVM_12);
        assertChecked("LT", "PVM", OFFICIAL_PVM_12);
        for (String variante : List.of("LT290061371314", "LT 2900 6137 1314", "lt-2900.6137/1314")) {
            TaxIdResult conPrefijo = TaxIds.validate("LT", "PVM", variante);
            assertEquals(OFFICIAL_PVM_12, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo12, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("LT", "PVM", variante, OFFICIAL_PVM_12));
            assertTrue(TaxIdAssessment.sameNumber("LT", null, variante, OFFICIAL_PVM_12));
        }

        //3) Casos de borde en 9 y 12 dígitos: primera pasada, segunda pasada y R1=10 + R2=10 -> 0
        assertChecked("LT", "PVM", "100000019");       //9 dígitos, 1.ª pasada (1 + 8 = 9)
        assertChecked("LT", "PVM", "100000810");       //9 dígitos, R1 = 65%11 = 10, R2 = 76%11 = 10 -> 0
        assertChecked("LT", "PVM", "300000000516");    //12 dígitos, R1 = 10%11 = 10, R2 = 28%11 = 6
        assertChecked("LT", "PVM", "700000070010");    //12 dígitos, R1 = 65%11 = 10, R2 = 32%11 = 10 -> 0

        //4) Verificador alterado o penúltima cifra distinta de '1': solo advierte (D11, RF3)
        for (String advertencia : List.of(
                "213179413", "LT 213179413", "290061371315", "LT 290061371315",
                "300000003", "LT 300000003", "290061371302", "LT 290061371302")) {
            assertWarning("LT", "PVM", advertencia);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("LT", "PVM", advertencia, null);
            assertFalse(evaluacion.isInvalid(), advertencia);
            assertTrue(evaluacion.isCheckDigitWarning(), advertencia);
        }

        //5) Barrido aleatorio sobre 9 y 12 dígitos
        Random random = new Random(370L);
        int segundasPasadas9 = 0;
        for (int i = 0; i < 800; i++) {
            String base8 = random(random, DIGITS, 7) + "1";
            int r1 = sum(base8, W8_P1) % 11;
            int expected;
            if (r1 != 10) {
                expected = r1;
            } else {
                segundasPasadas9++;
                int r2 = sum(base8, W8_P2) % 11;
                expected = r2 == 10 ? 0 : r2;
            }
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("LT", "PVM", base8 + d);
                } else {
                    assertWarning("LT", "PVM", base8 + d);
                }
            }
        }
        assertTrue(segundasPasadas9 > 0);

        int segundasPasadas12 = 0;
        for (int i = 0; i < 800; i++) {
            String base11 = random(random, DIGITS, 10) + "1";
            int r1 = sum(base11, W11_P1) % 11;
            int expected;
            if (r1 != 10) {
                expected = r1;
            } else {
                segundasPasadas12++;
                int r2 = sum(base11, W11_P2) % 11;
                expected = r2 == 10 ? 0 : r2;
            }
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("LT", "PVM", base11 + d);
                } else {
                    assertWarning("LT", "PVM", base11 + d);
                }
            }
        }
        assertTrue(segundasPasadas12 > 0);
    }

    @Test
    @DisplayName("JAK (9 dígitos, pesos 1..8 sin segunda pasada) y AK (11 dígitos, dos pasadas OCDE) (CA4-02)")
    public void jakYAk() {
        //JAK: pesos 1..8 módulo 11; si resto = 10, no se asigna (OCDE)
        //Calculado a mano con la ficha OCDE (M1-02): 1*1+2*2+3*3+4*4+5*5+6*6+7*7+8*8 = 204, resto 6
        assertChecked("LT", "JAK", "123456786");
        assertWarning("LT", "JAK", "123456785");
        assertChecked("LT", "JAK", "300000003");
        assertChecked("LT", "JAK", " 123-456-708 ");
        assertEquals("123456708", TaxIds.canonical("LT", "JAK", " 123-456-708 "));
        assertWarning("LT", "JAK", "300000004");
        //Resto 10 en la base 21317941 (A1 = 142, 142 mod 11 = 10): ningún dígito final cierra JAK
        for (int d = 0; d < 10; d++) {
            assertWarning("LT", "JAK", "21317941" + d);
        }
        assertRejected(TaxIdCause.CHARSET, "LT", "JAK", "LT300000003");

        Random random = new Random(3701L);
        int resto10Jak = 0;
        for (int i = 0; i < 800; i++) {
            String base8 = random(random, DIGITS, 8);
            int r = sum(base8, W8_P1) % 11;
            if (r == 10) {
                resto10Jak++;
            }
            for (int d = 0; d < 10; d++) {
                if (r < 10 && d == r) {
                    assertChecked("LT", "JAK", base8 + d);
                } else {
                    assertWarning("LT", "JAK", base8 + d);
                }
            }
        }
        assertTrue(resto10Jak > 0);

        //AK: ejemplos oficiales OCDE (1.ª y 2.ª pasada) y caso R1=10 + R2=10 -> 0
        assertChecked("LT", "AK", OFFICIAL_AK_PASS_1);
        assertChecked("LT", "AK", OFFICIAL_AK_PASS_2);
        assertChecked("LT", "AK", " 3330924-0064 ");
        assertEquals(OFFICIAL_AK_PASS_2, TaxIds.canonical("LT", "AK", " 3330924-0064 "));
        assertChecked("LT", "AK", "10000081000"); //R1 = 65%11 = 10, R2 = 76%11 = 10 -> 0
        //No se interpreta fecha codificada (D10, D11): 6*1 + 9*(2+3+4+5+6+7) = 249, 249%11 = 7
        assertChecked("LT", "AK", "69999990007");

        assertWarning("LT", "AK", "33309240065");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("LT", "AK", "33309240065", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());
        assertRejected(TaxIdCause.CHARSET, "LT", "AK", "LT" + OFFICIAL_AK_PASS_2);

        int segundasPasadasAk = 0;
        for (int i = 0; i < 800; i++) {
            char first = (char) ('1' + i % 6);
            String base10 = first + random(random, DIGITS, 9);
            int r1 = sum(base10, W10_P1) % 11;
            int expected;
            if (r1 != 10) {
                expected = r1;
            } else {
                segundasPasadasAk++;
                int r2 = sum(base10, W10_P2) % 11;
                expected = r2 == 10 ? 0 : r2;
            }
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("LT", "AK", base10 + d);
                } else {
                    assertWarning("LT", "AK", base10 + d);
                }
            }
        }
        assertTrue(segundasPasadasAk > 0);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH (incluidos 10 y 11 en PVM) y STRUCTURE (CA4-03)")
    public void rechazos() {
        //PVM: largos no contiguos 9 o 12
        assertEquals("LT12345", TaxIds.canonical("LT", "PVM", "LT 12345"));
        assertRejected(TaxIdCause.CHARSET, "LT", "PVM", "LT 12345");
        assertEquals("LT1234567890", TaxIds.canonical("LT", "PVM", "LT 1234567890"));
        assertRejected(TaxIdCause.CHARSET, "LT", "PVM", "LT 1234567890");
        assertRejected(TaxIdCause.CHARSET, "LT", "PVM", "21317941A");
        assertRejected(TaxIdCause.CHARSET, "LT", "PVM", "21317941\uff12");
        assertRejected(TaxIdCause.LENGTH, "LT", "PVM", "21317941");
        assertRejected(TaxIdCause.LENGTH, "LT", "PVM", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "LT", "PVM", OFFICIAL_AK_PASS_2);
        assertRejected(TaxIdCause.LENGTH, "LT", "PVM", "2900613713140");

        //JAK
        assertRejected(TaxIdCause.CHARSET, "LT", "JAK", "30000000A");
        assertRejected(TaxIdCause.CHARSET, "LT", "JAK", "30000000\uff13");
        assertRejected(TaxIdCause.LENGTH, "LT", "JAK", "30000000");
        assertRejected(TaxIdCause.LENGTH, "LT", "JAK", "3000000030");

        //AK
        assertRejected(TaxIdCause.CHARSET, "LT", "AK", "3330924006A");
        assertRejected(TaxIdCause.CHARSET, "LT", "AK", "3330924006\uff14");
        assertRejected(TaxIdCause.LENGTH, "LT", "AK", "3330924006");
        assertRejected(TaxIdCause.LENGTH, "LT", "AK", "333092400640");
        assertRejected(TaxIdCause.STRUCTURE, "LT", "AK", "03309240061");
        assertRejected(TaxIdCause.STRUCTURE, "LT", "AK", "73309240066");
        assertRejected(TaxIdCause.STRUCTURE, "LT", "AK", "83309240067");
        assertRejected(TaxIdCause.STRUCTURE, "LT", "AK", "93309240068");
    }

    @Test
    @DisplayName("Deducción en Lituania: desempate de 9 dígitos entre PVM y JAK por CHECK_DIGIT y TAXPAYER (CA4-05)")
    public void deduccion() {
        //Con prefijo LT -> siempre PVM por FORMAT
        assertDeduced("PVM", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LT", "LT213179412", null));
        assertDeduced("PVM", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LT", "LT300000003", subject(TaxIdSubject.ENTITY)));
        assertDeduced("PVM", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LTU", "LT 290061371314", null));

        //12 dígitos sin prefijo -> PVM (FORMAT); 11 dígitos iniciados en 1..6 -> AK (FORMAT)
        assertDeduced("PVM", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LT", OFFICIAL_PVM_12, null));
        assertDeduced("AK", TaxIdDeductionSource.FORMAT, TaxIds.deduce("LT", OFFICIAL_AK_PASS_2, null));

        //9 dígitos sin prefijo, persona jurídica (CA4-05):
        //1) Cierra solo PVM (ejemplo oficial BMF-AT 213179412: 2.ª pasada en PVM, resto 10 no asignado en JAK)
        assertDeduced("PVM", TaxIdDeductionSource.CHECK_DIGIT,
                TaxIds.deduce("LT", OFFICIAL_PVM_9, subject(TaxIdSubject.ENTITY)));
        assertDeduced("PVM", TaxIdDeductionSource.CHECK_DIGIT,
                TaxIds.deduce("LT", "100000810", new TaxIdHints(null, TaxIdSubject.ENTITY, false, "PVM")));

        //2) Cierra solo JAK (C8 != '1' y resto < 10 coincide con C9)
        assertDeduced("JAK", TaxIdDeductionSource.CHECK_DIGIT,
                TaxIds.deduce("LT", "300000003", subject(TaxIdSubject.ENTITY)));
        assertDeduced("JAK", TaxIdDeductionSource.CHECK_DIGIT,
                TaxIds.deduce("LT", "123456708", new TaxIdHints(null, TaxIdSubject.ENTITY, true, "PVM")));

        //3) Ambos verificadores cierran ("100000019": C8 == '1' y 1.ª pasada R1 = 9)
        assertChecked("LT", "PVM", "100000019");
        assertChecked("LT", "JAK", "100000019");
        assertDeduced("PVM", TaxIdDeductionSource.TAXPAYER,
                TaxIds.deduce("LT", "100000019", new TaxIdHints(null, TaxIdSubject.ENTITY, true, "PVM")));
        TaxIdDeduction ambosNoContribuyente = TaxIds.deduce("LT", "100000019",
                new TaxIdHints(null, TaxIdSubject.ENTITY, false, "PVM"));
        assertDeduced(null, TaxIdDeductionSource.NONE, ambosNoContribuyente);
        assertEquals(List.of("PVM", "JAK"),
                ambosNoContribuyente.candidates().stream().map(TaxIdType::code).toList());

        //4) Ningún verificador cierra ("213179413" y "300000004")
        for (String ninguno : List.of("213179413", "300000004")) {
            assertWarning("LT", "PVM", ninguno);
            assertWarning("LT", "JAK", ninguno);
            assertDeduced("PVM", TaxIdDeductionSource.TAXPAYER,
                    TaxIds.deduce("LT", ninguno, new TaxIdHints(null, TaxIdSubject.ENTITY, true, "PVM")));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("LT", ninguno, new TaxIdHints(null, TaxIdSubject.ENTITY, false, "PVM")));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("LT", ninguno, subject(TaxIdSubject.ENTITY)));
        }
    }
}
