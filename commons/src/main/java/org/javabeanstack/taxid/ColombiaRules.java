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
 * Identificador fiscal de Colombia: NIT, de personas naturales y jurídicas.
 *
 * <p>Fuentes: DIAN, instructivo del RUT (IN-CAC-0237), y ficha de Colombia en la
 * OCDE. Los rangos por clase de contribuyente no rechazan, porque hay números
 * migrados que no los siguen. El algoritmo del verificador viene de fuentes
 * secundarias: solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class ColombiaRules extends CountryRules {

    private static final String COUNTRY = "CO";
    private static final String VERSION = "2026-12-23";

    ColombiaRules() {
        super(COUNTRY, new Nit());
    }

    /**
     * Número de 1 a 13 dígitos y, opcional, guion y un dígito de verificación.
     * Sin guion no se puede saber si el último dígito es el de verificación: todo
     * es el número.
     */
    private static final class Nit extends CompactTaxIdRule {

        private static final Pattern CHARSET = Pattern.compile("[0-9-]*");
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]+(-[0-9])?");
        private static final int MAX_BASE_LENGTH = 13;
        /** Pesos de derecha a izquierda. */
        private static final int[] WEIGHTS = {3, 7, 13, 17, 19, 23, 29, 37, 41, 43, 47, 53, 59, 67, 71};

        Nit() {
            super(new TaxIdType(COUNTRY, "NIT", "NIT", TaxIdSubject.ANY, "",
                    "Hasta 13 números y, si lo tiene, guion y dígito de verificación",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    " .", CHARSET, 1, Integer.MAX_VALUE);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            if (!STRUCTURE.matcher(canonical).matches()) {
                return TaxIdCause.STRUCTURE;
            }
            return baseLength(canonical) > MAX_BASE_LENGTH ? TaxIdCause.LENGTH : TaxIdCause.NONE;
        }

        @Override
        boolean hasCheckDigit(String canonical) {
            return canonical.indexOf('-') >= 0;
        }

        /** Un resto 0 o 1 es el dígito; si no, es 11 menos el resto. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int length = baseLength(canonical);
            int total = 0;
            for (int i = 0; i < length; i++) {
                total += (canonical.charAt(length - 1 - i) - '0') * WEIGHTS[i];
            }
            int remainder = total % 11;
            int expected = remainder > 1 ? 11 - remainder : remainder;
            return canonical.charAt(length + 1) - '0' == expected;
        }

        private static int baseLength(String canonical) {
            int hyphen = canonical.indexOf('-');
            return hyphen < 0 ? canonical.length() : hyphen;
        }
    }
}
