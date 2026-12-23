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
package org.javabeanstack.io;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas de {@link DelimitedTextWriter}: separador y saltos de línea dentro de
 * un valor, fin de línea entre filas, UTF-8 sin BOM con tildes y eñe, y nulos.
 *
 * @author Jorge Enciso
 */
public class DelimitedTextWriterTest {

    @Test
    @DisplayName("Una sola fila: sin fin de línea al principio ni al final")
    public void unaFila() throws Exception {
        // Given: el escritor con las opciones por omisión (tabulación, CRLF, UTF-8)
        DelimitedTextWriter.Builder builder = DelimitedTextWriter.builder();
        // When: se escribe una fila
        byte[] out = builder.toBytes(List.of(List.of("1", "11", "80024627")));
        // Then: la fila sola, separada por tabulaciones
        assertEquals("1\t11\t80024627", new String(out, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Varias filas: CRLF entre filas, nunca después de la última")
    public void variasFilas() throws Exception {
        byte[] out = DelimitedTextWriter.builder()
                .toBytes(List.of(List.of("a", "b"), List.of("c", "d"), List.of("e", "f")));
        assertEquals("a\tb\r\nc\td\r\ne\tf", new String(out, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Con terminateLastLine la última fila también lleva fin de línea")
    public void terminarUltimaFila() throws Exception {
        byte[] out = DelimitedTextWriter.builder().separator(DelimitedTextWriter.COMMA)
                .lineSeparator(DelimitedTextWriter.LF).terminateLastLine(true)
                .toBytes(List.of(List.of("a", "b"), List.of("c", "d")));
        assertEquals("a,b\nc,d\n", new String(out, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Sin filas: el contenido es vacío")
    public void sinFilas() throws Exception {
        assertEquals(0, DelimitedTextWriter.builder().terminateLastLine(true).toBytes(List.of()).length);
    }

    @Test
    @DisplayName("El separador dentro de un valor pasa a espacio")
    public void separadorEnValor() throws Exception {
        byte[] out = DelimitedTextWriter.builder().toBytes(List.of(List.of("EMPRESA\tS.A.", "x")));
        assertEquals("EMPRESA S.A.\tx", new String(out, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Un separador de varios caracteres se reemplaza entero")
    public void separadorLargo() {
        assertEquals("a b", DelimitedTextWriter.sanitize("a||b", "||", " "));
    }

    @Test
    @DisplayName("Saltos de línea (\\r\\n, \\r, \\n) y otros controles pasan a espacio; \\r\\n cuenta uno")
    public void saltosDeLinea() throws Exception {
        byte[] out = DelimitedTextWriter.builder()
                .toBytes(List.of(List.of("linea1\r\nlinea2\nlinea3\rlinea4\u0000fin")));
        assertEquals("linea1 linea2 linea3 linea4 fin", new String(out, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Con separador coma, una tabulación dentro de un valor también se reemplaza (es de control)")
    public void tabulacionConComa() {
        assertEquals("a b", DelimitedTextWriter.sanitize("a\tb", ",", " "));
        assertEquals("a;b", DelimitedTextWriter.sanitize("a,b", ",", ";"));
    }

    @Test
    @DisplayName("UTF-8 sin BOM, con tildes y eñe")
    public void utf8SinBom() throws Exception {
        byte[] out = DelimitedTextWriter.builder().toBytes(List.of(List.of("Peña", "Asunción", "ÑANDÚ")));
        assertEquals("Peña\tAsunción\tÑANDÚ", new String(out, StandardCharsets.UTF_8));
        // El primer byte es la «P», no la marca EF BB BF
        assertEquals((byte) 'P', out[0]);
        // La eñe ocupa dos bytes en UTF-8 (C3 B1)
        byte[] pena = "Peña".getBytes(StandardCharsets.UTF_8);
        assertEquals(5, pena.length);
        assertArrayEquals(pena, Arrays.copyOf(out, 5));
    }

    @Test
    @DisplayName("Con byteOrderMark el archivo empieza con EF BB BF")
    public void conBom() throws Exception {
        byte[] out = DelimitedTextWriter.builder().byteOrderMark(true).toBytes(List.of(List.of("a")));
        assertArrayEquals(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, (byte) 'a'}, out);
    }

    @Test
    @DisplayName("Otro juego de caracteres: ISO-8859-1 escribe la eñe en un byte")
    public void latin1() throws Exception {
        byte[] out = DelimitedTextWriter.builder().charset(StandardCharsets.ISO_8859_1)
                .toBytes(List.of(List.of("ñ")));
        assertArrayEquals(new byte[]{(byte) 0xF1}, out);
    }

    @Test
    @DisplayName("Nulo se escribe vacío y los demás valores con toString(); fila vacía es válida")
    public void nulosYTipos() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DelimitedTextWriter w = DelimitedTextWriter.builder().build(bytes)) {
            w.writeRow("a", null, 15, 2.5);
            w.writeRow(List.of());
            assertEquals(2, w.getRowCount());
        }
        assertEquals("a\t\t15\t2.5\r\n", bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Opciones inválidas se rechazan")
    public void opcionesInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> DelimitedTextWriter.builder().separator(""));
        assertThrows(IllegalArgumentException.class, () -> DelimitedTextWriter.builder().lineSeparator(null));
        assertThrows(IllegalArgumentException.class, () -> DelimitedTextWriter.builder().replacement("\n"));
        assertThrows(IllegalArgumentException.class, () -> DelimitedTextWriter.builder().replacement("\t"));
        assertThrows(IllegalArgumentException.class,
                () -> DelimitedTextWriter.builder().replacement(",").separator(",")
                        .build(new ByteArrayOutputStream()));
    }
}
