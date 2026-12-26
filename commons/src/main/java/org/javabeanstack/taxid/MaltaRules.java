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
 * Identificadores fiscales de Malta: {@code VAT} (número de IVA con prefijo
 * opcional {@code MT}), {@code ID} (Identity card / TIN de personas físicas) y
 * {@code TIN} (número de contribuyente de las entidades).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code MT}), para el
 * {@code VAT}, y fichas de Malta en la Comisión Europea y en la OCDE para el
 * {@code ID} (7 dígitos más una letra de {@code M, G, A, P, L, H, B, Z}, o 9
 * dígitos). Los 4 primeros dígitos de la cédula se pueden omitir si son cero: la
 * forma canónica los repone, porque en tratamiento informático son
 * obligatorios. La ficha de la OCDE da los mismos 9 dígitos a las entidades
 * residentes, en un número distinto del de IVA. Los tres se validan solo en
 * estructura.</p>
 *
 * @author Jorge Enciso
 */
final class MaltaRules extends CountryRules {

    private static final String COUNTRY = "MT";
    private static final String VERSION = "2026-12-25";
    /** Largo del número que se asigna a los no nacionales y a las entidades. */
    private static final int TIN_LENGTH = 9;

    MaltaRules() {
        super(COUNTRY, new Vat(), new Id(), new Tin());
    }

    private static final class Vat extends PrefixedTaxIdRule {

        private static final int LENGTH = 8;

        Vat() {
            super(new TaxIdType(COUNTRY, "VAT", "VAT number", TaxIdSubject.ANY, "",
                    "8 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }
    }

    private static final class Id extends CompactTaxIdRule {

        private static final int NATIONAL_ID_LENGTH = 8;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]{7}[MGAPLHBZ]|[0-9]{9}");
        private static final Pattern SHORT_NATIONAL_ID = Pattern.compile("[0-9]{3,6}[MGAPLHBZ]");

        Id() {
            super(new TaxIdType(COUNTRY, "ID", "Identity card / TIN", TaxIdSubject.PERSON, "",
                    "de 3 a 7 números y letra M, G, A, P, L, H, B o Z, o 9 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS_AND_LETTERS,
                    NATIONAL_ID_LENGTH, TIN_LENGTH);
        }

        /** Repone los ceros iniciales que se pueden omitir en la cédula. */
        @Override
        String normalize(String value) {
            String cleaned = super.normalize(value);
            return SHORT_NATIONAL_ID.matcher(cleaned).matches()
                    ? "0".repeat(NATIONAL_ID_LENGTH - cleaned.length()) + cleaned : cleaned;
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }

    private static final class Tin extends CompactTaxIdRule {

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "Taxpayer reference number", TaxIdSubject.ENTITY, "",
                    "9 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, TIN_LENGTH);
        }
    }
}
