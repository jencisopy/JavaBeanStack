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
 * Identificadores fiscales de Polonia: {@code NIP} (que coincide con el número
 * de IVA al anteponer el prefijo opcional {@code PL}) y {@code PESEL}
 * (personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code PL}), y fichas de
 * Polonia en la OCDE («Poland - Information on Tax Identification Numbers») y
 * en la Comisión Europea. Ambos verificadores (módulo 11 en {@code NIP} y
 * módulo 10 en {@code PESEL}) solo advierten, y en {@code PESEL} no se
 * interpreta la fecha de nacimiento codificada.</p>
 *
 * @author Jorge Enciso
 */
final class PolandRules extends CountryRules {

    private static final String COUNTRY = "PL";
    private static final String VERSION = "2026-12-25";

    PolandRules() {
        super(COUNTRY, new Nip(), new Pesel());
    }

    private static final class Nip extends PrefixedTaxIdRule {

        private static final int LENGTH = 10;
        private static final int[] WEIGHTS = {6, 5, 7, 2, 3, 4, 5, 6, 7};

        Nip() {
            super(new TaxIdType(COUNTRY, "NIP", "NIP", TaxIdSubject.ANY, "",
                    "10 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        /** Módulo 11 con pesos {@code 6, 5, 7, 2, 3, 4, 5, 6, 7}; el resto 10 es inválido. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int remainder = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS) % 11;
            return remainder < 10 && canonical.charAt(LENGTH - 1) - '0' == remainder;
        }
    }

    private static final class Pesel extends CompactTaxIdRule {

        private static final int LENGTH = 11;
        private static final int[] WEIGHTS = {1, 3, 7, 9, 1, 3, 7, 9, 1, 3};

        Pesel() {
            super(new TaxIdType(COUNTRY, "PESEL", "PESEL", TaxIdSubject.PERSON, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }

        /** Módulo 10 con pesos periódicos {@code 1, 3, 7, 9} sobre las diez primeras posiciones. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int sum = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS);
            return canonical.charAt(LENGTH - 1) - '0' == TaxIdCheckDigits.modulo10(sum);
        }
    }
}
