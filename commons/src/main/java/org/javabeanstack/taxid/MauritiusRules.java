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
 * Identificador fiscal de Mauricio: Tax Account Number (TAN). No tiene dígito
 * verificador publicado.
 *
 * <p>Fuente: ficha de Mauricio en la OCDE (MRA). Ocho dígitos; el primero es
 * {@code 1}, {@code 2}, {@code 3}, {@code 5}, {@code 7} u {@code 8}. No se
 * rechaza según la clase de persona.</p>
 *
 * @author Jorge Enciso
 */
final class MauritiusRules extends CountryRules {

    private static final String COUNTRY = "MU";
    private static final String VERSION = "2026-12-25";

    MauritiusRules() {
        super(COUNTRY, new Tan());
    }

    private static final class Tan extends CompactTaxIdRule {

        private static final int LENGTH = 8;
        private static final String FIRST_DIGITS = "123578";

        Tan() {
            super(new TaxIdType(COUNTRY, "TAN", "TAN", TaxIdSubject.ANY, "",
                    "8 números; empieza con 1, 2, 3, 5, 7 u 8",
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
