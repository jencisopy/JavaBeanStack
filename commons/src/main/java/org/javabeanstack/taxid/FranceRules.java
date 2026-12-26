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
 * Identificadores fiscales de Francia: número de TVA intracomunitario
 * ({@code VAT}, con prefijo opcional {@code FR}), {@code SIREN} (entidades) y
 * número fiscal de referencia ({@code SPI}, personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code FR}), para el
 * {@code VAT}; ficha de Francia en la OCDE para el {@code SIREN} y el
 * {@code SPI}; y ficha de Francia en la Comisión Europea para el {@code SPI}.
 * Ninguna publica algoritmo de dígito verificador: los tres tipos se validan en
 * estructura.</p>
 *
 * @author Jorge Enciso
 */
final class FranceRules extends CountryRules {

    private static final String COUNTRY = "FR";
    private static final String VERSION = "2026-12-25";

    FranceRules() {
        super(COUNTRY, new Vat(), new Siren(), new Spi());
    }

    private static final class Vat extends PrefixedTaxIdRule {

        private static final int LENGTH = 11;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9A-Z]{2}[0-9]{9}");

        Vat() {
            super(new TaxIdType(COUNTRY, "VAT", "N.º de TVA", TaxIdSubject.ANY, "",
                    "11 caracteres: 2 letras o números y 9 números",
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

    private static final class Siren extends CompactTaxIdRule {

        private static final int LENGTH = 9;

        Siren() {
            super(new TaxIdType(COUNTRY, "SIREN", "SIREN", TaxIdSubject.ENTITY, "",
                    "9 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }

    private static final class Spi extends CompactTaxIdRule {

        private static final int LENGTH = 13;

        Spi() {
            super(new TaxIdType(COUNTRY, "SPI", "Numéro fiscal", TaxIdSubject.PERSON, "",
                    "13 números, empezando con 0, 1, 2 o 3",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) > '3'
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
