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
 * Identificador fiscal de Croacia: {@code OIB} (Osobni identifikacijski broj,
 * número fiscal nacional y de IVA con prefijo opcional {@code HR}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code HR}), y fichas de
 * Croacia en la Comisión Europea y en la OCDE. Croacia no autorizó publicar el
 * cálculo en BMF-AT y la ficha OCDE solo menciona la norma ISO 7064 sin
 * desarrollar la fórmula, por lo que se valida únicamente en estructura.</p>
 *
 * @author Jorge Enciso
 */
final class CroatiaRules extends CountryRules {

    private static final String COUNTRY = "HR";
    private static final String VERSION = "2026-12-25";

    CroatiaRules() {
        super(COUNTRY, new Oib());
    }

    private static final class Oib extends PrefixedTaxIdRule {

        private static final int LENGTH = 11;

        Oib() {
            super(new TaxIdType(COUNTRY, "OIB", "OIB", TaxIdSubject.ANY, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }
    }
}
