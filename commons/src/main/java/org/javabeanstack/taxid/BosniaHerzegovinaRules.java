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
 * Identificador fiscal de Bosnia y Herzegovina: PIB / JIB ({@code JIB}). No
 * tiene algoritmo de verificador publicado en la norma.
 *
 * <p>Fuente: Administración de Impuestos Indirectos (UINO-BA), reglamento de
 * registro (Službeni glasnik BiH 51/12), artículos 19 a 22. Trece dígitos que
 * empiezan con {@code 4}, o los mismos doce dígitos sin el {@code 4} inicial
 * (registro de impuestos indirectos). La forma canónica tiene trece dígitos. El
 * {@code JMBG} sigue como documento personal fuera del motor.</p>
 *
 * @author Jorge Enciso
 */
final class BosniaHerzegovinaRules extends CountryRules {

    private static final String COUNTRY = "BA";
    private static final String VERSION = "2026-12-25";

    BosniaHerzegovinaRules() {
        super(COUNTRY, new Jib());
    }

    private static final class Jib extends CompactTaxIdRule {

        private static final int CANONICAL_LENGTH = 13;
        private static final int SHORT_LENGTH = 12;
        private static final char PREFIX = '4';

        Jib() {
            super(new TaxIdType(COUNTRY, "JIB", "JIB", TaxIdSubject.ANY, "",
                    "13 números empezando con 4, o 12 números sin el 4",
                    TaxIdLevel.STRUCTURE, false, VERSION), " .-/", DIGITS, CANONICAL_LENGTH);
        }

        /** Anteponer {@code 4} a los 12 dígitos de impuestos indirectos para la forma canónica. */
        @Override
        String normalize(String value) {
            String cleaned = super.normalize(value);
            return cleaned.length() == SHORT_LENGTH && DIGITS.matcher(cleaned).matches()
                    ? PREFIX + cleaned : cleaned;
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            return cause == TaxIdCause.NONE && canonical.charAt(0) != PREFIX
                    ? TaxIdCause.STRUCTURE : cause;
        }
    }
}
