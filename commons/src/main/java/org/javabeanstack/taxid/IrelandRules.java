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

import java.util.regex.Pattern;

/**
 * Identificador fiscal de Irlanda: {@code VAT} (número de IVA y referencia
 * fiscal / PPSN al prescindir del prefijo opcional {@code IE}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code IE}, tres variantes
 * módulo 23), y fichas de Irlanda en la Comisión Europea y en la OCDE. El
 * carácter verificador en la octava posición solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class IrelandRules extends CountryRules {

    private static final String COUNTRY = "IE";
    private static final String VERSION = "2026-12-25";

    IrelandRules() {
        super(COUNTRY, new Vat());
    }

    private static final class Vat extends PrefixedTaxIdRule {

        private static final int MIN_LENGTH = 8;
        private static final int MAX_LENGTH = 9;
        private static final Pattern CHARSET = Pattern.compile("[0-9A-Z+*]*");
        private static final Pattern STRUCTURE = Pattern.compile(
                "[0-9]{7}[A-Z]{1,2}|[0-9][A-Z+*][0-9]{5}[A-Z]");
        private static final int[] OLD_STYLE_WEIGHTS = {7, 6, 5, 4, 3};
        private static final int[] NEW_STYLE_WEIGHTS = {8, 7, 6, 5, 4, 3, 2};

        Vat() {
            super(new TaxIdType(COUNTRY, "VAT", "VAT number", TaxIdSubject.ANY, "",
                    "8 o 9 caracteres: 7 números y 1 o 2 letras, o número, letra/+/*, 5 números y letra",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, CHARSET, MIN_LENGTH, MAX_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            if (!Character.isDigit(canonical.charAt(1))) {
                int sum = (canonical.charAt(0) - '0') * 2
                        + TaxIdCheckDigits.weightedSum(canonical.substring(2, 7), OLD_STYLE_WEIGHTS);
                return canonical.charAt(7) == checkCharacter(sum % 23);
            }
            int sum = TaxIdCheckDigits.weightedSum(canonical, NEW_STYLE_WEIGHTS);
            if (canonical.length() == MAX_LENGTH) {
                char ninth = canonical.charAt(8);
                if (ninth < 'A' || ninth > 'I') {
                    return false;
                }
                sum += (ninth - 'A' + 1) * 9;
            }
            return canonical.charAt(7) == checkCharacter(sum % 23);
        }

        /** Tabla de BMF-AT: {@code 0 -> W} y {@code 1..22 -> A..V}. */
        private static char checkCharacter(int remainder) {
            return remainder == 0 ? 'W' : (char) ('A' + remainder - 1);
        }
    }
}
