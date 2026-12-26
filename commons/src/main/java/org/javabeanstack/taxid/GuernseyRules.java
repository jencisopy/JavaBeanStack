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
 * Identificadores fiscales de Guernsey: {@code TIN} (entidades: registro de
 * sociedades/fundaciones, referencia tributaria o registro de entidades sin
 * fines de lucro) y Social Security number ({@code SI}, personas físicas,
 * {@code GY} y 6 dígitos). No tienen dígito verificador publicado.
 *
 * <p>Quien se mudó a Guernsey antes de 1979 pudo conservar su número de Jersey
 * ({@code JY}, 6 dígitos y letra) o del Reino Unido (2 letras, 6 dígitos y una letra
 * de {@code A} a {@code D}): también son un {@code SI} válido.</p>
 *
 * <p>Fuente: ficha de Guernsey en la OCDE (Guernsey Revenue Service).</p>
 *
 * @author Jorge Enciso
 */
final class GuernseyRules extends CountryRules {

    private static final String COUNTRY = "GG";
    private static final String VERSION = "2026-12-25";

    GuernseyRules() {
        super(COUNTRY, new Tin(), new SocialSecurity());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int MIN_LENGTH = 1;
        private static final int MAX_LENGTH = 10;
        private static final Pattern STRUCTURE = Pattern.compile(
                "[0-9]{1,6}|[0-9][A-Z]{1,2}[0-9]{6}[A-Z]?|(CH|NP)[0-9]{1,3}");

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ENTITY, "",
                    "1 a 6 números; 1 número, 1 o 2 letras, 6 números y letra optativa; o CH/NP y 1 a 3 números",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS, MIN_LENGTH, MAX_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }

    private static final class SocialSecurity extends CompactTaxIdRule {

        private static final int MIN_LENGTH = 8;
        private static final int MAX_LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile(
                "GY[0-9]{6}|JY[0-9]{6}[A-Z]|(?!GY)[A-Z]{2}[0-9]{6}[A-D]");

        SocialSecurity() {
            super(new TaxIdType(COUNTRY, "SI", "Social Security number", TaxIdSubject.PERSON, "",
                    "GY y 6 números; JY, 6 números y letra; o 2 letras, 6 números y letra de A a D",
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
