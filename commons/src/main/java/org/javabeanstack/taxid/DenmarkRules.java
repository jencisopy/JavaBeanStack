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
 * Identificadores fiscales de Dinamarca: número de empresa e IVA ({@code CVR},
 * con prefijo opcional {@code DK}) y registro civil ({@code CPR}, personas
 * físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code DK}), para el
 * {@code CVR}, y fichas de Dinamarca en la Comisión Europea y en la OCDE para
 * el {@code CPR}. El verificador módulo 11 del {@code CVR} solo advierte; en el
 * {@code CPR} las fuentes advierten que los emitidos desde octubre de 2007
 * pueden no llevar verificador, por lo que se valida solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class DenmarkRules extends CountryRules {

    private static final String COUNTRY = "DK";
    private static final String VERSION = "2026-12-25";

    DenmarkRules() {
        super(COUNTRY, new Cvr(), new Cpr());
    }

    private static final class Cvr extends PrefixedTaxIdRule {

        private static final int LENGTH = 8;
        private static final int[] WEIGHTS = {2, 7, 6, 5, 4, 3, 2, 1};

        Cvr() {
            super(new TaxIdType(COUNTRY, "CVR", "CVR / SE", TaxIdSubject.ANY, "",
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

        /** Suma ponderada con pesos {@code 2, 7, 6, 5, 4, 3, 2, 1} divisible por 11. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            return TaxIdCheckDigits.weightedSum(canonical, WEIGHTS) % 11 == 0;
        }
    }

    private static final class Cpr extends CompactTaxIdRule {

        private static final int LENGTH = 10;

        Cpr() {
            super(new TaxIdType(COUNTRY, "CPR", "CPR-nummer", TaxIdSubject.PERSON, "",
                    "10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
