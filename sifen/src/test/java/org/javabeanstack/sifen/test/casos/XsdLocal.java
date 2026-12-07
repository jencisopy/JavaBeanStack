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
package org.javabeanstack.sifen.test.casos;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.junit.jupiter.api.Assertions;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.w3c.dom.ls.LSInput;
import org.w3c.dom.ls.LSResourceResolver;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXParseException;

/**
 * Validación de un {@code rDE} generado contra el XSD vigente de la carpeta {@code -Djbs.sifen.xsd.dir} (plan JBSSIF,
 * §7.8, I7-08). Es la forma de {@code test.golden.XsdVigenteTest}, reducida a un documento y sin las erratas ni las
 * huellas (las comprueba esa prueba). Sin la propiedad no valida nada: el XSD vigente no está en el repositorio. Nada
 * sale a la red: un {@code schemaLocation} se resuelve a la carpeta local o la validación se corta.
 */
final class XsdLocal {
    private static final String DIR = System.getProperty("jbs.sifen.xsd.dir");
    private static final String NS = "http://ekuatia.set.gov.py/sifen/xsd";
    private static final String REMOTO = "https://ekuatia.set.gov.py/sifen/xsd/";

    private XsdLocal() {
    }

    /**
     * Valida el primer {@code rDE} del XML contra {@code siRecepDE_v150.xsd}; sin {@code -Djbs.sifen.xsd.dir}, no hace
     * nada.
     *
     * @param xml el XML generado (sobre SOAP o {@code rDE}).
     * @throws Exception si no se puede leer el XSD o el XML.
     */
    static void validarRde(String xml) throws Exception {
        if (DIR == null || DIR.isBlank()) {
            return;
        }
        Path dir = Paths.get(DIR);
        Document doc = XmlCanonico.parsear(xml);
        NodeList l = doc.getElementsByTagNameNS(NS, "rDE");
        Assertions.assertTrue(l.getLength() > 0, "sin rDE");
        Document copia = XmlCanonico.parsear("<x/>");
        copia.replaceChild(copia.importNode((Element) l.item(0), true), copia.getDocumentElement());
        SchemaFactory f = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        f.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        f.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        f.setResourceResolver(new Local(dir));
        Schema s = f.newSchema(new StreamSource(new ByteArrayInputStream(Files.readAllBytes(dir.resolve("siRecepDE_v150.xsd"))),
                REMOTO + "siRecepDE_v150.xsd"));
        Validator v = s.newValidator();
        v.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        v.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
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
        Assertions.assertTrue(errores.isEmpty(), "el rDE no valida contra el XSD vigente: " + errores);
    }

    /** El mensaje del validador sin el valor que no cumplió (puede ser un CDC o un trozo de firma). */
    private static String enmascarar(String m) {
        return m == null ? "" : m.replaceAll("[Vv]alue '[^']*'", "value '[valor omitido]'");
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
                return new Entrada(Files.readAllBytes(p), REMOTO + nombre, publicId);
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
        public void setByteStream(InputStream b) {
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
        public void setPublicId(String p) {
        }

        @Override
        public String getBaseURI() {
            return null;
        }

        @Override
        public void setBaseURI(String b) {
        }

        @Override
        public String getEncoding() {
            return null;
        }

        @Override
        public void setEncoding(String e) {
        }

        @Override
        public boolean getCertifiedText() {
            return false;
        }

        @Override
        public void setCertifiedText(boolean c) {
        }
    }
}
