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

import java.util.regex.Pattern;

/**
 * Regla de validación de un tipo de identificador fiscal.
 *
 * @author Jorge Enciso
 */
abstract class TaxIdRule {

    /** Solo dígitos ASCII. */
    static final Pattern DIGITS = Pattern.compile("[0-9]*");
    /** Dígitos y mayúsculas ASCII. */
    static final Pattern DIGITS_AND_LETTERS = Pattern.compile("[0-9A-Z]*");

    private final TaxIdType type;

    TaxIdRule(TaxIdType type) {
        this.type = type;
    }

    final TaxIdType type() {
        return type;
    }

    /**
     * Lleva el valor a su forma canónica: sin la puntuación que el tipo admite.
     * No quita otros símbolos: los rechaza {@link #checkStructure(String)}.
     *
     * @param value valor ingresado, no nulo.
     * @return forma canónica.
     */
    abstract String normalize(String value);

    /**
     * Comprueba caracteres, longitud y forma.
     *
     * @param canonical forma canónica.
     * @return causa del rechazo o {@link TaxIdCause#NONE}.
     */
    abstract TaxIdCause checkStructure(String canonical);

    /**
     * Indica si este valor lleva un dígito verificador que se pueda comprobar.
     *
     * @param canonical forma canónica, de estructura correcta.
     * @return verdadero si hay dígito verificador.
     */
    boolean hasCheckDigit(String canonical) {
        return type.level() == TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT;
    }

    /**
     * Comprueba el dígito verificador. Solo se llama si
     * {@link #hasCheckDigit(String)} es verdadero.
     *
     * @param canonical forma canónica, de estructura correcta.
     * @return verdadero si coincide.
     */
    boolean matchesCheckDigit(String canonical) {
        return true;
    }

    /**
     * Forma de presentación de un valor de estructura correcta: con la máscara
     * del tipo o, si no tiene, la forma canónica.
     *
     * <p>Cada {@code X} o {@code D} de la máscara toma un carácter de la forma
     * canónica, así que las dos tienen que medir lo mismo. Un tipo de largo
     * variable declara la máscara vacía o redefine este método.</p>
     *
     * @param canonical forma canónica.
     * @return valor para mostrar.
     */
    String format(String canonical) {
        if (type.mask().isEmpty()) {
            return canonical;
        }
        StringBuilder result = new StringBuilder();
        int next = 0;
        for (char c : type.mask().toCharArray()) {
            result.append(c == 'X' || c == 'D' ? canonical.charAt(next++) : c);
        }
        return result.toString();
    }

    /**
     * Formatea un valor recortado para su presentación en un campo de entrada.
     *
     * <p>Si el tipo tiene máscara, la aplica únicamente cuando el valor ya cumple
     * la estructura de la regla; si no tiene máscara, pasa las letras ASCII a
     * mayúsculas.</p>
     *
     * @param trimmed valor ya recortado ({@code trim}), no nulo ni vacío.
     * @return valor formateado o {@code trimmed}.
     */
    String formatEntry(String trimmed) {
        if (type.mask().isEmpty()) {
            return toUpperAscii(trimmed);
        }
        String canonical = normalize(trimmed);
        return checkStructure(canonical) == TaxIdCause.NONE ? format(canonical) : trimmed;
    }

    /**
     * Indica si, siendo este el único tipo cuyo formato cumple el valor, alcanza
     * para deducirlo. Es falso cuando el formato por sí solo no basta (por ejemplo,
     * comparte forma con un documento que no es fiscal o aplica solo a una clase de
     * sujeto); en ese caso solo se deduce si el sujeto es {@link TaxIdSubject#PERSON}
     * para un tipo de persona física, o {@link TaxIdSubject#ENTITY} en los demás
     * casos.
     *
     * @param value valor ingresado.
     * @return verdadero si el formato alcanza.
     */
    boolean isConclusive(String value) {
        return true;
    }

    final boolean matchesFormat(String value) {
        return checkStructure(normalize(value)) == TaxIdCause.NONE;
    }

    /**
     * Valida un valor no vacío.
     *
     * @param value valor ingresado.
     * @return resultado de la validación.
     */
    final TaxIdResult validate(String value) {
        String canonical = normalize(value);
        TaxIdCause cause = checkStructure(canonical);
        if (cause != TaxIdCause.NONE) {
            return result(TaxIdStatus.INVALID, TaxIdLevel.NONE, canonical, value.trim(), cause);
        }
        String display = format(canonical);
        if (!hasCheckDigit(canonical)) {
            return result(TaxIdStatus.VALID, TaxIdLevel.STRUCTURE, canonical, display, TaxIdCause.NONE);
        }
        if (matchesCheckDigit(canonical)) {
            return result(TaxIdStatus.VALID, TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT,
                    canonical, display, TaxIdCause.NONE);
        }
        if (type.checkDigitBlocking()) {
            return result(TaxIdStatus.INVALID, TaxIdLevel.STRUCTURE,
                    canonical, value.trim(), TaxIdCause.CHECK_DIGIT);
        }
        return result(TaxIdStatus.VALID, TaxIdLevel.STRUCTURE, canonical, display, TaxIdCause.CHECK_DIGIT);
    }

    private TaxIdResult result(TaxIdStatus status, TaxIdLevel level, String canonical,
            String display, TaxIdCause cause) {
        return new TaxIdResult(status, level, type.country(), type, canonical, display, cause,
                type.ruleVersion());
    }

    /**
     * Quita los espacios de los extremos y los separadores, y pasa a mayúsculas.
     *
     * @param value valor ingresado, no nulo.
     * @param separators símbolos que se quitan en cualquier posición.
     * @return valor sin separadores.
     */
    static String strip(String value, String separators) {
        StringBuilder result = new StringBuilder();
        for (char c : value.trim().toCharArray()) {
            if (separators.indexOf(c) < 0) {
                result.append(c);
            }
        }
        return toUpperAscii(result.toString());
    }

    /**
     * Pasa a mayúsculas solo las letras ASCII. {@code String.toUpperCase} no
     * sirve acá: convierte en ASCII caracteres que no lo son (la i sin punto en
     * {@code I}) y los daría por buenos.
     *
     * @param value texto.
     * @return texto en mayúsculas.
     */
    static String toUpperAscii(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            result.append(c >= 'a' && c <= 'z' ? (char) (c - 'a' + 'A') : c);
        }
        return result.toString();
    }
}
