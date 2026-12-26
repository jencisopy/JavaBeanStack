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
 * Identificadores fiscales de Rumanía: {@code CUI} (CUI / CIF, registro fiscal
 * y de IVA con prefijo opcional {@code RO}) y {@code CNP} (CNP / NIF, personas
 * físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code RO}), para el
 * {@code CUI}, y fichas de Rumanía en la OCDE y en la Comisión Europea para el
 * {@code CNP}. Ambos se validan solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class RomaniaRules extends CountryRules {

    private static final String COUNTRY = "RO";
    private static final String VERSION = "2026-12-25";

    RomaniaRules() {
        super(COUNTRY, new Cui(), new Cnp());
    }

    private static final class Cui extends PrefixedTaxIdRule {

        private static final int MIN_LENGTH = 2;
        private static final int MAX_LENGTH = 10;

        Cui() {
            super(new TaxIdType(COUNTRY, "CUI", "CUI / CIF", TaxIdSubject.ANY, "",
                    "2 a 10 números, sin empezar con 0",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS, MIN_LENGTH, MAX_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) == '0'
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }

    private static final class Cnp extends CompactTaxIdRule {

        private static final int LENGTH = 13;

        Cnp() {
            super(new TaxIdType(COUNTRY, "CNP", "CNP / NIF", TaxIdSubject.PERSON, "",
                    "13 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
