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
 * Identificador fiscal de Eslovenia: {@code DDV} (Davčna številka / ID za DDV,
 * número fiscal nacional y de IVA con prefijo opcional {@code SI}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code SI}), y fichas de
 * Eslovenia en la Comisión Europea y en la OCDE. El verificador módulo 11 solo
 * advierte.</p>
 *
 * @author Jorge Enciso
 */
final class SloveniaRules extends CountryRules {

    private static final String COUNTRY = "SI";
    private static final String VERSION = "2026-12-25";

    SloveniaRules() {
        super(COUNTRY, new Ddv());
    }

    private static final class Ddv extends PrefixedTaxIdRule {

        private static final int LENGTH = 8;
        private static final int[] WEIGHTS = {8, 7, 6, 5, 4, 3, 2};

        Ddv() {
            super(new TaxIdType(COUNTRY, "DDV", "Davčna številka / ID za DDV", TaxIdSubject.ANY, "",
                    "8 números, sin empezar con 0",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) == '0'
                    ? TaxIdCause.STRUCTURE : cause;
        }

        /**
         * Módulo 11 de BMF-AT: {@code R = 11 - (A1 mod 11)}; {@code R = 10 -> 0},
         * {@code R = 11} (resto {@code 0}) inválido.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int remainder = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS) % 11;
            if (remainder == 0) {
                return false;
            }
            int expected = remainder == 1 ? 0 : 11 - remainder;
            return canonical.charAt(LENGTH - 1) - '0' == expected;
        }
    }
}
