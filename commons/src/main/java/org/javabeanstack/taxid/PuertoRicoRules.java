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
 * Identificador fiscal de Puerto Rico: EIN. Comparte la regla del EIN de los
 * Estados Unidos con código de país {@code PR}.
 *
 * <p>Fuentes: IRS, instrucciones del formulario SS-4, y Departamento de Hacienda
 * de Puerto Rico (guía del modelo SC 2915). El SSN no se ofrece como tipo fiscal
 * y los números propios de Hacienda (SURI) se cargan fuera de estas reglas.</p>
 *
 * @author Jorge Enciso
 */
final class PuertoRicoRules extends CountryRules {

    private static final String COUNTRY = "PR";
    private static final String VERSION = "2026-12-25";

    PuertoRicoRules() {
        super(COUNTRY, UnitedStatesRules.einRule(COUNTRY, VERSION));
    }
}
