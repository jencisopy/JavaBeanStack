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

import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * El parser XML endurecido de la librería (plan JBSSIF, Fase 7, §7.2.4; ADR {@code Jbs_sifen_arquitectura.md},
 * «XML»; E4-02 = F:E10-03, E0-09). Es {@code SifenUtil.newSecureDocumentBuilder}, copiado sin cambios: los mismos
 * rasgos, los mismos atributos, el mismo {@code EntityResolver} y el mismo {@code ErrorHandler}, así que acepta y
 * rechaza exactamente lo mismo.
 *
 * <p>Desde el renglón 5 de §7.2.4 (I7-76), los cinco lugares que parsean XML lo hacen con esta clase: la lectura de la
 * raíz ({@code DEXml}), {@link XmlText#parseRDE}, los dos parseos de {@code SignatureVerifier} y la relectura de
 * {@code SifenClientResults}. {@code SifenUtil.newSecureDocumentBuilder} delega acá hasta §7.2.9; lo que acepta y
 * rechaza lo fija {@code XmlSecurityParityTest} (M7-38). Esta clase no reúne ningún otro parser: ni el de SAAJ de las
 * respuestas ni el de {@code ResponseUtil} (eso es §7.2.8).</p>
 */
public final class XmlSecurity {

    private XmlSecurity() {
    }

    /**
     * Parser endurecido: sin DOCTYPE ({@code disallow-doctype-decl}: corta las entidades externas, la DTD externa y
     * el «billion laughs»), {@code FEATURE_SECURE_PROCESSING}, sin entidades generales ni de parámetro externas, sin
     * DTD externa, sin XInclude ni expansión de entidades y con {@code ACCESS_EXTERNAL_DTD}/{@code SCHEMA} vacíos; si
     * algo igual llega a pedir un recurso, el {@code EntityResolver} lo niega. Con espacios de nombres.
     *
     * <p>El {@code ErrorHandler} es silencioso (M4-02): el parser no escribe {@code [Fatal Error]} en
     * {@code System.err}; el error llega como {@code SAXException} y lo traduce quien llama. Un
     * {@code DocumentBuilder} no es seguro entre hilos: uno nuevo por lectura.</p>
     *
     * @return un parser nuevo.
     * @throws ParserConfigurationException si la implementación de JAXP no admite {@code disallow-doctype-decl}
     *                                      (no se lee XML con un parser sin endurecer).
     */
    public static DocumentBuilder newDocumentBuilder() throws ParserConfigurationException {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        optionalFeature(f, "http://xml.org/sax/features/external-general-entities", false);
        optionalFeature(f, "http://xml.org/sax/features/external-parameter-entities", false);
        optionalFeature(f, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        optionalAttribute(f, XMLConstants.ACCESS_EXTERNAL_DTD);
        optionalAttribute(f, XMLConstants.ACCESS_EXTERNAL_SCHEMA);
        DocumentBuilder b = f.newDocumentBuilder();
        b.setEntityResolver((publicId, systemId) -> {
            throw new SAXException("recurso externo no permitido: " + systemId);
        });
        b.setErrorHandler(SILENT);
        return b;
    }

    /** {@code ErrorHandler} que no escribe en {@code System.err}: los errores fatales y los de validación lanzan. */
    private static final ErrorHandler SILENT = new ErrorHandler() {
        @Override
        public void warning(SAXParseException e) {
            // sin salida: un aviso del parser no interrumpe la lectura
        }

        @Override
        public void error(SAXParseException e) throws SAXException {
            throw e;
        }

        @Override
        public void fatalError(SAXParseException e) throws SAXException {
            throw e;
        }
    };

    /** Rasgo que no todas las implementaciones de JAXP conocen: si no lo admite, lo cubre {@code disallow-doctype-decl}. */
    private static void optionalFeature(DocumentBuilderFactory f, String feature, boolean value) {
        try {
            f.setFeature(feature, value);
        } catch (ParserConfigurationException e) {
            // cubierto por disallow-doctype-decl, que es obligatorio
        }
    }

    /** Atributo JAXP 1.5 que un Xerces viejo no conoce: si no lo admite, lo cubre {@code disallow-doctype-decl}. */
    private static void optionalAttribute(DocumentBuilderFactory f, String attribute) {
        try {
            f.setAttribute(attribute, "");
        } catch (IllegalArgumentException e) {
            // cubierto por disallow-doctype-decl, que es obligatorio
        }
    }
}
