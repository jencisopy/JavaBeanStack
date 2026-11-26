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
package org.javabeanstack.sifen.test.golden;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.xml.XMLConstants;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.javabeanstack.sifen.test.casos.XmlCanonico;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.w3c.dom.ls.LSInput;
import org.w3c.dom.ls.LSResourceResolver;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXParseException;

/**
 * Golden y candidatos contra el XSD vigente de la DNIT (plan JBSSIF, Fase 7, §7.2.1; M12-04, D62, R47).
 *
 * <p>Valida cada {@code rDE} de los 43 golden y los 41 candidatos contra {@code siRecepDE_v150.xsd} (LT-01 tiene
 * dos) y cada {@code gGroupGesEve} de los eventos contra {@code siRecepEvento_v150.xsd}, con el validador del JDK y
 * <b>sin red</b>: los {@code schemaLocation} {@code https://ekuatia.set.gov.py/sifen/xsd/…} se resuelven a la
 * carpeta local, cualquier otro pedido externo falla, y antes de usar la carpeta se comprueba su
 * {@code SHA256SUMS.txt}.</p>
 *
 * <p><b>El XSD no viaja en el repositorio</b> (como en el cotejo de M12-22): la carpeta se pasa con
 * {@code -Djbs.sifen.xsd.dir=<carpeta>} (la descargada el 2026-11-25, {@code xsd_vigente_20261125}). Sin la
 * propiedad, la prueba queda salteada (una salteada más en la suite).</p>
 *
 * <p><b>Fallas conocidas</b> ({@link #CONOCIDAS}): las del cotejo de M12-22 (ciclo 3 de la Fase 12) salvo DE-15 (ver
 * {@link #ERRATAS}): la
 * prueba falla si aparece un error en otro archivo, o si uno de los conocidos deja de fallar (el hallazgo se
 * resolvió y se quita de la lista). Una errata del XSD se corrige en memoria, nunca en el archivo
 * ({@link #ERRATAS}).</p>
 */
public class XsdVigenteTest {
    private static final String DIR = System.getProperty("jbs.sifen.xsd.dir");
    private static final String NS = "http://ekuatia.set.gov.py/sifen/xsd";
    private static final String REMOTO = "https://ekuatia.set.gov.py/sifen/xsd/";

    /**
     * Archivo (o {@code archivo#n} si tiene varios {@code rDE}) → elemento que falla y motivo. Vienen del cotejo de
     * M12-22 (sección 6, estado al cierre del ciclo 3 de la Fase 12).
     */
    static final Map<String, String> CONOCIDAS = Map.of(
            "golden/DE-23.xml", "dMarVeh|dato del caso: 14 caracteres, máximo 10 (P:I12-29 del cotejo de M12-22)",
            "golden/candidatos/DE-63.xml", "dCilin|errata del XSD: patrón «/d» (I12-07)");

    /**
     * Erratas que el validador del JDK no tolera y se corrigen en memoria al cargar el XSD: archivo → (texto → reemplazo).
     * Hoy ninguna. {@code name="dEntCont "} (con espacio, en el vigente y en el de 2019) <b>no</b> hace falta corregirla:
     * el JDK colapsa el espacio del {@code NCName} y DE-15 valida, como en SIFEN-test (0001091 aprobado con
     * {@code gCompPub}); libxml2, en cambio, lo rechaza (cotejo de M12-22). El patrón «/d» de {@code dCilin} (I12-07)
     * se deja: es la letra del XSD y queda en {@link #CONOCIDAS}.
     */
    static final Map<String, Map<String, String>> ERRATAS = Map.of();

    @Test
    public void goldenYCandidatosValidanContraElXsdVigente() throws Exception {
        Assumptions.assumeTrue(DIR != null && !DIR.isBlank(), "sin -Djbs.sifen.xsd.dir (el XSD vigente no está en el repo)");
        Path dir = Paths.get(DIR);
        comprobarHuellas(dir);
        Schema de = esquema(dir, "siRecepDE_v150.xsd");
        Schema ev = esquema(dir, "siRecepEvento_v150.xsd");

        Map<String, List<String>> errores = new TreeMap<>();
        int validados = 0;
        List<String> archivos = new ArrayList<>(listar("golden"));
        archivos.addAll(listar("golden/candidatos"));
        Assertions.assertEquals(84, archivos.size(), "43 golden y 41 candidatos: " + archivos.size());
        for (String a : archivos) {
            Document doc = XmlCanonico.parsear(FixturesSifen.recurso(a));
            List<Element> raices = elementos(doc, "rDE");
            Schema s = de;
            if (raices.isEmpty()) {
                raices = elementos(doc, "gGroupGesEve");
                s = ev;
            }
            Assertions.assertFalse(raices.isEmpty(), a + ": sin rDE ni gGroupGesEve");
            for (int i = 0; i < raices.size(); i++) {
                String etiqueta = raices.size() == 1 ? a : a + "#" + (i + 1);
                List<String> e = validar(s, raices.get(i));
                validados++;
                if (!e.isEmpty()) {
                    errores.put(etiqueta, e);
                }
            }
        }
        // sensibilidad: el texto de 2019 del exonerado (E12-07) en DE-12 no valida
        Document mal = XmlCanonico.parsear(FixturesSifen.recurso("golden/DE-12.xml"));
        Element des = (Element) mal.getElementsByTagNameNS(NS, "dDesAfecIVA").item(0);
        Assertions.assertNotNull(des, "DE-12 sin dDesAfecIVA");
        des.setTextContent("Exonerado (Art. 83- Ley 125/91)");
        Assertions.assertFalse(validar(de, elementos(mal, "rDE").get(0)).isEmpty(), "el validador no detecta el texto de 2019 (E12-07)");
        System.out.println("XsdVigenteTest: " + validados + " rDE o eventos de " + archivos.size() + " archivos; con error: " + errores.keySet());
        List<String> fallas = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : errores.entrySet()) {
            String conocida = CONOCIDAS.get(e.getKey());
            if (conocida == null || e.getValue().stream().noneMatch(m -> m.contains("'" + conocida.substring(0, conocida.indexOf('|')) + "'"))) {
                fallas.add(e.getKey() + ": " + e.getValue());
            }
        }
        for (String k : new TreeSet<>(CONOCIDAS.keySet())) {
            if (!errores.containsKey(k)) {
                fallas.add(k + ": ya valida (" + CONOCIDAS.get(k) + "); quitarlo de CONOCIDAS");
            }
        }
        Assertions.assertTrue(fallas.isEmpty(), "contra el XSD vigente:\n" + String.join("\n", fallas));
    }

    // ------------------------------------------------------------------ apoyo

    private static List<String> listar(String carpeta) throws Exception {
        Path p = Paths.get(FixturesSifen.class.getClassLoader().getResource(carpeta).toURI());
        List<String> out = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.list(p)) {
            s.filter(f -> f.getFileName().toString().endsWith(".xml")).sorted()
                    .forEach(f -> out.add(carpeta + "/" + f.getFileName()));
        }
        return out;
    }

    private static List<Element> elementos(Document doc, String nombre) {
        NodeList l = doc.getElementsByTagNameNS(NS, nombre);
        List<Element> out = new ArrayList<>();
        for (int i = 0; i < l.getLength(); i++) {
            out.add((Element) l.item(i));
        }
        return out;
    }

    /** Errores del elemento contra el esquema, sin el valor que no cumplió (puede ser un CDC o un trozo de firma). */
    private static List<String> validar(Schema s, Element raiz) throws Exception {
        Document copia = XmlCanonico.parsear("<x/>");
        copia.replaceChild(copia.importNode(raiz, true), copia.getDocumentElement());
        Validator v = s.newValidator();
        v.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        v.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        v.setResourceResolver((type, ns, publicId, systemId, base) -> {
            throw new IllegalStateException("el validador pidió un recurso externo: " + systemId);
        });
        List<String> errores = new ArrayList<>();
        v.setErrorHandler(new ErrorHandler() {
            @Override
            public void warning(SAXParseException e) {
            }

            @Override
            public void error(SAXParseException e) {
                errores.add(enmascarar(e.getMessage()));
            }

            @Override
            public void fatalError(SAXParseException e) {
                errores.add(enmascarar(e.getMessage()));
            }
        });
        v.validate(new DOMSource(copia));
        return errores;
    }

    private static String enmascarar(String m) {
        return m == null ? "" : m.replaceAll("[Vv]alue '[^']*'", "value '[valor omitido]'");
    }

    private static Schema esquema(Path dir, String raiz) throws Exception {
        SchemaFactory f = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        f.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        f.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        f.setResourceResolver(new Local(dir));
        StreamSource fuente = new StreamSource(new ByteArrayInputStream(leer(dir, raiz)), REMOTO + raiz);
        return f.newSchema(fuente);
    }

    /** Bytes de un XSD de la carpeta, con las erratas corregidas en memoria. */
    private static byte[] leer(Path dir, String nombre) throws IOException {
        byte[] b = Files.readAllBytes(dir.resolve(nombre));
        Map<String, String> erratas = ERRATAS.get(nombre);
        if (erratas == null) {
            return b;
        }
        String s = new String(b, StandardCharsets.UTF_8);
        for (Map.Entry<String, String> e : erratas.entrySet()) {
            Assertions.assertTrue(s.contains(e.getKey()), nombre + ": ya no tiene la errata «" + e.getKey() + "»; revisar ERRATAS");
            s = s.replace(e.getKey(), e.getValue());
        }
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static void comprobarHuellas(Path dir) throws Exception {
        Path sumas = dir.resolve("SHA256SUMS.txt");
        Assertions.assertTrue(Files.isRegularFile(sumas), "falta " + sumas);
        int n = 0;
        for (String l : Files.readAllLines(sumas, StandardCharsets.UTF_8)) {
            String[] p = l.strip().split("\\s+\\*?", 2);
            if (p.length < 2 || p[0].startsWith("#")) {
                continue;
            }
            byte[] h = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(dir.resolve(p[1].strip())));
            Assertions.assertEquals(p[0].toLowerCase(), HexFormat.of().formatHex(h), "huella de " + p[1]);
            n++;
        }
        Assertions.assertTrue(n >= 11, "SHA256SUMS.txt con " + n + " archivos (se esperan los 11 del juego vigente)");
    }

    /** Resuelve los {@code schemaLocation} a la carpeta local; nada sale a la red. */
    private static final class Local implements LSResourceResolver {
        private final Path dir;

        Local(Path dir) {
            this.dir = dir;
        }

        @Override
        public LSInput resolveResource(String type, String namespaceURI, String publicId, String systemId, String baseURI) {
            if (systemId == null) {
                return null;
            }
            String nombre = URI.create(systemId.strip()).getPath();
            nombre = nombre.substring(nombre.lastIndexOf('/') + 1);
            Path p = dir.resolve(nombre);
            if (!Files.isRegularFile(p) || !p.normalize().startsWith(dir.normalize())) {
                throw new IllegalStateException("XSD externo no disponible localmente: " + systemId);
            }
            try {
                return new Entrada(leer(dir, nombre), REMOTO + nombre, publicId);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private record Entrada(byte[] bytes, String systemId, String publicId) implements LSInput {
        @Override
        public Reader getCharacterStream() {
            return null;
        }

        @Override
        public void setCharacterStream(Reader r) {
        }

        @Override
        public InputStream getByteStream() {
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public void setByteStream(InputStream in) {
        }

        @Override
        public String getStringData() {
            return null;
        }

        @Override
        public void setStringData(String s) {
        }

        @Override
        public String getSystemId() {
            return systemId;
        }

        @Override
        public void setSystemId(String s) {
        }

        @Override
        public String getPublicId() {
            return publicId;
        }

        @Override
        public void setPublicId(String s) {
        }

        @Override
        public String getBaseURI() {
            return null;
        }

        @Override
        public void setBaseURI(String s) {
        }

        @Override
        public String getEncoding() {
            return null;
        }

        @Override
        public void setEncoding(String s) {
        }

        @Override
        public boolean getCertifiedText() {
            return false;
        }

        @Override
        public void setCertifiedText(boolean b) {
        }
    }
}
