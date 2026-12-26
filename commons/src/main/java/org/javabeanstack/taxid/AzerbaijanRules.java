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
 * Identificadores fiscales de Azerbaiyán: {@code TIN} (10 dígitos, el último
 * {@code 1} o {@code 2}) y Personal Identification Number ({@code FIN}, personas
 * físicas, 7 letras o dígitos sin la letra {@code O}). Ninguno tiene algoritmo
 * de verificador publicado.
 *
 * <p>Fuente: ficha de Azerbaiyán en la OCDE (State Tax Service).</p>
 *
 * @author Jorge Enciso
 */
final class AzerbaijanRules extends CountryRules {

    private static final String COUNTRY = "AZ";
    private static final String VERSION = "2026-12-25";

    AzerbaijanRules() {
        super(COUNTRY, new Tin(), new Fin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int LENGTH = 10;

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "10 números; termina en 1 o 2",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            char last = canonical.charAt(LENGTH - 1);
            return last == '1' || last == '2' ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }
    }

    private static final class Fin extends CompactTaxIdRule {

        private static final int LENGTH = 7;

        Fin() {
            super(new TaxIdType(COUNTRY, "FIN", "Personal Identification Number", TaxIdSubject.PERSON, "",
                    "7 letras o números, sin la letra O",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.indexOf('O') >= 0
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
