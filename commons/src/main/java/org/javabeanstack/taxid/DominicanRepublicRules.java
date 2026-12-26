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
 * Identificador fiscal de República Dominicana: Registro Nacional de
 * Contribuyentes (RNC).
 *
 * <p>Fuente: Dirección General de Impuestos Internos (DGII), «Revista del
 * Registro Nacional de Contribuyentes». Se admiten de 9 a 11 dígitos (9 para
 * personas jurídicas y extranjeros sin cédula; hasta 11 para el número de cédula
 * usado como RNC por personas físicas). La fuente no publica el algoritmo del
 * dígito verificador.</p>
 *
 * @author Jorge Enciso
 */
final class DominicanRepublicRules extends CountryRules {

    private static final String COUNTRY = "DO";
    private static final String VERSION = "2026-12-25";
    private static final int MIN_LENGTH = 9;
    private static final int MAX_LENGTH = 11;

    DominicanRepublicRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "RNC", "RNC", TaxIdSubject.ANY, "",
                        "De 9 a 11 números", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-/", TaxIdRule.DIGITS, MIN_LENGTH, MAX_LENGTH));
    }
}
