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
 * Identificadores fiscales de Singapur: Unique Entity Number (UEN, 9 o 10
 * caracteres alfanuméricos terminados en letra, solo personas jurídicas; incluye
 * el Income Tax Reference de 10 dígitos de las entidades que no tienen UEN) y
 * NRIC / FIN (9 caracteres: una letra de {@code S}, {@code T}, {@code F},
 * {@code G} o {@code M}, 7 dígitos y 1 letra, solo personas físicas).
 *
 * <p>Fuente: ficha de Singapur en la OCDE (AEOI), redactada por IRAS. La letra
 * final es de control sin algoritmo publicado: se valida solo la estructura. El
 * número de una compañía extranjera puede llevar tres espacios después de la
 * {@code F}; al quitarlos quedan 7 caracteres.</p>
 *
 * @author Jorge Enciso
 */
final class SingaporeRules extends CountryRules {

    private static final String COUNTRY = "SG";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";

    SingaporeRules() {
        super(COUNTRY, new Uen(), new Nric());
    }

    /**
     * Unique Entity Number: 9 o 10 caracteres alfanuméricos terminados en letra, 10
     * dígitos, o {@code F}, 5 dígitos y letra.
     */
    private static final class Uen extends CompactTaxIdRule {

        private static final int FOREIGN_LENGTH = 7;
        private static final int MIN_LENGTH = 9;
        private static final int MAX_LENGTH = 10;
        private static final Pattern FOREIGN = Pattern.compile("F[0-9]{5}[A-Z]");
        private static final Pattern STRUCTURE = Pattern.compile("[0-9A-Z]{8,9}[A-Z]|[0-9]{10}");

        Uen() {
            super(new TaxIdType(COUNTRY, "UEN", "Unique Entity Number", TaxIdSubject.ENTITY, "",
                    "9 o 10 números o letras, terminado en letra; 10 números; o F, 5 números y letra",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS_AND_LETTERS, FOREIGN_LENGTH, MAX_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause == TaxIdCause.NONE && canonical.length() < MIN_LENGTH) {
                return FOREIGN.matcher(canonical).matches() ? TaxIdCause.NONE : TaxIdCause.LENGTH;
            }
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }

    /** NRIC / FIN: letra inicial en S, T, F, G o M, 7 dígitos y 1 letra final. */
    private static final class Nric extends CompactTaxIdRule {

        private static final int LENGTH = 9;
        private static final Pattern STRUCTURE = Pattern.compile("[STFGM][0-9]{7}[A-Z]");

        Nric() {
            super(new TaxIdType(COUNTRY, "NRIC", "NRIC / FIN", TaxIdSubject.PERSON, "",
                    "Letra S, T, F, G o M, 7 números y 1 letra",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS_AND_LETTERS, LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && !STRUCTURE.matcher(canonical).matches()
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
