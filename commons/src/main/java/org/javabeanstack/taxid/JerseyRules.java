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
 * Identificadores fiscales de Jersey: {@code TIN} (10 dígitos o formato
 * anterior de 2 letras y 1 a 5 dígitos) y número de seguridad social
 * ({@code SI}, personas físicas, 2 letras, 6 dígitos y 1 letra). No tienen
 * dígito verificador publicado.
 *
 * <p>Fuente: ficha de Jersey en la OCDE (Revenue Jersey).</p>
 *
 * @author Jorge Enciso
 */
final class JerseyRules extends CountryRules {

    private static final String COUNTRY = "JE";
    private static final String VERSION = "2026-12-25";

    JerseyRules() {
        super(COUNTRY, new Tin(), new SocialSecurity());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int MIN_LEGACY_LENGTH = 3;
        private static final int MAX_LEGACY_LENGTH = 7;
        private static final int CURRENT_LENGTH = 10;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]{10}|[A-Z]{2}[0-9]{1,5}");

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "10 números, o 2 letras y de 1 a 5 números",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS,
                    MIN_LEGACY_LENGTH, CURRENT_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            int length = canonical.length();
            if (length > MAX_LEGACY_LENGTH && length < CURRENT_LENGTH) {
                return TaxIdCause.LENGTH;
            }
            return STRUCTURE.matcher(canonical).matches() ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }
    }

    private static final class SocialSecurity extends CompactTaxIdRule {

        private static final int LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z]{2}[0-9]{6}[A-Z]");

        SocialSecurity() {
            super(new TaxIdType(COUNTRY, "SI", "Social security number", TaxIdSubject.PERSON, "",
                    "2 letras, 6 números y 1 letra",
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
