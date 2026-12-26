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
 * PIB y JMBG de Serbia.
 *
 * @author Jorge Enciso
 */
public class SerbiaRulesTest {

    private static int iso7064Mod1110(String base8) {
        int product = 10;
        for (int i = 0; i < base8.length(); i++) {
            int sum = (product + (base8.charAt(i) - '0')) % 10;
            if (sum == 0) {
                sum = 10;
            }
            product = (sum * 2) % 11;
        }
        return (11 - product) % 10;
    }

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA3-01, CA3-06)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("RS");
        assertEquals(List.of("PIB", "JMBG"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("PIB con verificador ISO 7064 mod 11,10 sintético: correcto valida, alterado advierte (CA3-04)")
    public void verificadorPib() {
        //Calculados a mano con ISO 7064 mod 11,10 (M3-01): el dígito de 10000001 es 6
        assertChecked("RS", "PIB", "100000016");
        assertWarning("RS", "PIB", "100000010");

        String syntheticBase = "10000001";
        int check = iso7064Mod1110(syntheticBase);
        assertChecked("RS", "PIB", syntheticBase + check);
        assertChecked("RS", "PIB", "100-000-01" + check);
        assertWarning("RS", "PIB", syntheticBase + ((check + 1) % 10));

        Random random = new Random(2026L);
        for (int i = 0; i < 500; i++) {
            String base = random(random, DIGITS, 8);
            int expected = iso7064Mod1110(base);
            for (int d = 0; d <= 9; d++) {
                if (d == expected) {
                    assertChecked("RS", "PIB", base + d);
                } else {
                    assertWarning("RS", "PIB", base + d);
                }
            }
        }
    }

    @Test
    @DisplayName("JMBG de 13 dígitos y rechazos CHARSET y LENGTH (CA3-02)")
    public void estructuraYNegativos() {
        assertStructure("RS", "JMBG", "0101990000001");
        assertEquals("0101990000001", TaxIds.canonical("RS", "JMBG", " 0101-990-000001 "));

        assertRejected(TaxIdCause.CHARSET, "RS", "PIB", "10000001A");
        assertRejected(TaxIdCause.LENGTH, "RS", "PIB", "10000001");
        assertRejected(TaxIdCause.LENGTH, "RS", "PIB", "1000000190");

        assertRejected(TaxIdCause.CHARSET, "RS", "JMBG", "010199000000A");
        assertRejected(TaxIdCause.LENGTH, "RS", "JMBG", "010199000000");
        assertRejected(TaxIdCause.LENGTH, "RS", "JMBG", "01019900000012");
    }

    @Test
    @DisplayName("Deducción: 9 dígitos PIB y 13 dígitos JMBG (PERSON) (CA3-05, CA3-06, DA1)")
    public void deduccion() {
        assertDeduced("PIB", TaxIdDeductionSource.FORMAT, TaxIds.deduce("RS", "100000019", null));
        TaxIdDeduction jmbg = TaxIds.deduce("SRB", "0101990000001", subject(TaxIdSubject.PERSON));
        assertDeduced("JMBG", TaxIdDeductionSource.FORMAT, jmbg);
        assertEquals(TaxIdSubject.PERSON, jmbg.type().subject());
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("RS", "1234567890", null));
    }
}
