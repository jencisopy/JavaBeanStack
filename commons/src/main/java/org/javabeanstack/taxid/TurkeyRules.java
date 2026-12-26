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
 * Identificadores fiscales de Turquía: Vergi Kimlik Numarası (VKN, 10 dígitos)
 * y número de identidad nacional (TCKN, 11 dígitos, personas físicas). La
 * longitud los distingue.
 *
 * <p>Fuente: ficha de Turquía en la OCDE (AEOI), redactada por la Administración
 * de Ingresos de Turquía. La ficha menciona un dígito de control en el VKN sin
 * publicar su algoritmo: se valida solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class TurkeyRules extends CountryRules {

    private static final String COUNTRY = "TR";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int VKN_LENGTH = 10;
    private static final int TCKN_LENGTH = 11;

    TurkeyRules() {
        super(COUNTRY,
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "VKN", "Vergi Kimlik Numarası",
                        TaxIdSubject.ANY, "", "10 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, VKN_LENGTH),
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "TCKN", "N.º de identidad nacional",
                        TaxIdSubject.PERSON, "", "11 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, TCKN_LENGTH));
    }
}
