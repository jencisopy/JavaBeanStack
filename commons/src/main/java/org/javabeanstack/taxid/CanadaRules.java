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
 * Identificador fiscal de las entidades de Canadá: Business Number (BN). No
 * tiene dígito verificador.
 *
 * <p>Fuente: ficha de Canadá en la OCDE. El SIN de personas físicas no se ofrece
 * como tipo fiscal por ser un identificador personal de uso restringido; al medir
 * también 9 dígitos, el formato no alcanza para deducir el {@code BN} salvo en
 * personas jurídicas.</p>
 *
 * @author Jorge Enciso
 */
final class CanadaRules extends CountryRules {

    private static final String COUNTRY = "CA";
    private static final String VERSION = "2026-12-25";

    CanadaRules() {
        super(COUNTRY, new Bn());
    }

    private static final class Bn extends CompactTaxIdRule {

        private static final int LENGTH = 9;

        Bn() {
            super(new TaxIdType(COUNTRY, "BN", "BN", TaxIdSubject.ENTITY, "",
                    "9 números", TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, LENGTH);
        }

        /** Nueve dígitos también pueden ser un SIN de persona física. */
        @Override
        boolean isConclusive(String value) {
            return false;
        }
    }
}
