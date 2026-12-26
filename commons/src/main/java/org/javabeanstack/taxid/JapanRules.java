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
 * Identificador fiscal de las entidades de Japón: número corporativo (CN, 13
 * dígitos). El número individual («My Number») no se ofrece como tipo fiscal.
 *
 * <p>Fuentes: ficha de Japón en la OCDE (AEOI) y documento oficial de la Agencia
 * Tributaria de Japón (NTA) sobre el cálculo del dígito de control del número
 * corporativo ({@code checkdigit.pdf}). El dígito verificador solo advierte.</p>
 *
 * <p>Al ser un identificador exclusivo de personas jurídicas, la deducción exige
 * conocer esa clase de sujeto.</p>
 *
 * @author Jorge Enciso
 */
final class JapanRules extends CountryRules {

    private static final String COUNTRY = "JP";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";

    JapanRules() {
        super(COUNTRY, new CorporateNumber());
    }

    /** Número corporativo: 1 dígito de control (1 a 9) y 12 dígitos de base. */
    private static final class CorporateNumber extends CompactTaxIdRule {

        private static final int LENGTH = 13;
        private static final Pattern STRUCTURE = Pattern.compile("[1-9][0-9]{12}");

        CorporateNumber() {
            super(new TaxIdType(COUNTRY, "CN", "Número corporativo", TaxIdSubject.ENTITY, "",
                    "13 números, el primero del 1 al 9",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    SEPARATORS, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }

        /**
         * NTA-JP: sobre los 12 dígitos de base, suma los de posición par desde la
         * derecha multiplicados por 2 más los de posición impar; el verificador es
         * {@code 9 - (suma % 9)} (siempre entre 1 y 9) y va al principio.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            return canonical.charAt(0) - '0' == computeCheckDigit(canonical);
        }

        /** Solo corresponde a personas jurídicas: no se deduce para personas físicas ni sin dato. */
        @Override
        boolean isConclusive(String value) {
            return false;
        }

        private static int computeCheckDigit(String canonical) {
            int evenFromRight = 0;
            int oddFromRight = 0;
            for (int i = 1; i < LENGTH; i++) {
                int digit = canonical.charAt(i) - '0';
                if (i % 2 == 1) {
                    evenFromRight += digit;
                } else {
                    oddFromRight += digit;
                }
            }
            return 9 - (evenFromRight * 2 + oddFromRight) % 9;
        }
    }
}
