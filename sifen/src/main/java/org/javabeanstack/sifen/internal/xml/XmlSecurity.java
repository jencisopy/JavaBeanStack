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

import java.util.List;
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
 * <p>Desde el renglón 5 de §7.2.4 (I7-76), los cuatro lugares que parsean XML de entrada lo hacen con {@link
 * #newDocumentBuilder}: la lectura de la raíz ({@code DEXml}), {@link XmlText#parseRDE} y los dos parseos de {@code
 * SignatureVerifier}. {@code SifenUtil.newSecureDocumentBuilder} delega acá hasta §7.2.9; lo que acepta y rechaza lo
 * fija {@code XmlSecurityParityTest} (M7-38).</p>
 *
 * <p>Desde §7.2.8 (E3-13, M5-07, I8-07) las respuestas de SIFEN se leen con la segunda fábrica, {@link
 * #newResponseDocumentBuilder}: el sobre que recibe la conexión, el texto de un {@code xContenDE} escapado y la
 * relectura de {@code SifenClientResults}. Ya no hay parser de SAAJ ni desescape global en la lectura.</p>
 */
public final class XmlSecurity {

    /**
     * Tope de bytes de una respuesta de SIFEN: 64 MiB (plan JBSSIF, §7.2.8; I7-200, I7-201, sección 65.4 del informe de
     * aprobaciones). Es 19 veces la mayor respuesta medida en §8.7 (3 530 136 bytes). Es el único literal del tope: de
     * él salen el corte de la lectura de la conexión ({@code internal.http}) y los límites de JAXP de {@link
     * #newResponseDocumentBuilder}.
     */
    public static final int MAX_RESPONSE_BYTES = 64 * 1024 * 1024;

    /**
     * Límites de JAXP que cuentan las referencias de entidad: sin {@code DOCTYPE} solo hay referencias predefinidas y
     * de carácter, y su tamaño nunca pasa el de los bytes leídos. Con los valores del JDK 25 ({@code jaxp.properties})
     * una respuesta con más de 100 000 referencias se cortaba (M5-07, I8-07).
     */
    private static final List<String> RESPONSE_LIMITS = List.of("jdk.xml.entityExpansionLimit",
            "jdk.xml.totalEntitySizeLimit", "jdk.xml.maxGeneralEntitySizeLimit", "jdk.xml.entityReplacementLimit");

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

    /**
     * Parser de las respuestas de SIFEN (plan JBSSIF, §7.2.8; ADR, «Lectura de respuestas: lo que se fija para §7.2.8»,
     * punto 1). Tiene el mismo endurecimiento que {@link #newDocumentBuilder} —sin DOCTYPE, {@code
     * FEATURE_SECURE_PROCESSING}, sin entidades ni DTD externas, sin XInclude ni expansión de entidades, {@code
     * ACCESS_EXTERNAL_DTD}/{@code SCHEMA} vacíos, el {@code EntityResolver} que niega y el {@code ErrorHandler}
     * silencioso—, escrito aparte para que la fábrica de {@link #newDocumentBuilder} no cambie. Suma dos cosas:
     * <ul>
     * <li>los límites de JAXP que cuentan las referencias de entidad, puestos como <b>atributos de esta fábrica</b>
     * (nunca por propiedad del sistema) con el valor de {@link #MAX_RESPONSE_BYTES}; si la implementación de JAXP no
     * conoce un atributo, tampoco tiene ese límite y se sigue sin él;</li>
     * <li>{@code coalescing}: no es endurecimiento, es la forma del árbol. Junta las secciones {@code CDATA} con el
     * texto vecino, como el árbol que armaba SAAJ, para que la lectura de los campos no cambie.</li>
     * </ul>
     * Un {@code DocumentBuilder} no es seguro entre hilos: uno nuevo por lectura.
     *
     * @return un parser nuevo.
     * @throws ParserConfigurationException si la implementación de JAXP no admite {@code disallow-doctype-decl}.
     */
    public static DocumentBuilder newResponseDocumentBuilder() throws ParserConfigurationException {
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
        f.setCoalescing(true);
        for (String limite : RESPONSE_LIMITS) {
            try {
                f.setAttribute(limite, String.valueOf(MAX_RESPONSE_BYTES));
            } catch (IllegalArgumentException e) {
                // la implementación no tiene ese límite
            }
        }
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
