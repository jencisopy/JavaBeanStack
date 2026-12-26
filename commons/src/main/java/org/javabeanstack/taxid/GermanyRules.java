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
 * Identificadores fiscales de Alemania: USt-IdNr. ({@code USTID}, con prefijo
 * opcional {@code DE}) e Identifikationsnummer ({@code IDNR}, de personas
 * físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code DE}), para el
 * {@code USTID}, y fichas de Alemania en la Comisión Europea y en la OCDE para
 * el {@code IDNR}. El verificador iterativo módulo 11,10 del {@code USTID} solo
 * advierte.</p>
 *
 * @author Jorge Enciso
 */
final class GermanyRules extends CountryRules {

    private static final String COUNTRY = "DE";
    private static final String VERSION = "2026-12-25";

    GermanyRules() {
        super(COUNTRY, new UstIdNr(), new IdNr());
    }

    private static final class UstIdNr extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;

        UstIdNr() {
            super(new TaxIdType(COUNTRY, "USTID", "USt-IdNr.", TaxIdSubject.ANY, "",
                    "9 números, sin empezar con 0",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) == '0'
                    ? TaxIdCause.STRUCTURE : cause;
        }

        /** Procedimiento iterativo módulo 11,10 sobre las ocho primeras posiciones. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int product = 10;
            for (int i = 0; i < LENGTH - 1; i++) {
                int sum = (canonical.charAt(i) - '0' + product) % 10;
                int remainder = sum == 0 ? 10 : sum;
                product = (2 * remainder) % 11;
            }
            int check = 11 - product;
            int expected = check == 10 ? 0 : check;
            return canonical.charAt(LENGTH - 1) - '0' == expected;
        }
    }

    private static final class IdNr extends CompactTaxIdRule {

        private static final int LENGTH = 11;

        IdNr() {
            super(new TaxIdType(COUNTRY, "IDNR", "Identifikationsnummer", TaxIdSubject.PERSON, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
