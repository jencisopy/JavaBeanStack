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
 * Identificador fiscal de Santa Lucía: Tax Identification Number (TIN). No tiene
 * dígito verificador.
 *
 * <p>Fuente: ficha de Santa Lucía en la OCDE. Consta de un máximo de seis
 * dígitos (de 1 a 6 dígitos).</p>
 *
 * @author Jorge Enciso
 */
final class SaintLuciaRules extends CountryRules {

    private static final String COUNTRY = "LC";
    private static final String VERSION = "2026-12-25";
    private static final int MIN_LENGTH = 1;
    private static final int MAX_LENGTH = 6;

    SaintLuciaRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                        "De 1 a 6 números", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-/", TaxIdRule.DIGITS, MIN_LENGTH, MAX_LENGTH));
    }
}
