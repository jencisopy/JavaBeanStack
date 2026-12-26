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
 * Identificadores fiscales de Georgia: número de identificación ({@code TIN},
 * 9 dígitos) y número personal ({@code PN}, personas físicas, 11 dígitos). No
 * tienen dígito verificador publicado.
 *
 * <p>Fuente: ficha de Georgia en la OCDE (Revenue Service).</p>
 *
 * @author Jorge Enciso
 */
final class GeorgiaRules extends CountryRules {

    private static final String COUNTRY = "GE";
    private static final String VERSION = "2026-12-25";

    GeorgiaRules() {
        super(COUNTRY,
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                                "9 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 9),
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "PN", "Número personal", TaxIdSubject.PERSON, "",
                                "11 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 11));
    }
}
