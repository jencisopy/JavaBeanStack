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
 * Identificadores fiscales de Ghana: GRA TIN y Ghanacard PIN ({@code GHA}, solo
 * personas físicas). Ninguno tiene algoritmo de dígito verificador publicado.
 *
 * <p>Fuente: ficha de Ghana en la OCDE (GRA / NIA). En el TIN no se exigen los
 * prefijos orientativos ({@code P00}, {@code C00}, {@code G00}, {@code Q00},
 * {@code V00}).</p>
 *
 * @author Jorge Enciso
 */
final class GhanaRules extends CountryRules {

    private static final String COUNTRY = "GH";
    private static final String VERSION = "2026-12-25";

    GhanaRules() {
        super(COUNTRY, new Tin(), new GhanacardPin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int LENGTH = 11;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z][0-9A-Z]{10}");

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "1 letra y 10 letras o números",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }

    private static final class GhanacardPin extends CompactTaxIdRule {

        private static final int MIN_LENGTH = 12;
        private static final int MAX_LENGTH = 13;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z]{3}[0-9]{8,9}[0-9A-Z]");

        GhanacardPin() {
            super(new TaxIdType(COUNTRY, "GHA", "Ghanacard PIN", TaxIdSubject.PERSON, "",
                    "3 letras, 8 o 9 números y 1 letra o número",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS, MIN_LENGTH, MAX_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
