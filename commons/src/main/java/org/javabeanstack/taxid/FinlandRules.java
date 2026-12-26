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
 * Identificadores fiscales de Finlandia: Y-tunnus / número de IVA ({@code ALV},
 * con prefijo opcional {@code FI}) y Henkilötunnus ({@code HETU}, personas
 * físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code FI}), para el
 * {@code ALV}, y fichas de Finlandia en la Comisión Europea y en la OCDE para
 * el {@code HETU}. El verificador módulo 11 del {@code ALV} solo advierte. En
 * el {@code HETU} el séptimo carácter (signo de siglo {@code +}, {@code -} o
 * letra autorizada) es parte obligatoria del valor canónico y no se quita.</p>
 *
 * @author Jorge Enciso
 */
final class FinlandRules extends CountryRules {

    private static final String COUNTRY = "FI";
    private static final String VERSION = "2026-12-25";

    FinlandRules() {
        super(COUNTRY, new Alv(), new Hetu());
    }

    private static final class Alv extends PrefixedTaxIdRule {

        private static final int LENGTH = 8;
        private static final int[] WEIGHTS = {7, 9, 10, 5, 8, 4, 2};

        Alv() {
            super(new TaxIdType(COUNTRY, "ALV", "Y-tunnus / ALV", TaxIdSubject.ANY, "",
                    "8 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        /**
         * Módulo 11 con pesos {@code 7, 9, 10, 5, 8, 4, 2}: resto 0 da 0,
         * resto 1 es inválido ({@code 11 - 1 = 10}) y el resto {@code r} en
         * {@code 2..10} da {@code 11 - r}.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int remainder = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS) % 11;
            int expected = remainder == 0 ? 0 : 11 - remainder;
            return canonical.charAt(LENGTH - 1) - '0' == expected;
        }
    }

    private static final class Hetu extends CompactTaxIdRule {

        private static final int LENGTH = 11;
        private static final String SEPARATORS = " ";
        private static final Pattern CHARSET = Pattern.compile("[0-9A-Z+\\-]*");
        private static final Pattern STRUCTURE = Pattern.compile(
                "[0-9]{6}[+\\-YXWVUABCDEF][0-9]{3}[0-9A-Z]");

        Hetu() {
            super(new TaxIdType(COUNTRY, "HETU", "Henkilötunnus", TaxIdSubject.PERSON, "",
                    "11 caracteres: 6 números, signo de siglo (+, - o letra), 3 números y 1 letra o número",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, CHARSET, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
