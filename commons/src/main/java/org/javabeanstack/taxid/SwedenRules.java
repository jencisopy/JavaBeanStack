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
 * Identificadores fiscales de Suecia: Momsnummer ({@code VAT}, con prefijo
 * opcional {@code SE}), Organisationsnummer ({@code ORGNR}, personas jurídicas)
 * y Personnummer ({@code PNR}, personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code SE}), para el
 * {@code VAT}; ficha de Suecia en la OCDE para el {@code ORGNR} y el
 * {@code PNR}; y ficha de Suecia en la Comisión Europea para el {@code PNR}
 * (incluyendo el separador {@code +} además del guion). En el {@code VAT} la
 * estructura admite cualquier secuencia de 12 dígitos y tanto el verificador
 * módulo 10 en la décima posición como el rango {@code 01..94} de las dos
 * últimas cifras solo advierten.</p>
 *
 * @author Jorge Enciso
 */
final class SwedenRules extends CountryRules {

    private static final String COUNTRY = "SE";
    private static final String VERSION = "2026-12-25";

    SwedenRules() {
        super(COUNTRY, new Vat(), new Organisationsnummer(), new Personnummer());
    }

    private static final class Vat extends PrefixedTaxIdRule {

        private static final int LENGTH = 12;

        Vat() {
            super(new TaxIdType(COUNTRY, "VAT", "Momsnummer", TaxIdSubject.ANY, "",
                    "12 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        /**
         * Regla de BMF-AT: sufijo {@code [C11 C12]} entre {@code 01} y
         * {@code 94} y dígito verificador {@code C10} módulo 10 con dígitos
         * transformados sobre {@code C1..C9}.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int unit = (canonical.charAt(10) - '0') * 10 + (canonical.charAt(11) - '0');
            if (unit < 1 || unit > 94) {
                return false;
            }
            int sum = TaxIdCheckDigits.transformedDigitsSum(canonical.substring(0, 9), true);
            return canonical.charAt(9) - '0' == TaxIdCheckDigits.modulo10(sum);
        }
    }

    private static final class Organisationsnummer extends CompactTaxIdRule {

        private static final int LENGTH = 10;

        Organisationsnummer() {
            super(new TaxIdType(COUNTRY, "ORGNR", "Organisationsnummer", TaxIdSubject.ENTITY, "",
                    "10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }

    private static final class Personnummer extends CompactTaxIdRule {

        private static final int LENGTH = 10;
        private static final String SEPARATORS = PrefixedTaxIdRule.DEFAULT_SEPARATORS + "+";

        Personnummer() {
            super(new TaxIdType(COUNTRY, "PNR", "Personnummer", TaxIdSubject.PERSON, "",
                    "10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS, LENGTH);
        }
    }
}
