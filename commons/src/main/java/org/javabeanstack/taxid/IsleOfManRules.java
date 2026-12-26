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
 * Identificadores fiscales de Isla de Man: Tax Reference Number ({@code TIN},
 * 1 letra y 6 dígitos, más 2 dígitos optativos) y {@code NINO} (personas
 * físicas, 2 letras, 6 dígitos y 1 letra de {@code A} a {@code D}). No tienen
 * dígito verificador publicado.
 *
 * <p>Fuente: ficha de Isla de Man en la OCDE (Income Tax Division).</p>
 *
 * @author Jorge Enciso
 */
final class IsleOfManRules extends CountryRules {

    private static final String COUNTRY = "IM";
    private static final String VERSION = "2026-12-25";

    IsleOfManRules() {
        super(COUNTRY, new Tin(), new Nino());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int SHORT_LENGTH = 7;
        private static final int LONG_LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z][0-9]{6}([0-9]{2})?");

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "1 letra, 6 números y 2 números optativos (H111111-11)",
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

    private static final class Nino extends CompactTaxIdRule {

        private static final int LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z]{2}[0-9]{6}[A-D]");

        Nino() {
            super(new TaxIdType(COUNTRY, "NINO", "NINO", TaxIdSubject.PERSON, "",
                    "2 letras, 6 números y 1 letra de A a D",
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
