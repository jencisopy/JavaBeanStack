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
package org.javabeanstack.sifen.core.validation.support;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.regex.Pattern;
import org.javabeanstack.sifen.core.validation.ValidationContext;
import org.javabeanstack.sifen.internal.calc.Scales;
import org.javabeanstack.sifen.internal.util.SifenUtil;

/**
 * Comprobaciones de formato comunes a los grupos de reglas (§3.3): largos, dígitos, números del MT
 * ({@code N e p(0-d)}), dígito verificador módulo 11, CDC y correo. Todas son <b>null-safe</b>: un
 * dato ausente cumple el formato (la ausencia la juzga la regla de presencia, si la hay), y ninguna
 * lanza.
 *
 * <p>Público para escribir reglas (D33): los conjuntos del catálogo y los propios del consumidor lo
 * usan desde sus chequeos.</p>
 */
public final class ValueChecks {
    /**
     * Patrón {@code tEmail} del XSD vigente ({@code DE_Types_v150.xsd}, líneas 7 a 11), entero (I12-28, §7.3.7): el del XSD
     * de 2019 admitía {@code #}, {@code $}, {@code %} y {@code '} en la parte local y exigía dos caracteres por etiqueta
     * de dominio; el vigente no admite los primeros y acepta etiquetas de un carácter.
     */
    private static final Pattern EMAIL = Pattern.compile(
            "([0-9a-zA-Z]([0-9a-zA-Z\\.\\-_])*@([0-9a-zA-Z][0-9a-zA-Z\\-_]*\\.)+[a-zA-Z]{2,9})");
    private static final Pattern DIGITOS = Pattern.compile("[0-9]+");

    private ValueChecks() {
    }

    /**
     * Indica si un dato está presente (ver {@link ValidationContext#present(Object)}).
     *
     * @param valor el dato.
     * @return {@code true} si está presente.
     */
    public static boolean present(Object valor) {
        return ValidationContext.present(valor);
    }

    /**
     * {@code true} si el texto está ausente o tiene entre {@code min} y {@code max} caracteres.
     *
     * @param texto texto a comprobar; {@code null} cumple el formato.
     * @param min largo mínimo.
     * @param max máximo.
     * @return {@code true} si se cumple.
     */
    public static boolean length(String texto, int min, int max) {
        return texto == null || (texto.length() >= min && texto.length() <= max);
    }

    /**
     * {@code true} si el texto está ausente o son solo dígitos, entre {@code min} y {@code max}.
     *
     * @param texto texto a comprobar; {@code null} cumple el formato.
     * @param min largo mínimo.
     * @param max máximo.
     * @return {@code true} si se cumple.
     */
    public static boolean digits(String texto, int min, int max) {
        return texto == null || (DIGITOS.matcher(texto).matches() && texto.length() >= min && texto.length() <= max);
    }

    /**
     * {@code true} si el texto está presente y son solo dígitos.
     *
     * @param texto texto a comprobar; {@code null} cumple el formato.
     * @return {@code true} si se cumple.
     */
    public static boolean digitsOnly(String texto) {
        return texto != null && DIGITOS.matcher(texto).matches();
    }

    /**
     * Cantidad de cifras del valor absoluto ({@code 0} tiene 1).
     *
     * @param valor dato a comprobar.
     * @return el código del MT, o 0 si falta.
     */
    public static int digitCount(long valor) {
        return Long.toString(Math.abs(valor)).length();
    }

    /**
     * {@code true} si {@code 0 ≤ valor} y tiene a lo sumo {@code max} cifras.
     *
     * @param valor dato a comprobar.
     * @param max máximo.
     * @return {@code true} si se cumple.
     */
    public static boolean maxDigits(long valor, int max) {
        return valor >= 0 && digitCount(valor) <= max;
    }

    /**
     * Formato numérico del MT {@code N 1-e p(0-d)}: hasta {@code enteros} cifras enteras y hasta
     * {@code decimales} decimales (la escala del {@link BigDecimal}: es la que se escribe en el XML).
     *
     * <p>Una escala negativa cuenta como 0 decimales: el XML lo escribe como entero, sin exponente ({@code 1E+3} sale
     * {@code 1000}; plan JBSSIF, E7-10), y sus cifras enteras incluyen los ceros del exponente. Un valor menor que
     * 0,000001 ({@code 0.00000001}) se escribe también sin exponente y cuenta los decimales de su escala.</p>
     *
     * <p>Las cifras enteras salen de {@code precision() - scale()}, sin materializar el número (plan JBSSIF, E7-11):
     * antes se contaban con {@code setScale(0)} y {@code toPlainString()}, que con un exponente enorme
     * ({@code 1E+100000000}) no terminaban. El 0 y los valores menores que 1 tienen una cifra entera.</p>
     *
     * <p>Un importe fuera del tope de los cálculos ({@code Scales.calculable}: escala o cifras enteras por encima de
     * 1000) no cumple. Con los largos del MT el resultado es el de antes en todo valor salvo uno: el cero con un exponente
     * de más de 999 ({@code 0E+100000000}), que antes cumplía (se escribe {@code 0}) y llegaba al armado, donde las
     * sumas con su escala no terminaban (E7-11).</p>
     *
     * @param valor     número; {@code null} cumple.
     * @param enteros   cifras enteras máximas.
     * @param decimales decimales máximos.
     * @return {@code true} si está ausente o cumple.
     */
    public static boolean decimal(BigDecimal valor, int enteros, int decimales) {
        if (valor == null) {
            return true;
        }
        if (!Scales.calculable(valor)) {
            return false;
        }
        int escala = Math.max(valor.scale(), 0);
        long cifrasEnteras = valor.signum() == 0 ? 1 : Math.max(valor.precision() - (long) valor.scale(), 1);
        return escala <= decimales && cifrasEnteras <= enteros;
    }

    /**
     * {@code true} si está ausente o es mayor que cero.
     *
     * @param valor dato a comprobar.
     * @return {@code true} si se cumple.
     */
    public static boolean positive(BigDecimal valor) {
        return valor == null || valor.signum() > 0;
    }

    /**
     * {@code true} si está ausente o no es negativo.
     *
     * @param valor dato a comprobar.
     * @return {@code true} si se cumple.
     */
    public static boolean nonNegative(BigDecimal valor) {
        return valor == null || valor.signum() >= 0;
    }

    /**
     * {@code true} si está ausente o tiene a lo sumo {@code max} cifras y no es negativo.
     *
     * <p>Con más de {@code 4 × max} bits tiene más de {@code max} cifras ({@code 2^(4 max) > 10^max}), y se responde sin
     * {@code toString()}: un entero enorme barato de construir ({@code BigInteger.ONE.shiftLeft(400000000)}) no terminaba
     * (plan JBSSIF, ciclo 2 de E7-11). El resultado es el mismo para todo valor.</p>
     *
     * @param valor dato a comprobar.
     * @param max máximo.
     * @return {@code true} si se cumple.
     */
    public static boolean maxDigits(BigInteger valor, int max) {
        return valor == null || (valor.signum() >= 0 && valor.bitLength() <= 4L * max && valor.toString().length() <= max);
    }

    /**
     * Dígito verificador módulo 11 de un RUC o CDC ({@code SifenUtil.generateDv}).
     *
     * @param numero RUC o los 43 primeros dígitos del CDC.
     * @return el DV, o {@code null} si el número no es solo dígitos (no se puede calcular).
     */
    public static String computeDV(String numero) {
        if (!digitsOnly(numero)) {
            return null;
        }
        return SifenUtil.generateDv(numero);
    }

    /**
     * {@code true} si el DV corresponde al RUC, o si no se puede juzgar (RUC ausente o con letras, DV ausente: otras reglas lo reportan). /
     *
     * @param ruc RUC sin DV.
     * @param dvInformado dígito verificador informado.
     * @return {@code true} si se cumple.
     */
    public static boolean validDV(String ruc, String dvInformado) {
        String esperado = computeDV(ruc);
        if (esperado == null || dvInformado == null || dvInformado.isBlank()) {
            return true;
        }
        return esperado.equals(dvInformado.trim());
    }

    /**
     * {@code true} si es un CDC: 44 dígitos con el DV módulo 11 de los 43 primeros.
     *
     * @param cdc código de control.
     * @return {@code true} si se cumple.
     */
    public static boolean validCdc(String cdc) {
        if (cdc == null || cdc.length() != 44 || !digitsOnly(cdc)) {
            return false;
        }
        return SifenUtil.generateDv(cdc.substring(0, 43)).equals(cdc.substring(43));
    }

    /**
     * Caracteres del tipo {@code tdNumDocId} del XSD de SIFEN (v150, {@code [0-9A-Za-z\-]{1,20}}): letras,
     * dígitos y guion. El largo lo controla la regla de largo de cada campo.
     */
    private static final java.util.regex.Pattern NUMERO_DOCUMENTO = java.util.regex.Pattern.compile("[0-9A-Za-z\\-]*");

    /**
     * Indica si un número de documento de identidad tiene el formato del XSD ({@code tdNumDocId}:
     * {@code [0-9A-Za-z\-]{1,20}}; plan JBSSIF, E3-26): SIFEN rechaza con 0160 un punto, un espacio o
     * cualquier otro carácter (probado en vivo: «1.234.567» rechazado, ceros a la izquierda y letras
     * aprobados).
     *
     * @param numero número; {@code null} se acepta (la falta la informa otra regla).
     * @return {@code true} si es nulo o solo tiene caracteres admitidos (el largo lo mira otra regla).
     */
    public static boolean validDocumentNumber(String numero) {
        return numero == null || NUMERO_DOCUMENTO.matcher(numero).matches();
    }

    /**
     * {@code true} si está ausente o tiene formato de correo ({@code tEmail} del XSD vigente) y entre 3 y 80 caracteres (el
     * largo es de la librería: el XSD no lo fija).
     *
     * @param correo correo electrónico.
     * @return {@code true} si se cumple.
     */
    public static boolean validEmail(String correo) {
        return correo == null || (correo.length() >= 3 && correo.length() <= 80 && EMAIL.matcher(correo).matches());
    }
}
