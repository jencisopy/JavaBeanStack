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
 * Regla de un tipo de largo fijo descrito por su máscara: {@code X} es un
 * carácter admitido por el tipo, {@code D} un dígito verificador y cualquier otro
 * símbolo es puntuación, que se admite y se quita al normalizar.
 *
 * @author Jorge Enciso
 */
abstract class MaskedTaxIdRule extends TaxIdRule {

    private final Pattern charset;
    private final String positions;
    private final String punctuation;

    /**
     * Crea la regla a partir de la máscara del tipo.
     *
     * @param type tipo, con su máscara.
     * @param lettersAllowed verdadero si las posiciones {@code X} admiten
     * {@code A-Z} además de {@code 0-9}.
     */
    MaskedTaxIdRule(TaxIdType type, boolean lettersAllowed) {
        super(type);
        this.charset = lettersAllowed ? DIGITS_AND_LETTERS : DIGITS;
        this.positions = type.mask().replaceAll("[^XD]", "");
        this.punctuation = type.mask().replaceAll("[XD]", "");
    }

    @Override
    String normalize(String value) {
        return strip(value, punctuation);
    }

    @Override
    TaxIdCause checkStructure(String canonical) {
        if (!charset.matcher(canonical).matches()) {
            return TaxIdCause.CHARSET;
        }
        if (canonical.length() != positions.length()) {
            return TaxIdCause.LENGTH;
        }
        for (int i = 0; i < positions.length(); i++) {
            if (positions.charAt(i) == 'D' && canonical.charAt(i) > '9') {
                return TaxIdCause.STRUCTURE;
            }
        }
        return TaxIdCause.NONE;
    }
}
