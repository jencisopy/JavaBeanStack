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

import java.util.List;

/**
 * Identificadores fiscales de Suiza: {@code UID} (con prefijo opcional
 * {@code CHE} y sufijo opcional {@code MWST}, {@code TVA} o {@code IVA}) y
 * número de seguro social {@code AHV} (personas físicas).
 *
 * <p>Fuente: ficha de Suiza en la OCDE («Switzerland - Information on Tax
 * Identification Numbers»). La fuente menciona un cálculo módulo 11 sin dar los
 * pesos en el {@code UID} y un dígito final sin fórmula en el {@code AHV}: ambos
 * tipos se validan solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class SwitzerlandRules extends CountryRules {

    private static final String COUNTRY = "CH";
    private static final String VERSION = "2026-12-25";

    SwitzerlandRules() {
        super(COUNTRY, new Uid(), new Ahv());
    }

    private static final class Uid extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final String PREFIX = "CHE";
        private static final List<String> SUFFIXES = List.of("MWST", "TVA", "IVA");

        Uid() {
            super(new TaxIdType(COUNTRY, "UID", "UID / n.º de IVA", TaxIdSubject.ANY, "",
                    "9 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PREFIX, SUFFIXES, DIGITS, LENGTH);
        }
    }

    private static final class Ahv extends CompactTaxIdRule {

        private static final int LENGTH = 13;
        private static final String COUNTRY_PREFIX = "756";

        Ahv() {
            super(new TaxIdType(COUNTRY, "AHV", "N.º AHV", TaxIdSubject.PERSON, "",
                    "13 números, empezando con 756",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !canonical.startsWith(COUNTRY_PREFIX)
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
