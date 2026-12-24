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
 * Identificador fiscal de las entidades de Costa Rica: cédula jurídica (CJ). No
 * tiene dígito verificador.
 *
 * <p>Fuentes: comunicado de la Dirección General del Registro Nacional sobre el
 * cambio de formato y ficha de Costa Rica en la OCDE. El consecutivo se acepta
 * numérico y alfanumérico: las cédulas ya asignadas siguen activas.</p>
 *
 * <p>El NITE tiene la misma forma, así que el formato no alcanza para deducir el
 * tipo.</p>
 *
 * @author Jorge Enciso
 */
final class CostaRicaRules extends CountryRules {

    private static final String COUNTRY = "CR";
    private static final String VERSION = "2026-12-23";

    CostaRicaRules() {
        super(COUNTRY, new CedulaJuridica());
    }

    /** Cuatro dígitos y un consecutivo de seis números o letras. */
    private static final class CedulaJuridica extends CompactTaxIdRule {

        private static final int LENGTH = 10;
        private static final Pattern STRUCTURE = Pattern.compile("[0-9]{4}[0-9A-Z]{6}");

        CedulaJuridica() {
            super(new TaxIdType(COUNTRY, "CJ", "Cédula jurídica", TaxIdSubject.ENTITY, "X-XXX-XXXXXX",
                    "4 números y 6 números o letras", TaxIdLevel.STRUCTURE, false, VERSION),
                    " -", DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }

        @Override
        boolean isConclusive(String value) {
            return false;
        }
    }
}
