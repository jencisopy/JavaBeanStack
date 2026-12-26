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
 * Identificadores fiscales de Albania: {@code NIPT} y número de identidad
 * ({@code NID}, solo personas físicas). Comparten formato y ninguno tiene
 * algoritmo de control publicado.
 *
 * <p>Fuente: ficha de Albania en la OCDE. Diez caracteres: una letra, ocho
 * dígitos y una letra.</p>
 *
 * @author Jorge Enciso
 */
final class AlbaniaRules extends CountryRules {

    private static final String COUNTRY = "AL";
    private static final String VERSION = "2026-12-25";

    AlbaniaRules() {
        super(COUNTRY,
                new AlphanumericRule("NIPT", "NIPT", TaxIdSubject.ANY),
                new AlphanumericRule("NID", "Número de identidad", TaxIdSubject.PERSON));
    }

    private static final class AlphanumericRule extends CompactTaxIdRule {

        private static final int LENGTH = 10;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z][0-9]{8}[A-Z]");

        AlphanumericRule(String code, String label, TaxIdSubject subject) {
            super(new TaxIdType(COUNTRY, code, label, subject, "",
                    "1 letra, 8 números y 1 letra",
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
