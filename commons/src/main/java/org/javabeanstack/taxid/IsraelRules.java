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
 * Identificadores fiscales de Israel: número de sociedad (HP, 9 dígitos,
 * personas jurídicas) y número de identidad (TZ, 9 dígitos, personas físicas).
 *
 * <p>Fuente: ficha de Israel en la OCDE (AEOI), redactada por la Autoridad
 * Tributaria de Israel. Sin algoritmo de dígito verificador publicado: se valida
 * solo la estructura. Al compartir el largo de 9 dígitos, la deducción distingue
 * ambos tipos por la clase de sujeto.</p>
 *
 * @author Jorge Enciso
 */
final class IsraelRules extends CountryRules {

    private static final String COUNTRY = "IL";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int LENGTH = 9;

    IsraelRules() {
        super(COUNTRY,
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "HP", "N.º de sociedad",
                        TaxIdSubject.ENTITY, "", "9 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, LENGTH),
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "TZ", "N.º de identidad",
                        TaxIdSubject.PERSON, "", "9 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, LENGTH));
    }
}
