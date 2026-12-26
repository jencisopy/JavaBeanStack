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
 * Identificador fiscal de Portugal: NIF (que coincide con el número de IVA al
 * anteponer el prefijo {@code PT}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code PT}), y fichas de
 * Portugal en la Comisión Europea y en la OCDE. El verificador módulo 11 solo
 * advierte y no se restringen los prefijos internos por clase de sujeto.</p>
 *
 * @author Jorge Enciso
 */
final class PortugalRules extends CountryRules {

    private static final String COUNTRY = "PT";
    private static final String VERSION = "2026-12-25";

    PortugalRules() {
        super(COUNTRY, new Nif());
    }

    private static final class Nif extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final int[] WEIGHTS = {9, 8, 7, 6, 5, 4, 3, 2};

        Nif() {
            super(new TaxIdType(COUNTRY, "NIF", "NIF", TaxIdSubject.ANY, "",
                    "9 números, sin empezar con 0",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) == '0'
                    ? TaxIdCause.STRUCTURE : cause;
        }

        /** Módulo 11 con pesos de 9 a 2; si el complemento da 10 u 11 el dígito es 0. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int check = 11 - TaxIdCheckDigits.weightedSum(canonical, WEIGHTS) % 11;
            int expected = check >= 10 ? 0 : check;
            return canonical.charAt(LENGTH - 1) - '0' == expected;
        }
    }
}
