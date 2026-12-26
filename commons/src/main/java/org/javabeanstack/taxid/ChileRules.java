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
 * Identificador fiscal de Chile: RUT. El RUN de una persona es su mismo número.
 *
 * <p>Fuentes: ficha de Chile en la OCDE, redactada por el SII, para la estructura
 * y el verificador; la serie de pesos viene de fuentes secundarias
 * coincidentes.</p>
 *
 * @author Jorge Enciso
 */
final class ChileRules extends CountryRules {

    private static final String COUNTRY = "CL";
    private static final String VERSION = "2026-12-23";
    private static final int MAX_WEIGHT = 7;
    private static final Pattern CHARSET = Pattern.compile("[0-9K-]*");
    private static final Pattern STRUCTURE = Pattern.compile("[0-9]+[0-9K]");
    /** Ocho dígitos y el verificador. */
    private static final int MAX_LENGTH = 9;

    ChileRules() {
        super(COUNTRY, new Rut());
    }

    /**
     * Hasta ocho dígitos y un verificador, que puede ser {@code K}. El guion que
     * los separa puede faltar; por eso la forma canónica no lo lleva.
     */
    private static final class Rut extends TaxIdRule {

        Rut() {
            super(new TaxIdType(COUNTRY, "RUT", "RUT", TaxIdSubject.ANY, "",
                    "Hasta 8 números, guion y verificador (0 a 9 o K): XX.XXX.XXX-D",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, true, VERSION));
        }

        /** Quita solo el guion del verificador; uno en otra posición se rechaza. */
        @Override
        String normalize(String value) {
            String result = toUpperAscii(value.trim().replace(".", ""));
            int hyphen = result.length() - 2;
            if (hyphen >= 0 && result.charAt(hyphen) == '-') {
                return result.substring(0, hyphen) + result.substring(hyphen + 1);
            }
            return result;
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            if (!CHARSET.matcher(canonical).matches()) {
                return TaxIdCause.CHARSET;
            }
            if (!STRUCTURE.matcher(canonical).matches()) {
                return TaxIdCause.STRUCTURE;
            }
            return canonical.length() > MAX_LENGTH ? TaxIdCause.LENGTH : TaxIdCause.NONE;
        }

        /** El verificador es 11 menos el resto: 10 se escribe {@code K} y 11, {@code 0}. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int last = canonical.length() - 1;
            int remainder = TaxIdCheckDigits.modulo11Remainder(canonical.substring(0, last), MAX_WEIGHT);
            char expected = remainder == 1 ? 'K' : (char) ('0' + (11 - remainder) % 11);
            return canonical.charAt(last) == expected;
        }

        /** Separa los miles con puntos y el verificador con guion. */
        @Override
        String format(String canonical) {
            int last = canonical.length() - 1;
            StringBuilder result = new StringBuilder(canonical.substring(0, last));
            for (int i = last - 3; i > 0; i -= 3) {
                result.insert(i, '.');
            }
            return result.append('-').append(canonical.charAt(last)).toString();
        }

        /**
         * Formatea a {@code XX.XXX.XXX-D} solo cuando el usuario escribió el guion;
         * sin guion devuelve el valor sin insertar puntos ni guion.
         */
        @Override
        String formatEntry(String trimmed) {
            if (trimmed.indexOf('-') < 0) {
                return trimmed;
            }
            String canonical = normalize(trimmed.replace(" ", ""));
            return checkStructure(canonical) == TaxIdCause.NONE ? format(canonical) : trimmed;
        }
    }
}
