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
 * Regla de un tipo que se escribe corrido: se quitan los separadores que admite
 * y se comprueban sus caracteres y su longitud.
 *
 * @author Jorge Enciso
 */
class CompactTaxIdRule extends TaxIdRule {

    /** Solo dígitos ASCII. */
    static final Pattern DIGITS = Pattern.compile("[0-9]*");

    private final String separators;
    private final Pattern charset;
    private final int minLength;
    private final int maxLength;

    /**
     * Crea la regla con un rango de longitud.
     *
     * @param type tipo.
     * @param separators símbolos que se admiten y se quitan al normalizar.
     * @param charset caracteres admitidos, ya en mayúsculas.
     * @param minLength longitud mínima sin separadores.
     * @param maxLength longitud máxima sin separadores.
     */
    CompactTaxIdRule(TaxIdType type, String separators, Pattern charset, int minLength, int maxLength) {
        super(type);
        this.separators = separators;
        this.charset = charset;
        this.minLength = minLength;
        this.maxLength = maxLength;
    }

    /**
     * Crea la regla con una longitud fija.
     *
     * @param type tipo.
     * @param separators símbolos que se admiten y se quitan al normalizar.
     * @param charset caracteres admitidos, ya en mayúsculas.
     * @param length longitud sin separadores.
     */
    CompactTaxIdRule(TaxIdType type, String separators, Pattern charset, int length) {
        this(type, separators, charset, length, length);
    }

    @Override
    String normalize(String value) {
        StringBuilder result = new StringBuilder();
        for (char c : value.trim().toCharArray()) {
            if (separators.indexOf(c) < 0) {
                result.append(c);
            }
        }
        return toUpperAscii(result.toString());
    }

    @Override
    TaxIdCause checkStructure(String canonical) {
        if (!charset.matcher(canonical).matches()) {
            return TaxIdCause.CHARSET;
        }
        return canonical.length() < minLength || canonical.length() > maxLength
                ? TaxIdCause.LENGTH : TaxIdCause.NONE;
    }
}
