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
 * Identificador fiscal de las entidades de Taiwán: Número unificado de empresa
 * (UBN, 統一編號).
 *
 * <p>Fuente: Centro de Información Fiscal del Ministerio de Finanzas de Taiwán
 * (FIA-TW), nota sobre la revisión de la lógica de control del UBN (2021) y su
 * anexo de ejemplos. Son 8 dígitos con verificador no bloqueante (solo advierte).
 * Al ser exclusivo de personas jurídicas, el formato no alcanza para deducirlo
 * sin conocer el sujeto.</p>
 *
 * @author Jorge Enciso
 */
final class TaiwanRules extends CountryRules {

    private static final String COUNTRY = "TW";
    private static final String VERSION = "2026-12-25";

    TaiwanRules() {
        super(COUNTRY, new Ubn());
    }

    private static final class Ubn extends CompactTaxIdRule {

        private static final int LENGTH = 8;
        private static final int SEVENTH_INDEX = 6;
        private static final int[] WEIGHTS = {1, 2, 1, 2, 1, 2, 4, 1};

        Ubn() {
            super(new TaxIdType(COUNTRY, "UBN", "Número unificado de empresa",
                    TaxIdSubject.ENTITY, "", "8 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    " .-/", DIGITS, LENGTH);
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            return isValidUbnCheckDigit(canonical);
        }

        /** El UBN es solo de entidades: sin sujeto jurídico no se deduce. */
        @Override
        boolean isConclusive(String value) {
            return false;
        }

        /**
         * Comprueba el verificador oficial de FIA-TW (divisibilidad por 5). Cada
         * dígito se multiplica por su peso y se suman las cifras del producto; si
         * el séptimo dígito es {@code 7}, el producto {@code 28} suma {@code 10},
         * que en la suma final puede aportar {@code 1} o {@code 0}.
         */
        private static boolean isValidUbnCheckDigit(String canonical) {
            int sum = 0;
            for (int i = 0; i < WEIGHTS.length; i++) {
                int product = (canonical.charAt(i) - '0') * WEIGHTS[i];
                int digitSum = product / 10 + product % 10;
                sum += digitSum == 10 ? 1 : digitSum;
            }
            return sum % 5 == 0 || (canonical.charAt(SEVENTH_INDEX) == '7' && (sum - 1) % 5 == 0);
        }
    }
}
