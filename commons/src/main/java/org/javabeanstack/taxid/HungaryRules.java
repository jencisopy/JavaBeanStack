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
 * Identificadores fiscales de Hungría: número de IVA intracomunitario
 * ({@code VAT}, Közösségi adószám, con prefijo opcional {@code HU}) e
 * identificador nacional ({@code TIN}, Adószám de 11 dígitos para actividades
 * económicas o Adóazonosító jel de 10 dígitos iniciados en {@code 8} para
 * personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code HU}), para el
 * {@code VAT}, y fichas de Hungría en la OCDE y en la Comisión Europea para el
 * {@code TIN}. El verificador módulo 10 del {@code VAT} solo advierte; el
 * {@code TIN} se valida solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class HungaryRules extends CountryRules {

    private static final String COUNTRY = "HU";
    private static final String VERSION = "2026-12-25";

    HungaryRules() {
        super(COUNTRY, new Vat(), new Tin());
    }

    private static final class Vat extends PrefixedTaxIdRule {

        private static final int LENGTH = 8;
        private static final int[] WEIGHTS = {9, 7, 3, 1, 9, 7, 3};

        Vat() {
            super(new TaxIdType(COUNTRY, "VAT", "Közösségi adószám", TaxIdSubject.ANY, "",
                    "8 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        /** Módulo 10 con pesos periódicos {@code 9, 7, 3, 1} sobre las siete primeras posiciones. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int sum = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS);
            return canonical.charAt(LENGTH - 1) - '0' == TaxIdCheckDigits.modulo10(sum);
        }
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int PERSON_LENGTH = 10;
        private static final int ENTITY_LENGTH = 11;

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "Adószám / adóazonosító jel", TaxIdSubject.ANY, "",
                    "11 números, o 10 números empezando con 8",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, PERSON_LENGTH, ENTITY_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE
                    && canonical.length() == PERSON_LENGTH
                    && canonical.charAt(0) != '8'
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
