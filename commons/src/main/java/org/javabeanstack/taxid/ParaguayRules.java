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
 * Identificadores fiscales de Paraguay: RUC y cédula de identidad. El guion los
 * distingue.
 *
 * <p>No limita la longitud: el tope lo pone cada campo donde se graba.</p>
 *
 * @author Jorge Enciso
 */
final class ParaguayRules extends CountryRules {

    private static final String COUNTRY = "PY";
    private static final String VERSION = "2026-12-23";
    private static final int MAX_WEIGHT = 11;
    private static final Pattern RUC_CHARSET = Pattern.compile("[0-9A-Za-z-]*");
    private static final Pattern RUC_STRUCTURE = Pattern.compile("[0-9A-Za-z]+-[0-9]");
    private static final Pattern CED_STRUCTURE = Pattern.compile("[0-9]+");

    ParaguayRules() {
        super(COUNTRY, new Ruc(), new Cedula());
    }

    @Override
    String formatUntyped(String trimmed) {
        return trimmed.indexOf('-') >= 0 ? cleanRuc(trimmed) : cleanCedula(trimmed);
    }

    private static String cleanRuc(String trimmed) {
        if (trimmed.indexOf('-') < 0) {
            return trimmed;
        }
        String cleaned = stripDotsAndSpaces(trimmed);
        return RUC_STRUCTURE.matcher(cleaned).matches() ? cleaned : trimmed;
    }

    private static String cleanCedula(String trimmed) {
        String cleaned = stripDotsAndSpaces(trimmed);
        return CED_STRUCTURE.matcher(cleaned).matches() ? cleaned : trimmed;
    }

    private static String stripDotsAndSpaces(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c != '.' && c != ' ') {
                result.append(c);
            }
        }
        return result.toString();
    }

    /**
     * Base, guion y un dígito verificador. La base admite letras, que entran al
     * cálculo por su código; por eso no se pasa a mayúsculas.
     */
    private static final class Ruc extends TaxIdRule {

        Ruc() {
            super(new TaxIdType(COUNTRY, "RUC", "RUC", TaxIdSubject.ANY, "",
                    "Número, guion y dígito verificador",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, true, VERSION));
        }

        @Override
        String normalize(String value) {
            return value.trim();
        }

        @Override
        String formatEntry(String trimmed) {
            return cleanRuc(trimmed);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            if (!RUC_CHARSET.matcher(canonical).matches()) {
                return TaxIdCause.CHARSET;
            }
            return RUC_STRUCTURE.matcher(canonical).matches() ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            int hyphen = canonical.length() - 2;
            return TaxIdCheckDigits.paraguay(canonical.substring(0, hyphen), MAX_WEIGHT)
                    == canonical.charAt(hyphen + 1) - '0';
        }
    }

    /** Solo dígitos, sin dígito verificador. */
    private static final class Cedula extends TaxIdRule {

        Cedula() {
            super(new TaxIdType(COUNTRY, "CED", "Cédula de identidad", TaxIdSubject.PERSON, "",
                    "Solo números, sin puntos", TaxIdLevel.STRUCTURE, false, VERSION));
        }

        @Override
        String normalize(String value) {
            return value.trim();
        }

        @Override
        String formatEntry(String trimmed) {
            return cleanCedula(trimmed);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            return CED_STRUCTURE.matcher(canonical).matches() ? TaxIdCause.NONE : TaxIdCause.CHARSET;
        }
    }
}
