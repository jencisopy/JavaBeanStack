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
package org.javabeanstack.sifen.internal.xml;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.xml.XMLConstants;
import javax.xml.transform.TransformerFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link XmlSecurity#newTransformerFactory()} es la única fábrica de transformadores del módulo y corta el acceso
 * externo (plan JBSSIF, Fase 7, §7.3.3, punto 8; hallazgo (c) del ADR; RNF7). Hasta 2.2 había cinco
 * {@code TransformerFactory.newInstance()} sueltas y solo una ponía los dos atributos.
 *
 * <p>La primera prueba lee los fuentes de {@code src/main/java} sin los comentarios (un nombre dentro de un comentario
 * o del javadoc no cuenta), como el {@code grep} de CA7-05; se corre desde el módulo {@code sifen}.</p>
 */
class XmlSecurityTransformerTest {

    private static final String FABRICA = "TransformerFactory.newInstance";

    @Test
    void onlyXmlSecurityCreatesTransformerFactories() throws Exception {
        // Given: los fuentes de src/main
        Path main = Paths.get("src", "main", "java");
        Assertions.assertTrue(Files.isDirectory(main), "se corre desde el módulo sifen: " + main.toAbsolutePath());

        // When: dónde se crea una TransformerFactory, fuera de los comentarios
        List<String> donde = new ArrayList<>();
        try (Stream<Path> s = Files.walk(main)) {
            for (Path f : s.filter(q -> q.toString().endsWith(".java")).sorted().toList()) {
                if (withoutComments(Files.readString(f, StandardCharsets.UTF_8)).contains(FABRICA)) {
                    donde.add(main.relativize(f).toString().replace('\\', '/'));
                }
            }
        }

        // Then: solo en XmlSecurity
        Assertions.assertEquals(List.of("org/javabeanstack/sifen/internal/xml/XmlSecurity.java"), donde);
    }

    @Test
    void transformerFactoryRefusesExternalAccess() {
        // When
        TransformerFactory f = XmlSecurity.newTransformerFactory();

        // Then: sin DTD ni hoja de estilo externas
        Assertions.assertEquals("", f.getAttribute(XMLConstants.ACCESS_EXTERNAL_DTD));
        Assertions.assertEquals("", f.getAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET));
    }

    /**
     * El texto sin los comentarios {@code //} y {@code /* … *}{@code /} (javadoc incluido). Los literales de cadena,
     * de carácter y los bloques de texto quedan intactos, para que un {@code //} dentro de una cadena no corte la línea.
     */
    private static String withoutComments(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        int n = text.length();
        while (i < n) {
            char c = text.charAt(i);
            char next = i + 1 < n ? text.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                while (i < n && text.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && next == '*') {
                int end = text.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                out.append(' ');
            } else if (text.startsWith("\"\"\"", i)) {
                int end = text.indexOf("\"\"\"", i + 3);
                end = end < 0 ? n : end + 3;
                out.append(text, i, end);
                i = end;
            } else if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && text.charAt(j) != c && text.charAt(j) != '\n') {
                    j += text.charAt(j) == '\\' ? 2 : 1;
                }
                int end = Math.min(j + 1, n);
                out.append(text, i, end);
                i = end;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
