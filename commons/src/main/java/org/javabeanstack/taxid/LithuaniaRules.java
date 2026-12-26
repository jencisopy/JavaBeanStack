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
 * Identificadores fiscales de Lituania: {@code PVM} (PVM kodas, número de IVA
 * de 9 o 12 dígitos con prefijo opcional {@code LT}), Juridinio asmens kodas
 * ({@code JAK}, código de persona jurídica de 9 dígitos) y Asmens kodas
 * ({@code AK}, código personal de 11 dígitos).
 *
 * <p>Fuentes: Ministerio Federal de Finanzas de Austria (BMF-AT), «UID-
 * Konstruktionsregeln» (noviembre de 2020, sección {@code LT}), para el
 * {@code PVM}; y fichas de Lituania en la OCDE y en la Comisión Europea para el
 * {@code JAK} y el {@code AK}. Los tres verificadores solo advierten: en el
 * {@code PVM} la condición sobre la penúltima cifra igual a {@code 1} y el
 * módulo 11 con segunda pasada, en el {@code JAK} el módulo 11 de una sola
 * pasada con pesos {@code 1..8} (donde el resto {@code 10} no se asigna según
 * la ficha OCDE), y en el {@code AK} el módulo 11 con segunda pasada.</p>
 *
 * @author Jorge Enciso
 */
final class LithuaniaRules extends CountryRules {

    private static final String COUNTRY = "LT";
    private static final String VERSION = "2026-12-25";

    private static final int[] WEIGHTS_8_PASS_1 = {1, 2, 3, 4, 5, 6, 7, 8};
    private static final int[] WEIGHTS_8_PASS_2 = {3, 4, 5, 6, 7, 8, 9, 1};
    private static final int[] WEIGHTS_10_PASS_1 = {1, 2, 3, 4, 5, 6, 7, 8, 9, 1};
    private static final int[] WEIGHTS_10_PASS_2 = {3, 4, 5, 6, 7, 8, 9, 1, 2, 3};
    private static final int[] WEIGHTS_11_PASS_1 = {1, 2, 3, 4, 5, 6, 7, 8, 9, 1, 2};
    private static final int[] WEIGHTS_11_PASS_2 = {3, 4, 5, 6, 7, 8, 9, 1, 2, 3, 4};

    LithuaniaRules() {
        super(COUNTRY, new Pvm(), new JuridinioAsmensKodas(), new AsmensKodas());
    }

    /**
     * Módulo 11 lituano en dos pasadas: si la primera da resto distinto de
     * {@code 10}, ese es el verificador; si da {@code 10}, se calcula la
     * segunda pasada y un nuevo resto {@code 10} produce {@code 0}.
     */
    private static boolean matchesTwoPassMod11(String canonical, int[] firstWeights, int[] secondWeights) {
        int r1 = TaxIdCheckDigits.weightedSum(canonical, firstWeights) % 11;
        int expected;
        if (r1 != 10) {
            expected = r1;
        } else {
            int r2 = TaxIdCheckDigits.weightedSum(canonical, secondWeights) % 11;
            expected = r2 == 10 ? 0 : r2;
        }
        return canonical.charAt(canonical.length() - 1) - '0' == expected;
    }

    private static final class Pvm extends PrefixedTaxIdRule {

        private static final int STANDARD_LENGTH = 9;
        private static final int TEMPORARY_LENGTH = 12;

        Pvm() {
            super(new TaxIdType(COUNTRY, "PVM", "PVM kodas", TaxIdSubject.ANY, "",
                    "9 o 12 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    COUNTRY, DIGITS, STANDARD_LENGTH, TEMPORARY_LENGTH);
        }

        @Override
        boolean isAllowedLength(int length) {
            return length == STANDARD_LENGTH || length == TEMPORARY_LENGTH;
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            if (canonical.charAt(canonical.length() - 2) != '1') {
                return false;
            }
            if (canonical.length() == STANDARD_LENGTH) {
                return matchesTwoPassMod11(canonical, WEIGHTS_8_PASS_1, WEIGHTS_8_PASS_2);
            }
            return matchesTwoPassMod11(canonical, WEIGHTS_11_PASS_1, WEIGHTS_11_PASS_2);
        }
    }

    private static final class JuridinioAsmensKodas extends CompactTaxIdRule {

        private static final int LENGTH = 9;

        JuridinioAsmensKodas() {
            super(new TaxIdType(COUNTRY, "JAK", "Juridinio asmens kodas", TaxIdSubject.ENTITY, "",
                    "9 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }

        /** Módulo 11 con pesos {@code 1..8}; si el resto es {@code 10}, el código no se asigna (OCDE). */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int remainder = TaxIdCheckDigits.weightedSum(canonical, WEIGHTS_8_PASS_1) % 11;
            return remainder < 10 && canonical.charAt(LENGTH - 1) - '0' == remainder;
        }
    }

    private static final class AsmensKodas extends CompactTaxIdRule {

        private static final int LENGTH = 11;

        AsmensKodas() {
            super(new TaxIdType(COUNTRY, "AK", "Asmens kodas", TaxIdSubject.PERSON, "",
                    "11 números empezando con 1 a 6",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION),
                    PrefixedTaxIdRule.DEFAULT_SEPARATORS, DIGITS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            char first = canonical.charAt(0);
            return first < '1' || first > '6' ? TaxIdCause.STRUCTURE : TaxIdCause.NONE;
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            return matchesTwoPassMod11(canonical, WEIGHTS_10_PASS_1, WEIGHTS_10_PASS_2);
        }
    }
}
