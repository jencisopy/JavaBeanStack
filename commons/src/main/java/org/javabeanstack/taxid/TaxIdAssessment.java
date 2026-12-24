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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Evaluación de un identificador fiscal tal como está en un registro: valida
 * contra su tipo y, si el registro no lo tiene, lo deduce o valida lo que los
 * tipos posibles tienen en común.
 *
 * <p>Es la parte de la política de guardado que no depende de la aplicación: qué
 * tipo rige y si el resultado es una falta. Los mensajes, los parámetros y saber
 * si el registro es nuevo o cambió son de quien llama.</p>
 *
 * @param value identificador evaluado, sin los espacios de los extremos; vacío si
 * no hay.
 * @param typeCode sigla que rige: la informada o la deducida; nula si no hay un
 * único tipo posible.
 * @param deduced verdadero si la sigla no estaba informada y se dedujo.
 * @param result resultado de la validación. Sin sigla, su tipo es solo uno de los
 * posibles y sirve para explicar la falta: no se graba.
 *
 * @author Jorge Enciso
 */
public record TaxIdAssessment(String value, String typeCode, boolean deduced, TaxIdResult result) {

    /**
     * Evalúa un identificador fiscal.
     *
     * @param countryCode código ISO del país emisor.
     * @param typeCode sigla del tipo; vacía si el registro no lo tiene.
     * @param value identificador fiscal.
     * @param hints datos del registro para deducir el tipo; puede ser nulo.
     * @return la evaluación, nunca nula.
     */
    public static TaxIdAssessment of(String countryCode, String typeCode, String value, TaxIdHints hints) {
        String number = value == null ? "" : value.trim();
        if (typeCode != null && !typeCode.trim().isEmpty()) {
            return new TaxIdAssessment(number, typeCode.trim(), false, TaxIds.validate(countryCode, typeCode, value));
        }
        TaxIdDeduction deduction = TaxIds.deduce(countryCode, value, hints);
        if (deduction.type() != null) {
            String code = deduction.type().code();
            return new TaxIdAssessment(number, code, true, TaxIds.validate(countryCode, code, value));
        }
        return new TaxIdAssessment(number, null, false, validateCommon(countryCode, value, deduction.candidates()));
    }

    /**
     * Indica si la evaluación es una falta: un rechazo o una advertencia, según
     * el caso.
     *
     * @return verdadero si el identificador no es válido para el tipo que rige.
     */
    public boolean isInvalid() {
        return result.status() == TaxIdStatus.INVALID;
    }

    /**
     * Indica si el dígito verificador no coincide en un tipo donde solo se
     * advierte.
     *
     * @return verdadero si corresponde advertir y nunca rechazar.
     */
    public boolean isCheckDigitWarning() {
        return result.status() == TaxIdStatus.VALID && result.cause() == TaxIdCause.CHECK_DIGIT;
    }

    /**
     * Indica si dos evaluaciones son del mismo identificador: el mismo valor, el
     * mismo país y el mismo tipo. Informar el tipo que ya se deducía no es un
     * cambio.
     *
     * @param other la evaluación de los datos guardados.
     * @return verdadero si el identificador no cambió.
     */
    public boolean isSameAs(TaxIdAssessment other) {
        return other != null && value.equals(other.value) && Objects.equals(typeCode, other.typeCode)
                && Objects.equals(result.country(), other.result.country());
    }

    /**
     * Valida el número nuevo de un registro existente que se quedó sin tipo
     * contra el tipo que regía antes o, si el número anterior admitía varios,
     * contra todos ellos: es una falta solo si no es válido para ninguno. Se usa
     * solo si el número cambió y el país es el mismo. Así, equivocar el largo no
     * hace pasar por indeterminado a un número que dejó de ser válido.
     *
     * @param previous la evaluación de los datos guardados; puede ser nula.
     * @return la falta contra el tipo anterior (el primero, si eran varios), sin
     * sigla porque no corresponde grabarla; en los demás casos, esta misma
     * evaluación.
     */
    public TaxIdAssessment orPreviousType(TaxIdAssessment previous) {
        if (typeCode != null || previous == null || value.equals(previous.value)
                || !Objects.equals(result.country(), previous.result.country())) {
            return this;
        }
        TaxIdResult failure = null;
        for (String code : previous.possibleTypes()) {
            TaxIdResult byPrevious = TaxIds.validate(result.country(), code, value);
            if (byPrevious.status() != TaxIdStatus.INVALID) {
                return this;
            }
            failure = failure == null ? byPrevious : failure;
        }
        return failure == null ? this : new TaxIdAssessment(value, null, false, failure);
    }

    /**
     * Indica si hay que pedir el tipo de un registro existente porque el cambio lo
     * dejó sin ninguno: cambió el país o se vació el tipo informado, hay número y
     * no se deduce de qué tipo es. Si el número sirve para varios tipos del país
     * no se pide, y si estaba igual antes, tampoco.
     *
     * @param previous la evaluación de los datos guardados; puede ser nula.
     * @return verdadero si falta el tipo; falso si {@link #orPreviousType} ya da
     * una falta más precisa.
     */
    public boolean isTypeMissingAfter(TaxIdAssessment previous) {
        if (previous == null || result.cause() != TaxIdCause.TYPE_REQUIRED) {
            return false;
        }
        boolean typeCleared = previous.typeCode != null && !previous.deduced;
        return (typeCleared || !Objects.equals(result.country(), previous.result.country()))
                && !orPreviousType(previous).isInvalid();
    }

    /** El tipo que rige o, si no hay uno solo, los varios que admite el número. */
    private List<String> possibleTypes() {
        if (typeCode != null) {
            return List.of(typeCode);
        }
        List<TaxIdType> candidates = TaxIds.deduce(result.country(), value, null).candidates();
        return candidates.size() < 2 ? List.of() : candidates.stream().map(TaxIdType::code).toList();
    }

    /**
     * Compara dos números por su forma canónica, los dos con el mismo tipo. Sin
     * tipo se usa el primero de los posibles para el primer valor.
     *
     * @param countryCode código ISO del país emisor.
     * @param typeCode sigla del tipo; puede ser vacía.
     * @param value un número.
     * @param other el número con el que se compara.
     * @return verdadero si son el mismo número.
     */
    public static boolean sameNumber(String countryCode, String typeCode, String value, String other) {
        String code = typeCode;
        if (code == null || code.trim().isEmpty()) {
            List<TaxIdType> candidates = TaxIds.deduce(countryCode, value, null).candidates();
            code = candidates.isEmpty() ? null : candidates.get(0).code();
        }
        return TaxIds.canonical(countryCode, code, value)
                .equals(TaxIds.canonical(countryCode, code, other));
    }

    /**
     * Valida lo que no depende del tipo: con varios candidatos es una falta solo
     * si lo es en todos; sin candidatos, solo si ningún tipo del país admite sus
     * caracteres (el número puede ser de un documento que no es fiscal).
     */
    private static TaxIdResult validateCommon(String countryCode, String value, List<TaxIdType> candidates) {
        TaxIdResult undetermined = TaxIds.validate(countryCode, null, value);
        if (undetermined.cause() != TaxIdCause.TYPE_REQUIRED || candidates.size() == 1) {
            return undetermined;
        }
        boolean noCandidates = candidates.isEmpty();
        List<TaxIdResult> results = new ArrayList<>();
        for (TaxIdType type : noCandidates ? TaxIds.getTypes(countryCode) : candidates) {
            TaxIdResult result = TaxIds.validate(countryCode, type.code(), value);
            if (result.status() != TaxIdStatus.INVALID
                    || noCandidates && result.cause() != TaxIdCause.CHARSET) {
                return noCandidates ? undetermined : result;
            }
            results.add(result);
        }
        return results.get(0);
    }
}
