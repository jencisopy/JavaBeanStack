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
 * Identificador fiscal de Uganda: TIN.
 *
 * <p>Fuente: ficha de Uganda en la OCDE (URA). Diez dígitos; la ficha menciona
 * un mecanismo «Mod 97» sin publicar el cálculo.</p>
 *
 * @author Jorge Enciso
 */
final class UgandaRules extends CountryRules {

    private static final String COUNTRY = "UG";
    private static final String VERSION = "2026-12-25";

    UgandaRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                        "10 números", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-/", TaxIdRule.DIGITS, 10));
    }
}
