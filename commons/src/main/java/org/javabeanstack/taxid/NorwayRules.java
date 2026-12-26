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

import java.util.List;

/**
 * Identificadores fiscales de Noruega: Organisasjonsnummer ({@code ORGNR}, con
 * prefijo opcional {@code NO} y sufijo opcional {@code MVA}) y Fødselsnummer
 * ({@code FNR}, personas físicas).
 *
 * <p>Fuente: ficha de Noruega en la OCDE («Norway - Information on Tax
 * Identification Numbers»). El verificador módulo 11 del {@code ORGNR} solo
 * advierte; el {@code FNR} (y el D-nummer equivalente de 11 dígitos) se valida
 * solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class NorwayRules extends CountryRules {

    private static final String COUNTRY = "NO";
    private static final String VERSION = "2026-12-25";

    NorwayRules() {
        super(COUNTRY, new Organisasjonsnummer(), new Fodselsnummer());
    }

    private static final class Organisasjonsnummer extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final List<String> SUFFIXES = List.of("MVA");
        private static final int[] WEIGHTS = {3, 2, 7, 6, 5, 4, 3, 2};

        Organisasjonsnummer() {
            super(new TaxIdType(COUNTRY, "ORGNR", "Organisasjonsnummer", TaxIdSubject.ANY, "",
                    "9 números, empezando con 8 o 9",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, SUFFIXES, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            char first = canonical.charAt(0);
            return first == '8' || first == '9' ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }

        /**
         * Módulo 11 con pesos {@code 3, 2, 7, 6, 5, 4, 3, 2}: resto 0 da 0,
         * resto 1 no se asigna ({@code 11 - 1 = 10}) y el resto {@code r} en
         * {@code 2..10} da {@code 11 - r}.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int remainder = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS) % 11;
            int expected = remainder == 0 ? 0 : 11 - remainder;
            return canonical.charAt(LENGTH - 1) - '0' == expected;
        }
    }

    private static final class Fodselsnummer extends CompactTaxIdRule {

        private static final int LENGTH = 11;

        Fodselsnummer() {
            super(new TaxIdType(COUNTRY, "FNR", "Fødselsnummer", TaxIdSubject.PERSON, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
