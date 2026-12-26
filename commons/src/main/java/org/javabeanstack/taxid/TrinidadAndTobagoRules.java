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
 * Identificador fiscal de Trinidad y Tobago: BIR file number (BIR). No tiene
 * dígito verificador.
 *
 * <p>Fuente: ficha de Trinidad y Tobago en la OCDE, leída en la transcripción de
 * ARCA («Estructuras de NIF/TIN por país»). Son 10 dígitos.</p>
 *
 * @author Jorge Enciso
 */
final class TrinidadAndTobagoRules extends CountryRules {

    private static final String COUNTRY = "TT";
    private static final String VERSION = "2026-12-25";
    private static final int LENGTH = 10;

    TrinidadAndTobagoRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "BIR", "BIR", TaxIdSubject.ANY, "",
                        "10 números", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-/", TaxIdRule.DIGITS, LENGTH));
    }
}
