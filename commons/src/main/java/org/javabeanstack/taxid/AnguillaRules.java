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
 * Identificador fiscal de Anguila: Tax Identification Number (TIN).
 *
 * <p>Fuente: ficha de Anguila en la OCDE. Son 10 dígitos, comenzando con
 * {@code 1} (personas) o {@code 2} (empresas); el primer dígito no rechaza por
 * clase de persona. La fuente menciona un dígito de control sin publicar su
 * algoritmo.</p>
 *
 * @author Jorge Enciso
 */
final class AnguillaRules extends CountryRules {

    private static final String COUNTRY = "AI";
    private static final String VERSION = "2026-12-25";

    AnguillaRules() {
        super(COUNTRY, new Tin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int LENGTH = 10;

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "10 números, empezando con 1 o 2", TaxIdLevel.STRUCTURE, false, VERSION),
                    " .-/", DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            char first = canonical.charAt(0);
            return first == '1' || first == '2' ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }
    }
}
