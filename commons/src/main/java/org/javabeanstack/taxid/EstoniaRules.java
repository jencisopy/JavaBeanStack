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
 * Identificadores fiscales de Estonia: {@code KMKR} (número de IVA con prefijo
 * opcional {@code EE}), Registrikood ({@code RK}, personas jurídicas) e
 * Isikukood ({@code IK}, personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code EE}), para el
 * {@code KMKR}; ficha de Estonia en la OCDE para el {@code RK} y el {@code IK};
 * y ficha de Estonia en la Comisión Europea para el {@code IK}. El verificador
 * del {@code KMKR} solo advierte; {@code RK} e {@code IK} se validan solo en
 * estructura.</p>
 *
 * @author Jorge Enciso
 */
final class EstoniaRules extends CountryRules {

    private static final String COUNTRY = "EE";
    private static final String VERSION = "2026-12-25";

    EstoniaRules() {
        super(COUNTRY, new Kmkr(), new Registrikood(), new Isikukood());
    }

    private static final class Kmkr extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final String FIXED_START = "10";
        private static final int[] WEIGHTS = {3, 7, 1, 3, 7, 1, 3, 7};

        Kmkr() {
            super(new TaxIdType(COUNTRY, "KMKR", "KMKR", TaxIdSubject.ANY, "",
                    "9 números empezando con 10",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !canonical.startsWith(FIXED_START)
                    ? TaxIdCause.STRUCTURE : cause;
        }

        /** Regla de BMF-AT: {@code C9 = CEIL(A1; 10) - A1} con pesos periódicos {@code 3, 7, 1}. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int sum = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS);
            return canonical.charAt(LENGTH - 1) - '0' == TaxIdCheckDigits.modulo10(sum);
        }
    }

    private static final class Registrikood extends CompactTaxIdRule {

        private static final int LENGTH = 8;

        Registrikood() {
            super(new TaxIdType(COUNTRY, "RK", "Registrikood", TaxIdSubject.ENTITY, "",
                    "8 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }

    private static final class Isikukood extends CompactTaxIdRule {

        private static final int LENGTH = 11;

        Isikukood() {
            super(new TaxIdType(COUNTRY, "IK", "Isikukood", TaxIdSubject.PERSON, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
