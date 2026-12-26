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
 * Identificadores fiscales de Letonia: {@code PVN} (PVN numurs, número de IVA y
 * registro fiscal con prefijo opcional {@code LV}) y Personas kods ({@code PK},
 * personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code LV}), para el
 * {@code PVN}, y fichas de Letonia en la Comisión Europea y en la OCDE para el
 * {@code PK}. Ambos se validan solo en estructura; en el {@code PK} se admite y
 * se quita el guion entre los seis primeros dígitos y los cinco restantes.</p>
 *
 * @author Jorge Enciso
 */
final class LatviaRules extends CountryRules {

    private static final String COUNTRY = "LV";
    private static final String VERSION = "2026-12-25";

    LatviaRules() {
        super(COUNTRY, new Pvn(), new PersonasKods());
    }

    private static final class Pvn extends PrefixedTaxIdRule {

        private static final int LENGTH = 11;

        Pvn() {
            super(new TaxIdType(COUNTRY, "PVN", "PVN numurs", TaxIdSubject.ANY, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }
    }

    private static final class PersonasKods extends CompactTaxIdRule {

        private static final int LENGTH = 11;

        PersonasKods() {
            super(new TaxIdType(COUNTRY, "PK", "Personas kods", TaxIdSubject.PERSON, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }
    }
}
