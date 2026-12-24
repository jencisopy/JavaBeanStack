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
 * Identificadores fiscales de las entidades de China: código social unificado
 * (USCC, 18 caracteres) y el número de registro tributario anterior (TIN, 15).
 *
 * <p>Fuentes: fichas de la Administración Tributaria del Estado y de la OCDE, y el
 * regulador de mercado de Pekín para los caracteres del USCC. El algoritmo de su
 * verificador viene de fuentes secundarias: solo advierte.</p>
 *
 * <p>El documento de identidad de una persona también mide 18, así que el largo
 * no alcanza para deducir el tipo.</p>
 *
 * @author Jorge Enciso
 */
final class ChinaRules extends CountryRules {

    private static final String COUNTRY = "CN";
    private static final String VERSION = "2026-12-23";

    ChinaRules() {
        super(COUNTRY, new Uscc(), new LegacyTin());
    }

    private static final class Uscc extends CompactTaxIdRule {

        private static final int LENGTH = 18;
        /** Sin I, O, S, V ni Z. */
        private static final Pattern CHARSET = Pattern.compile("[0-9A-HJ-NP-RTUWXY]*");
        /** Caracteres admitidos; el valor de cada uno es su posición. */
        private static final String VALUES = "0123456789ABCDEFGHJKLMNPQRTUWXY";
        private static final int[] WEIGHTS =
                {1, 3, 9, 27, 19, 26, 16, 17, 20, 29, 25, 13, 8, 24, 10, 30, 28};

        Uscc() {
            super(new TaxIdType(COUNTRY, "USCC", "Código social unificado", TaxIdSubject.ENTITY, "",
                    "18 números o letras, sin I, O, S, V ni Z",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION), " ", CHARSET, LENGTH);
        }

        /** Módulo 31: el verificador completa la suma ponderada a un múltiplo de 31. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int total = VALUES.indexOf(canonical.charAt(LENGTH - 1));
            for (int i = 0; i < WEIGHTS.length; i++) {
                total += VALUES.indexOf(canonical.charAt(i)) * WEIGHTS[i];
            }
            return total % VALUES.length() == 0;
        }

        @Override
        boolean isConclusive(String value) {
            return false;
        }
    }

    /**
     * Admite letras aunque la ficha hable de números: el código de organización
     * que lleva dentro puede terminar en letra.
     */
    private static final class LegacyTin extends CompactTaxIdRule {

        private static final int LENGTH = 15;
        private static final Pattern CHARSET = Pattern.compile("[0-9A-Z]*");

        LegacyTin() {
            super(new TaxIdType(COUNTRY, "TIN", "Registro tributario anterior", TaxIdSubject.ENTITY, "",
                    "15 números o letras", TaxIdLevel.STRUCTURE, false, VERSION), " ", CHARSET, LENGTH);
        }

        @Override
        boolean isConclusive(String value) {
            return false;
        }
    }
}
