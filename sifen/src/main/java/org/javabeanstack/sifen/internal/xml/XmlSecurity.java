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
import javax.xml.transform.TransformerFactory;

/**
 * El parser XML endurecido de la librería (plan JBSSIF, Fase 7, §7.2.4; ADR {@code Jbs_sifen_arquitectura.md},
 * «XML»; E4-02 = F:E10-03, E0-09): sin DOCTYPE ni entidades externas, con su {@code EntityResolver} y su
 * {@code ErrorHandler}, que no escribe en {@code System.err}.
 *
 * <p>Los cuatro lugares que parsean XML de entrada lo hacen con {@link #newDocumentBuilder} (I7-76): la lectura de la
 * raíz ({@code DEXml}), {@link XmlText#parseRDE} y los dos parseos de {@code SignatureVerifier}. Lo que acepta y
 * rechaza lo fija {@code XmlSecurityParityTest} (M7-38).</p>
 *
 * <p>Las respuestas de SIFEN se leen con la segunda fábrica, {@link #newResponseDocumentBuilder} (E3-13, M5-07,
 * I8-07): el sobre que recibe la conexión, el texto de un {@code xContenDE} escapado y la relectura de
 * {@code SifenClientResults}. No hay parser de SAAJ ni desescape global en la lectura.</p>
 *
 * <p>Desde §7.3.3 (plan JBSSIF, Fase 7) suma dos cosas: {@link #withoutByteOrderMark}, que quita la marca de orden de
 * bytes inicial en las lecturas desde texto (M7-43), y {@link #newTransformerFactory}, la única fábrica de
 * transformadores del módulo (punto 8 del ADR; RNF7).</p>
 */
public final class XmlSecurity {

    /**
     * Tope de bytes de una respuesta de SIFEN: 64 MiB (plan JBSSIF, §7.2.8; I7-200, I7-201). Es 19 veces la mayor
     * respuesta medida en §8.7 (3 530 136 bytes). Es el único literal del tope: de él salen el corte de la lectura de
     * la conexión ({@code internal.http}) y los límites de JAXP de {@link #newResponseDocumentBuilder}.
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

    /**
     * El texto de un XML sin la marca de orden de bytes inicial, U+FEFF (plan JBSSIF, Fase 7, §7.3.3, M7-43). Un lector
     * de caracteres no la acepta: el parser la toma como contenido antes del prólogo y el XML da {@code JBS-XML-03}.
     * Solo se quita la del principio: una U+FEFF en otro lugar sigue siendo un XML mal formado. La usan las lecturas
     * desde texto: {@code DEXml.read}, {@link XmlText#parseRDE}, la verificación de firma desde texto
     * ({@code SignatureVerifier.verify}), {@code SifenClient.readSigned} y la relectura de {@code SifenClientResults},
     * que ya la quitaba.
     *
     * @param xml el texto; puede ser {@code null}.
     * @return el mismo texto sin la marca inicial; {@code null} si {@code xml} lo es.
     */
    public static String withoutByteOrderMark(String xml) {
        return xml != null && xml.startsWith("\uFEFF") ? xml.substring(1) : xml;
    }

    /**
     * La fábrica de transformadores de la librería (plan JBSSIF, Fase 7, §7.3.3, punto 8; hallazgo (c) del ADR; RNF7),
     * con {@code ACCESS_EXTERNAL_DTD} y {@code ACCESS_EXTERNAL_STYLESHEET} vacíos, los dos atributos que ponía
     * {@code SifenClientResults}. Es la única {@code TransformerFactory} del módulo; la usan las cinco serializaciones:
     * la del pedido ({@code BaseRequest}), la del lote ({@code ReqRecLoteDe}), {@code SoapHelper.getXmlFromMessage},
     * {@link XmlText#serialize} y la de {@code SifenClientResults}.
     *
     * <p><b>Tolerante</b> (I7-253): si la implementación de JAXP no conoce uno de los dos atributos
     * ({@code IllegalArgumentException} de {@code setAttribute}), sigue sin él, como {@link #newDocumentBuilder} con
     * los suyos. Las cinco transforman un {@code DOMSource} sin hoja de estilo, con árboles que arma o ya leyó la
     * librería: no piden DTD ni hoja de estilo externa, y ahí los dos atributos no actúan. Con una fábrica estricta,
     * un JAXP que no los conozca cortaría la serialización de todos los pedidos. Una {@code TransformerFactory} no es
     * segura entre hilos: una nueva por serialización.</p>
     *
     * @return una fábrica nueva.
     */
    public static TransformerFactory newTransformerFactory() {
        TransformerFactory f = TransformerFactory.newInstance();
        optionalAttribute(f, XMLConstants.ACCESS_EXTERNAL_DTD);
        optionalAttribute(f, XMLConstants.ACCESS_EXTERNAL_STYLESHEET);
        return f;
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

    /**
     * Atributo de la fábrica de transformadores que una implementación de JAXP puede no conocer: si no lo admite, se
     * sigue sin él (I7-253; ver {@link #newTransformerFactory}). Solo se atrapa el {@code IllegalArgumentException}
     * que {@code setAttribute} lanza en ese caso.
     */
    private static void optionalAttribute(TransformerFactory f, String attribute) {
        try {
            f.setAttribute(attribute, "");
        } catch (IllegalArgumentException e) {
            // la implementación no conoce el atributo; el árbol que se serializa no pide nada externo
        }
    }
}
