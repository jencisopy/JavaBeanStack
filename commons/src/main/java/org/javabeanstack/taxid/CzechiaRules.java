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
 * Identificadores fiscales de la República Checa: {@code DIC} (DIČ, con prefijo
 * opcional {@code CZ}) y Rodné číslo ({@code RC}, personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code CZ}), y fichas de la
 * República Checa en la Comisión Europea y en la OCDE («Czechia - Information
 * on Tax Identification Numbers»). Ninguna publica algoritmo de dígito
 * verificador: ambos tipos se validan en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class CzechiaRules extends CountryRules {

    private static final String COUNTRY = "CZ";
    private static final String VERSION = "2026-12-25";

    CzechiaRules() {
        super(COUNTRY, new Dic(), new RodneCislo());
    }

    private static final class Dic extends PrefixedTaxIdRule {

        private static final int MIN_LENGTH = 8;
        private static final int MAX_LENGTH = 10;

        Dic() {
            super(new TaxIdType(COUNTRY, "DIC", "DIČ", TaxIdSubject.ANY, "",
                    "8 a 10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS, MIN_LENGTH, MAX_LENGTH);
        }
    }

    private static final class RodneCislo extends CompactTaxIdRule {

        private static final int MIN_LENGTH = 9;
        private static final int MAX_LENGTH = 10;

        RodneCislo() {
            super(new TaxIdType(COUNTRY, "RC", "Rodné číslo", TaxIdSubject.PERSON, "",
                    "9 o 10 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, MIN_LENGTH, MAX_LENGTH);
        }
    }
}
