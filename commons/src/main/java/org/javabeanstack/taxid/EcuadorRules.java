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
 * Identificador fiscal de Ecuador: RUC, de personas naturales y sociedades.
 *
 * <p>Fuentes: Reglamento para la aplicación de la Ley de RUC, artículo 3, y ficha
 * de Ecuador en la OCDE. El código de provincia no se comprueba. El verificador
 * solo se calcula en personas naturales, con un algoritmo de fuentes secundarias,
 * y solo advierte: el SRI avisa que a sociedades y a ciertos extranjeros no se les
 * aplica uno.</p>
 *
 * @author Jorge Enciso
 */
final class EcuadorRules extends CountryRules {

    private static final String COUNTRY = "EC";
    private static final String VERSION = "2026-12-23";

    EcuadorRules() {
        super(COUNTRY, new Ruc());
    }

    private static final class Ruc extends CompactTaxIdRule {

        private static final int LENGTH = 13;
        private static final String SUFFIX = "001";
        /** Posición del dígito que distingue personas naturales (0 a 5) de sociedades. */
        private static final int SUBJECT_POSITION = 2;
        /** Posición del verificador de la cédula. */
        private static final int CHECK_DIGIT_POSITION = 9;

        Ruc() {
            super(new TaxIdType(COUNTRY, "RUC", "RUC", TaxIdSubject.ANY, "",
                    "13 números; los tres últimos son 001",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION), " -", DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !canonical.endsWith(SUFFIX) ? TaxIdCause.STRUCTURE : cause;
        }

        @Override
        boolean hasCheckDigit(String canonical) {
            return canonical.charAt(SUBJECT_POSITION) <= '5';
        }

        /**
         * Módulo 10 de la cédula: se duplican los dígitos de posición impar, a los
         * que pasan de 9 se les resta 9, y el verificador completa la decena.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int total = canonical.charAt(CHECK_DIGIT_POSITION) - '0';
            for (int i = 0; i < CHECK_DIGIT_POSITION; i++) {
                int digit = canonical.charAt(i) - '0';
                int doubled = i % 2 == 0 ? digit * 2 : digit;
                total += doubled > 9 ? doubled - 9 : doubled;
            }
            return total % 10 == 0;
        }
    }
}
