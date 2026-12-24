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
 * Identificador fiscal de Uruguay: RUT.
 *
 * <p>Fuente: ficha de Uruguay en la OCDE, redactada por la DGI, para la
 * estructura. La DGI reserva el algoritmo del verificador y los valores válidos de
 * cada parte: el prefijo no se comprueba, y el verificador, de fuentes
 * secundarias, solo advierte.</p>
 *
 * @author Jorge Enciso
 */
final class UruguayRules extends CountryRules {

    private static final String COUNTRY = "UY";
    private static final String VERSION = "2026-12-23";
    private static final int LENGTH = 12;
    private static final int MAX_WEIGHT = 9;

    UruguayRules() {
        super(COUNTRY, new Rut());
    }

    private static final class Rut extends CompactTaxIdRule {

        Rut() {
            super(new TaxIdType(COUNTRY, "RUT", "RUT", TaxIdSubject.ANY, "", "12 números",
                    TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, false, VERSION), " .-", DIGITS, LENGTH);
        }

        /** Un resto 1 daría 10: ese número no tiene verificador válido. */
        @Override
        boolean matchesCheckDigit(String canonical) {
            int last = canonical.length() - 1;
            int remainder = TaxIdCheckDigits.modulo11Remainder(canonical.substring(0, last), MAX_WEIGHT);
            return remainder != 1 && (11 - remainder) % 11 == canonical.charAt(last) - '0';
        }
    }
}
