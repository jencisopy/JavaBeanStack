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
 * Identificador fiscal de Perú: RUC.
 *
 * <p>Fuente: ficha de Perú en la OCDE, redactada por la SUNAT, para la estructura.
 * El prefijo no rechaza, porque hay históricos que la ficha no enumera. El
 * algoritmo del verificador viene de fuentes secundarias: solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class PeruRules extends CountryRules {

    private static final String COUNTRY = "PE";
    private static final String VERSION = "2026-12-23";
    private static final int LENGTH = 11;
    private static final int MAX_WEIGHT = 7;

    PeruRules() {
        super(COUNTRY, new Ruc());
    }

    private static final class Ruc extends CompactTaxIdRule {

        Ruc() {
            super(new TaxIdType(COUNTRY, "RUC", "RUC", TaxIdSubject.ANY, "", "11 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION), " -", DIGITS, LENGTH);
        }

        /** El verificador es 11 menos el resto; de 10 y 11 queda la última cifra. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int last = canonical.length() - 1;
            int remainder = TaxIdCheckDigits.modulo11Remainder(canonical.substring(0, last), MAX_WEIGHT);
            return (11 - remainder) % 10 == canonical.charAt(last) - '0';
        }
    }
}
