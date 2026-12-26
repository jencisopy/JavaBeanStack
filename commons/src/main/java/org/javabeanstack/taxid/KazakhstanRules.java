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
 * Identificadores fiscales de Kazajistán: Business Identification Number (BIN,
 * 12 dígitos, personas jurídicas) e Individual Identification Number (IIN, 12
 * dígitos, personas físicas).
 *
 * <p>Fuente: ficha de Kazajistán en la OCDE (AEOI). Al compartir el largo de 12
 * dígitos, la deducción distingue ambos tipos por la clase de sujeto.</p>
 *
 * <p>Decisión {@code DA1} del plan {@code TAXASI}: la ficha describe un
 * algoritmo de dos pasadas módulo 11 para el 12.º dígito del {@code IIN}, pero
 * omite los valores numéricos de la primera serie de pesos ({@code b1..b11}) y
 * no incluye un ejemplo trabajado; al no quedar inequívoco en la fuente oficial,
 * {@code IIN} se valida solo en estructura, igual que {@code BIN}.</p>
 *
 * @author Jorge Enciso
 */
final class KazakhstanRules extends CountryRules {

    private static final String COUNTRY = "KZ";
    private static final String VERSION = "2026-12-25";
    private static final String SEPARATORS = " .-/";
    private static final int LENGTH = 12;

    KazakhstanRules() {
        super(COUNTRY,
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "BIN", "Business Identification Number",
                        TaxIdSubject.ENTITY, "", "12 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, LENGTH),
                new CompactTaxIdRule(new TaxIdType(COUNTRY, "IIN", "Individual Identification Number",
                        TaxIdSubject.PERSON, "", "12 números", TaxIdLevel.STRUCTURE, false, VERSION),
                        SEPARATORS, TaxIdRule.DIGITS, LENGTH));
    }
}
