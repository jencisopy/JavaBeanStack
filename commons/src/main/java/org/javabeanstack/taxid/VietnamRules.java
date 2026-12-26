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
 * Identificadores fiscales de Vietnam: código tributario ({@code MST}) y número
 * de identificación personal ({@code CCCD}).
 *
 * <p>Fuentes: Circular 90/2026/TT-BTC del Ministerio de Finanzas de Vietnam
 * (artículo 5: 10 dígitos, o 13 dígitos escritos como 10 + guion + 3 para
 * unidades dependientes; el décimo dígito es de control sin algoritmo publicado)
 * y comunicado del Portal del Gobierno de Vietnam sobre el uso del número de
 * identificación personal de 12 dígitos como código tributario de personas
 * físicas desde julio de 2025.</p>
 *
 * @author Jorge Enciso
 */
final class VietnamRules extends CountryRules {

    private static final String COUNTRY = "VN";
    private static final String VERSION = "2026-12-25";

    VietnamRules() {
        super(COUNTRY, new Mst(), new Cccd());
    }

    /** Código tributario de 10 dígitos, o 13 con código de sucursal de 3 dígitos. */
    private static final class Mst extends TaxIdRule {

        private static final String SEPARATORS = " .-/";
        private static final int BASE_LENGTH = 10;
        private static final int BRANCH_LENGTH = 13;

        Mst() {
            super(new TaxIdType(COUNTRY, "MST", "Mã số thuế", TaxIdSubject.ANY, "",
                    "10 o 13 números (10 + 3 de sucursal)", TaxIdLevel.STRUCTURE, false, VERSION));
        }

        @Override
        String normalize(String value) {
            return strip(value, SEPARATORS);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            if (!DIGITS.matcher(canonical).matches()) {
                return TaxIdCause.CHARSET;
            }
            int length = canonical.length();
            return length == BASE_LENGTH || length == BRANCH_LENGTH
                    ? TaxIdCause.NONE : TaxIdCause.LENGTH;
        }
    }

    /** Número de identificación personal de 12 dígitos usado como código tributario de personas físicas. */
    private static final class Cccd extends CompactTaxIdRule {

        private static final int LENGTH = 12;

        Cccd() {
            super(new TaxIdType(COUNTRY, "CCCD", "N.º de identificación personal",
                    TaxIdSubject.PERSON, "", "12 números", TaxIdLevel.STRUCTURE, false, VERSION),
                    " .-/", DIGITS, LENGTH);
        }

        /** El CCCD es solo de personas físicas: sin sujeto físico no se deduce. */
        @Override
        boolean isConclusive(String value) {
            return false;
        }
    }
}
