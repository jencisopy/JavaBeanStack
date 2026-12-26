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
 * Identificador fiscal de Kenia: Personal Identification Number (PIN). No tiene
 * dígito verificador publicado.
 *
 * <p>Fuente: ficha de Kenia en la OCDE (KRA). Once caracteres: una letra, nueve
 * dígitos y una letra. La letra inicial ({@code P} o {@code A} en la ficha) no
 * se restringe.</p>
 *
 * @author Jorge Enciso
 */
final class KenyaRules extends CountryRules {

    private static final String COUNTRY = "KE";
    private static final String VERSION = "2026-12-25";

    KenyaRules() {
        super(COUNTRY, new Pin());
    }

    private static final class Pin extends CompactTaxIdRule {

        private static final int LENGTH = 11;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z][0-9]{9}[A-Z]");

        Pin() {
            super(new TaxIdType(COUNTRY, "PIN", "PIN", TaxIdSubject.ANY, "",
                    "1 letra, 9 números y 1 letra",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
