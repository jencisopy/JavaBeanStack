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
 * Partita IVA ({@code PIVA}) y Codice fiscale ({@code CF}) de Italia
 * ({@code IT}). Usa el ejemplo oficial de BMF-AT ({@code 00000010215}) y
 * valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class ItalyRulesTest {

    private static final String OFFICIAL_PIVA = "00000010215";
    private static final String SYNTHETIC_CF = "AAAAAA00A00A000A";

    private static int checkDigit(String base10) {
        int s1 = 0;
        int s2 = 0;
        for (int i = 0; i < 10; i++) {
            int c = base10.charAt(i) - '0';
            if (i % 2 == 0) {
                s1 += c;
            } else {
                s2 += c / 5 + (2 * c) % 10;
            }
        }
        return (10 - (s1 + s2) % 10) % 10;
    }

    @Test
    @DisplayName("Tipos y orden de Italia: PIVA y CF (CA1-03)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("IT");
        assertEquals(List.of("PIVA", "CF"), types.stream().map(TaxIdType::code).toList());

        TaxIdType piva = types.get(0);
        assertEquals(TaxIdSubject.ANY, piva.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, piva.level());
        assertFalse(piva.checkDigitBlocking());
        assertEquals("", piva.mask());
        assertEquals("2026-12-25", piva.ruleVersion());

        TaxIdType cf = types.get(1);
        assertEquals(TaxIdSubject.PERSON, cf.subject());
        assertEquals(TaxIdLevel.STRUCTURE, cf.level());
        assertFalse(cf.checkDigitBlocking());
        assertEquals("", cf.mask());
        assertEquals("2026-12-25", cf.ruleVersion());
    }

    @Test
    @DisplayName("PIVA: ejemplo oficial BMF-AT con y sin prefijo, estructura permisiva y advertencia (CA1-01, CA1-04)")
    public void partitaIva() {
        TaxIdResult sinPrefijo = TaxIds.validate("IT", "PIVA", OFFICIAL_PIVA);
        assertChecked("IT", "PIVA", OFFICIAL_PIVA);
        for (String variante : List.of("IT00000010215", "IT 00000010215", "it-000.000.102/15")) {
            TaxIdResult conPrefijo = TaxIds.validate("IT", "PIVA", variante);
            assertEquals(OFFICIAL_PIVA, conPrefijo.canonical());
            assertEquals(sinPrefijo, conPrefijo);
            assertTrue(TaxIdAssessment.sameNumber("IT", "PIVA", variante, OFFICIAL_PIVA));
            assertTrue(TaxIdAssessment.sameNumber("IT", null, variante, OFFICIAL_PIVA));
        }

        //Dígito verificador alterado: advierte sin bloquear
        assertWarning("IT", "PIVA", "00000010216");
        assertWarning("IT", "PIVA", "IT 00000010216");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("IT", "PIVA", "00000010216", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        //D11: estructura permisiva, no restringe el código de oficina [C8 C9 C10] (por ejemplo 500 o 000)
        String oficina500Base = "0000001500";
        assertChecked("IT", "PIVA", oficina500Base + checkDigit(oficina500Base));
        assertChecked("IT", "PIVA", "00000000000");

        Random random = new Random(39L);
        for (int i = 0; i < 2000; i++) {
            String base = random(random, DIGITS, 10);
            int expected = checkDigit(base);
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("IT", "PIVA", base + d);
                } else {
                    assertWarning("IT", "PIVA", base + d);
                }
            }
        }
    }

    @Test
    @DisplayName("CF: estructura LLLLLL99L99L999L sin prefijo de país (CA1-05)")
    public void codiceFiscale() {
        assertStructure("IT", "CF", SYNTHETIC_CF);
        assertStructure("IT", "CF", " aaaaaa 00a00-a000.a ");
        assertEquals(SYNTHETIC_CF, TaxIds.canonical("IT", "CF", "aaaaaa 00a00 a000a"));
        //El identificador nacional no acepta prefijo IT
        assertRejected(TaxIdCause.LENGTH, "IT", "CF", "IT" + SYNTHETIC_CF);
    }

    @Test
    @DisplayName("CF con omocodia: letras de la tabla oficial en las 7 posiciones numéricas (I1-02)")
    public void codiceFiscaleOmocodia() {
        //Decreto 23/12/1976 n. 13813, art. 6: 0=L 1=M 2=N 3=P 4=Q 5=R 6=S 7=T 8=U 9=V, desde la derecha
        for (String sustituto : List.of("ABCDEF12G34H56TI", "ABCDEF12G34H5STI", "ABCDEFMNGPQHRSTI")) {
            assertStructure("IT", "CF", sustituto);
            assertEquals(sustituto, TaxIds.canonical("IT", "CF", sustituto));
        }
        int[] posiciones = {6, 7, 9, 10, 12, 13, 14};
        for (int posicion : posiciones) {
            for (char letra = 'A'; letra <= 'Z'; letra++) {
                String valor = SYNTHETIC_CF.substring(0, posicion) + letra + SYNTHETIC_CF.substring(posicion + 1);
                if ("LMNPQRSTUV".indexOf(letra) >= 0) {
                    assertStructure("IT", "CF", valor);
                } else {
                    assertRejected(TaxIdCause.STRUCTURE, "IT", "CF", valor);
                }
            }
        }
        //Es otro número que el original, no otra forma de escribirlo
        assertFalse(TaxIdAssessment.sameNumber("IT", "CF", "ABCDEF12G34H567I", "ABCDEF12G34H56TI"));
        assertDeduced("CF", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IT", "ABCDEF12G34H56TI", null));
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en ambos tipos (CA1-02, CA1-05)")
    public void rechazos() {
        assertEquals("IT12345", TaxIds.canonical("IT", "PIVA", "IT 12345"));
        assertRejected(TaxIdCause.CHARSET, "IT", "PIVA", "IT 12345");
        assertRejected(TaxIdCause.CHARSET, "IT", "PIVA", "0000001021A");
        assertRejected(TaxIdCause.CHARSET, "IT", "PIVA", "0000001021\uff15");
        assertRejected(TaxIdCause.LENGTH, "IT", "PIVA", "0000001021");
        assertRejected(TaxIdCause.LENGTH, "IT", "PIVA", "000000102150");

        assertRejected(TaxIdCause.CHARSET, "IT", "CF", "AAAAAA00A00A000$");
        assertRejected(TaxIdCause.CHARSET, "IT", "CF", "AAAAAA00A00A000\u0131");
        assertRejected(TaxIdCause.LENGTH, "IT", "CF", "AAAAAA00A00A000");
        assertRejected(TaxIdCause.LENGTH, "IT", "CF", "AAAAAA00A00A000AA");
        assertRejected(TaxIdCause.STRUCTURE, "IT", "CF", "1AAAAA00A00A000A");
        assertRejected(TaxIdCause.STRUCTURE, "IT", "CF", "AAAAAA0AA00A000A");
        assertRejected(TaxIdCause.STRUCTURE, "IT", "CF", "AAAAAA00000A000A");
        assertRejected(TaxIdCause.STRUCTURE, "IT", "CF", "AAAAAA00A00A0000");
    }

    @Test
    @DisplayName("Deducción por formato con prefijo y por largo (CA1-07)")
    public void deduccion() {
        assertDeduced("PIVA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IT", "IT 00000010215", null));
        assertDeduced("PIVA", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ITA", OFFICIAL_PIVA, null));
        assertDeduced("PIVA", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("IT", "00000010216", subject(TaxIdSubject.PERSON)));
        assertDeduced("CF", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IT", SYNTHETIC_CF, null));
        assertDeduced("CF", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("IT", SYNTHETIC_CF, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("IT", "12345", null));
    }
}
