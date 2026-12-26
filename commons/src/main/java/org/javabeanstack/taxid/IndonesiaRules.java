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
 * Identificador fiscal de Indonesia: Nomor Pokok Wajib Pajak (NPWP), de 16
 * dígitos desde 2022 y se acepta la forma anterior de 15 dígitos.
 *
 * <p>Fuente: ficha de Indonesia en la OCDE (AEOI), redactada por la Dirección
 * General de Impuestos. Sin algoritmo de dígito verificador publicado: se valida
 * solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class IndonesiaRules extends CountryRules {

    private static final String COUNTRY = "ID";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int MIN_LENGTH = 15;
    private static final int MAX_LENGTH = 16;

    IndonesiaRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "NPWP", "NPWP", TaxIdSubject.ANY, "",
                        "15 o 16 números", TaxIdLevel.STRUCTURE, false, VERSION),
                SEPARATORS, TaxIdRule.DIGITS, MIN_LENGTH, MAX_LENGTH));
    }
}
