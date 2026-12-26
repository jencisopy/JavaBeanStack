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
 * Identificador fiscal de Nigeria: TIN. No tiene dígito verificador publicado.
 *
 * <p>Fuente: ficha de Nigeria en la OCDE (FIRS / JTB). Diez dígitos (JTB) o
 * doce dígitos escritos habitualmente como ocho, guion y cuatro (FIRS).</p>
 *
 * @author Jorge Enciso
 */
final class NigeriaRules extends CountryRules {

    private static final String COUNTRY = "NG";
    private static final String VERSION = "2026-12-25";

    NigeriaRules() {
        super(COUNTRY, new Tin());
    }

    private static final class Tin extends CompactTaxIdRule {

        private static final int SHORT_LENGTH = 10;
        private static final int LONG_LENGTH = 12;

        Tin() {
            super(new TaxIdType(COUNTRY, "TIN", "TIN", TaxIdSubject.ANY, "",
                    "10 números, o 12 números (8-4)",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, SHORT_LENGTH, LONG_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE
                    && canonical.length() != SHORT_LENGTH && canonical.length() != LONG_LENGTH
                    ? TaxIdCause.LENGTH : cause;
        }
    }
}
