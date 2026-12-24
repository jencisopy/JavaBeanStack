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

import java.util.Random;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Apoyo de los tests de reglas por país: comprobaciones del resultado y números
 * sintéticos.
 *
 * @author Jorge Enciso
 */
final class TaxIdTestSupport {

    static final String DIGITS = "0123456789";

    private TaxIdTestSupport() {
    }

    static void assertResult(TaxIdStatus status, TaxIdLevel level, TaxIdCause cause,
            String country, String type, String value) {
        TaxIdResult result = TaxIds.validate(country, type, value);
        assertEquals(status, result.status(), value);
        assertEquals(level, result.level(), value);
        assertEquals(cause, result.cause(), value);
        assertEquals(type, result.type().code(), value);
    }

    /** Estructura y dígito verificador correctos. */
    static void assertChecked(String country, String type, String value) {
        assertResult(TaxIdStatus.VALID, TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, TaxIdCause.NONE,
                country, type, value);
    }

    /** Estructura correcta en un tipo sin dígito verificador. */
    static void assertStructure(String country, String type, String value) {
        assertResult(TaxIdStatus.VALID, TaxIdLevel.STRUCTURE, TaxIdCause.NONE, country, type, value);
    }

    /** El dígito verificador no coincide y solo se advierte. */
    static void assertWarning(String country, String type, String value) {
        assertResult(TaxIdStatus.VALID, TaxIdLevel.STRUCTURE, TaxIdCause.CHECK_DIGIT, country, type, value);
    }

    /** Rechazo por caracteres, longitud o forma. */
    static void assertRejected(TaxIdCause cause, String country, String type, String value) {
        assertResult(TaxIdStatus.INVALID, TaxIdLevel.NONE, cause, country, type, value);
    }

    static void assertDeduced(String type, TaxIdDeductionSource source, TaxIdDeduction result) {
        assertEquals(type, result.type() == null ? null : result.type().code());
        assertEquals(source, result.source());
    }

    static TaxIdHints subject(TaxIdSubject subject) {
        return new TaxIdHints(null, subject, null, null);
    }

    static TaxIdHints document(String documentType, TaxIdSubject subject) {
        return new TaxIdHints(documentType, subject, null, null);
    }

    static String random(Random random, String symbols, int length) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < length; i++) {
            result.append(symbols.charAt(random.nextInt(symbols.length())));
        }
        return result.toString();
    }

    /** Suma de dígito por peso, con los pesos de izquierda a derecha. */
    static int sum(String digits, int... weights) {
        assertEquals(weights.length, digits.length());
        int total = 0;
        for (int i = 0; i < weights.length; i++) {
            total += Character.digit(digits.charAt(i), 10) * weights[i];
        }
        return total;
    }
}
