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

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Identificador fiscal de México: RFC, de 13 posiciones en personas físicas y 12
 * en morales.
 *
 * <p>Fuentes: documentación técnica del SAT (patrón oficial) y ficha de México en
 * la OCDE. La fecha se comprueba solo hasta donde llega el patrón. El algoritmo del
 * último carácter viene de fuentes secundarias: solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class MexicoRules extends CountryRules {

    private static final String COUNTRY = "MX";
    private static final String VERSION = "2026-12-23";

    MexicoRules() {
        super(COUNTRY, new Rfc());
    }

    /** Es el único tipo que admite {@code Ñ} y {@code &}: están en el patrón oficial. */
    private static final class Rfc extends CompactTaxIdRule {

        private static final int ENTITY_LENGTH = 12;
        private static final int PERSON_LENGTH = 13;
        private static final Pattern CHARSET = Pattern.compile("[0-9A-Z\u00d1&]*");
        /** Letras, fecha aammdd y homoclave. */
        private static final Pattern STRUCTURE = Pattern.compile(
                "[A-Z\u00d1&]{3,4}[0-9]{2}(0[1-9]|1[0-2])(0[1-9]|[12][0-9]|3[01])[A-Z0-9]{3}");
        /** Claves genéricas del SAT: público en general y extranjeros. */
        private static final Set<String> GENERIC = Set.of("XAXX010101000", "XEXX010101000");
        /** El valor de cada carácter es su posición. */
        private static final String VALUES = "0123456789ABCDEFGHIJKLMN&OPQRSTUVWXYZ \u00d1";

        Rfc() {
            super(new TaxIdType(COUNTRY, "RFC", "RFC", TaxIdSubject.ANY, "",
                    "3 o 4 letras, fecha (aammdd) y 3 letras o números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    " -", CHARSET, ENTITY_LENGTH, PERSON_LENGTH);
        }

        @Override
        String normalize(String value) {
            return super.normalize(value).replace('\u00f1', '\u00d1');
        }

        @Override
        String formatEntry(String trimmed) {
            return toUpperAscii(trimmed).replace('\u00f1', '\u00d1');
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }

        /** Las claves genéricas no son de un contribuyente: su último carácter no es un verificador. */
        @Override
        boolean hasCheckDigit(String canonical) {
            return !GENERIC.contains(canonical);
        }

        /**
         * Módulo 11 con pesos de 13 a 2; al de 12 posiciones se le antepone un
         * espacio. El verificador es 11 menos el resto: 10 se escribe {@code A} y
         * 11, {@code 0}.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            String padded = canonical.length() == ENTITY_LENGTH ? " " + canonical : canonical;
            int last = PERSON_LENGTH - 1;
            int total = 0;
            for (int i = 0; i < last; i++) {
                total += VALUES.indexOf(padded.charAt(i)) * (PERSON_LENGTH - i);
            }
            int expected = (11 - total % 11) % 11;
            return padded.charAt(last) == VALUES.charAt(expected);
        }
    }
}
