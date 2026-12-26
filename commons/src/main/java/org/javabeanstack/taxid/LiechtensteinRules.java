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
 * Identificador fiscal de Liechtenstein: Personenidentifikationsnummer
 * ({@code PEID}). No tiene dígito verificador publicado.
 *
 * <p>Fuente: ficha de Liechtenstein en la OCDE. De uno a doce dígitos (los
 * ceros iniciales pueden omitirse). El {@code AHV} queda fuera del motor como
 * documento personal.</p>
 *
 * @author Jorge Enciso
 */
final class LiechtensteinRules extends CountryRules {

    private static final String COUNTRY = "LI";
    private static final String VERSION = "2026-12-25";

    LiechtensteinRules() {
        super(COUNTRY, new CompactTaxIdRule(
                new TaxIdType(COUNTRY, "PEID", "PEID", TaxIdSubject.ANY, "",
                        "De 1 a 12 números", TaxIdLevel.STRUCTURE, false, VERSION),
                " .-/", TaxIdRule.DIGITS, 1, 12));
    }
}
