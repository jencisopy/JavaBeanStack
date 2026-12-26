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
 * Identificadores fiscales de Bulgaria: {@code EIK} (ЕИК / número de IVA con
 * prefijo opcional {@code BG}) y {@code EGN} (ЕГН, personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code BG}), para el
 * {@code EIK}, y ficha de Bulgaria en la Comisión Europea para el {@code EGN}.
 * Ambos se validan solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class BulgariaRules extends CountryRules {

    private static final String COUNTRY = "BG";
    private static final String VERSION = "2026-12-25";

    BulgariaRules() {
        super(COUNTRY, new Eik(), new Egn());
    }

    private static final class Eik extends PrefixedTaxIdRule {

        private static final int MIN_LENGTH = 9;
        private static final int MAX_LENGTH = 10;

        Eik() {
            super(new TaxIdType(COUNTRY, "EIK", "EIK (ЕИК)", TaxIdSubject.ANY, "",
                    "9 o 10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS, MIN_LENGTH, MAX_LENGTH);
        }
    }

    private static final class Egn extends CompactTaxIdRule {

        private static final int LENGTH = 10;

        Egn() {
            super(new TaxIdType(COUNTRY, "EGN", "EGN (ЕГН)", TaxIdSubject.PERSON, "",
                    "10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
