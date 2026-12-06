/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*        jenciso@javabeanstack.org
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
package org.javabeanstack.sifen.core.validation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;

/**
 * Volcado de los documentos de las fotos de generados ({@code caracterizacion/lote_*_generados.tsv}).
 *
 * <p>La foto guarda, por documento, la huella de su XML o su error normalizado. Para ver <b>qué</b> cambió en un
 * documento hace falta el XML entero: con {@code -Djbs.sifen.caracterizacion.volcado=<carpeta>} (la propiedad de
 * {@link Caracterizacion#VOLCADO}), cada prueba de foto de generados deja en {@code <carpeta>/<foto>/}, donde
 * {@code <foto>} es el nombre del archivo de la foto sin {@code .tsv}:</p>
 * <ul>
 * <li>{@code <nnnn>.xml} con el XML del documento, si lo arma, o {@code <nnnn>.txt} con su línea de la foto, si da
 * error; {@code <nnnn>} es la posición del documento en la foto, con cuatro cifras;</li>
 * <li>{@code manifiesto.tsv}, una línea por documento: su línea de la foto, un tabulador y el md5 del archivo.</li>
 * </ul>
 *
 * <p>Sin la propiedad no escribe nada. La carpeta tiene que estar fuera del repositorio. El contenido de
 * {@code SignatureValue} y de {@code X509Certificate} se reemplaza siempre por {@code sha256:} y las primeras 16 cifras
 * hexadecimales de su huella: los eventos salen firmados, y el volcado no lleva firmas ni certificados completos.
 * Escribir dos veces lo mismo da los mismos bytes.</p>
 */
final class VolcadoGenerados {
    private static final Pattern FIRMADOS = Pattern.compile(
            "(<(?:[\\w.-]+:)?(SignatureValue|X509Certificate)(?:\\s[^>]*)?>)([^<]*)(</(?:[\\w.-]+:)?\\2\\s*>)");

    private VolcadoGenerados() {
    }

    /**
     * Escribe el volcado de una foto en la carpeta de {@link Caracterizacion#VOLCADO}; sin la propiedad, no hace nada.
     *
     * @param foto recurso de la foto ({@code caracterizacion/lote_a_generados.tsv}).
     * @param documentos línea de la foto de cada documento → su XML, o {@code null} si da error; en el orden de la foto.
     * @throws IOException si no se puede escribir.
     */
    static void volcar(String foto, Map<String, String> documentos) throws IOException {
        if (Caracterizacion.VOLCADO == null) {
            return;
        }
        escribir(Paths.get(Caracterizacion.VOLCADO, carpeta(foto)), documentos);
    }

    /**
     * Nombre de la carpeta de una foto: el del archivo sin la ruta y sin {@code .tsv}.
     *
     * @param foto recurso de la foto.
     * @return nombre de la carpeta.
     */
    static String carpeta(String foto) {
        String nombre = foto.substring(foto.lastIndexOf('/') + 1);
        return nombre.endsWith(".tsv") ? nombre.substring(0, nombre.length() - 4) : nombre;
    }

    /**
     * Escribe un archivo por documento y el manifiesto en una carpeta dada; los archivos que ya están se reemplazan.
     *
     * @param dir carpeta de la foto.
     * @param documentos línea de la foto de cada documento → su XML, o {@code null} si da error.
     * @throws IOException si no se puede escribir.
     */
    static void escribir(Path dir, Map<String, String> documentos) throws IOException {
        Files.createDirectories(dir);
        List<String> manifiesto = new ArrayList<>();
        int n = 0;
        for (Map.Entry<String, String> e : documentos.entrySet()) {
            String base = String.format("%04d", n++);
            byte[] contenido;
            Path archivo;
            if (e.getValue() != null) {
                archivo = dir.resolve(base + ".xml");
                contenido = enmascarar(e.getValue()).getBytes(StandardCharsets.UTF_8);
            } else {
                archivo = dir.resolve(base + ".txt");
                contenido = (e.getKey() + "\n").getBytes(StandardCharsets.UTF_8);
            }
            Files.write(archivo, contenido);
            manifiesto.add(e.getKey() + "\t" + md5(contenido));
        }
        Files.write(dir.resolve("manifiesto.tsv"), (String.join("\n", manifiesto) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Reemplaza el contenido de cada {@code SignatureValue} y {@code X509Certificate} por {@code sha256:} y las 16
     * primeras cifras hexadecimales de la huella de ese contenido. El resto del texto no cambia.
     *
     * @param xml texto del XML.
     * @return el texto con los dos elementos enmascarados.
     */
    static String enmascarar(String xml) {
        Matcher m = FIRMADOS.matcher(xml);
        StringBuilder b = new StringBuilder(xml.length());
        while (m.find()) {
            String marca = "sha256:" + Caracterizacion.sha256(m.group(3)).substring(0, 16);
            m.appendReplacement(b, Matcher.quoteReplacement(m.group(1) + marca + m.group(4)));
        }
        m.appendTail(b);
        return b.toString();
    }

    private static String md5(byte[] b) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(b));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
