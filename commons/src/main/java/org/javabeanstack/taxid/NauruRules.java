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
 * Identificador fiscal de Nauru: TIN. No tiene dígito verificador publicado.
 *
 * <p>Fuente: ficha de Nauru en la OCDE (Nauru Revenue Office). Nueve dígitos,
 * escritos habitualmente con guiones ({@code 123-456-789}).</p>
 *
 * @author Jorge Enciso
 */
final class NauruRules extends CountryRules {

    private static final String COUNTRY = "NR";
    private static final String VERSION = "2026-12-25";

    NauruRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                        "9 números (123-456-789)", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-/", TaxIdRule.DIGITS, 9));
    }
}
