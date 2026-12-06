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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@link VolcadoGenerados}: la máscara de {@code SignatureValue} y {@code X509Certificate}, y los archivos que escribe.
 *
 * <p>Lee {@code golden/EV-01.xml} y {@code golden/DE-01.xml} y escribe solo en la carpeta temporal de la prueba. Los
 * mensajes de las aserciones no muestran el contenido de una firma ni de un certificado.</p>
 */
public class VolcadoGeneradosTest {
    /** Los dos elementos, con prefijo o sin él; el grupo 2 es el contenido. Es independiente del de la clase. */
    private static final Pattern FIRMADOS = Pattern.compile(
            "<(?:\\w+:)?(SignatureValue|X509Certificate)(?:\\s[^>]*)?>([^<]*)</(?:\\w+:)?\\1\\s*>");

    private static List<String> contenidos(String xml) {
        List<String> l = new ArrayList<>();
        Matcher m = FIRMADOS.matcher(xml);
        while (m.find()) {
            l.add(m.group(2));
        }
        return l;
    }

    /** El texto con el contenido de los dos elementos reemplazado por una marca fija. */
    private static String sinContenido(String xml) {
        Matcher m = FIRMADOS.matcher(xml);
        StringBuilder b = new StringBuilder();
        while (m.find()) {
            String elemento = m.group();
            String contenido = m.group(2);
            int desde = elemento.indexOf('>') + 1;
            m.appendReplacement(b, Matcher.quoteReplacement(elemento.substring(0, desde) + "#"
                    + elemento.substring(desde + contenido.length())));
        }
        m.appendTail(b);
        return b.toString();
    }

    @Test
    public void maskReplacesSignatureValueAndCertificateWithTheirHash() throws Exception {
        for (String golden : List.of("golden/EV-01.xml", "golden/DE-01.xml")) {
            String original = FixturesSifen.recurso(golden);
            List<String> antes = contenidos(original);
            Assertions.assertEquals(2, antes.size(), golden + ": un SignatureValue y un X509Certificate");
            String enmascarado = VolcadoGenerados.enmascarar(original);
            for (int k = 0; k < antes.size(); k++) {
                Assertions.assertTrue(antes.get(k).strip().length() > 16, golden + ": elemento firmado n.º " + k + " con contenido");
                Assertions.assertFalse(enmascarado.contains(antes.get(k).strip()),
                        golden + ": el contenido del elemento firmado n.º " + k + " sigue en el texto");
            }
            List<String> despues = contenidos(enmascarado);
            Assertions.assertEquals(antes.size(), despues.size(), golden + ": la misma cantidad de elementos firmados");
            for (int k = 0; k < despues.size(); k++) {
                Assertions.assertTrue(despues.get(k).matches("sha256:[0-9a-f]{16}"),
                        golden + ": el elemento firmado n.º " + k + " no lleva la marca sha256:");
            }
            Assertions.assertEquals(sinContenido(original), sinContenido(enmascarado),
                    golden + ": fuera de los dos elementos, el texto cambió");
        }
    }

    @Test
    public void writesOneFilePerDocumentWithTheXmlOrTheErrorLine(@TempDir Path dir) throws Exception {
        String firmado = FixturesSifen.recurso("golden/DE-01.xml");
        String lineaOk = "0\t11\tsemilla\tOK abc";
        String lineaError = "1\t12\tsemilla\tERROR SifenException[JBS-INT-00]";
        Map<String, String> documentos = new LinkedHashMap<>();
        documentos.put(lineaOk, firmado);
        documentos.put(lineaError, null);
        Path foto = dir.resolve(VolcadoGenerados.carpeta("caracterizacion/lote_x_generados.tsv"));
        Assertions.assertEquals("lote_x_generados", foto.getFileName().toString());

        VolcadoGenerados.escribir(foto, documentos);
        List<String> nombres = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.list(foto)) {
            s.map(p -> p.getFileName().toString()).sorted().forEach(nombres::add);
        }
        Assertions.assertEquals(List.of("0000.xml", "0001.txt", "manifiesto.tsv"), nombres);
        Assertions.assertEquals(VolcadoGenerados.enmascarar(firmado), Files.readString(foto.resolve("0000.xml"), StandardCharsets.UTF_8));
        for (String c : contenidos(firmado)) {
            Assertions.assertFalse(Files.readString(foto.resolve("0000.xml"), StandardCharsets.UTF_8).contains(c.strip()),
                    "el XML volcado trae un elemento firmado sin enmascarar");
        }
        Assertions.assertEquals(lineaError + "\n", Files.readString(foto.resolve("0001.txt"), StandardCharsets.UTF_8));
        List<String> manifiesto = Files.readAllLines(foto.resolve("manifiesto.tsv"), StandardCharsets.UTF_8);
        Assertions.assertEquals(2, manifiesto.size(), "una línea por documento");
        Assertions.assertTrue(manifiesto.get(0).matches(Pattern.quote(lineaOk) + "\t[0-9a-f]{32}"), "línea 1 del manifiesto");
        Assertions.assertTrue(manifiesto.get(1).matches(Pattern.quote(lineaError) + "\t[0-9a-f]{32}"), "línea 2 del manifiesto");

        Map<String, byte[]> primera = new LinkedHashMap<>();
        for (String n : nombres) {
            primera.put(n, Files.readAllBytes(foto.resolve(n)));
        }
        VolcadoGenerados.escribir(foto, documentos);
        for (String n : nombres) {
            Assertions.assertArrayEquals(primera.get(n), Files.readAllBytes(foto.resolve(n)), n + ": escribir dos veces da otros bytes");
        }
    }
}
