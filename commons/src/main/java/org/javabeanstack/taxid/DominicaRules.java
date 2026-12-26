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
 * Identificador fiscal de Dominica: Tax Identification Number (TIN).
 *
 * <p>Fuente: ficha de Dominica en la OCDE. Consta de un máximo de seis dígitos,
 * que se asignan en orden, más un dígito de control cuyo algoritmo no está
 * publicado y que puede no informarse (de 1 a 7 dígitos).</p>
 *
 * @author Jorge Enciso
 */
final class DominicaRules extends CountryRules {

    private static final String COUNTRY = "DM";
    private static final String VERSION = "2026-12-25";
    private static final int MIN_LENGTH = 1;
    private static final int MAX_LENGTH = 7;

    DominicaRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                        "De 1 a 7 números", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-/", TaxIdRule.DIGITS, MIN_LENGTH, MAX_LENGTH));
    }
}
