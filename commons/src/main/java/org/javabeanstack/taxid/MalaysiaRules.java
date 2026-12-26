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
 * Identificadores fiscales de Malasia: Tax Identification Number (TIN, 1 o 2
 * letras y 9 a 11 dígitos) y NRIC number (12 dígitos, personas físicas).
 *
 * <p>Fuente: ficha de Malasia en la OCDE (AEOI, actualizada en marzo de 2023),
 * redactada por el Inland Revenue Board of Malaysia (IRBM). Sin algoritmo de
 * dígito verificador publicado: se valida solo la estructura, admitiendo tanto
 * los formatos vigentes desde 2023 como los anteriores.</p>
 *
 * @author Jorge Enciso
 */
final class MalaysiaRules extends CountryRules {

    private static final String COUNTRY = "MY";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int NRIC_LENGTH = 12;

    MalaysiaRules() {
        super(COUNTRY,
                new Tin(),
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "NRIC", "NRIC number",
                        TaxIdSubject.PERSON, "", "12 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, NRIC_LENGTH));
    }

    /** TIN: 1 o 2 letras seguidas de 9 a 11 dígitos. */
    private static final class Tin extends CompactTaxIdRule {

        private static final int MIN_LENGTH = 10;
        private static final int MAX_LENGTH = 13;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z]{1,2}[0-9]{9,11}");

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "Tax Identification Number", TaxIdSubject.ANY, "",
                    "1 o 2 letras y 9 a 11 números", TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS_AND_LETTERS, MIN_LENGTH, MAX_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
