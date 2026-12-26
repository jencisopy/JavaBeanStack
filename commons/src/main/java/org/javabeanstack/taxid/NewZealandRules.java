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
 * Identificador fiscal de Nueva Zelanda: IRD number (8 o 9 dígitos).
 *
 * <p>Fuente: ficha de Nueva Zelanda en la OCDE (AEOI), redactada por Inland
 * Revenue. La ficha menciona un dígito verificador al final sin publicar su
 * algoritmo, por lo que se valida solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class NewZealandRules extends CountryRules {

    private static final String COUNTRY = "NZ";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 9;

    NewZealandRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "IRD", "IRD number", TaxIdSubject.ANY, "",
                        "8 o 9 números", TaxIdLevel.STRUCTURE, false, VERSION),
                SEPARATORS, TaxIdRule.DIGITS, MIN_LENGTH, MAX_LENGTH));
    }
}
