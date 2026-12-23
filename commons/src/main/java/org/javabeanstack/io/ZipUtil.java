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
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Compresión en formato ZIP <b>en memoria</b>: el contenido no pasa por un
 * archivo temporal, así que sirve para documentos con datos que no deben
 * quedar en el disco del servidor.
 *
 * <p>Las entradas se escriben en el orden en que se entregan (el de iteración
 * del mapa) y con su nombre tal cual. Un nombre vacío, repetido,
 * absoluto o con {@code ..} se rechaza, para no producir archivos que al
 * descomprimirse escriban fuera de la carpeta destino.</p>
 *
 * <p>La fecha de cada entrada es la de la llamada, salvo que se indique otra:
 * con la misma fecha y el mismo contenido el resultado es idéntico byte a
 * byte, lo que permite comparar dos generaciones por su resumen.</p>
 *
 * @author Jorge Enciso
 */
public final class ZipUtil {

    private ZipUtil() {
    }

    /**
     * Comprime un único contenido en un ZIP de una entrada, con la fecha
     * actual.
     *
     * @param entryName nombre de la entrada dentro del ZIP.
     * @param content contenido de la entrada.
     * @return los bytes del ZIP.
     * @throws IOException si falla la compresión.
     */
    public static byte[] zip(String entryName, byte[] content) throws IOException {
        return zip(entryName, content, LocalDateTime.now());
    }

    /**
     * Comprime un único contenido en un ZIP de una entrada, con la fecha
     * indicada.
     *
     * @param entryName nombre de la entrada dentro del ZIP.
     * @param content contenido de la entrada.
     * @param lastModified fecha y hora de la entrada; no puede ser nula.
     * @return los bytes del ZIP.
     * @throws IOException si falla la compresión.
     */
    public static byte[] zip(String entryName, byte[] content, LocalDateTime lastModified) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put(entryName, content);
        return zip(entries, lastModified);
    }

    /**
     * Comprime varios contenidos en un ZIP, una entrada por elemento del mapa y
     * en su orden de iteración, con la fecha actual.
     *
     * @param entries nombre y contenido de cada entrada; no puede ser vacío.
     * @return los bytes del ZIP.
     * @throws IOException si falla la compresión.
     */
    public static byte[] zip(Map<String, byte[]> entries) throws IOException {
        return zip(entries, LocalDateTime.now());
    }

    /**
     * Comprime varios contenidos en un ZIP, una entrada por elemento del mapa y
     * en su orden de iteración, con la fecha indicada.
     *
     * @param entries nombre y contenido de cada entrada; no puede ser vacío.
     * @param lastModified fecha y hora de las entradas; no puede ser nula.
     * @return los bytes del ZIP.
     * @throws IOException si falla la compresión.
     * @throws IllegalArgumentException si no hay entradas, si un nombre es
     * inválido o se repite, o si un contenido es nulo.
     */
    public static byte[] zip(Map<String, byte[]> entries, LocalDateTime lastModified) throws IOException {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(lastModified, "lastModified");
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("El ZIP necesita al menos una entrada");
        }
        Set<String> names = new HashSet<>();
        for (Map.Entry<String, byte[]> e : entries.entrySet()) {
            checkEntryName(e.getKey());
            if (!names.add(e.getKey())) {
                throw new IllegalArgumentException("La entrada " + e.getKey() + " está repetida");
            }
            if (e.getValue() == null) {
                throw new IllegalArgumentException("La entrada " + e.getKey() + " no tiene contenido");
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                ZipEntry entry = new ZipEntry(e.getKey());
                entry.setTimeLocal(lastModified);
                out.putNextEntry(entry);
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    /**
     * Verifica que un nombre de entrada sea un nombre de archivo simple: no
     * vacío, sin separadores de carpeta al principio, sin {@code ..} y sin
     * caracteres de control.
     *
     * @param entryName nombre de la entrada.
     * @throws IllegalArgumentException si el nombre no es válido.
     */
    static void checkEntryName(String entryName) {
        if (entryName == null || entryName.isBlank()) {
            throw new IllegalArgumentException("El nombre de la entrada no puede ser vacío");
        }
        if (entryName.startsWith("/") || entryName.startsWith("\\")
                || entryName.contains("..") || entryName.contains(":")) {
            throw new IllegalArgumentException("El nombre de la entrada " + entryName + " no es válido");
        }
        for (int i = 0; i < entryName.length(); i++) {
            if (Character.isISOControl(entryName.charAt(i))) {
                throw new IllegalArgumentException("El nombre de la entrada tiene caracteres de control");
            }
        }
    }
}
