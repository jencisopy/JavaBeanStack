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
 * Identificadores fiscales de Luxemburgo: número de TVA ({@code TVA}, con
 * prefijo opcional {@code LU}) y Matricule ({@code MATR}, de 11 dígitos para
 * entidades o 13 dígitos para personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code LU}), para el
 * {@code TVA}, y fichas de Luxemburgo en la OCDE y en la Comisión Europea para
 * el {@code MATR}. Los verificadores (módulo 89 en {@code TVA} y módulo 11 en
 * {@code MATR} de 11 dígitos) solo advierten; en el {@code MATR} de 13 dígitos
 * la ficha nombra los algoritmos sin detallarlos, por lo que se valida solo la
 * estructura.</p>
 *
 * @author Jorge Enciso
 */
final class LuxembourgRules extends CountryRules {

    private static final String COUNTRY = "LU";
    private static final String VERSION = "2026-12-25";

    LuxembourgRules() {
        super(COUNTRY, new Tva(), new Matricule());
    }

    private static final class Tva extends PrefixedTaxIdRule {

        private static final int LENGTH = 8;

        Tva() {
            super(new TaxIdType(COUNTRY, "TVA", "N.º de TVA", TaxIdSubject.ANY, "",
                    "8 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        /** Dos últimos dígitos iguales a {@code primeros6 mod 89}. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int expected = Integer.parseInt(canonical.substring(0, 6)) % 89;
            int actual = (canonical.charAt(6) - '0') * 10 + (canonical.charAt(7) - '0');
            return actual == expected;
        }
    }

    private static final class Matricule extends CompactTaxIdRule {

        private static final int ENTITY_LENGTH = 11;
        private static final int PERSON_LENGTH = 13;
        private static final int[] ENTITY_WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

        Matricule() {
            super(new TaxIdType(COUNTRY, "MATR", "Matricule", TaxIdSubject.ANY, "",
                    "11 o 13 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, ENTITY_LENGTH, PERSON_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE
                    && canonical.length() != ENTITY_LENGTH
                    && canonical.length() != PERSON_LENGTH
                    ? TaxIdCause.LENGTH : cause;
        }

        @Override
        boolean hasCheckDigit(String canonical) {
            return canonical.length() == ENTITY_LENGTH;
        }

        /**
         * Módulo 11 con pesos {@code 5, 4, 3, 2, 7, 6, 5, 4, 3, 2} sobre los 10
         * primeros dígitos: resto 0 da verificador 0, resto 1 no se asigna y el
         * resto {@code r} en {@code 2..10} da {@code 11 - r}.
         */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int remainder = TaxIdCheckDigits.weightedSum(canonical, ENTITY_WEIGHTS) % 11;
            if (remainder == 1) {
                return false;
            }
            int expected = remainder == 0 ? 0 : 11 - remainder;
            return canonical.charAt(ENTITY_LENGTH - 1) - '0' == expected;
        }
    }
}
