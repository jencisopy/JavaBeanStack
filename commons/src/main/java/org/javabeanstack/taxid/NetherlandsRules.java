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
 * Identificadores fiscales de los Países Bajos: Btw-nummer ({@code BTW}, con
 * prefijo opcional {@code NL}) y {@code BSN} ({@code BSN / RSIN}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code NL}), para el
 * {@code BTW} (evaluado primero por módulo 11 y, solo si no cumple, por módulo
 * 97), y fichas de los Países Bajos en la OCDE y en la Comisión Europea para el
 * {@code BSN}. Ambos verificadores solo advierten.</p>
 *
 * @author Jorge Enciso
 */
final class NetherlandsRules extends CountryRules {

    private static final String COUNTRY = "NL";
    private static final String VERSION = "2026-12-25";
    private static final int[] ELEVEN_TEST_WEIGHTS = {9, 8, 7, 6, 5, 4, 3, 2};

    NetherlandsRules() {
        super(COUNTRY, new Btw(), new Bsn());
    }

    /** Prueba de módulo 11 (11-proef) sobre nueve dígitos; el resto 10 es inválido. */
    private static boolean matchesElevenTest(CharSequence digits) {
        int remainder = TaxIdCheckDigits.weightedSum(digits, ELEVEN_TEST_WEIGHTS) % 11;
        return remainder < 10 && remainder == digits.charAt(8) - '0';
    }

    private static final class Btw extends PrefixedTaxIdRule {

        private static final int LENGTH = 12;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]{9}B[0-9]{2}");
        /** Conversión numérica de "NL" ('N' = 23, 'L' = 21) en el cálculo módulo 97. */
        private static final String NL_NUMERIC = "2321";
        /** Conversión numérica de 'B' (11) en el cálculo módulo 97. */
        private static final String B_NUMERIC = "11";

        Btw() {
            super(new TaxIdType(COUNTRY, "BTW", "Btw-nummer", TaxIdSubject.ANY, "",
                    "12 caracteres: 9 números, la letra B y 2 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            return matchesMod11(canonical) || matchesMod97(canonical);
        }

        private static boolean matchesMod11(String canonical) {
            int suffix = (canonical.charAt(10) - '0') * 10 + (canonical.charAt(11) - '0');
            return suffix > 0 && matchesElevenTest(canonical);
        }

        private static boolean matchesMod97(String canonical) {
            int suffix = (canonical.charAt(10) - '0') * 10 + (canonical.charAt(11) - '0');
            if (suffix < 2 || suffix > 98) {
                return false;
            }
            String numeric = NL_NUMERIC + canonical.substring(0, 9)
                    + B_NUMERIC + canonical.substring(10, 12);
            return TaxIdCheckDigits.mod97(numeric) == 1;
        }
    }

    private static final class Bsn extends CompactTaxIdRule {

        private static final int LENGTH = 9;

        Bsn() {
            super(new TaxIdType(COUNTRY, "BSN", "BSN / RSIN", TaxIdSubject.ANY, "",
                    "9 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            return matchesElevenTest(canonical);
        }
    }
}
