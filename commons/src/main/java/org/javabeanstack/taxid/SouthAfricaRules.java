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
 * Identificador fiscal de Sudáfrica: Income Tax reference number (TIN). No
 * tiene dígito verificador publicado.
 *
 * <p>Fuente: ficha de Sudáfrica en la OCDE (SARS). Diez dígitos; el primero es
 * {@code 0}, {@code 1}, {@code 2}, {@code 3} o {@code 9}. El documento nacional
 * de identidad ({@code ID}) sigue fuera del motor como documento personal.</p>
 *
 * @author Jorge Enciso
 */
final class SouthAfricaRules extends CountryRules {

    private static final String COUNTRY = "ZA";
    private static final String VERSION = "2026-12-25";

    SouthAfricaRules() {
        super(COUNTRY, new Tin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int LENGTH = 10;
        private static final String FIRST_DIGITS = "01239";

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "10 números; empieza con 0, 1, 2, 3 o 9",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && FIRST_DIGITS.indexOf(canonical.charAt(0)) < 0
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
