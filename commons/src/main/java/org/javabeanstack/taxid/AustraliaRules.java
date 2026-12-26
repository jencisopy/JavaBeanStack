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
 * Identificadores fiscales de Australia: Australian Business Number (ABN, 11
 * dígitos) y Tax File Number (TFN, 8 o 9 dígitos). La longitud los distingue.
 *
 * <p>Fuentes: ficha de Australia en la OCDE (AEOI) y Australian Business Register
 * (ABR, «Format of the ABN») para el algoritmo módulo 89 del ABN. El verificador
 * del ABN solo advierte; el del TFN no está publicado en la fuente oficial y se
 * valida solo su estructura.</p>
 *
 * @author Jorge Enciso
 */
final class AustraliaRules extends CountryRules {

    private static final String COUNTRY = "AU";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";

    AustraliaRules() {
        super(COUNTRY, new Abn(), new Tfn());
    }

    /** Australian Business Number: 11 dígitos con verificador módulo 89. */
    private static final class Abn extends CompactTaxIdRule {

        private static final int LENGTH = 11;
        private static final int MODULUS = 89;
        private static final int[] WEIGHTS = {10, 1, 3, 5, 7, 9, 11, 13, 15, 17, 19};

        Abn() {
            super(new TaxIdType(COUNTRY, "ABN", "Australian Business Number", TaxIdSubject.ANY, "",
                    "11 números", TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    SEPARATORS, DIGITS, LENGTH);
        }

        /**
         * ABR-AU: se resta 1 al primer dígito (por lo que no puede ser 0), se
         * pondera cada posición con {@code 10, 1, 3, 5, 7, 9, 11, 13, 15, 17, 19}
         * y la suma debe ser divisible por 89.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            return isValidAbnCheckDigit(canonical);
        }

        private static boolean isValidAbnCheckDigit(String canonical) {
            int first = canonical.charAt(0) - '0';
            if (first == 0) {
                return false;
            }
            int total = (first - 1) * WEIGHTS[0];
            for (int i = 1; i < LENGTH; i++) {
                total += (canonical.charAt(i) - '0') * WEIGHTS[i];
            }
            return total % MODULUS == 0;
        }
    }

    /** Tax File Number: 8 o 9 dígitos, solo estructura. */
    private static final class Tfn extends CompactTaxIdRule {

        private static final int MIN_LENGTH = 8;
        private static final int MAX_LENGTH = 9;

        Tfn() {
            super(new TaxIdType(COUNTRY, "TFN", "Tax File Number", TaxIdSubject.ANY, "",
                    "8 o 9 números", TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS, MIN_LENGTH, MAX_LENGTH);
        }
    }
}
