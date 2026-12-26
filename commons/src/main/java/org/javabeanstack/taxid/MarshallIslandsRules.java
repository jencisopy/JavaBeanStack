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
 * Identificador fiscal de Islas Marshall: TIN (EIN de empleadores o número de
 * empleado MISSA). No tiene dígito verificador publicado.
 *
 * <p>Fuente: ficha de Islas Marshall en la OCDE (MISSA). Siete dígitos que
 * terminan en {@code 04} ({@code 08612-04}), u ocho dígitos que empiezan con
 * {@code 04} ({@code 04-086123}).</p>
 *
 * @author Jorge Enciso
 */
final class MarshallIslandsRules extends CountryRules {

    private static final String COUNTRY = "MH";
    private static final String VERSION = "2026-12-25";

    MarshallIslandsRules() {
        super(COUNTRY, new Tin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int EIN_LENGTH = 7;
        private static final int EMPLOYEE_LENGTH = 8;
        private static final String ISLAND_CODE = "04";

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "7 números terminados en 04 (08612-04), u 8 números empezando con 04 (04-086123)",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, EIN_LENGTH, EMPLOYEE_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            boolean valid = canonical.length() == EIN_LENGTH
                    ? canonical.endsWith(ISLAND_CODE)
                    : canonical.startsWith(ISLAND_CODE);
            return valid ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }
    }
}
