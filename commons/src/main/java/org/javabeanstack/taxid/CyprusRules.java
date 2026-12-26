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
 * Identificador fiscal de Chipre: {@code TIC} (Tax Identification Code, número
 * fiscal nacional y de IVA con prefijo opcional {@code CY}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code CY}), y fichas de
 * Chipre en la Comisión Europea y en la OCDE (8 dígitos seguidos de una letra
 * latina). Se valida solo en estructura, sin restringir la primera cifra.</p>
 *
 * @author Jorge Enciso
 */
final class CyprusRules extends CountryRules {

    private static final String COUNTRY = "CY";
    private static final String VERSION = "2026-12-25";

    CyprusRules() {
        super(COUNTRY, new Tic());
    }

    private static final class Tic extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]{8}[A-Z]");

        Tic() {
            super(new TaxIdType(COUNTRY, "TIC", "TIC", TaxIdSubject.ANY, "",
                    "9 caracteres: 8 números y 1 letra",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
