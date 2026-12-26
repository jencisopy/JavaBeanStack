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
 * Identificadores fiscales de Austria: UID-Nummer ({@code UID}, con prefijo
 * opcional {@code AT}) y Steuernummer ({@code STNR}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code AT}), para el
 * {@code UID}, y fichas de Austria en la Comisión Europea y en la OCDE para el
 * {@code STNR}. El verificador módulo 10 del {@code UID} solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class AustriaRules extends CountryRules {

    private static final String COUNTRY = "AT";
    private static final String VERSION = "2026-12-25";

    AustriaRules() {
        super(COUNTRY, new Uid(), new Steuernummer());
    }

    private static final class Uid extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("U[0-9]{8}");

        Uid() {
            super(new TaxIdType(COUNTRY, "UID", "UID-Nummer", TaxIdSubject.ANY, "",
                    "9 caracteres: la letra U y 8 números",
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
            int sum = TaxIdCheckDigits.transformedDigitsSum(canonical.substring(1, LENGTH - 1), false) + 4;
            return canonical.charAt(LENGTH - 1) - '0' == TaxIdCheckDigits.modulo10(sum);
        }
    }

    private static final class Steuernummer extends CompactTaxIdRule {

        private static final int LENGTH = 9;

        Steuernummer() {
            super(new TaxIdType(COUNTRY, "STNR", "Steuernummer", TaxIdSubject.ANY, "",
                    "9 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
