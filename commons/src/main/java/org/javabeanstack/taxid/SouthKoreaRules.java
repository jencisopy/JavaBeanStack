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
 * Identificadores fiscales de Corea del Sur: número de registro comercial (BRN,
 * 10 dígitos) y número de registro de corporación (CRN, 13 dígitos, solo
 * personas jurídicas). El número de registro de residente (RRN) no se ofrece
 * como tipo fiscal.
 *
 * <p>Fuente: ficha de la República de Corea en la OCDE (AEOI). Sin algoritmo de
 * dígito verificador publicado: se valida solo la estructura.</p>
 *
 * <p>El RRN también tiene 13 dígitos, por lo que {@code CRN} solo se deduce
 * cuando el sujeto es una persona jurídica.</p>
 *
 * @author Jorge Enciso
 */
final class SouthKoreaRules extends CountryRules {

    private static final String COUNTRY = "KR";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int BRN_LENGTH = 10;
    private static final int CRN_LENGTH = 13;

    SouthKoreaRules() {
        super(COUNTRY,
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "BRN", "N.º de registro comercial",
                        TaxIdSubject.ANY, "", "10 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, BRN_LENGTH),
                new CorporationRegistrationNumber());
    }

    /** Número de registro de corporación: 13 dígitos, comparte largo con el RRN personal. */
    private static final class CorporationRegistrationNumber extends CompactTaxIdRule {

        CorporationRegistrationNumber() {
            super(new TaxIdType(COUNTRY, "CRN", "N.º de registro de corporación",
                    TaxIdSubject.ENTITY, "", "13 números", TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS, CRN_LENGTH);
        }

        @Override
        boolean isConclusive(String value) {
            return false;
        }
    }
}
