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
 * Identificadores fiscales de Pakistán: National Tax Number (NTN, 7 dígitos,
 * personas jurídicas) y CNIC number (13 dígitos, personas físicas). La longitud
 * los distingue.
 *
 * <p>Fuente: ficha de Pakistán en la OCDE (AEOI), redactada por el Federal
 * Board of Revenue (FBR). Sin algoritmo de dígito verificador publicado: se
 * valida solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class PakistanRules extends CountryRules {

    private static final String COUNTRY = "PK";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int NTN_LENGTH = 7;
    private static final int CNIC_LENGTH = 13;

    PakistanRules() {
        super(COUNTRY,
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "NTN", "National Tax Number",
                        TaxIdSubject.ENTITY, "", "7 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, NTN_LENGTH),
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "CNIC", "CNIC number",
                        TaxIdSubject.PERSON, "", "13 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, CNIC_LENGTH));
    }
}
