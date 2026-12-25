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

import java.util.Random;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * El dígito verificador de Paraguay da lo mismo que el cálculo anterior a la
 * unificación.
 *
 * @author Jorge Enciso
 */
public class TaxIdCheckDigitsTest {

    /** Cuerpo del cálculo anterior a la unificación, congelado como referencia. */
    private static int dvAnterior(String p_numero, int p_basemax) {
        int v_total, v_resto, k, v_numero_aux, v_digit;
        String v_numero_al = "";
        for (int i = 0; i < p_numero.length(); i++) {
            char c = p_numero.charAt(i);
            if (Character.isDigit(c)) {
                v_numero_al += c;
            } else {
                v_numero_al += (int) c;
            }
        }
        k = 2;
        v_total = 0;
        for (int i = v_numero_al.length() - 1; i >= 0; i--) {
            k = k > p_basemax ? 2 : k;
            v_numero_aux = v_numero_al.charAt(i) - 48;
            v_total += v_numero_aux * k++;
        }

        v_resto = v_total % 11;
        v_digit = v_resto > 1 ? 11 - v_resto : 0;
        return v_digit;
    }

    @Test
    @DisplayName("Valores conocidos")
    public void valoresConocidos() {
        assertEquals(8, TaxIdCheckDigits.paraguay("50000001", 11));
        assertEquals(0, TaxIdCheckDigits.paraguay("", 11));
    }

    @Test
    @DisplayName("Igual al cálculo anterior con cualquier carácter y peso máximo")
    public void igualAlAnterior() {
        String symbols = "0123456789ABZabz-. \u0665\u00d1";
        Random random = new Random(20261223L);
        for (int i = 0; i < 50000; i++) {
            StringBuilder number = new StringBuilder();
            int length = random.nextInt(21);
            for (int j = 0; j < length; j++) {
                number.append(symbols.charAt(random.nextInt(i % 2 == 0 ? 10 : symbols.length())));
            }
            int maxWeight = i % 3 == 0 ? random.nextInt(14) : 11;
            assertEquals(dvAnterior(number.toString(), maxWeight),
                    TaxIdCheckDigits.paraguay(number.toString(), maxWeight), number + "/" + maxWeight);
        }
    }

    @Test
    @DisplayName("Un número nulo falla como antes")
    public void nulo() {
        assertThrows(NullPointerException.class, () -> dvAnterior(null, 11));
        assertThrows(NullPointerException.class, () -> TaxIdCheckDigits.paraguay(null, 11));
    }
}
