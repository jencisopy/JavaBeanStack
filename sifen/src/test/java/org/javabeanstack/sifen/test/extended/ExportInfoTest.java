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
package org.javabeanstack.sifen.test.extended;

import org.javabeanstack.sifen.api.extended.ExportInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El texto de la exportación de la nota técnica 007 (plan {@code SIFEXP}, §1.1.2, CA1-01): orden de los datos, los
 * vacíos no salen, una sola línea, tope de 3000, «Otros» y los caracteres que el XML no admite (M6-01).
 */
@DisplayName("SIFEXP §1.1 — ExportInfo")
class ExportInfoTest {

    private static final String BIENES = "Tipo de operación: Exportación. Condición de negociación: FOB. País de destino:"
            + " Brasil. Empresa fletera o exportador nacional: TRANSPORTADORA FICTICIA S.A. Agente de transporte: AGENTE"
            + " FICTICIO S.A. Instrucciones de pago: Transferencia a 30 días. BANCO FICTICIO, cuenta 000-0000, SWIFT"
            + " FICTPYPA. Conocimiento de embarque: BL-0001. Manifiesto internacional de carga: MANIF-0001. Barcaza o"
            + " remolcador: BARCAZA FICTICIA 01, 25000 kg de soja en grano.";

    @Test
    @DisplayName("Bienes: los nueve datos en el orden de la nota, aunque se carguen al revés")
    void bienesEnOrden() {
        ExportInfo info = ExportInfo.builder()
                .bargeOrTug("BARCAZA FICTICIA 01, 25000 kg de soja en grano")
                .cargoManifest("MANIF-0001")
                .billOfLading("BL-0001")
                .paymentInstructions("Transferencia a 30 días.\nBANCO FICTICIO, cuenta 000-0000, SWIFT FICTPYPA")
                .transportAgent("AGENTE FICTICIO S.A.")
                .carrierOrExporter("TRANSPORTADORA FICTICIA S.A.")
                .destinationCountry("Brasil")
                .tradeTerm("FOB")
                .operationType("Exportación").build();
        assertEquals(BIENES, info.toText());
        assertEquals(BIENES.length(), info.getLength());
    }

    @Test
    @DisplayName("Servicios: lo que no se cargó, o quedó en blanco, no sale")
    void serviciosSinVacios() {
        assertEquals("Tipo de operación: Exportación. País de destino: Brasil. Instrucciones de pago: Transferencia"
                + " bancaria al contado.", ExportInfo.builder().operationType(" Exportación ").tradeTerm(null)
                .destinationCountry("Brasil").carrierOrExporter("").transportAgent("  \n ")
                .paymentInstructions("Transferencia bancaria al contado").other(null).other("Puerto", " ").build().toText());
        assertEquals("", ExportInfo.builder().build().toText());
        assertEquals("", ExportInfo.builder().tradeTerm("FOB").tradeTerm(null).build().toText(), "null descarta lo anterior");
    }

    @Test
    @DisplayName("Los datos que no son de la nota van al final, en «Otros», con su rótulo")
    void otrosAlFinal() {
        ExportInfo.Builder b = ExportInfo.builder().other("Puerto de salida", "Villeta S.A.").other("Lote", "15")
                .other("", "sin rótulo").operationType("Exportación");
        assertEquals("Tipo de operación: Exportación. Otros: Puerto de salida: Villeta S.A. Lote: 15. sin rótulo.",
                b.build().toText());
        assertEquals("Tipo de operación: Exportación. Otros: Frágil. Puerto de salida: Villeta S.A. Lote: 15. sin rótulo.",
                b.other("Frágil").build().toText(), "el texto libre va antes");
    }

    @Test
    @DisplayName("3000 caracteres pasan; con 3001 toText lanza y getLength dice cuánto mide")
    void tope() {
        int fijo = "Otros: .".length();
        ExportInfo justo = ExportInfo.builder().other("x".repeat(ExportInfo.MAX_LENGTH - fijo)).build();
        assertEquals(3000, justo.toText().length());
        ExportInfo pasado = ExportInfo.builder().other("x".repeat(ExportInfo.MAX_LENGTH - fijo + 1)).build();
        assertEquals(3001, pasado.getLength());
        assertTrue(assertThrows(IllegalStateException.class, pasado::toText).getMessage().contains("3001"));
    }

    @Test
    @DisplayName("Una línea y caracteres que el XML admite (M6-01); &, <, comillas y tildes no se tocan")
    void caracteres() {
        assertEquals("Instrucciones de pago: Banco «Ñandú & Cía.» <cta. 1/2>, 50 % al embarque.", ExportInfo.builder()
                .paymentInstructions("Banco «Ñandú & Cía.»\r\n\t<cta. 1/2>,\u000B\u2028 50 % al\u0085\u00A0embarque\n")
                .build().toText());
        String limpio = ExportInfo.builder().other("a\u0000b\u0008c\u001Bd\u007Fe\u0099f\uFFFEg\uD800h\uDC00i\uD83D\uDEA2j")
                .build().toText();
        assertEquals("Otros: abcdefghi\uD83D\uDEA2j.", limpio, "controles y sustitutos sueltos afuera; el par completo queda");
        assertFalse(limpio.codePoints().anyMatch(Character::isISOControl));
    }

    @Test
    @DisplayName("Igualdad por contenido; toString no muestra los datos")
    void igualdad() {
        ExportInfo a = ExportInfo.builder().destinationCountry("Brasil").build();
        assertEquals(a, ExportInfo.builder().destinationCountry(" Brasil ").build());
        assertEquals(a.hashCode(), ExportInfo.builder().destinationCountry("Brasil").build().hashCode());
        assertNotEquals(a, ExportInfo.builder().destinationCountry("Chile").build());
        assertEquals("ExportInfo[24 caracteres]", a.toString());
    }
}
