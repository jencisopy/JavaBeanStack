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
 * Identificadores fiscales de Argentina: CUIT y CUIL. Tienen la misma estructura
 * y el mismo dígito verificador; solo quien carga el dato los distingue.
 *
 * <p>Fuentes: ARCA, «Estructuras TIN por país», para la estructura. El algoritmo
 * del verificador viene de fuentes secundarias coincidentes.</p>
 *
 * <p>El prefijo no rechaza: hay prefijos en uso que la ficha oficial no enumera.</p>
 *
 * @author Jorge Enciso
 */
final class ArgentinaRules extends CountryRules {

    private static final String COUNTRY = "AR";
    private static final String VERSION = "2026-12-23";
    private static final int MAX_WEIGHT = 7;

    ArgentinaRules() {
        super(COUNTRY, new CuitRule("CUIT", TaxIdSubject.ANY), new CuitRule("CUIL", TaxIdSubject.PERSON));
    }

    /** Los prefijos 30 y 33 son de personas jurídicas. */
    @Override
    TaxIdSubject impliedSubject(String canonical) {
        return canonical.startsWith("30") || canonical.startsWith("33") ? TaxIdSubject.ENTITY : null;
    }

    private static final class CuitRule extends MaskedTaxIdRule {

        CuitRule(String code, TaxIdSubject subject) {
            super(new TaxIdType(COUNTRY, code, code, subject, "XX-XXXXXXXX-D",
                    "10 números y un dígito verificador",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, true, VERSION), false);
        }

        /** Un resto 1 daría 10: ese número no tiene verificador válido. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int last = canonical.length() - 1;
            int remainder = TaxIdCheckDigits.modulo11Remainder(canonical.substring(0, last), MAX_WEIGHT);
            return remainder != 1 && (11 - remainder) % 11 == canonical.charAt(last) - '0';
        }
    }
}
