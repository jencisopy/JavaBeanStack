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

    /**
     * Suma ponderada de izquierda a derecha sobre los primeros
     * {@code weights.length} dígitos ASCII de una secuencia.
     *
     * @param digits dígitos ASCII ({@code 0} a {@code 9}), de longitud al menos
     * igual a {@code weights.length}.
     * @param weights pesos por posición, desde el índice {@code 0}.
     * @return suma de cada dígito multiplicado por su peso.
     * @throws IllegalArgumentException si {@code digits} tiene menos posiciones
     * que {@code weights}.
     */
    static int weightedSum(CharSequence digits, int... weights) {
        if (digits.length() < weights.length) {
            throw new IllegalArgumentException("Not enough digits for weights");
        }
        int total = 0;
        for (int i = 0; i < weights.length; i++) {
            total += (digits.charAt(i) - '0') * weights[i];
        }
        return total;
    }

    /**
     * Resto de dividir por 97 una secuencia de dígitos ASCII de cualquier
     * longitud.
     *
     * @param digits dígitos ASCII ({@code 0} a {@code 9}).
     * @return resto de la división por 97, de 0 a 96.
     */
    static int mod97(CharSequence digits) {
        int remainder = 0;
        for (int i = 0; i < digits.length(); i++) {
            remainder = (remainder * 10 + (digits.charAt(i) - '0')) % 97;
        }
        return remainder;
    }

    /**
     * Dígito transformado {@code int(c / 5) + (2 * c) mod 10} de las reglas
     * europeas de IVA (Italia, Austria y Suecia), equivalente a sumar las
     * cifras del doble del dígito.
     *
     * @param digit dígito de 0 a 9.
     * @return valor transformado, de 0 a 9.
     */
    static int transformDigit(int digit) {
        return digit / 5 + (digit * 2) % 10;
    }

    /**
     * Suma una secuencia de dígitos ASCII aplicando {@link #transformDigit(int)}
     * a una de cada dos posiciones y dejando las demás con su valor.
     *
     * @param digits dígitos ASCII ({@code 0} a {@code 9}).
     * @param transformFirst verdadero para transformar los índices pares
     * ({@code 0, 2, 4...}, como en el IVA de Suecia); falso para transformar
     * los impares ({@code 1, 3, 5...}, como en Italia y Austria).
     * @return suma total.
     */
    static int transformedDigitsSum(CharSequence digits, boolean transformFirst) {
        int total = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = digits.charAt(i) - '0';
            boolean transform = (i % 2 == 0) == transformFirst;
            total += transform ? transformDigit(digit) : digit;
        }
        return total;
    }

    /**
     * Dígito verificador módulo 10 que completa una suma al múltiplo de 10
     * inmediato: {@code (10 - (sum mod 10)) mod 10}.
     *
     * @param sum suma acumulada.
     * @return dígito verificador, de 0 a 9.
     */
    static int modulo10(int sum) {
        return (10 - Math.floorMod(sum, 10)) % 10;
    }
}
