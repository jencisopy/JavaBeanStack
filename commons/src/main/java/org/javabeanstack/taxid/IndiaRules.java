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
 * Identificador fiscal de la India: Permanent Account Number (PAN, 10
 * caracteres: 5 letras, 4 dígitos y 1 letra). El GSTIN queda fuera de alcance
 * por falta de fuente oficial de su estructura.
 *
 * <p>Fuente: ficha de la India en la OCDE (AEOI). La última letra es de control
 * sin algoritmo publicado, y la cuarta letra no se restringe a una lista cerrada
 * por criterio permisivo: se valida solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class IndiaRules extends CountryRules {

    private static final String COUNTRY = "IN";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";

    IndiaRules() {
        super(COUNTRY, new Pan());
    }

    /** Permanent Account Number: 5 letras, 4 dígitos y 1 letra. */
    private static final class Pan extends CompactTaxIdRule {

        private static final int LENGTH = 10;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z]{5}[0-9]{4}[A-Z]");

        Pan() {
            super(new TaxIdType(COUNTRY, "PAN", "Permanent Account Number", TaxIdSubject.ANY, "",
                    "5 letras, 4 números y 1 letra", TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
