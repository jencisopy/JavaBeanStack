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
 * Identificador fiscal de Arabia Saudita: Tax Identification Number (TIN, 10
 * dígitos).
 *
 * <p>Fuente: ficha de Arabia Saudita en la OCDE (AEOI), redactada por GAZT. El
 * último dígito es de control sin algoritmo publicado: se valida solo la
 * estructura.</p>
 *
 * @author Jorge Enciso
 */
final class SaudiArabiaRules extends CountryRules {

    private static final String COUNTRY = "SA";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int LENGTH = 10;

    SaudiArabiaRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "TIN", "Tax Identification Number", TaxIdSubject.ANY, "",
                        "10 números", TaxIdLevel.STRUCTURE, false, VERSION),
                SEPARATORS, TaxIdRule.DIGITS, LENGTH));
    }
}
