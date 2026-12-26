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
import java.util.regex.Pattern;

/**
 * Regla de un tipo que admite uno o varios prefijos de país opcionales y,
 * cuando la ficha lo prevé, uno o varios sufijos opcionales. La forma canónica
 * no lleva ni prefijo ni sufijo.
 *
 * <p>El prefijo (y el eventual sufijo) se quita únicamente cuando lo que queda
 * tiene un largo admitido por el tipo ({@link #isAllowedLength(int)}); así, un
 * identificador válido sin prefijo que empiece por las mismas letras no se
 * recorta por error.</p>
 *
 * @author Jorge Enciso
 */
class PrefixedTaxIdRule extends CompactTaxIdRule {

    /** Separadores habituales de los identificadores europeos. */
    static final String DEFAULT_SEPARATORS = " .-/";

    private final List<String> prefixes;
    private final List<String> suffixes;
    private final int minLength;
    private final int maxLength;

    /**
     * Crea la regla con prefijos, sufijos, separadores y rango de longitud.
     *
     * @param type tipo.
     * @param prefixes prefijos admitidos (por ejemplo {@code ES}, {@code EL},
     * {@code CHE}).
     * @param suffixes sufijos admitidos (por ejemplo {@code MWST}, {@code MVA});
     * vacía si no lleva.
     * @param separators símbolos que se admiten y se quitan al normalizar.
     * @param charset caracteres admitidos en la forma canónica, en mayúsculas.
     * @param minLength longitud mínima canónica.
     * @param maxLength longitud máxima canónica.
     */
    PrefixedTaxIdRule(TaxIdType type, List<String> prefixes, List<String> suffixes,
            String separators, Pattern charset, int minLength, int maxLength) {
        super(type, separators, charset, minLength, maxLength);
        this.prefixes = normalizeAffixes(prefixes);
        this.suffixes = normalizeAffixes(suffixes);
        this.minLength = minLength;
        this.maxLength = maxLength;
    }

    /**
     * Crea la regla con varios prefijos, separadores habituales y rango de
     * longitud.
     *
     * @param type tipo.
     * @param prefixes prefijos admitidos.
     * @param charset caracteres admitidos en la forma canónica.
     * @param minLength longitud mínima canónica.
     * @param maxLength longitud máxima canónica.
     */
    PrefixedTaxIdRule(TaxIdType type, List<String> prefixes, Pattern charset, int minLength, int maxLength) {
        this(type, prefixes, List.of(), DEFAULT_SEPARATORS, charset, minLength, maxLength);
    }

    /**
     * Crea la regla con varios prefijos, separadores habituales y longitud
     * fija.
     *
     * @param type tipo.
     * @param prefixes prefijos admitidos.
     * @param charset caracteres admitidos en la forma canónica.
     * @param length longitud canónica.
     */
    PrefixedTaxIdRule(TaxIdType type, List<String> prefixes, Pattern charset, int length) {
        this(type, prefixes, List.of(), DEFAULT_SEPARATORS, charset, length, length);
    }

    /**
     * Crea la regla con un prefijo, sufijos opcionales, separadores habituales
     * y longitud fija.
     *
     * @param type tipo.
     * @param prefix prefijo admitido.
     * @param suffixes sufijos admitidos.
     * @param charset caracteres admitidos en la forma canónica.
     * @param length longitud canónica.
     */
    PrefixedTaxIdRule(TaxIdType type, String prefix, List<String> suffixes, Pattern charset, int length) {
        this(type, List.of(prefix), suffixes, DEFAULT_SEPARATORS, charset, length, length);
    }

    /**
     * Crea la regla con un prefijo, separadores habituales y rango de longitud.
     *
     * @param type tipo.
     * @param prefix prefijo admitido.
     * @param charset caracteres admitidos en la forma canónica.
     * @param minLength longitud mínima canónica.
     * @param maxLength longitud máxima canónica.
     */
    PrefixedTaxIdRule(TaxIdType type, String prefix, Pattern charset, int minLength, int maxLength) {
        this(type, List.of(prefix), List.of(), DEFAULT_SEPARATORS, charset, minLength, maxLength);
    }

    /**
     * Crea la regla con un prefijo, separadores habituales y longitud fija.
     *
     * @param type tipo.
     * @param prefix prefijo admitido.
     * @param charset caracteres admitidos en la forma canónica.
     * @param length longitud canónica.
     */
    PrefixedTaxIdRule(TaxIdType type, String prefix, Pattern charset, int length) {
        this(type, List.of(prefix), List.of(), DEFAULT_SEPARATORS, charset, length, length);
    }

    /**
     * Indica si una longitud sin prefijo ni sufijo es admitida por el tipo. Un
     * tipo con largos no contiguos puede redefinirlo.
     *
     * @param length longitud a evaluar.
     * @return verdadero si el tipo admite esa longitud.
     */
    boolean isAllowedLength(int length) {
        return length >= minLength && length <= maxLength;
    }

    @Override
    String normalize(String value) {
        String cleaned = super.normalize(value);
        boolean matchedSuffix = false;
        for (String suffix : suffixes) {
            if (cleaned.endsWith(suffix)) {
                matchedSuffix = true;
                String withoutSuffix = cleaned.substring(0, cleaned.length() - suffix.length());
                String withoutPrefixAndSuffix = stripPrefixOrNull(withoutSuffix);
                if (withoutPrefixAndSuffix != null) {
                    return withoutPrefixAndSuffix;
                }
                if (isAllowedLength(withoutSuffix.length())
                        && (!startsWithPrefix(withoutSuffix)
                        || checkStructure(withoutSuffix) == TaxIdCause.NONE)) {
                    return withoutSuffix;
                }
            }
        }
        return matchedSuffix ? cleaned : stripPrefix(cleaned);
    }

    @Override
    TaxIdCause checkStructure(String canonical) {
        TaxIdCause cause = super.checkStructure(canonical);
        return cause == TaxIdCause.NONE && !isAllowedLength(canonical.length())
                ? TaxIdCause.LENGTH : cause;
    }

    private String stripPrefix(String value) {
        String stripped = stripPrefixOrNull(value);
        return stripped != null ? stripped : value;
    }

    private String stripPrefixOrNull(String value) {
        for (String prefix : prefixes) {
            if (value.startsWith(prefix)) {
                String candidate = value.substring(prefix.length());
                if (isAllowedLength(candidate.length())) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private boolean startsWithPrefix(String value) {
        for (String prefix : prefixes) {
            if (value.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> normalizeAffixes(List<String> affixes) {
        List<String> result = new ArrayList<>(affixes.size());
        for (String affix : affixes) {
            String normalized = toUpperAscii(affix.trim());
            if (normalized.isEmpty()) {
                throw new IllegalArgumentException("Empty affix");
            }
            result.add(normalized);
        }
        return List.copyOf(result);
    }
}
