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

/**
 * Cálculo de dígitos verificadores de identificadores fiscales.
 *
 * @author Jorge Enciso
 */
public final class TaxIdCheckDigits {

    private TaxIdCheckDigits() {
    }

    /**
     * Dígito verificador del RUC de Paraguay: módulo 11 con pesos desde 2, de
     * derecha a izquierda. Es el único cuerpo de este cálculo; los consumidores
     * delegan en él.
     *
     * @param number número base, sin el dígito verificador. Los caracteres que no
     * son dígitos se reemplazan por su código entero antes de ponderar, por lo que
     * una letra mayúscula y su minúscula dan resultados distintos.
     * @param maxWeight peso máximo (11 para el RUC); al superarlo se vuelve a 2.
     * @return dígito verificador, de 0 a 9.
     */
    public static int paraguay(String number, int maxWeight) {
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < number.length(); i++) {
            char c = number.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            } else {
                digits.append((int) c);
            }
        }
        return modulo11(digits, maxWeight);
    }

    /**
     * Dígito verificador módulo 11: 11 menos el resto, o 0 si el resto es 0 o 1.
     *
     * @param value caracteres a ponderar.
     * @param maxWeight peso máximo.
     * @return dígito verificador, de 0 a 9.
     */
    static int modulo11(CharSequence value, int maxWeight) {
        int remainder = modulo11Remainder(value, maxWeight);
        return remainder > 1 ? 11 - remainder : 0;
    }

    /**
     * Resto de dividir por 11 la suma ponderada, con pesos de 2 a
     * {@code maxWeight} de derecha a izquierda, recomenzando. El valor de cada
     * carácter es su código menos 48 ({@code '0'} es 0, {@code 'A'} es 17).
     *
     * @param value caracteres a ponderar.
     * @param maxWeight peso máximo.
     * @return resto de la división.
     */
    static int modulo11Remainder(CharSequence value, int maxWeight) {
        int weight = 2;
        int total = 0;
        for (int i = value.length() - 1; i >= 0; i--) {
            weight = weight > maxWeight ? 2 : weight;
            total += (value.charAt(i) - '0') * weight++;
        }
        return total % 11;
    }
}
