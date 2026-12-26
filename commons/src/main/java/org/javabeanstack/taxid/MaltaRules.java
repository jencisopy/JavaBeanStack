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
 * Identificadores fiscales de Malta: {@code VAT} (número de IVA con prefijo
 * opcional {@code MT}) e {@code ID} (Identity card / TIN de personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code MT}), para el
 * {@code VAT}, y fichas de Malta en la Comisión Europea y en la OCDE para el
 * {@code ID} (7 dígitos con ceros iniciales obligatorios en tratamiento
 * informático más una letra de {@code M, G, A, P, L, H, B, Z}, o 9 dígitos).
 * Ambos se validan solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class MaltaRules extends CountryRules {

    private static final String COUNTRY = "MT";
    private static final String VERSION = "2026-12-25";

    MaltaRules() {
        super(COUNTRY, new Vat(), new Id());
    }

    private static final class Vat extends PrefixedTaxIdRule {

        private static final int LENGTH = 8;

        Vat() {
            super(new TaxIdType(COUNTRY, "VAT", "VAT number", TaxIdSubject.ANY, "",
                    "8 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }
    }

    private static final class Id extends CompactTaxIdRule {

        private static final int NATIONAL_ID_LENGTH = 8;
        private static final int EXPATRIATE_TIN_LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]{7}[MGAPLHBZ]|[0-9]{9}");

        Id() {
            super(new TaxIdType(COUNTRY, "ID", "Identity card / TIN", TaxIdSubject.PERSON, "",
                    "8 caracteres (7 números y letra M, G, A, P, L, H, B o Z) o 9 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS_AND_LETTERS,
                    NATIONAL_ID_LENGTH, EXPATRIATE_TIN_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
