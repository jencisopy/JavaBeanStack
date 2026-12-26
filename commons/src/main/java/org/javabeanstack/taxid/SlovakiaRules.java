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
 * Identificadores fiscales de Eslovaquia: {@code DIC} (DIČ / IČ DPH, con
 * prefijo opcional {@code SK}) y Rodné číslo ({@code RC}, personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code SK}), para el
 * {@code DIC}, y fichas de Eslovaquia en la Comisión Europea y en la OCDE para
 * el {@code RC}. La divisibilidad por 11 del {@code DIC} solo advierte y no se
 * restringe la tercera cifra; el {@code RC} se valida solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class SlovakiaRules extends CountryRules {

    private static final String COUNTRY = "SK";
    private static final String VERSION = "2026-12-25";

    SlovakiaRules() {
        super(COUNTRY, new Dic(), new RodneCislo());
    }

    private static final class Dic extends PrefixedTaxIdRule {

        private static final int LENGTH = 10;

        Dic() {
            super(new TaxIdType(COUNTRY, "DIC", "DIČ / IČ DPH", TaxIdSubject.ANY, "",
                    "10 números, sin empezar con 0",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) == '0'
                    ? TaxIdCause.STRUCTURE : cause;
        }

        /** El número completo de 10 dígitos es divisible por 11 (BMF-AT). */
        @Override
        boolean matchesCheckDigit(String canonical) {
            return Long.parseLong(canonical) % 11 == 0;
        }
    }

    private static final class RodneCislo extends CompactTaxIdRule {

        private static final int MIN_LENGTH = 9;
        private static final int MAX_LENGTH = 10;

        RodneCislo() {
            super(new TaxIdType(COUNTRY, "RC", "Rodné číslo", TaxIdSubject.PERSON, "",
                    "9 o 10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, MIN_LENGTH, MAX_LENGTH);
        }
    }
}
