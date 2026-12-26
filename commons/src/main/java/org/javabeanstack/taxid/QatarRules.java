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
 * Identificador fiscal de Catar: Tax Identification Number (TIN), de 10 dígitos
 * empezando con {@code 5} (GTA) o {@code T} seguida de 5 dígitos (entidades del
 * Qatar Financial Centre).
 *
 * <p>Fuente: ficha de Catar en la OCDE (AEOI), redactada por General Tax
 * Authority y QFCA. La forma de 10 dígitos incluye un dígito de control sin
 * algoritmo publicado: se valida solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class QatarRules extends CountryRules {

    private static final String COUNTRY = "QA";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";

    QatarRules() {
        super(COUNTRY, new Tin());
    }

    /** TIN: 10 dígitos empezando con 5, o T seguida de 5 dígitos (QFC). */
    private static final class Tin extends CompactTaxIdRule {

        private static final int QFC_LENGTH = 6;
        private static final int GTA_LENGTH = 10;
        private static final Pattern STRUCTURE = Pattern.compile("5[0-9]{9}|T[0-9]{5}");

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "Tax Identification Number", TaxIdSubject.ANY, "",
                    "10 números empezando con 5, o T seguido de 5 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS_AND_LETTERS, QFC_LENGTH, GTA_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            int length = canonical.length();
            if (length != QFC_LENGTH && length != GTA_LENGTH) {
                return TaxIdCause.LENGTH;
            }
            return STRUCTURE.matcher(canonical).matches() ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }
    }
}
