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
 * {@code NIP} y {@code PESEL} de Polonia ({@code PL}). Usa los ejemplos
 * oficiales de BMF-AT ({@code 5260001246}) y de la ficha OCDE
 * ({@code 2234567895} y {@code 02070803628}) y secuencias sintéticas
 * ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class PolandRulesTest {

    private static final String OFFICIAL_BMF_NIP = "5260001246";
    private static final String OFFICIAL_OECD_NIP = "2234567895";
    private static final String OFFICIAL_OECD_PESEL = "02070803628";
    private static final int[] NIP_WEIGHTS = {6, 5, 7, 2, 3, 4, 5, 6, 7};
    private static final int[] PESEL_WEIGHTS = {1, 3, 7, 9, 1, 3, 7, 9, 1, 3};

    @Test
    @DisplayName("Tipos y orden de Polonia: NIP y PESEL (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("PL");
        assertEquals(List.of("NIP", "PESEL"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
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
    @DisplayName("NIP: ejemplos oficiales de BMF-AT y OCDE, resto 10 inválido y advertencia (CA3-02)")
    public void nip() {
        TaxIdResult sinPrefijo = TaxIds.validate("PL", "NIP", OFFICIAL_BMF_NIP);
        assertChecked("PL", "NIP", OFFICIAL_BMF_NIP);
        assertChecked("PL", "NIP", OFFICIAL_OECD_NIP);

        for (String variante : List.of("PL5260001246", "PL 526-000-12-46", "pl.526/000/1246")) {
            TaxIdResult conPrefijo = TaxIds.validate("PL", "NIP", variante);
            assertEquals(OFFICIAL_BMF_NIP, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("PL", "NIP", variante, OFFICIAL_BMF_NIP));
            assertTrue(TaxIdAssessment.sameNumber("PL", null, variante, OFFICIAL_BMF_NIP));
        }

        //Resto 10 (4*1 + 6*1 = 10 -> 10 mod 11 = 10 inválido): advierte con cualquier dígito final
        for (int d = 0; d < 10; d++) {
            assertWarning("PL", "NIP", "000001010" + d);
        }

        for (String alterado : List.of("5260001247", "PL 526-000-12-47", "2234567896")) {
            assertWarning("PL", "NIP", alterado);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("PL", "NIP", alterado, null);
            assertFalse(evaluacion.isInvalid(), alterado);
            assertTrue(evaluacion.isCheckDigitWarning(), alterado);
        }

        Random random = new Random(48L);
        int casosResto10 = 0;
        for (int i = 0; i < 1200; i++) {
            String base9 = random(random, DIGITS, 9);
            int r = sum(base9, NIP_WEIGHTS) % 11;
            if (r == 10) {
                casosResto10++;
            }
            for (int d = 0; d < 10; d++) {
                if (r < 10 && d == r) {
                    assertChecked("PL", "NIP", base9 + d);
                } else {
                    assertWarning("PL", "NIP", base9 + d);
                }
            }
        }
        assertTrue(casosResto10 > 0);
    }

    @Test
    @DisplayName("PESEL: ejemplo oficial OCDE módulo 10, estructura permisiva y advertencia (CA3-02)")
    public void pesel() {
        assertChecked("PL", "PESEL", OFFICIAL_OECD_PESEL);
        assertChecked("PL", "PESEL", " 020708-03628 ");
        assertEquals(OFFICIAL_OECD_PESEL, TaxIds.canonical("PL", "PESEL", "020708-03628"));

        //Unidad de suma igual a 0 -> verificador 0
        assertChecked("PL", "PESEL", "00000000000");
        assertWarning("PL", "PESEL", "00000000001");

        //No se valida fecha codificada (D10, D11): 9*(1+3+7+9+1+3) = 216 -> 10 - 6 = 4
        assertChecked("PL", "PESEL", "99999900004");

        assertWarning("PL", "PESEL", "02070803629");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("PL", "PESEL", "02070803629", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        //No acepta prefijo de país
        assertRejected(TaxIdCause.CHARSET, "PL", "PESEL", "PL" + OFFICIAL_OECD_PESEL);

        Random random = new Random(480L);
        for (int i = 0; i < 1200; i++) {
            String base10 = random(random, DIGITS, 10);
            int unitSum = 0;
            for (int j = 0; j < 10; j++) {
                unitSum += ((base10.charAt(j) - '0') * PESEL_WEIGHTS[j]) % 10;
            }
            int expected = (10 - unitSum % 10) % 10;
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("PL", "PESEL", base10 + d);
                } else {
                    assertWarning("PL", "PESEL", base10 + d);
                }
            }
        }
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH en NIP y PESEL (CA3-03)")
    public void rechazos() {
        //NIP
        assertEquals("PL12345", TaxIds.canonical("PL", "NIP", "PL 12345"));
        assertRejected(TaxIdCause.CHARSET, "PL", "NIP", "PL 12345");
        assertRejected(TaxIdCause.CHARSET, "PL", "NIP", "526000124A");
        assertRejected(TaxIdCause.CHARSET, "PL", "NIP", "526000124\uff16");
        assertRejected(TaxIdCause.LENGTH, "PL", "NIP", "526000124");
        assertRejected(TaxIdCause.LENGTH, "PL", "NIP", "52600012460");

        //PESEL
        assertRejected(TaxIdCause.CHARSET, "PL", "PESEL", "0207080362A");
        assertRejected(TaxIdCause.CHARSET, "PL", "PESEL", "0207080362\uff18");
        assertRejected(TaxIdCause.LENGTH, "PL", "PESEL", "0207080362");
        assertRejected(TaxIdCause.LENGTH, "PL", "PESEL", "020708036280");
    }

    @Test
    @DisplayName("Deducción entre NIP (10 dígitos) y PESEL (11 dígitos)")
    public void deduccion() {
        assertDeduced("NIP", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PL", "PL 526-000-12-46", null));
        assertDeduced("NIP", TaxIdDeductionSource.FORMAT, TaxIds.deduce("POL", OFFICIAL_BMF_NIP, null));
        assertDeduced("NIP", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("PL", "5260001247", subject(TaxIdSubject.PERSON)));
        assertDeduced("PESEL", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PL", OFFICIAL_OECD_PESEL, null));
        assertDeduced("PESEL", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("POL", "02070803629", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PL", "123456789", null));
    }
}
