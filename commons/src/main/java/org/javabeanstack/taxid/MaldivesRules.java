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
 * Identificador fiscal de Maldivas: TIN. No tiene dígito verificador publicado.
 *
 * <p>Fuente: ficha de Maldivas en la OCDE (MIRA). Siete dígitos (número de
 * contribuyente), o trece caracteres: siete dígitos, tres letras y tres dígitos
 * ({@code 1000001GST501}).</p>
 *
 * @author Jorge Enciso
 */
final class MaldivesRules extends CountryRules {

    private static final String COUNTRY = "MV";
    private static final String VERSION = "2026-12-25";

    MaldivesRules() {
        super(COUNTRY, new Tin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int SHORT_LENGTH = 7;
        private static final int LONG_LENGTH = 13;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]{7}([A-Z]{3}[0-9]{3})?");

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "7 números, o 7 números, 3 letras y 3 números",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS,
                    SHORT_LENGTH, LONG_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            if (canonical.length() != SHORT_LENGTH && canonical.length() != LONG_LENGTH) {
                return TaxIdCause.LENGTH;
            }
            return STRUCTURE.matcher(canonical).matches() ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }
    }
}
