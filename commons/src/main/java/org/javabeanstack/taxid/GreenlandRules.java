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
 * Identificadores fiscales de Groenlandia: {@code CVR} (entidades, 8 dígitos;
 * GER en la ficha) y {@code CPR} (personas físicas, 10 dígitos, guion tras el
 * sexto admitido y eliminado). Solo estructura.
 *
 * <p>Fuente: ficha de Groenlandia en la OCDE (Skattestyrelsen).</p>
 *
 * @author Jorge Enciso
 */
final class GreenlandRules extends CountryRules {

    private static final String COUNTRY = "GL";
    private static final String VERSION = "2026-12-25";

    GreenlandRules() {
        super(COUNTRY,
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "CVR", "CVR", TaxIdSubject.ENTITY, "",
                                "8 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 8),
                new CompactTaxIdRule(
                        new TaxIdType(COUNTRY, "CPR", "CPR", TaxIdSubject.PERSON, "",
                                "10 números (XXXXXX-XXXX)", TaxIdLevel.STRUCTURE, false, VERSION),
                        " .-/", TaxIdRule.DIGITS, 10));
    }
}
