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
 * Identificadores fiscales de Hong Kong: Business Registration number (BRN, 8
 * dígitos, los primeros del certificado, personas jurídicas) y HKID number (1 o 2 letras, 6 dígitos y carácter
 * de control de {@code 0} a {@code 9} o {@code A}, personas físicas).
 *
 * <p>Fuente: ficha de Hong Kong en la OCDE (AEOI), redactada por Inland Revenue
 * Department. Sin algoritmo de dígito verificador publicado: se valida solo la
 * estructura. En {@code HKID} se admiten y se quitan los paréntesis que suelen
 * encerrar el carácter de control.</p>
 *
 * @author Jorge Enciso
 */
final class HongKongRules extends CountryRules {

    private static final String COUNTRY = "HK";
    private static final String VERSION = "2026-12-25";
    private static final String BRN_SEPARATORS = " .-/";
    private static final int BRN_LENGTH = 8;

    HongKongRules() {
        super(COUNTRY,
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "BRN", "Business Registration number",
                        TaxIdSubject.ENTITY, "", "8 números (los 8 primeros del certificado)",
                        TaxIdLevel.STRUCTURE, false, VERSION),
                        BRN_SEPARATORS, TaxIdRule.DIGITS, BRN_LENGTH),
                new Hkid());
    }

    /** HKID: 1 o 2 letras, 6 dígitos y carácter de control (0 a 9 o A), con paréntesis opcionales. */
    private static final class Hkid extends CompactTaxIdRule {

        private static final String SEPARATORS = " .-/()";
        private static final int MIN_LENGTH = 8;
        private static final int MAX_LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z]{1,2}[0-9]{6}[0-9A]");

        Hkid() {
            super(new TaxIdType(COUNTRY, "HKID", "HKID number", TaxIdSubject.PERSON, "",
                    "1 o 2 letras, 6 números y carácter de control (0 a 9 o A)",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS_AND_LETTERS, MIN_LENGTH, MAX_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
