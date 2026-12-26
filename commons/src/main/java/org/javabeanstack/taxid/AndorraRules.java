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
 * Identificador fiscal de Andorra: Número de Registre Tributari ({@code NRT}).
 * La última letra es de control, sin algoritmo publicado.
 *
 * <p>Fuente: ficha de Andorra en la OCDE. Ocho caracteres: una letra, seis
 * dígitos y una letra, escritos habitualmente con guiones
 * ({@code F-123456-Z}).</p>
 *
 * @author Jorge Enciso
 */
final class AndorraRules extends CountryRules {

    private static final String COUNTRY = "AD";
    private static final String VERSION = "2026-12-25";

    AndorraRules() {
        super(COUNTRY, new Nrt());
    }

    private static final class Nrt extends CompactTaxIdRule {

        private static final int LENGTH = 8;
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z][0-9]{6}[A-Z]");

        Nrt() {
            super(new TaxIdType(COUNTRY, "NRT", "NRT", TaxIdSubject.ANY, "",
                    "1 letra, 6 números y 1 letra (F-123456-Z)",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
