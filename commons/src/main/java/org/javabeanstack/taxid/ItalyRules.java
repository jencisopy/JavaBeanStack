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
 * Identificadores fiscales de Italia: Partita IVA ({@code PIVA}, con prefijo
 * opcional {@code IT}) y Codice fiscale ({@code CF}, de personas físicas).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code IT}), para la Partita
 * IVA, y fichas de Italia en la Comisión Europea y en la OCDE para el Codice
 * fiscale. En {@code PIVA} no se restringe el rango del código de oficina y el
 * verificador solo advierte.</p>
 *
 * <p>Si dos personas generan el mismo {@code CF} (omocodia), la administración
 * reemplaza por letras uno o más de sus siete dígitos, según el artículo 6 del
 * decreto del Ministerio de Finanzas del 23 de diciembre de 1976, n. 13813
 * ({@code 0=L, 1=M, 2=N, 3=P, 4=Q, 5=R, 6=S, 7=T, 8=U, 9=V}). Es un número
 * distinto del original, así que la forma canónica conserva las letras.</p>
 *
 * @author Jorge Enciso
 */
final class ItalyRules extends CountryRules {

    private static final String COUNTRY = "IT";
    private static final String VERSION = "2026-12-25";

    ItalyRules() {
        super(COUNTRY, new PartitaIva(), new CodiceFiscale());
    }

    private static final class PartitaIva extends PrefixedTaxIdRule {

        private static final int LENGTH = 11;

        PartitaIva() {
            super(new TaxIdType(COUNTRY, "PIVA", "Partita IVA", TaxIdSubject.ANY, "",
                    "11 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, LENGTH);
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            int sum = TaxIdCheckDigits.transformedDigitsSum(canonical.substring(0, LENGTH - 1), false);
            return canonical.charAt(LENGTH - 1) - '0' == TaxIdCheckDigits.modulo10(sum);
        }
    }

    private static final class CodiceFiscale extends CompactTaxIdRule {

        private static final int LENGTH = 16;
        /** Dígito o la letra que lo reemplaza en caso de omocodia. */
        private static final String DIGIT = "[0-9LMNPQRSTUV]";
        private static final Pattern STRUCTURE = Pattern.compile("[A-Z]{6}" + DIGIT + "{2}[A-Z]"
                + DIGIT + "{2}[A-Z]" + DIGIT + "{3}[A-Z]");

        CodiceFiscale() {
            super(new TaxIdType(COUNTRY, "CF", "Codice fiscale", TaxIdSubject.PERSON, "",
                    "16 caracteres: 6 letras, 2 números, 1 letra, 2 números, 1 letra, 3 números y 1 letra"
                    + " (por omocodia, una letra puede reemplazar a un número)",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
