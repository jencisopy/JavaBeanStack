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

import java.util.List;

/**
 * Identificador fiscal de Grecia: {@code AFM} (ΑΦΜ, número fiscal nacional y de
 * IVA con prefijo opcional {@code EL} o {@code GR}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code EL}), y fichas de
 * Grecia en la Comisión Europea (sección {@code EL}) y en la OCDE. El país de
 * la regla es {@code GR} (ISO 3166-1); {@code EL} se admite únicamente como
 * prefijo de IVA. Se valida solo en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class GreeceRules extends CountryRules {

    private static final String COUNTRY = "GR";
    private static final String VERSION = "2026-12-25";

    GreeceRules() {
        super(COUNTRY, new Afm());
    }

    private static final class Afm extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final List<String> PREFIXES = List.of("EL", "GR");

        Afm() {
            super(new TaxIdType(COUNTRY, "AFM", "AFM (ΑΦΜ)", TaxIdSubject.ANY, "",
                    "9 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PREFIXES, DIGITS, LENGTH);
        }
    }
}
