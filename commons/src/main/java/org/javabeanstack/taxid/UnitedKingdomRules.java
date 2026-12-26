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

import java.util.List;
import java.util.regex.Pattern;

/**
 * Identificador fiscal del Reino Unido (incluida Irlanda del Norte):
 * {@code VAT}, con prefijo opcional {@code GB} o {@code XI}.
 *
 * <p>Fuente: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, secciones {@code GB} y {@code XI}).
 * En los números de 9 y 12 dígitos se comprueban las dos variantes de módulo
 * 97 (solo advirtiendo y sin restringir rangos reservados); los códigos cortos
 * {@code GD} y {@code HA} de organismos públicos se validan en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class UnitedKingdomRules extends CountryRules {

    private static final String COUNTRY = "GB";
    private static final String VERSION = "2026-12-25";

    UnitedKingdomRules() {
        super(COUNTRY, new Vat());
    }

    private static final class Vat extends PrefixedTaxIdRule {

        private static final int SHORT_LENGTH = 5;
        private static final int STANDARD_LENGTH = 9;
        private static final int BRANCH_LENGTH = 12;
        private static final List<String> PREFIXES = List.of("GB", "XI");
        private static final Pattern STRUCTURE = Pattern.compile(
                "[0-9]{9}|[0-9]{12}|(?:GD|HA)[0-9]{3}");
        private static final int[] WEIGHTS = {8, 7, 6, 5, 4, 3, 2, 10, 1};

        Vat() {
            super(new TaxIdType(COUNTRY, "VAT", "VAT number", TaxIdSubject.ANY, "",
                    "9 o 12 números, o GD/HA seguido de 3 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    PREFIXES, DIGITS_AND_LETTERS, SHORT_LENGTH, BRANCH_LENGTH);
        }

        @Override
        boolean isAllowedLength(int length) {
            return length == SHORT_LENGTH || length == STANDARD_LENGTH || length == BRANCH_LENGTH;
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }

        @Override
        boolean hasCheckDigit(String canonical) {
            return canonical.length() == STANDARD_LENGTH || canonical.length() == BRANCH_LENGTH;
        }

        /** Válido si {@code R1 = suma mod 97} o {@code R2 = (suma + 55) mod 97} es cero. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int sum = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS);
            return sum % 97 == 0 || (sum + 55) % 97 == 0;
        }
    }
}
