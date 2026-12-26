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
 * Identificadores fiscales de San Marino: Codice Operatore Economico
 * ({@code COE}, entidades, 5 dígitos con o sin prefijo {@code SM}) y número de
 * seguridad social ({@code ISS}, personas físicas, de 1 a 9 dígitos). No tienen
 * dígito verificador publicado.
 *
 * <p>Fuente: ficha de San Marino en la OCDE, que permite omitir los ceros
 * iniciales. La forma canónica del {@code COE} no lleva el prefijo {@code SM} y
 * repone esos ceros.</p>
 *
 * @author Jorge Enciso
 */
final class SanMarinoRules extends CountryRules {

    private static final String COUNTRY = "SM";
    private static final String VERSION = "2026-12-25";

    SanMarinoRules() {
        super(COUNTRY,
                new Coe(),
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "ISS", "Número de seguridad social", TaxIdSubject.PERSON, "",
                                "De 1 a 9 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 1, 9));
    }

    private static final class Coe extends CompactTaxIdRule {

        private static final String PREFIX = "SM";
        private static final int LENGTH = 5;

        Coe() {
            super(new TaxIdType(COUNTRY, "COE", "COE", TaxIdSubject.ENTITY, "",
                    "De 1 a 5 números, con o sin prefijo SM",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, LENGTH);
        }

        /** Quita el prefijo optativo {@code SM} y repone los ceros iniciales omitidos. */
        @Override
        String normalize(String value) {
            String cleaned = super.normalize(value);
            String number = cleaned.startsWith(PREFIX) ? cleaned.substring(PREFIX.length()) : cleaned;
            return number.isEmpty() || number.length() >= LENGTH || !DIGITS.matcher(number).matches()
                    ? number : "0".repeat(LENGTH - number.length()) + number;
        }
    }
}
