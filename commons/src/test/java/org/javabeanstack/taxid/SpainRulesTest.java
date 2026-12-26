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

import java.util.List;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NIF de España ({@code ES}). Todos los valores de prueba son sintéticos
 * ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class SpainRulesTest {

    @Test
    @DisplayName("Tipos y metadatos de España: solo NIF (CA1-03)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("ES");
        assertEquals(List.of("NIF"), types.stream().map(TaxIdType::code).toList());
        TaxIdType nif = types.get(0);
        assertEquals(TaxIdSubject.ANY, nif.subject());
        assertEquals(TaxIdLevel.STRUCTURE, nif.level());
        assertFalse(nif.checkDigitBlocking());
        assertEquals("", nif.mask());
        assertEquals("2026-12-25", nif.ruleVersion());
        assertFalse(nif.label().isBlank());
        assertFalse(nif.hint().isBlank());
    }

    @Test
    @DisplayName("Estructura X9999999X con y sin prefijo ES, y comparación canónica (CA1-01, CA1-02)")
    public void estructuraYPrefijo() {
        //Formatos sintéticos de entidad (letra + 8 dígitos / letra + 7 dígitos + letra) y persona (8 dígitos + letra / NIE)
        for (String base : List.of("X1234567X", "00000000A", "A00000000", "A0000000B")) {
            TaxIdResult sinPrefijo = TaxIds.validate("ES", "NIF", base);
            assertStructure("ES", "NIF", base);
            TaxIdResult conPrefijo = TaxIds.validate("ES", "NIF", "ES-" + base);
            assertEquals(base, conPrefijo.canonical());
            assertEquals(sinPrefijo, conPrefijo);
            assertTrue(TaxIdAssessment.sameNumber("ES", "NIF", "ES " + base, base));
            assertTrue(TaxIdAssessment.sameNumber("ES", null, "es." + base, base));
        }
        assertEquals("X1234567X", TaxIds.canonical("ES", "NIF", " es - x12.345/67x "));
        //Prefijo con resto de largo no admitido no se quita (CA1-02)
        assertEquals("ES12345", TaxIds.canonical("ES", "NIF", "ES12345"));
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE (CA1-05)")
    public void rechazos() {
        assertRejected(TaxIdCause.CHARSET, "ES", "NIF", "X1234567$");
        assertRejected(TaxIdCause.CHARSET, "ES", "NIF", "X1234567\u00d1");
        assertRejected(TaxIdCause.CHARSET, "ES", "NIF", "X\uff11234567X");

        assertRejected(TaxIdCause.LENGTH, "ES", "NIF", "12345");
        assertRejected(TaxIdCause.LENGTH, "ES", "NIF", "X123456X");
        assertRejected(TaxIdCause.LENGTH, "ES", "NIF", "X12345678X");
        assertRejected(TaxIdCause.LENGTH, "ES", "NIF", "ES12345");
        assertRejected(TaxIdCause.LENGTH, "ES", "NIF", "ESX12345678X");

        //9 caracteres alfanuméricos con letras en las 7 posiciones centrales
        assertRejected(TaxIdCause.STRUCTURE, "ES", "NIF", "X123A567X");
        assertRejected(TaxIdCause.STRUCTURE, "ES", "NIF", "ES123456A");
    }

    @Test
    @DisplayName("Deducción con y sin prefijo para cualquier sujeto (CA1-07)")
    public void deduccion() {
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ES", "ES-X1234567X", null));
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT, TaxIds.deduce("ESP", "X1234567X", null));
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("ES", "00000000A", subject(TaxIdSubject.PERSON)));
        assertDeduced("NIF", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("ES", "A00000000", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("ES", "12345", null));
    }
}
