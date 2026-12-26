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
 * Identificadores fiscales de Bélgica: número de empresa / TVA ({@code TVA},
 * con prefijo opcional {@code BE}) y Numéro national ({@code NN}, de personas
 * físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code BE}, regla vigente
 * desde el 01-01-2020), para el {@code TVA}, y fichas de Bélgica en la Comisión
 * Europea y en la OCDE para el {@code NN}. El verificador módulo 97 del
 * {@code TVA} solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class BelgiumRules extends CountryRules {

    private static final String COUNTRY = "BE";
    private static final String VERSION = "2026-12-25";

    BelgiumRules() {
        super(COUNTRY, new Tva(), new NumeroNational());
    }

    private static final class Tva extends PrefixedTaxIdRule {

        private static final int LENGTH = 10;

        Tva() {
            super(new TaxIdType(COUNTRY, "TVA", "N.º de empresa / TVA", TaxIdSubject.ANY, "",
                    "10 números, empezando con 0 o 1",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            char first = canonical.charAt(0);
            return first == '0' || first == '1' ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }

        /** Dos últimos dígitos iguales a {@code 97 - (primeros8 mod 97)}. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int expected = 97 - TaxIdCheckDigits.mod97(canonical.substring(0, 8));
            int actual = (canonical.charAt(8) - '0') * 10 + (canonical.charAt(9) - '0');
            return actual == expected;
        }
    }

    private static final class NumeroNational extends CompactTaxIdRule {

        private static final int LENGTH = 11;

        NumeroNational() {
            super(new TaxIdType(COUNTRY, "NN", "Numéro national", TaxIdSubject.PERSON, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
