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
 * Identificador fiscal de Panamá: Registro Único de Contribuyentes (RUC).
 *
 * <p>Fuente: ficha de Panamá en la OCDE. El formato varía según la generación y
 * el tipo de contribuyente (persona natural, jurídica o número tributario {@code NT});
 * los guiones son parte del número y se conservan en la forma canónica. El dígito
 * verificador ({@code DV}, aparte y de hasta dos cifras) no se calcula: si se
 * informa al final, se quita al normalizar.</p>
 *
 * @author Jorge Enciso
 */
final class PanamaRules extends CountryRules {

    private static final String COUNTRY = "PA";
    private static final String VERSION = "2026-12-25";

    PanamaRules() {
        super(COUNTRY, new Ruc());
    }

    /** De 1 a 4 grupos alfanuméricos separados por guion, hasta 20 caracteres. */
    private static final class Ruc extends TaxIdRule {

        private static final int MAX_LENGTH = 20;
        private static final Pattern CHARSET = Pattern.compile("[0-9A-Z-]*");
        private static final Pattern STRUCTURE = Pattern.compile("[0-9A-Z]+(-[0-9A-Z]+){0,3}");

        Ruc() {
            super(new TaxIdType(COUNTRY, "RUC", "RUC", TaxIdSubject.ANY, "",
                    "De 1 a 4 grupos de letras o números separados por guion, hasta 20 caracteres",
                    TaxIdLevel.STRUCTURE, false, VERSION));
        }

        /** Conserva los guiones y quita el sufijo {@code DV} con 1 o 2 dígitos si aparece al final. */
        @Override
        String normalize(String value) {
            return stripDvSuffix(toUpperAscii(value.trim()));
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            if (!CHARSET.matcher(canonical).matches()) {
                return TaxIdCause.CHARSET;
            }
            if (canonical.isEmpty() || canonical.length() > MAX_LENGTH) {
                return TaxIdCause.LENGTH;
            }
            return STRUCTURE.matcher(canonical).matches() ? TaxIdCause.NONE : TaxIdCause.STRUCTURE;
        }

        /**
         * Quita el sufijo {@code DV} con 1 o 2 dígitos al final en tiempo lineal,
         * exigiendo un separador previo (espacios y a lo sumo un guion).
         */
        private static String stripDvSuffix(String upper) {
            int dv = upper.lastIndexOf("DV");
            if (dv <= 0) {
                return upper;
            }
            int pos = skipSpaces(upper, dv + 2);
            if (pos < upper.length() && (upper.charAt(pos) == ':' || upper.charAt(pos) == '-')) {
                pos = skipSpaces(upper, pos + 1);
            }
            int digits = upper.length() - pos;
            if (digits < 1 || digits > 2) {
                return upper;
            }
            for (int i = pos; i < upper.length(); i++) {
                char c = upper.charAt(i);
                if (c < '0' || c > '9') {
                    return upper;
                }
            }
            int cut = dv;
            while (cut > 0 && upper.charAt(cut - 1) == ' ') {
                cut--;
            }
            if (cut > 0 && upper.charAt(cut - 1) == '-') {
                cut--;
                while (cut > 0 && upper.charAt(cut - 1) == ' ') {
                    cut--;
                }
            }
            return cut < dv ? upper.substring(0, cut) : upper;
        }

        private static int skipSpaces(String value, int index) {
            int i = index;
            while (i < value.length() && value.charAt(i) == ' ') {
                i++;
            }
            return i;
        }
    }
}
