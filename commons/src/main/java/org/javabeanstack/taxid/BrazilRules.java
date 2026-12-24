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
 * Identificadores fiscales de Brasil: CNPJ (persona jurídica) y CPF (persona
 * física). La longitud los distingue.
 *
 * <p>Fuentes: Receita Federal y SERPRO, «Cálculo dos dígitos verificadores de
 * CNPJ alfanumérico»; ficha de Brasil en la OCDE para la estructura del CPF. El
 * algoritmo del CPF viene de fuentes secundarias coincidentes.</p>
 *
 * <p>No se rechazan los números de un mismo dígito repetido: es una convención
 * sin respaldo en esas fuentes.</p>
 *
 * @author Jorge Enciso
 */
final class BrazilRules extends CountryRules {

    private static final String COUNTRY = "BR";
    private static final String VERSION = "2026-12-23";
    /** Peso máximo del CNPJ: de 2 a 9, recomenzando. */
    private static final int CNPJ_MAX_WEIGHT = 9;
    /** Peso máximo del CPF: no llega a recomenzar. */
    private static final int CPF_MAX_WEIGHT = 11;

    BrazilRules() {
        super(COUNTRY,
                new TwoCheckDigitsRule(new TaxIdType(COUNTRY, "CNPJ", "CNPJ", TaxIdSubject.ENTITY,
                        "XX.XXX.XXX/XXXX-DD", "12 números o letras y 2 dígitos verificadores",
                        TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, true, VERSION), true, CNPJ_MAX_WEIGHT),
                new TwoCheckDigitsRule(new TaxIdType(COUNTRY, "CPF", "CPF", TaxIdSubject.PERSON,
                        "XXX.XXX.XXX-DD", "9 números y 2 dígitos verificadores",
                        TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, true, VERSION), false, CPF_MAX_WEIGHT));
    }

    /**
     * Dos dígitos verificadores módulo 11 al final; el segundo se calcula
     * incluyendo el primero.
     */
    private static final class TwoCheckDigitsRule extends MaskedTaxIdRule {

        private final int maxWeight;

        TwoCheckDigitsRule(TaxIdType type, boolean lettersAllowed, int maxWeight) {
            super(type, lettersAllowed);
            this.maxWeight = maxWeight;
        }

        @Override
        boolean matchesCheckDigit(String canonical) {
            int base = canonical.length() - 2;
            return matchesAt(canonical, base) && matchesAt(canonical, base + 1);
        }

        private boolean matchesAt(String canonical, int position) {
            return TaxIdCheckDigits.modulo11(canonical.substring(0, position), maxWeight)
                    == canonical.charAt(position) - '0';
        }
    }
}
