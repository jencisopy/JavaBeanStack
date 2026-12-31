/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso Email: jorge.enciso.r@gmail.com jenciso@javabeanstack.org
*
* This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General
* Public License as published by the Free Software Foundation; either version 3 of the License, or (at your option) any
* later version.
*
* This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied
* warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License for more
* details.
*
* You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the
* Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA
 */
package org.javabeanstack.sifen.internal.http;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.xml.parsers.ParserConfigurationException;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

/**
 * Lectura del sobre de una respuesta de SIFEN (plan JBSSIF, Fase 7, §7.2.8; ADR {@code Jbs_sifen_arquitectura.md},
 * «Lectura de respuestas: lo que se fija para §7.2.8», puntos 1 a 4). Reemplaza la lectura de SAAJ de la conexión: los
 * bytes se leen con la fábrica de respuestas de {@link XmlSecurity}, con el tope {@link #MAX_BYTES}, y el resultado es
 * el documento.
 *
 * <p>Qué se acepta como sobre: un {@code Envelope} de SOAP 1.2, como con SAAJ. Se rechaza lo que SAAJ rechazaba, y la
 * conexión lo informa con el mismo código ({@code JBS-CONEX-08}, {@code -09} o {@code -10}, «cuerpo no SOAP»): un XML
 * mal formado o con {@code DOCTYPE}, una raíz que no es el {@code Envelope} de SOAP 1.2 (un sobre de SOAP 1.1, una
 * página HTML) y una instrucción de procesamiento en cualquier lugar del documento.</p>
 */
public final class ResponseEnvelope {

    /** Espacio de nombres del sobre de SOAP 1.2. */
    public static final String SOAP12_NS = "http://www.w3.org/2003/05/soap-envelope";

    /**
     * Tope de bytes de una respuesta (64 MiB): la conexión deja de leer al pasarlo y la respuesta da {@code
     * JBS-RESP-09} (con HTTP 2xx). Es {@link XmlSecurity#MAX_RESPONSE_BYTES}, el mismo número de los límites de JAXP de
     * la fábrica.
     */
    public static final int MAX_BYTES = XmlSecurity.MAX_RESPONSE_BYTES;

    private static final int BUFFER = 8192;
    /** Comienzo del detalle técnico de una respuesta con otro nodo que el esperado. */
    private static final String OTHER_NODE = "El nombre del nodo [";

    private ResponseEnvelope() {
    }

    /**
     * Detalle técnico de una respuesta cuyo nodo no es el de la operación: contestó como otro servicio.
     *
     * @param received nombre del nodo recibido.
     * @param expected nombre del nodo esperado.
     * @return el detalle, que {@link #isOtherNode} reconoce.
     */
    public static String otherNode(String received, String expected) {
        return OTHER_NODE + received + "] no coincide con el nombre esperado [" + expected + "]";
    }

    /** Si la falla es la de {@link #otherNode}, y no una respuesta vacía, que lleva el mismo {@code JBS-RESP-02}. */
    static boolean isOtherNode(SifenException e) {
        return e.getTechnicalDetail() != null && e.getTechnicalDetail().startsWith(OTHER_NODE);
    }

    /**
     * Lee el sobre de una respuesta.
     *
     * @param data bytes recibidos.
     * @return el documento, con el {@code Envelope} de SOAP 1.2 como raíz.
     * @throws ParserConfigurationException si la implementación de JAXP no admite el endurecimiento.
     * @throws SAXException si no es XML bien formado, trae {@code DOCTYPE}, la raíz no es el {@code Envelope} de SOAP
     *                                      1.2 o hay una instrucción de procesamiento.
     * @throws IOException                  si falla la lectura.
     */
    public static Document read(byte[] data) throws ParserConfigurationException, SAXException, IOException {
        Document doc = XmlSecurity.newResponseDocumentBuilder().parse(new ByteArrayInputStream(data));
        Element raiz = doc.getDocumentElement();
        if (raiz == null || !SOAP12_NS.equals(raiz.getNamespaceURI()) || !"Envelope".equals(raiz.getLocalName())) {
            throw new SAXException("la raíz no es el Envelope de SOAP 1.2: "
                    + (raiz == null ? "sin raíz" : "{" + raiz.getNamespaceURI() + "}" + raiz.getLocalName()));
        }
        if (hasProcessingInstruction(doc)) {
            throw new SAXException("instrucción de procesamiento en el sobre");
        }
        return doc;
    }

    /**
     * Lee el cuerpo de una respuesta hasta el tope. Si la cabecera declara un largo mayor que el tope, no lee nada.
     *
     * @param in       cuerpo de la respuesta.
     * @param declared largo declarado ({@code Content-Length}); negativo si no se conoce.
     * @param max      tope de bytes.
     * @return los bytes leídos, o {@code null} si la respuesta pasa el tope.
     * @throws IOException si falla la lectura.
     */
    static byte[] readCapped(InputStream in, long declared, int max) throws IOException {
        if (declared > max) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(declared > 0 ? (int) declared : BUFFER);
        byte[] buf = new byte[BUFFER];
        long total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > max) {
                return null;
            }
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    /** Recorre el documento sin recursión y dice si tiene una instrucción de procesamiento (SAAJ las rechazaba). */
    private static boolean hasProcessingInstruction(Document doc) {
        Node n = doc.getFirstChild();
        while (n != null) {
            if (n.getNodeType() == Node.PROCESSING_INSTRUCTION_NODE) {
                return true;
            }
            if (n.getFirstChild() != null) {
                n = n.getFirstChild();
                continue;
            }
            while (n != null && n.getNextSibling() == null) {
                n = n.getParentNode();
                if (n == doc) {
                    return false;
                }
            }
            n = n == null ? null : n.getNextSibling();
        }
        return false;
    }
}
