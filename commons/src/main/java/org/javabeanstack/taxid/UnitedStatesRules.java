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
 * Identificador fiscal de los Estados Unidos: EIN. No tiene dígito verificador.
 *
 * <p>Fuentes: IRS, instrucciones del formulario SS-4, y ficha de los Estados Unidos
 * en la OCDE. El prefijo no se comprueba. El SSN y el ITIN no son tipos de esta
 * versión: su máscara ({@code XXX-XX-XXXX}) no se acepta como EIN.</p>
 *
 * @author Jorge Enciso
 */
final class UnitedStatesRules extends CountryRules {

    private static final String COUNTRY = "US";
    private static final String VERSION = "2026-12-23";

    UnitedStatesRules() {
        super(COUNTRY, new Ein());
    }

    private static final class Ein extends CompactTaxIdRule {

        private static final int LENGTH = 9;
        private static final int HYPHEN = 2;
        private static final Pattern MASKED = Pattern.compile("[0-9]{2}-[0-9]{7}");
        private static final Pattern DIGITS_AND_HYPHENS = Pattern.compile("[0-9-]*");

        Ein() {
            super(new TaxIdType(COUNTRY, "EIN", "EIN", TaxIdSubject.ANY, "XX-XXXXXXX",
                    "9 números", TaxIdLevel.STRUCTURE, false, VERSION), " ", DIGITS, LENGTH);
        }

        /** Quita el guion solo si está en su lugar. */
        @Override
        String normalize(String value) {
            String result = super.normalize(value);
            return MASKED.matcher(result).matches() ? result.replace("-", "") : result;
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            if (canonical.indexOf('-') >= 0 && DIGITS_AND_HYPHENS.matcher(canonical).matches()) {
                return TaxIdCause.STRUCTURE;
            }
            return super.checkStructure(canonical);
        }

        @Override
        String format(String canonical) {
            return canonical.substring(0, HYPHEN) + "-" + canonical.substring(HYPHEN);
        }

        /** Nueve dígitos sin guion también pueden ser un SSN o un ITIN. */
        @Override
        boolean isConclusive(String value) {
            return MASKED.matcher(super.normalize(value)).matches();
        }
    }
}
