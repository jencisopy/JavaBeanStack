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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas de {@link ZipUtil}: el ZIP se vuelve a leer con
 * {@link ZipInputStream}, conserva el orden y el contenido, es reproducible con
 * la misma fecha y rechaza nombres peligrosos.
 *
 * @author Jorge Enciso
 */
public class ZipUtilTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 22, 10, 30, 0);

    @Test
    @DisplayName("Una entrada: se lee de vuelta con el mismo nombre, contenido y fecha")
    public void unaEntrada() throws Exception {
        // Given: un contenido de texto con eñe
        byte[] contenido = "1\t11\tPeña".getBytes(StandardCharsets.UTF_8);
        // When: se comprime con una fecha fija
        byte[] zip = ZipUtil.zip("80000000_REG_102026_V2201.txt", contenido, FECHA);
        // Then: ZipInputStream lo lee y trae una sola entrada idéntica
        List<Entrada> leidas = leer(zip);
        assertEquals(1, leidas.size());
        assertEquals("80000000_REG_102026_V2201.txt", leidas.get(0).nombre());
        assertArrayEquals(contenido, leidas.get(0).contenido());
        assertEquals(FECHA, leidas.get(0).fecha());
    }

    @Test
    @DisplayName("Varias entradas: se conservan el orden del mapa y cada contenido")
    public void variasEntradasEnOrden() throws Exception {
        Map<String, byte[]> entradas = new LinkedHashMap<>();
        entradas.put("c.zip", new byte[]{3});
        entradas.put("a.zip", new byte[]{1, 1});
        entradas.put("b.zip", new byte[0]);
        List<Entrada> leidas = leer(ZipUtil.zip(entradas, FECHA));
        assertEquals(List.of("c.zip", "a.zip", "b.zip"), leidas.stream().map(Entrada::nombre).toList());
        assertArrayEquals(new byte[]{1, 1}, leidas.get(1).contenido());
        assertEquals(0, leidas.get(2).contenido().length);
    }

    @Test
    @DisplayName("Con la misma fecha y contenido el ZIP sale idéntico byte a byte")
    public void reproducible() throws Exception {
        byte[] contenido = "abc".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(ZipUtil.zip("x.txt", contenido, FECHA), ZipUtil.zip("x.txt", contenido, FECHA));
    }

    @Test
    @DisplayName("Un ZIP dentro de otro ZIP (descargar todo) se vuelve a leer")
    public void zipDeZips() throws Exception {
        byte[] lote1 = ZipUtil.zip("L1.txt", "uno".getBytes(StandardCharsets.UTF_8));
        byte[] lote2 = ZipUtil.zip("L2.txt", "dos".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> todos = new LinkedHashMap<>();
        todos.put("L1.zip", lote1);
        todos.put("L2.zip", lote2);
        List<Entrada> externas = leer(ZipUtil.zip(todos));
        assertEquals(2, externas.size());
        List<Entrada> interna = leer(externas.get(1).contenido());
        assertEquals("L2.txt", interna.get(0).nombre());
        assertEquals("dos", new String(interna.get(0).contenido(), StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Nombres vacíos, absolutos, con .., repetidos o sin contenido se rechazan")
    public void rechazos() {
        byte[] c = new byte[]{1};
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip("", c));
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip("/etc/x", c));
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip("\\x", c));
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip("a/../../x", c));
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip("C:x", c));
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip("a\nb", c));
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip("x.txt", null));
        assertThrows(IllegalArgumentException.class, () -> ZipUtil.zip(new LinkedHashMap<>()));
    }

    private record Entrada(String nombre, byte[] contenido, LocalDateTime fecha) {
    }

    private static List<Entrada> leer(byte[] zip) throws IOException {
        List<Entrada> leidas = new ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                leidas.add(new Entrada(e.getName(), in.readAllBytes(), e.getTimeLocal()));
            }
        }
        return leidas;
    }
}
