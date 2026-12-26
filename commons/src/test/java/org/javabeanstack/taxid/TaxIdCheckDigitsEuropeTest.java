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
import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.DIGITS;
import static org.javabeanstack.taxid.TaxIdTestSupport.random;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cálculos compartidos por las reglas europeas en {@link TaxIdCheckDigits}.
 *
 * @author Jorge Enciso
 */
public class TaxIdCheckDigitsEuropeTest {

    private static final BigInteger NINETY_SEVEN = BigInteger.valueOf(97);

    @Test
    @DisplayName("Suma ponderada sobre los primeros dígitos indicados por los pesos")
    public void sumaPonderada() {
        //Portugal: 502757191 con pesos 9..2 da 175
        assertEquals(175, TaxIdCheckDigits.weightedSum("502757191", 9, 8, 7, 6, 5, 4, 3, 2));
        assertEquals(175, TaxIdCheckDigits.weightedSum("50275719", 9, 8, 7, 6, 5, 4, 3, 2));
        //Dinamarca: 88146328 con pesos 2,7,6,5,4,3,2,1 da 143
        assertEquals(143, TaxIdCheckDigits.weightedSum("88146328", 2, 7, 6, 5, 4, 3, 2, 1));
        //Peso negativo (11-proef neerlandés)
        assertEquals(0, TaxIdCheckDigits.weightedSum("111222333", 9, 8, 7, 6, 5, 4, 3, 2, -23));
        assertEquals(0, TaxIdCheckDigits.weightedSum("123"));
        assertThrows(IllegalArgumentException.class,
                () -> TaxIdCheckDigits.weightedSum("123", 4, 3, 2, 1));
    }

    @Test
    @DisplayName("Módulo 97 sobre secuencias cortas y de más de 19 dígitos")
    public void modulo97() {
        assertEquals(0, TaxIdCheckDigits.mod97(""));
        //Bélgica BMF-AT: 07760919 mod 97 = 46
        assertEquals(46, TaxIdCheckDigits.mod97("07760919"));
        //Países Bajos BMF-AT: NL123456789B13 -> 23211234567891113 mod 97 = 1
        assertEquals(1, TaxIdCheckDigits.mod97("23211234567891113"));
        //Reino Unido BMF-AT: 194 mod 97 = 0
        assertEquals(0, TaxIdCheckDigits.mod97("194"));

        Random random = new Random(97L);
        for (int i = 0; i < 2000; i++) {
            String digits = random(random, DIGITS, 1 + i % 35);
            int expected = new BigInteger(digits).mod(NINETY_SEVEN).intValue();
            assertEquals(expected, TaxIdCheckDigits.mod97(digits), digits);
        }
    }

    @Test
    @DisplayName("Dígitos transformados y módulo 10: Italia, Austria y Suecia en BMF-AT")
    public void digitosTransformadosYModulo10() {
        int[] expectedTransformed = {0, 2, 4, 6, 8, 1, 3, 5, 7, 9};
        for (int d = 0; d < 10; d++) {
            assertEquals(expectedTransformed[d], TaxIdCheckDigits.transformDigit(d));
        }

        //Italia (BMF-AT, pág. 12): 00000010215 -> verificador 5
        int sumIt = TaxIdCheckDigits.transformedDigitsSum("0000001021", false);
        assertEquals(5, sumIt);
        assertEquals(5, TaxIdCheckDigits.modulo10(sumIt));

        //Austria (BMF-AT, pág. 1): U10223006 -> suma sobre 1022300 + 4 = 14 -> verificador 6
        int sumAt = TaxIdCheckDigits.transformedDigitsSum("1022300", false) + 4;
        assertEquals(14, sumAt);
        assertEquals(6, TaxIdCheckDigits.modulo10(sumAt));

        //Suecia (BMF-AT, pág. 19): 556188840401 -> suma sobre 556188840 = 36 -> C10 = 4
        int sumSe = TaxIdCheckDigits.transformedDigitsSum("556188840", true);
        assertEquals(36, sumSe);
        assertEquals(4, TaxIdCheckDigits.modulo10(sumSe));

        assertEquals(0, TaxIdCheckDigits.modulo10(0));
        assertEquals(0, TaxIdCheckDigits.modulo10(10));
        assertEquals(0, TaxIdCheckDigits.modulo10(130));
        assertEquals(1, TaxIdCheckDigits.modulo10(9));
    }
}
