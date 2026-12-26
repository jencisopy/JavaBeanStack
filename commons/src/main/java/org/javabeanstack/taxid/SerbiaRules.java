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

/**
 * Identificadores fiscales de Serbia: Poreski identifikacioni broj
 * ({@code PIB}, 9 dígitos con verificador ISO 7064 módulo 11,10 que solo
 * advierte) y {@code JMBG} (personas físicas, 13 dígitos, solo estructura).
 *
 * <p>Fuente: «Pravilnik o poreskom identifikacionom broju» (Službeni glasnik RS
 * 57/2003 y modificaciones), artículo 2.</p>
 *
 * @author Jorge Enciso
 */
final class SerbiaRules extends CountryRules {

    private static final String COUNTRY = "RS";
    private static final String VERSION = "2026-12-25";

    SerbiaRules() {
        super(COUNTRY,
                new Pib(),
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "JMBG", "JMBG", TaxIdSubject.PERSON, "",
                                "13 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 13));
    }

    private static final class Pib extends CompactTaxIdRule {

        private static final int LENGTH = 9;

        Pib() {
            super(new TaxIdType(COUNTRY, "PIB", "PIB", TaxIdSubject.ANY, "",
                    "9 números", TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    " .-/", DIGITS, LENGTH);
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            return isValidIso7064Mod1110(canonical);
        }

        /** ISO 7064, módulo (11, 10) sobre los ocho primeros dígitos. */
        private static boolean isValidIso7064Mod1110(String canonical) {
            int product = 10;
            for (int i = 0; i < LENGTH - 1; i++) {
                int sum = (product + (canonical.charAt(i) - '0')) % 10;
                if (sum == 0) {
                    sum = 10;
                }
                product = (sum * 2) % 11;
            }
            int expected = (11 - product) % 10;
            return canonical.charAt(LENGTH - 1) - '0' == expected;
        }
    }
}
