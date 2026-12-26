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
 * Identificadores fiscales de Kuwait: TIN (entidades, 6 dígitos) y Civil ID
 * ({@code CID}, personas físicas, 12 dígitos). Ninguno tiene dígito verificador
 * publicado.
 *
 * <p>Fuente: ficha de Kuwait en la OCDE (Ministerio de Finanzas / PACI). La
 * fecha de nacimiento embebida en el Civil ID no se interpreta.</p>
 *
 * @author Jorge Enciso
 */
final class KuwaitRules extends CountryRules {

    private static final String COUNTRY = "KW";
    private static final String VERSION = "2026-12-25";

    KuwaitRules() {
        super(COUNTRY,
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ENTITY, "",
                                "6 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 6),
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "CID", "Civil ID", TaxIdSubject.PERSON, "",
                                "12 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 12));
    }
}
