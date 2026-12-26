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
 * Identificadores fiscales de Italia: Partita IVA ({@code PIVA}, con prefijo
 * opcional {@code IT}) y Codice fiscale ({@code CF}, de personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code IT}), para la Partita
 * IVA, y fichas de Italia en la Comisión Europea y en la OCDE para el Codice
 * fiscale. En {@code PIVA} no se restringe el rango del código de oficina y el
 * verificador solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class ItalyRules extends CountryRules {

    private static final String COUNTRY = "IT";
    private static final String VERSION = "2026-12-25";

    ItalyRules() {
        super(COUNTRY, new PartitaIva(), new CodiceFiscale());
    }

    private static final class PartitaIva extends PrefixedTaxIdRule {

        private static final int LENGTH = 11;

        PartitaIva() {
            super(new TaxIdType(COUNTRY, "PIVA", "Partita IVA", TaxIdSubject.ANY, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            int sum = TaxIdCheckDigits.transformedDigitsSum(canonical.substring(0, LENGTH - 1), false);
            return canonical.charAt(LENGTH - 1) - '0' == TaxIdCheckDigits.modulo10(sum);
        }
    }

    private static final class CodiceFiscale extends CompactTaxIdRule {

        private static final int LENGTH = 16;
        private static final Pattern STRUCTURE = Pattern.compile(
                "[A-Z]{6}[0-9]{2}[A-Z][0-9]{2}[A-Z][0-9]{3}[A-Z]");

        CodiceFiscale() {
            super(new TaxIdType(COUNTRY, "CF", "Codice fiscale", TaxIdSubject.PERSON, "",
                    "16 caracteres: 6 letras, 2 números, 1 letra, 2 números, 1 letra, 3 números y 1 letra",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
