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
 * Identificadores fiscales de Moldavia: {@code IDNO} (entidades, 13 dígitos
 * comenzando con {@code 1}) e {@code IDNP} (personas físicas, 13 dígitos
 * comenzando con {@code 2}). El algoritmo de control no está publicado.
 *
 * <p>Fuente: ficha de Moldavia en la OCDE (State Tax Service).</p>
 *
 * @author Jorge Enciso
 */
final class MoldovaRules extends CountryRules {

    private static final String COUNTRY = "MD";
    private static final String VERSION = "2026-12-25";

    MoldovaRules() {
        super(COUNTRY,
                new PrefixedDigitsRule("IDNO", TaxIdSubject.ENTITY, '1', "13 números; empieza con 1"),
                new PrefixedDigitsRule("IDNP", TaxIdSubject.PERSON, '2', "13 números; empieza con 2"));
    }

    private static final class PrefixedDigitsRule extends CompactTaxIdRule {

        private static final int LENGTH = 13;
        private final char firstDigit;

        PrefixedDigitsRule(String code, TaxIdSubject subject, char firstDigit, String hint) {
            super(new TaxIdType(COUNTRY, code, code, subject, "", hint,
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, LENGTH);
            this.firstDigit = firstDigit;
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) != firstDigit
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
