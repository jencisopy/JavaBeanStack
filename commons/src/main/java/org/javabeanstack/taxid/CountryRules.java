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
import java.util.function.Predicate;

/**
 * Reglas de los identificadores fiscales de un país y deducción del tipo.
 *
 * @author Jorge Enciso
 */
class CountryRules {

    private static final TaxIdHints NO_HINTS = new TaxIdHints(null, null, null, null);

    private final String country;
    private final List<TaxIdRule> rules;

    /**
     * Crea las reglas de un país.
     *
     * @param country país, ISO 3166-1 alfa-2.
     * @param rules reglas de sus tipos, en el orden en que se ofrecen.
     */
    CountryRules(String country, TaxIdRule... rules) {
        this.country = country;
        this.rules = List.of(rules);
    }

    final String country() {
        return country;
    }

    final List<TaxIdType> types() {
        return types(rules);
    }

    /**
     * Busca la regla de un tipo.
     *
     * @param typeCode sigla del tipo.
     * @return la regla o nulo si el país no tiene ese tipo.
     */
    final TaxIdRule find(String typeCode) {
        for (TaxIdRule rule : rules) {
            if (isType(rule, typeCode)) {
                return rule;
            }
        }
        return null;
    }

    /**
     * Formatea un identificador recortado según el tipo indicado. Con el tipo
     * vacío delega en {@link #formatUntyped(String)}; si la sigla no pertenece al
     * país devuelve el valor sin alterar.
     *
     * @param typeCode sigla del tipo; admite nulo o vacío.
     * @param trimmed valor ya recortado ({@code trim}), no nulo.
     * @return valor formateado o {@code trimmed}.
     */
    final String formatEntry(String typeCode, String trimmed) {
        if (trimmed.isEmpty()) {
            return "";
        }
        if (typeCode == null || typeCode.trim().isEmpty()) {
            return formatUntyped(trimmed);
        }
        TaxIdRule rule = find(typeCode);
        return rule == null ? trimmed : rule.formatEntry(trimmed);
    }

    /**
     * Formatea un identificador recortado cuando no se informó el tipo.
     *
     * @param trimmed valor ya recortado ({@code trim}), no nulo ni vacío.
     * @return valor formateado o {@code trimmed}.
     */
    String formatUntyped(String trimmed) {
        return trimmed;
    }

    /**
     * Clase de sujeto que indica el propio número. Es un indicio para deducir el
     * tipo; nunca rechaza.
     *
     * @param canonical forma canónica.
     * @return clase de sujeto o nulo si el número no la indica.
     */
    TaxIdSubject impliedSubject(String canonical) {
        return null;
    }

    /**
     * Deduce el tipo aplicando los criterios en el orden de
     * {@link TaxIdDeductionSource} y se detiene en el primero que deja uno solo. Si
     * hay un único candidato y su formato no es concluyente
     * ({@link TaxIdRule#isConclusive(String)}), solo se deduce si la clase de
     * sujeto coincide con la que exige el tipo (persona física para tipos
     * {@link TaxIdSubject#PERSON}; persona jurídica en los demás casos).
     *
     * @param value valor no vacío.
     * @param hints datos del registro; puede ser nulo.
     * @return tipo deducido, o sin tipo y con los candidatos.
     */
    final TaxIdDeduction deduce(String value, TaxIdHints hints) {
        TaxIdHints data = hints == null ? NO_HINTS : hints;
        List<TaxIdRule> candidates = filter(rules, rule -> rule.matchesFormat(value));
        if (candidates.isEmpty()) {
            return undetermined(candidates);
        }
        boolean severalByFormat = candidates.size() > 1;
        if (!severalByFormat && candidates.get(0).isConclusive(value)) {
            return deduced(candidates.get(0), TaxIdDeductionSource.FORMAT, candidates);
        }
        //Un formato no concluyente exige confirmar la clase de sujeto del candidato único.
        if (!severalByFormat) {
            TaxIdSubject required = candidates.get(0).type().subject() == TaxIdSubject.PERSON
                    ? TaxIdSubject.PERSON : TaxIdSubject.ENTITY;
            if (data.subject() != required) {
                return undetermined(candidates);
            }
        }
        //El verificador solo desempata si se puede comprobar en todos los candidatos.
        if (severalByFormat && allHaveCheckDigit(candidates, value)) {
            List<TaxIdRule> matching = filter(candidates, rule -> matchesCheckDigit(rule, value));
            if (matching.size() == 1) {
                return deduced(matching.get(0), TaxIdDeductionSource.CHECK_DIGIT, candidates);
            }
        }
        List<TaxIdRule> byDocument = filter(candidates, rule -> isType(rule, data.documentType()));
        if (!byDocument.isEmpty()) {
            return deduced(byDocument.get(0), TaxIdDeductionSource.DOCUMENT_TYPE, candidates);
        }
        if (!severalByFormat) {
            return deduced(candidates.get(0), TaxIdDeductionSource.SUBJECT, candidates);
        }
        TaxIdSubject implied = impliedSubject(candidates.get(0).normalize(value));
        TaxIdSubject subject = implied == null ? data.subject() : implied;
        List<TaxIdRule> bySubject = filter(candidates, rule -> isFor(rule, subject));
        if (isKnown(subject) && bySubject.size() == 1) {
            return deduced(bySubject.get(0), TaxIdDeductionSource.SUBJECT, candidates);
        }
        if (Boolean.TRUE.equals(data.taxpayer())) {
            List<TaxIdRule> byDefault = filter(candidates, rule -> isType(rule, data.countryDefaultType()));
            if (!byDefault.isEmpty()) {
                return deduced(byDefault.get(0), TaxIdDeductionSource.TAXPAYER, candidates);
            }
        }
        return undetermined(candidates);
    }

    private static boolean isType(TaxIdRule rule, String typeCode) {
        return typeCode != null && rule.type().code().equals(TaxIdRule.toUpperAscii(typeCode.trim()));
    }

    private static boolean isKnown(TaxIdSubject subject) {
        return subject == TaxIdSubject.PERSON || subject == TaxIdSubject.ENTITY;
    }

    private static boolean isFor(TaxIdRule rule, TaxIdSubject subject) {
        return rule.type().subject() == TaxIdSubject.ANY || rule.type().subject() == subject;
    }

    private static boolean allHaveCheckDigit(List<TaxIdRule> rules, String value) {
        for (TaxIdRule rule : rules) {
            if (!rule.hasCheckDigit(rule.normalize(value))) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesCheckDigit(TaxIdRule rule, String value) {
        String canonical = rule.normalize(value);
        return rule.hasCheckDigit(canonical) && rule.matchesCheckDigit(canonical);
    }

    private static TaxIdDeduction deduced(TaxIdRule rule, TaxIdDeductionSource source,
            List<TaxIdRule> candidates) {
        return new TaxIdDeduction(rule.type(), source, types(candidates));
    }

    private static TaxIdDeduction undetermined(List<TaxIdRule> candidates) {
        return new TaxIdDeduction(null, TaxIdDeductionSource.NONE, types(candidates));
    }

    private static List<TaxIdRule> filter(List<TaxIdRule> rules, Predicate<TaxIdRule> condition) {
        List<TaxIdRule> result = new ArrayList<>();
        for (TaxIdRule rule : rules) {
            if (condition.test(rule)) {
                result.add(rule);
            }
        }
        return result;
    }

    private static List<TaxIdType> types(List<TaxIdRule> rules) {
        List<TaxIdType> result = new ArrayList<>();
        for (TaxIdRule rule : rules) {
            result.add(rule.type());
        }
        return List.copyOf(result);
    }
}
