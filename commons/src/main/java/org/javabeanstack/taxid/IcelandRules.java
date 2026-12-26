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
 * Identificador fiscal de Islandia: Kennitala ({@code KT}), común a personas y
 * entidades. El verificador solo advierte.
 *
 * <p>Fuente: ficha de Islandia en la OCDE (RSK / Register Iceland). Diez
 * dígitos, escritos habitualmente con guion tras el sexto ({@code XXXXXX-XXXX}).
 * El noveno dígito completa la suma ponderada módulo 11 de los ocho primeros;
 * el décimo dígito (siglo) no se comprueba.</p>
 *
 * @author Jorge Enciso
 */
final class IcelandRules extends CountryRules {

    private static final String COUNTRY = "IS";
    private static final String VERSION = "2026-12-25";

    IcelandRules() {
        super(COUNTRY, new Kennitala());
    }

    private static final class Kennitala extends CompactTaxIdRule {

        private static final int LENGTH = 10;
        private static final int[] WEIGHTS = {3, 2, 7, 6, 5, 4, 3, 2};

        Kennitala() {
            super(new TaxIdType(COUNTRY, "KT", "Kennitala", TaxIdSubject.ANY, "",
                    "10 números (XXXXXX-XXXX)",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION), " .-/", DIGITS, LENGTH);
        }

        /**
         * La suma ponderada de los ocho primeros dígitos más el noveno debe ser
         * múltiplo de 11.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            return isValidCheckDigit(canonical);
        }

        private static boolean isValidCheckDigit(String canonical) {
            int total = canonical.charAt(WEIGHTS.length) - '0';
            for (int i = 0; i < WEIGHTS.length; i++) {
                total += (canonical.charAt(i) - '0') * WEIGHTS[i];
            }
            return total % 11 == 0;
        }
    }
}
