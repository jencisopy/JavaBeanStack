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
 * {@code UID} y {@code STNR} de Austria ({@code AT}). Usa el ejemplo oficial de
 * BMF-AT ({@code U10223006}) y números sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class AustriaRulesTest {

    private static final String OFFICIAL_UID = "U10223006";
    private static final String SYNTHETIC_STNR = "123456789";

    private static int checkDigit(String digits7) {
        int c2 = digits7.charAt(0) - '0';
        int c3 = digits7.charAt(1) - '0';
        int c4 = digits7.charAt(2) - '0';
        int c5 = digits7.charAt(3) - '0';
        int c6 = digits7.charAt(4) - '0';
        int c7 = digits7.charAt(5) - '0';
        int c8 = digits7.charAt(6) - '0';
        int r = (c3 / 5 + (c3 * 2) % 10)
                + (c5 / 5 + (c5 * 2) % 10)
                + (c7 / 5 + (c7 * 2) % 10);
        return (10 - (r + c2 + c4 + c6 + c8 + 4) % 10) % 10;
    }

    @Test
    @DisplayName("Tipos y orden de Austria: UID y STNR (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AT");
        assertEquals(List.of("UID", "STNR"), types.stream().map(TaxIdType::code).toList());

        TaxIdType uid = types.get(0);
        assertEquals(TaxIdSubject.ANY, uid.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, uid.level());
        assertFalse(uid.checkDigitBlocking());
        assertEquals("", uid.mask());
        assertEquals("2026-12-25", uid.ruleVersion());
        assertFalse(uid.label().isBlank());
        assertFalse(uid.hint().isBlank());

        TaxIdType stnr = types.get(1);
        assertEquals(TaxIdSubject.ANY, stnr.subject());
        assertEquals(TaxIdLevel.STRUCTURE, stnr.level());
        assertFalse(stnr.checkDigitBlocking());
        assertEquals("", stnr.mask());
        assertEquals("2026-12-25", stnr.ruleVersion());
        assertFalse(stnr.label().isBlank());
        assertFalse(stnr.hint().isBlank());
    }

    @Test
    @DisplayName("UID: ejemplo oficial BMF-AT con y sin prefijo AT y advertencia al alterar verificador (CA2-02)")
    public void uid() {
        TaxIdResult sinPrefijo = TaxIds.validate("AT", "UID", OFFICIAL_UID);
        assertChecked("AT", "UID", OFFICIAL_UID);
        for (String variante : List.of("ATU10223006", "AT U10223006", "at-u102.230/06")) {
            TaxIdResult conPrefijo = TaxIds.validate("AT", "UID", variante);
            assertEquals(OFFICIAL_UID, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("AT", "UID", variante, OFFICIAL_UID));
            assertTrue(TaxIdAssessment.sameNumber("AT", null, variante, OFFICIAL_UID));
        }

        //Dígito verificador alterado: advierte sin bloquear
        assertWarning("AT", "UID", "U10223007");
        assertWarning("AT", "UID", "ATU10223007");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("AT", "UID", "ATU10223007", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        Random random = new Random(43L);
        int verificadoresCero = 0;
        for (int i = 0; i < 2000; i++) {
            String base7 = random(random, DIGITS, 7);
            int expected = checkDigit(base7);
            if (expected == 0) {
                verificadoresCero++;
            }
            for (int d = 0; d < 10; d++) {
                if (d == expected) {
                    assertChecked("AT", "UID", "U" + base7 + d);
                } else {
                    assertWarning("AT", "UID", "U" + base7 + d);
                }
            }
        }
        assertTrue(verificadoresCero > 0);
    }

    @Test
    @DisplayName("STNR: 9 dígitos con guion y barra opcionales según fichas CE y OCDE, sin prefijo AT")
    public void steuernummer() {
        assertStructure("AT", "STNR", SYNTHETIC_STNR);
        assertStructure("AT", "STNR", "12-345/6789");
        assertEquals(SYNTHETIC_STNR, TaxIds.canonical("AT", "STNR", " 12 - 345 / 6789 "));
        assertRejected(TaxIdCause.CHARSET, "AT", "STNR", "AT" + SYNTHETIC_STNR);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en UID y STNR (CA2-03)")
    public void rechazos() {
        //UID
        assertEquals("AT12345", TaxIds.canonical("AT", "UID", "AT 12345"));
        assertRejected(TaxIdCause.LENGTH, "AT", "UID", "AT 12345");
        assertRejected(TaxIdCause.CHARSET, "AT", "UID", "U1022300$");
        assertRejected(TaxIdCause.CHARSET, "AT", "UID", "U1022300\uff16");
        assertRejected(TaxIdCause.LENGTH, "AT", "UID", "U1022300");
        assertRejected(TaxIdCause.LENGTH, "AT", "UID", "U102230060");
        assertRejected(TaxIdCause.STRUCTURE, "AT", "UID", "A10223006");
        assertRejected(TaxIdCause.STRUCTURE, "AT", "UID", "110223006");
        assertRejected(TaxIdCause.STRUCTURE, "AT", "UID", "U1022300A");
        assertRejected(TaxIdCause.STRUCTURE, "AT", "UID", "AT A10223006");

        //STNR
        assertRejected(TaxIdCause.CHARSET, "AT", "STNR", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "AT", "STNR", "U10223006");
        assertRejected(TaxIdCause.CHARSET, "AT", "STNR", "12345678\uff19");
        assertRejected(TaxIdCause.LENGTH, "AT", "STNR", "12345678");
        assertRejected(TaxIdCause.LENGTH, "AT", "STNR", "1234567890");
    }

    @Test
    @DisplayName("Deducción entre UID y STNR por formato")
    public void deduccion() {
        assertDeduced("UID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AT", "ATU10223006", null));
        assertDeduced("UID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AUT", OFFICIAL_UID, null));
        assertDeduced("UID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AT", "U10223007", null));
        assertDeduced("STNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AT", "12-345/6789", null));
        assertDeduced("STNR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AUT", SYNTHETIC_STNR, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AT", "A10223006", null));
    }
}
