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
 * Identificador fiscal de Bolivia: NIT.
 *
 * <p>Fuente: Servicio de Impuestos Nacionales, «Generación del NIT». No tiene
 * dígito verificador (el último dígito es al azar). La longitud no rechaza: los 5
 * a 12 dígitos de la ayuda son los que admite un formulario del SIN, no una norma
 * del registro.</p>
 *
 * @author Jorge Enciso
 */
final class BoliviaRules extends CountryRules {

    private static final String COUNTRY = "BO";
    private static final String VERSION = "2026-12-23";

    BoliviaRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "NIT", "NIT", TaxIdSubject.ANY, "",
                        "Solo números, normalmente de 5 a 12", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-", CompactTaxIdRule.DIGITS, 1, Integer.MAX_VALUE));
    }
}
