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

import java.util.regex.Pattern;

/**
 * Identificador fiscal de España: NIF (que coincide con el número de IVA al
 * anteponer el prefijo {@code ES}).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code ES}), y fichas de
 * España en la Comisión Europea y en la OCDE. España no autorizó publicar en
 * BMF-AT el algoritmo del carácter de control: se valida solo la estructura
 * común ({@code X9999999X}).</p>
 *
 * @author Jorge Enciso
 */
final class SpainRules extends CountryRules {

    private static final String COUNTRY = "ES";
    private static final String VERSION = "2026-12-25";

    SpainRules() {
        super(COUNTRY, new Nif());
    }

    private static final class Nif extends PrefixedTaxIdRule {

        private static final int LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9A-Z][0-9]{7}[0-9A-Z]");

        Nif() {
            super(new TaxIdType(COUNTRY, "NIF", "NIF", TaxIdSubject.ANY, "",
                    "9 caracteres: letra o número, 7 números y letra o número",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    COUNTRY, DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
