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

import java.time.Duration;
import java.util.List;
import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RUC de Panamá.
 *
 * @author Jorge Enciso
 */
public class PanamaRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("PA");
        assertEquals(List.of("RUC"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("RUC"), TaxIds.getTypes("PAN").stream().map(TaxIdType::code).toList());
        TaxIdType ruc = types.get(0);
        assertEquals("PA", ruc.country());
        assertEquals(TaxIdSubject.ANY, ruc.subject());
        assertEquals(TaxIdLevel.STRUCTURE, ruc.level());
        assertFalse(ruc.checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la fuente y variantes de 1 a 4 grupos conservando guiones (CA1-03)")
    public void validos() {
        for (String value : List.of("8-100-678", "4789-321-1515", "155596713-2-2015",
                "3-NT-3-33", "000001-8001", "123456", "1", "12345678901234567890",
                "12345-12345-12345-12")) {
            assertStructure("PA", "RUC", value);
            TaxIdResult result = TaxIds.validate("PA", "RUC", value);
            assertEquals(value, result.canonical(), value);
            assertEquals(value, result.display(), value);
        }
        TaxIdResult lowercase = TaxIds.validate("PA", "RUC", " e-8-100 ");
        assertEquals(TaxIdStatus.VALID, lowercase.status());
        assertEquals("E-8-100", lowercase.canonical());
        assertEquals("E-8-100", lowercase.display());
    }

    @Test
    @DisplayName("Quita el sufijo DV de 1 o 2 dígitos antes de validar y formatear (CA1-03)")
    public void sufijoDv() {
        for (String value : List.of("8-100-678 DV 90", "8-100-678-DV 90", "8-100-678 DV9",
                "8-100-678 DV: 90", "8-100-678-DV-90", " 8-100-678 - dv 05 ")) {
            assertStructure("PA", "RUC", value);
            assertEquals("8-100-678", TaxIds.canonical("PA", "RUC", value), value);
            assertEquals("8-100-678", TaxIds.validate("PA", "RUC", value).display(), value);
        }
        assertStructure("PA", "RUC", "3-NT-3-33 DV: 45");
        assertEquals("3-NT-3-33", TaxIds.canonical("PA", "RUC", "3-NT-3-33 DV: 45"));
        assertStructure("PA", "RUC", "12345678901234567890 DV 90");
    }

    @Test
    @DisplayName("DV pegado al número: mismo RUC que sin el DV; pegado a una letra no se quita (M1-02)")
    public void sufijoDvPegado() {
        for (String value : List.of("8-100-678DV90", "8-100-678dv9", "8-100-678DV 90", "8-100-678DV: 90",
                "8-100-678DV-90")) {
            assertStructure("PA", "RUC", value);
            assertEquals("8-100-678", TaxIds.canonical("PA", "RUC", value), value);
            assertTrue(TaxIdAssessment.sameNumber("PA", "RUC", value, "8-100-678"), value);
        }
        assertEquals("3-NT-3-33", TaxIds.canonical("PA", "RUC", "3-NT-3-33DV45"));
        for (String value : List.of("8-ADV90", "DV90", "8-100-678DV", "8-100-678DV900")) {
            assertStructure("PA", "RUC", value);
            assertEquals(value, TaxIds.canonical("PA", "RUC", value), value);
        }
    }

    @Test
    @DisplayName("Rechaza símbolos no admitidos, largo excesivo y estructura inválida (CA1-02, CA1-03)")
    public void negativos() {
        for (String value : List.of("8.100.678", "8_100-678", "8/100/678", "8 100 678",
                "8-100-678 DV 900", "8-100-678 DV", "DV 90",
                "8-100-678\tDV 90", "8-100-678 DV: 90 DV: 12", "\uff18-100-678", "8-100-\u00d178")) {
            assertRejected(TaxIdCause.CHARSET, "PA", "RUC", value);
        }
        for (String value : List.of("123456789012345678901", "12345678-12345678-123",
                "123456789012345678901 DV 90", "-DV 90")) {
            assertRejected(TaxIdCause.LENGTH, "PA", "RUC", value);
        }
        for (String value : List.of("8--100-678", "8--100-678 DV 90", "-8-100-678",
                "8-100-678-", "8-100-678--DV 90", "-", "1-2-3-4-5", "1-2-3-4-5 DV 90")) {
            assertRejected(TaxIdCause.STRUCTURE, "PA", "RUC", value);
        }
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT, TaxIds.deduce("PA", "8-100-678", null));
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("PAN", "8-100-678 DV 90", subject(TaxIdSubject.PERSON)));
        assertDeduced("RUC", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("PA", "155596713-2-2015", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PA", "8--100-678", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PA", "8.100.678", null));
    }

    @Test
    @DisplayName("Ninguna entrada malformada lanza excepción")
    public void sinExcepciones() {
        Random random = new Random(31L);
        String symbols = "0123456789DVdv-: \t\n.\u0000\u0131\uff11";
        for (int i = 0; i < 5000; i++) {
            String value = random(random, symbols, i % 30);
            assertNotNull(TaxIds.validate("PA", "RUC", value));
            assertNotNull(TaxIds.canonical("PA", "RUC", value));
            assertNotNull(TaxIds.deduce("PA", value, null));
        }
    }

    @Test
    @DisplayName("Entradas largas sin backtracking cuadrático responden en tiempo lineal (E1-01)")
    public void entradasLargasEnTiempoLineal() {
        //Con este largo un recorrido cuadrático tarda minutos y uno lineal, milisegundos: el margen de 20 s
        //no depende de la carga de la máquina
        int length = 1_000_000;
        String spacesWithHyphen = "A" + " ".repeat(length) + "-" + " ".repeat(length) + "B";
        String spacesWithInvalidDv = "8-100-678" + " ".repeat(length) + "DV" + " ".repeat(length) + "900";
        String longHyphens = "1" + "-".repeat(2 * length);

        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            assertRejected(TaxIdCause.CHARSET, "PA", "RUC", spacesWithHyphen);
            assertRejected(TaxIdCause.CHARSET, "PA", "RUC", spacesWithInvalidDv);
            assertRejected(TaxIdCause.LENGTH, "PA", "RUC", longHyphens);
        });
    }
}
