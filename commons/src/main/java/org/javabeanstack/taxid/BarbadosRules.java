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
 * Identificador fiscal de Barbados: Tax Identification Number (TIN). No tiene
 * dígito verificador.
 *
 * <p>Fuente: ficha de Barbados en la OCDE. Son 13 dígitos y el primero es
 * {@code 1}.</p>
 *
 * @author Jorge Enciso
 */
final class BarbadosRules extends CountryRules {

    private static final String COUNTRY = "BB";
    private static final String VERSION = "2026-12-25";

    BarbadosRules() {
        super(COUNTRY, new Tin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int LENGTH = 13;
        private static final String PREFIX = "1";

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "13 números, empezando con 1", TaxIdLevel.STRUCTURE, false, VERSION),
                    " .-/", DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !canonical.startsWith(PREFIX)
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
