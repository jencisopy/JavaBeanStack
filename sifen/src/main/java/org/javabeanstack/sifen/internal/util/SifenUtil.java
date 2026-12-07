/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*        jenciso@javabeanstack.org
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
package org.javabeanstack.sifen.internal.util;

import java.security.SecureRandom;

/**
 * Util con propósitos generales.
 */
public class SifenUtil {
    public static String leftPad(String string, char character, int length) {
        return String.format("%" + length + "s", string).replace(' ', character);
    }

    /**
     * Completa con ceros a la izquierda un número de documento solo si son todos dígitos ASCII (plan JBSSIF, I7-280); si
     * no, lo devuelve tal cual, para que la regla de formato lo informe como se cargó: {@code "-1"} quedaba {@code "0-1"},
     * un valor que nadie cargó. El vacío se completa, como antes. Lo usan los setters de los campos numéricos que se
     * completan con ceros (timbrado, inutilización, documento asociado y {@code dDncpG}).
     *
     * @param value  el valor; no nulo.
     * @param length largo al que se completa.
     * @return el valor completado, o el mismo si no son todos dígitos.
     */
    public static String leftPadDigits(String value, int length) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < '0' || c > '9') {
                return value;
            }
        }
        return leftPad(value, '0', length);
    }

    /**
     * Dígito verificador módulo 11 de un RUC o de los 43 dígitos de un CDC. {@code 88888801} da {@code 5}.
     *
     * <p>Es el sexto método transversal de esta clase (plan JBSSIF, Fase 7, Q57 (3), I7-26): lo usan el cálculo del
     * CDC ({@code internal.calc.CdcCalculator.dv} lo llama), la validación, la fachada y el almacén de certificados
     * ({@code internal.cert}), y no depende de ninguna capa.</p>
     *
     * @param ruc el número, solo dígitos.
     * @return el dígito verificador.
     * @throws NumberFormatException si el número tiene algo que no es un dígito.
     * @throws NullPointerException si el número es nulo.
     */
    public static String generateDv(String ruc) {
        int baseMax = 11, k = 2, total = 0;

        if (ruc.equals("88888801")) {
            return "5";
        }

        for (int i = ruc.length() - 1; i >= 0; i--) {
            k = k > baseMax ? 2 : k;
            int n = Integer.parseInt(ruc.substring(i, i + 1));
            total += n * k;
            k++;
        }
        return String.valueOf((total % 11) > 1 ? 11 - (total % 11) : 0);
    }

    /**
     * Un número al azar de nueve dígitos, con ceros a la izquierda, entre {@code 000000001} y {@code 999999998}: el
     * {@code dCodSeg} de un DE nuevo. Desde §7.3.3 (M3-18) se sortea con {@link SecureRandom}, con la misma expresión
     * que antes usaba {@code java.util.Random}.
     *
     * @return el número, de nueve caracteres.
     */
    public static String generateRandomNumber() {
        return leftPad(String.valueOf(new SecureRandom().ints(1, 1, 999999999).distinct().toArray()[0]), '0', 9);
    }

    @SafeVarargs
    public static <T> T coalesce(T... items) {
        for (T i : items) if (i != null) return i;
        return null;
    }

    /**
     * Descripción de un código con opción «Otro» y texto libre (plan JBSSIF, §3.8, E3-23): con el código
     * «Otro» se escribe el texto que cargó el consumidor (el MT pide «informar» cuál es); con los
     * demás códigos, o si el texto falta, la descripción del código. La línea base hacía
     * {@code coalesce(enum.getDescripcion(), libre)} y el texto libre no salía nunca.
     *
     * @param esOtro       el código es el «Otro» del campo.
     * @param descripcion  descripción fija del código.
     * @param libre        texto libre del consumidor; puede ser {@code null}.
     * @return el texto a escribir.
     */
    public static String describeWithOther(boolean esOtro, String descripcion, String libre) {
        return esOtro && libre != null && !libre.isBlank() ? libre : descripcion;
    }

    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    public static boolean isNotBlank(String str) {
        return str != null && !str.trim().isEmpty();
    }
}