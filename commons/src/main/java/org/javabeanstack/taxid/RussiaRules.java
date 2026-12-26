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
 * Identificador fiscal de Rusia: INN (ИНН), de 10 dígitos para organizaciones y
 * 12 para personas físicas.
 *
 * <p>Fuente: ficha de la Federación de Rusia en la OCDE (AEOI), redactada por
 * el Servicio Federal de Impuestos. La ficha indica que el número de control se
 * calcula según un algoritmo del organismo sin describirlo, por lo que se valida
 * solo la estructura.</p>
 *
 * @author Jorge Enciso
 */
final class RussiaRules extends CountryRules {

    private static final String COUNTRY = "RU";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";

    RussiaRules() {
        super(COUNTRY, new Inn());
    }

    /** INN: exactamente 10 o 12 dígitos (11 dígitos es inválido por longitud). */
    private static final class Inn extends CompactTaxIdRule {

        private static final int ENTITY_LENGTH = 10;
        private static final int PERSON_LENGTH = 12;

        Inn() {
            super(new TaxIdType(COUNTRY, "INN", "ИНН", TaxIdSubject.ANY, "",
                    "10 números (organizaciones) o 12 (personas)",
                    TaxIdLevel.STRUCTURE, false, VERSION),
                    SEPARATORS, DIGITS, ENTITY_LENGTH, PERSON_LENGTH);
        }

        @Override
        TaxIdCause checkStructure(String canonical) {
            TaxIdCause cause = super.checkStructure(canonical);
            if (cause != TaxIdCause.NONE) {
                return cause;
            }
            return canonical.length() == ENTITY_LENGTH || canonical.length() == PERSON_LENGTH
                    ? TaxIdCause.NONE : TaxIdCause.LENGTH;
        }
    }
}
