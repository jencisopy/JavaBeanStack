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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilder;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * {@link XmlSecurity#newDocumentBuilder()} acepta y rechaza lo mismo que {@code SifenUtil.newSecureDocumentBuilder}
 * (plan JBSSIF, Fase 7, §7.2.4, M7-38; condición 8 de la sección 30.3 de code-approver: antes del renglón 5, mientras
 * existan los dos parsers). Es una prueba permanente con dos partes:
 * <ul>
 * <li><b>la tabla fijada</b>: por caso y por forma de entrada, si se acepta o se rechaza y con qué clase de excepción.
 * Es lo que queda cuando, en el renglón 5, {@code newSecureDocumentBuilder} delegue en {@code XmlSecurity} y la
 * comparación pase a ser de un parser consigo mismo;</li>
 * <li><b>la paridad</b>: los dos parsers dan el mismo resultado, la misma clase de excepción, el mismo mensaje, la misma
 * línea y columna, el mismo DOM y el mismo silencio en {@code System.err} (M4-02).</li>
 * </ul>
 *
 * <p>Formas de entrada, las de los llamadores reales: {@code InputSource(StringReader)} (texto; {@code DEXml.read},
 * {@code SifenUtil.getRDE}, {@code SifenClientResults}), {@code parse(InputStream)} (bytes) y {@code parse(File)}
 * ({@code SignatureHelper}). El texto es el contenido decodificado como lo haría un cliente que leyó el archivo a un
 * {@code String}: con UTF-8 conserva el BOM ({@code ﻿}) y con UTF-16 lo quita.</p>
 *
 * <p><b>Sin red.</b> Las referencias externas apuntan a archivos locales que llevan un marcador: si alguno se leyera, el
 * marcador aparecería en el DOM o en el mensaje, y la prueba lo prohíbe. Los archivos van en un {@code @TempDir}; con
 * {@code -Djbs.sifen.m7_38.dir=<carpeta>} van en esa carpeta (la corrida de evidencia usa el scratchpad). Con
 * {@code -Djbs.sifen.m7_38.salida=<archivo>} escribe la tabla observada (sin el contenido de los XML de prueba: solo
 * md5 y cuentas de los golden, que llevan firma y certificado).</p>
 */
public class XmlSecurityParityTest {
    private static final String MARCADOR = "MARCADOR-M7-38-NO-DEBE-LEERSE";
    private static final String SALIDA = System.getProperty("jbs.sifen.m7_38.salida");
    private static final String DIR = System.getProperty("jbs.sifen.m7_38.dir");
    private static final String SAX_PARSE = "org.xml.sax.SAXParseException";
    private static final String ACEPTA = "ACEPTA";

    @TempDir
    static Path temporal;
    private static Path carpeta;
    private static final Map<String, String> TABLA = Collections.synchronizedMap(new LinkedHashMap<>());

    private enum Forma {
        TEXTO, BYTES, ARCHIVO
    }

    @BeforeAll
    public static void preparar() throws IOException {
        carpeta = DIR == null ? temporal : Files.createDirectories(Paths.get(DIR).resolve("m7_38"));
        Files.writeString(carpeta.resolve("secreto.txt"), MARCADOR, StandardCharsets.UTF_8);
        Files.writeString(carpeta.resolve("parametro.ent"), "<!ENTITY x \"" + MARCADOR + "\">", StandardCharsets.UTF_8);
        Files.writeString(carpeta.resolve("externa.dtd"), "<!ELEMENT r ANY><!ATTLIST r m CDATA \"" + MARCADOR + "\">",
                StandardCharsets.UTF_8);
        Files.writeString(carpeta.resolve("incluido.xml"), "<i>" + MARCADOR + "</i>", StandardCharsets.UTF_8);
        // si el esquema se cargara y se validara, el atributo m con su valor por omisión aparecería en el DOM, y el
        // elemento r no cumple el esquema (exige un hijo obligatorio)
        String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"%s elementFormDefault=\"qualified\">"
                + "<xs:element name=\"r\"><xs:complexType><xs:sequence><xs:element name=\"obligatorio\" type=\"xs:string\"/>"
                + "</xs:sequence><xs:attribute name=\"m\" type=\"xs:string\" default=\"" + MARCADOR + "\"/></xs:complexType>"
                + "</xs:element></xs:schema>";
        Files.writeString(carpeta.resolve("esquema.xsd"), String.format(xsd, " targetNamespace=\"urn:m7-38\""), StandardCharsets.UTF_8);
        Files.writeString(carpeta.resolve("esquema_sin_ns.xsd"), String.format(xsd, ""), StandardCharsets.UTF_8);
    }

    @AfterAll
    public static void escribir() throws IOException {
        if (SALIDA != null) {
            List<String> l = new ArrayList<>();
            l.add("caso\tforma\tresultado (viejo = nuevo)");
            synchronized (TABLA) {
                for (Map.Entry<String, String> e : TABLA.entrySet()) {
                    l.add(e.getKey() + "\t" + e.getValue());
                }
            }
            Files.write(Paths.get(SALIDA), l, StandardCharsets.UTF_8);
        }
    }

    private static String uri(String archivo) {
        return carpeta.resolve(archivo).toUri().toString();
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] conBom(byte[] bom, byte[] cuerpo) {
        byte[] b = new byte[bom.length + cuerpo.length];
        System.arraycopy(bom, 0, b, 0, bom.length);
        System.arraycopy(cuerpo, 0, b, bom.length, cuerpo.length);
        return b;
    }

    /**
     * Los casos: nombre, contenido en bytes, juego de caracteres con que un cliente lo pasaría a texto y lo esperado en
     * cada forma ({@code ACEPTA} o la clase de la excepción), en el orden TEXTO, BYTES, ARCHIVO.
     */
    static Stream<Arguments> casos() {
        String valido = "<r xmlns=\"urn:m7-38\" xmlns:p=\"urn:p\"><a b=\"1\" p:c=\"2\">texto ñ €</a><!-- comentario --><?pi dato?>"
                + "<v/><![CDATA[<cdata>]]></r>";
        String decl8 = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";
        String decl16 = "<?xml version=\"1.0\" encoding=\"UTF-16\"?>";
        String lol = "<!DOCTYPE r [<!ENTITY l \"lol\">"
                + "<!ENTITY l1 \"&l;&l;&l;&l;&l;&l;&l;&l;&l;&l;\"><!ENTITY l2 \"&l1;&l1;&l1;&l1;&l1;&l1;&l1;&l1;&l1;&l1;\">"
                + "<!ENTITY l3 \"&l2;&l2;&l2;&l2;&l2;&l2;&l2;&l2;&l2;&l2;\"><!ENTITY l4 \"&l3;&l3;&l3;&l3;&l3;&l3;&l3;&l3;&l3;&l3;\">"
                + "<!ENTITY l5 \"&l4;&l4;&l4;&l4;&l4;&l4;&l4;&l4;&l4;&l4;\"><!ENTITY l6 \"&l5;&l5;&l5;&l5;&l5;&l5;&l5;&l5;&l5;&l5;\">"
                + "<!ENTITY l7 \"&l6;&l6;&l6;&l6;&l6;&l6;&l6;&l6;&l6;&l6;\"><!ENTITY l8 \"&l7;&l7;&l7;&l7;&l7;&l7;&l7;&l7;&l7;&l7;\">"
                + "<!ENTITY x \"&l8;&l8;&l8;&l8;&l8;&l8;&l8;&l8;&l8;&l8;\">]><r>&x;</r>";
        byte[] bom8 = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] bom16le = {(byte) 0xFF, (byte) 0xFE};
        byte[] bom16be = {(byte) 0xFE, (byte) 0xFF};
        String[] a = {ACEPTA, ACEPTA, ACEPTA};
        String[] r = {SAX_PARSE, SAX_PARSE, SAX_PARSE};
        return Stream.of(
                Arguments.of("válido con declaración", utf8(decl8 + valido), StandardCharsets.UTF_8, a),
                Arguments.of("válido sin declaración", utf8(valido), StandardCharsets.UTF_8, a),
                // texto: el String conserva el U+FEFF del BOM delante de la declaración, y eso no es XML bien formado
                Arguments.of("UTF-8 con BOM", conBom(bom8, utf8(decl8 + valido)), StandardCharsets.UTF_8,
                        new String[]{SAX_PARSE, ACEPTA, ACEPTA}),
                Arguments.of("UTF-8 con BOM, sin declaración", conBom(bom8, utf8(valido)), StandardCharsets.UTF_8,
                        new String[]{SAX_PARSE, ACEPTA, ACEPTA}),
                Arguments.of("UTF-16LE con BOM", conBom(bom16le, (decl16 + valido).getBytes(StandardCharsets.UTF_16LE)),
                        StandardCharsets.UTF_16, a),
                Arguments.of("UTF-16BE con BOM", conBom(bom16be, (decl16 + valido).getBytes(StandardCharsets.UTF_16BE)),
                        StandardCharsets.UTF_16, a),
                Arguments.of("DOCTYPE con subconjunto interno", utf8("<!DOCTYPE r [<!ELEMENT r ANY>]><r/>"), StandardCharsets.UTF_8, r),
                Arguments.of("DOCTYPE con DTD externa", utf8("<!DOCTYPE r SYSTEM \"" + uri("externa.dtd") + "\"><r/>"),
                        StandardCharsets.UTF_8, r),
                Arguments.of("entidad externa general", utf8("<!DOCTYPE r [<!ENTITY x SYSTEM \"" + uri("secreto.txt") + "\">]><r>&x;</r>"),
                        StandardCharsets.UTF_8, r),
                Arguments.of("entidad externa de parámetro",
                        utf8("<!DOCTYPE r [<!ENTITY % p SYSTEM \"" + uri("parametro.ent") + "\"> %p;]><r>&x;</r>"), StandardCharsets.UTF_8, r),
                Arguments.of("entidad interna con expansión", utf8("<!DOCTYPE r [<!ENTITY a \"" + MARCADOR + "\">]><r>&a;</r>"),
                        StandardCharsets.UTF_8, r),
                Arguments.of("billion laughs", utf8(lol), StandardCharsets.UTF_8, r),
                Arguments.of("entidad sin declarar, sin DOCTYPE", utf8("<r>&x;</r>"), StandardCharsets.UTF_8, r),
                Arguments.of("XInclude", utf8("<r xmlns:xi=\"http://www.w3.org/2001/XInclude\"><xi:include href=\"" + uri("incluido.xml")
                        + "\"/><xi:include href=\"" + uri("secreto.txt") + "\" parse=\"text\"/></r>"), StandardCharsets.UTF_8, a),
                Arguments.of("esquema externo, con espacio de nombres", utf8("<r xmlns=\"urn:m7-38\" "
                        + "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:schemaLocation=\"urn:m7-38 " + uri("esquema.xsd")
                        + "\"/>"), StandardCharsets.UTF_8, a),
                Arguments.of("esquema externo, sin espacio de nombres", utf8("<r xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" "
                        + "xsi:noNamespaceSchemaLocation=\"" + uri("esquema_sin_ns.xsd") + "\"/>"), StandardCharsets.UTF_8, a),
                Arguments.of("mal formado", utf8("<r><a></r>"), StandardCharsets.UTF_8, r),
                Arguments.of("vacío", new byte[0], StandardCharsets.UTF_8, r));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casos")
    public void bothParsersAcceptAndRejectTheSame(String caso, byte[] contenido, Charset juego, String[] esperado) throws Exception {
        Path archivo = carpeta.resolve("caso_" + Integer.toHexString(caso.hashCode()) + ".xml");
        Files.write(archivo, contenido);
        String texto = new String(contenido, juego);
        for (Forma forma : Forma.values()) {
            String viejo = resultado(true, forma, texto, contenido, archivo.toFile());
            String nuevo = resultado(false, forma, texto, contenido, archivo.toFile());
            String id = caso + " / " + forma;
            Assertions.assertEquals(viejo, nuevo, id + ": XmlSecurity = SifenUtil.newSecureDocumentBuilder");
            Assertions.assertFalse(viejo.contains(MARCADOR), id + ": se leyó un recurso externo");
            String fijado = esperado[forma.ordinal()];
            if (ACEPTA.equals(fijado)) {
                Assertions.assertTrue(viejo.startsWith(ACEPTA + " "), id + ": se esperaba que acepte; dio " + corto(viejo));
            } else {
                Assertions.assertTrue(viejo.startsWith("RECHAZA " + fijado + " "), id + ": se esperaba " + fijado + "; dio " + corto(viejo));
            }
            TABLA.put(caso + "\t" + forma, corto(viejo));
        }
        if (caso.startsWith("XInclude")) {
            String dom = resultado(false, Forma.TEXTO, texto, contenido, archivo.toFile());
            Assertions.assertTrue(dom.contains("{http://www.w3.org/2001/XInclude}include"), "el xi:include queda como elemento");
        }
        if (caso.startsWith("esquema externo")) {
            String dom = resultado(false, Forma.TEXTO, texto, contenido, archivo.toFile());
            Assertions.assertTrue(dom.contains("{http://www.w3.org/2001/XMLSchema-instance}schemaLocation@")
                    || dom.contains("{http://www.w3.org/2001/XMLSchema-instance}noNamespaceSchemaLocation@"), "el atributo del esquema queda");
            Assertions.assertFalse(dom.contains("@m="), "sin el atributo por omisión del esquema: no se cargó");
        }
    }

    /** Los XML de los golden y los candidatos: los dos parsers los aceptan y dan el mismo DOM, como texto y como archivo. */
    @Test
    public void bothParsersReadTheGoldenFilesTheSame() throws Exception {
        Path raiz = Paths.get(XmlSecurityParityTest.class.getResource("/golden/DE-01.xml").toURI()).getParent();
        List<Path> archivos = new ArrayList<>();
        for (Path d : List.of(raiz, raiz.resolve("candidatos"))) {
            try (DirectoryStream<Path> s = Files.newDirectoryStream(d, "*.xml")) {
                for (Path p : s) {
                    archivos.add(p);
                }
            }
        }
        Collections.sort(archivos);
        Assertions.assertTrue(archivos.size() > 50, "golden y candidatos: " + archivos.size());
        MessageDigest md = MessageDigest.getInstance("MD5");
        for (Path p : archivos) {
            byte[] b = Files.readAllBytes(p);
            String texto = new String(b, StandardCharsets.UTF_8);
            for (Forma forma : Forma.values()) {
                String viejo = resultado(true, forma, texto, b, p.toFile());
                String nuevo = resultado(false, forma, texto, b, p.toFile());
                Assertions.assertTrue(viejo.startsWith(ACEPTA + " "), p.getFileName() + " / " + forma + ": " + corto(viejo));
                Assertions.assertEquals(viejo, nuevo, p.getFileName() + " / " + forma);
                md.update(viejo.getBytes(StandardCharsets.UTF_8));
            }
        }
        TABLA.put("golden y candidatos\t" + archivos.size() + " archivos × 3 formas", "ACEPTA, mismo DOM; md5 de los volcados "
                + HexFormat.of().formatHex(md.digest()));
    }

    /** La configuración visible del {@code DocumentBuilder}, igual en los dos y fijada. */
    @Test
    public void bothBuildersHaveTheSameVisibleConfiguration() throws Exception {
        DocumentBuilder viejo = SifenUtil.newSecureDocumentBuilder();
        DocumentBuilder nuevo = XmlSecurity.newDocumentBuilder();
        Assertions.assertEquals(viejo.getClass(), nuevo.getClass());
        Assertions.assertEquals(List.of(true, false, false), List.of(nuevo.isNamespaceAware(), nuevo.isXIncludeAware(), nuevo.isValidating()));
        Assertions.assertEquals(List.of(viejo.isNamespaceAware(), viejo.isXIncludeAware(), viejo.isValidating()),
                List.of(nuevo.isNamespaceAware(), nuevo.isXIncludeAware(), nuevo.isValidating()));
        Assertions.assertNull(nuevo.getSchema());
        Assertions.assertNull(viejo.getSchema());
        Assertions.assertNotSame(XmlSecurity.newDocumentBuilder(), nuevo, "uno nuevo por llamada");
        TABLA.put("configuración\t-", "namespaceAware=true, xIncludeAware=false, validating=false, schema=null; " + nuevo.getClass().getName());
    }

    // ------------------------------------------------------------------ apoyo

    /**
     * Parsea con uno de los dos parsers y devuelve {@code ACEPTA <volcado del DOM>} o
     * {@code RECHAZA <clase> <línea>:<columna> <mensaje>}, y exige que no haya escrito nada en {@code System.err}. La
     * carpeta de los archivos queda como {@code <dir>}, para que el resultado no dependa de dónde se crearon.
     */
    private static String resultado(boolean viejo, Forma forma, String texto, byte[] bytes, File archivo) throws Exception {
        PrintStream original = System.err;
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        String r;
        try {
            System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
            DocumentBuilder b = viejo ? SifenUtil.newSecureDocumentBuilder() : XmlSecurity.newDocumentBuilder();
            Document d;
            try {
                switch (forma) {
                    case TEXTO:
                        d = b.parse(new InputSource(new StringReader(texto)));
                        break;
                    case BYTES:
                        d = b.parse(new ByteArrayInputStream(bytes));
                        break;
                    default:
                        d = b.parse(archivo);
                        break;
                }
                StringBuilder s = new StringBuilder(ACEPTA).append(' ');
                volcar(d, s);
                r = s.toString();
            } catch (Exception e) {
                String pos = e instanceof org.xml.sax.SAXParseException p ? p.getLineNumber() + ":" + p.getColumnNumber() : "-:-";
                r = "RECHAZA " + e.getClass().getName() + " " + pos + " " + e.getMessage();
            }
            r = r.replace(carpeta.toUri().toString(), "<dir>/").replace(carpeta.toString(), "<dir>");
        } finally {
            System.setErr(original);
        }
        String salida = err.toString(StandardCharsets.UTF_8);
        Assertions.assertEquals("", salida, "el parser escribió en System.err (M4-02)");
        return r;
    }

    /** Volcado del DOM: tipo, espacio de nombres, nombre local, atributos ordenados y valor, en orden de documento. */
    private static void volcar(Node n, StringBuilder s) {
        s.append('[').append(n.getNodeType());
        if (n.getNodeType() == Node.ELEMENT_NODE || n.getNodeType() == Node.ATTRIBUTE_NODE) {
            s.append(" {").append(n.getNamespaceURI()).append('}').append(n.getLocalName());
        } else if (n.getNodeType() == Node.PROCESSING_INSTRUCTION_NODE) {
            s.append(' ').append(n.getNodeName());
        }
        NamedNodeMap at = n.getAttributes();
        if (at != null) {
            List<String> l = new ArrayList<>();
            for (int i = 0; i < at.getLength(); i++) {
                Attr a = (Attr) at.item(i);
                l.add("{" + a.getNamespaceURI() + "}" + a.getLocalName() + "@" + a.getName() + "=" + a.getValue() + (a.getSpecified() ? "" : "(omisión)"));
            }
            Collections.sort(l);
            s.append(' ').append(l);
        }
        if (n.getNodeValue() != null) {
            s.append(" =").append(n.getNodeValue());
        }
        if (n instanceof Document d) {
            s.append(" enc=").append(d.getXmlEncoding()).append(" std=").append(d.getXmlStandalone()).append(" ver=")
                    .append(d.getXmlVersion()).append(" doctype=").append(d.getDoctype() != null);
        }
        for (Node h = n.getFirstChild(); h != null; h = h.getNextSibling()) {
            volcar(h, s);
        }
        s.append(']');
    }

    /** Para la tabla y los mensajes: el resultado sin el volcado completo (un aceptado va con el md5 de su volcado). */
    private static String corto(String r) {
        if (r.startsWith(ACEPTA + " ")) {
            try {
                return ACEPTA + " md5(DOM)=" + HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(r.getBytes(StandardCharsets.UTF_8)))
                        .substring(0, 12);
            } catch (Exception e) {
                return ACEPTA;
            }
        }
        return r.length() > 260 ? r.substring(0, 260) + "…" : r;
    }
}
