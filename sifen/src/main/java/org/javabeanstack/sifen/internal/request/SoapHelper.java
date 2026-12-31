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
package org.javabeanstack.sifen.internal.request;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import java.io.StringWriter;
import javax.xml.transform.TransformerException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.http.ResponseEnvelope;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Helper encargado de manejar las peticiones SOAP.
 *
 * <p>Delta del fork 2.0.0-SNAPSHOT (plan JBSSIF, §1.4.5; ficha 14 del informe de línea base):
 * sin cambio de código; el fork solo difiere en cómo su compilador arma la concatenación del
 * mensaje «Conectando a: ».</p>
 *
 * <p>Cambio de jbs-sifen (plan JBSSIF, §3.8, D33 Parte C): {@code makeSoapRequest} mira el protocolo
 * antes del cast (E0-10), tolera el {@code getErrorStream()} nulo (E3-12) y clasifica las fallas con
 * código ({@code JBS-CONEX-*}, {@code JBS-RESP-02}).</p>
 *
 * <p>Fase 5 (plan JBSSIF, §5.2, D37): el envío pasó a
 * {@link org.javabeanstack.sifen.internal.http.SifenConnection}, con contexto TLS, tiempos de espera
 * y proxy por instancia.</p>
 *
 * <p>Fase 7 (plan JBSSIF, §7.2.7): se mudó de {@code internal.helpers} a {@code internal.request}, con el mismo
 * nombre, y salieron las dos {@code makeSoapRequest}: el envío va siempre por la conexión del motor. Quedan el
 * armado y la lectura del mensaje SOAP.</p>
 *
 * <p>Fase 7 (plan JBSSIF, §7.2.8; I7-186): sale {@code parseSoapMessage(InputStream)}, porque la respuesta ya no se lee
 * con SAAJ ({@code internal.http.ResponseEnvelope}); entran, desde {@code internal.util.ResponseUtil}, que se borra,
 * {@link #getXmlFromMessage} (el mismo nombre y el mismo cuerpo; sirve al pedido) y {@link #getMainNode}, ahora sobre
 * el documento leído, con los mismos códigos y textos de detalle.</p>
 */
public class SoapHelper {

    /** Espacio de nombres del sobre de SOAP 1.2. */
    private static final String SOAP12_NS = "http://www.w3.org/2003/05/soap-envelope";

    public static SOAPMessage createSoapMessage() throws SOAPException {
        MessageFactory mf12 = MessageFactory.newInstance(SOAPConstants.SOAP_1_2_PROTOCOL);
        return mf12.createMessage();
    }

    /**
     * Serializa un mensaje SOAP (era {@code ResponseUtil.getXmlFromMessage}; desde §7.3.3, punto 8, el transformador
     * sale de {@link XmlSecurity#newTransformerFactory}).
     *
     * @param soapMessage  mensaje.
     * @param removeSpaces si quita los espacios entre etiquetas.
     * @return el XML.
     */
    public static String getXmlFromMessage(SOAPMessage soapMessage, boolean removeSpaces) {
        final StringWriter sw = new StringWriter();
        try {
            XmlSecurity.newTransformerFactory().newTransformer().transform(new DOMSource(soapMessage.getSOAPPart()), new StreamResult(sw));
        } catch (TransformerException e) {
            throw new RuntimeException(e);
        }

        String xml = sw.toString();
        if (removeSpaces) {
            xml = xml.replaceAll(">[\\s\r\n]*<", "><");
        }
        return xml;
    }

    /**
     * Devuelve el nodo principal de la respuesta (plan JBSSIF, §3.8, D33 Parte C; desde §7.2.8 sobre el documento
     * leído, con los mismos códigos y los mismos textos de detalle que {@code ResponseUtil.getMainNode}).
     *
     * <p>Lee el cuerpo como lo leía SAAJ: el primer hijo {@code Body} de SOAP 1.2 del sobre; un {@code Fault} cuenta
     * solo si es el primer elemento del cuerpo. Salta los nodos de texto del cuerpo (E2-04) y clasifica lo que no se
     * puede interpretar: {@code Fault} ⇒ {@code JBS-RESP-01} (el texto del {@code Value} del {@code Code} y el del
     * primer {@code Text} del {@code Reason} en el detalle); sin cuerpo, cuerpo vacío o nodo distinto del esperado ⇒
     * {@code JBS-RESP-02}. Un {@code Fault} sin {@code Code}, sin su {@code Value} o sin {@code Reason} ⇒ {@code
     * JBS-RESP-03}, el código que salía cuando SAAJ no lo podía leer.</p>
     *
     * <p>§8.7 (I8-03): si el nodo distinto es un {@code rRetEnviDe} con su {@code dCodRes} (SIFEN contesta así, p. ej.
     * 0160 «XML Mal Formado», a pedidos de otra operación), el {@code JBS-RESP-02} lleva ese código en {@code
     * getSifenResponseCode()} y el código y el {@code dMsgRes} en el detalle técnico.</p>
     *
     * @param soap     documento recibido.
     * @param nodeName nombre local del nodo esperado ({@code rRetEnviDe}…).
     * @return el nodo.
     * @throws SifenException {@code JBS-RESP-01}, {@code JBS-RESP-02} o {@code JBS-RESP-03}.
     */
    public static Node getMainNode(Document soap, String nodeName) throws SifenException {
        if (soap == null) {
            throw SifenException.ofResponse(ErrorCode.JBS_RESP_02, "sin mensaje SOAP; se esperaba " + nodeName, null);
        }
        Element soapBody = soapChild(soap.getDocumentElement(), "Body");
        if (soapBody == null) {
            throw SifenException.ofResponse(ErrorCode.JBS_RESP_02, "cuerpo SOAP nulo; se esperaba " + nodeName, null);
        }
        Node node = soapBody.getFirstChild();
        while (node != null && node.getNodeType() != Node.ELEMENT_NODE) {
            node = node.getNextSibling();
        }
        if (node != null && SOAP12_NS.equals(node.getNamespaceURI()) && "Fault".equals(node.getLocalName())) {
            throw SifenException.ofResponse(ErrorCode.JBS_RESP_01, "SOAP Fault: código=" + faultCode((Element) node)
                    + ", texto=" + faultString((Element) node), null);
        }
        if (node == null) {
            throw SifenException.ofResponse(ErrorCode.JBS_RESP_02, "cuerpo SOAP vacío; se esperaba " + nodeName, null);
        }
        String nombre = node.getLocalName() != null ? node.getLocalName() : node.getNodeName();
        if (!nodeName.equalsIgnoreCase(nombre)) {
            String detalle = ResponseEnvelope.otherNode(nombre, nodeName);
            String codigo = null;
            if ("rRetEnviDe".equalsIgnoreCase(nombre) && node instanceof Element e) {
                // I8-03: el rechazo genérico de SIFEN (rProtDe/gResProc) conserva su código y su mensaje
                codigo = primerTexto(e, "dCodRes");
                String mensaje = primerTexto(e, "dMsgRes");
                if (codigo != null) {
                    detalle += ": dCodRes " + codigo + (mensaje == null ? "" : " «" + mensaje + "»");
                }
            }
            throw SifenException.ofResponse(ErrorCode.JBS_RESP_02, detalle, codigo);
        }
        return node;
    }

    /** El primer hijo elemento de SOAP 1.2 con ese nombre local, o {@code null}. */
    private static Element soapChild(Element parent, String localName) {
        if (parent == null) {
            return null;
        }
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE && SOAP12_NS.equals(n.getNamespaceURI())
                    && localName.equals(n.getLocalName())) {
                return (Element) n;
            }
        }
        return null;
    }

    /**
     * Texto del {@code Value} del {@code Code} del {@code Fault}, como lo daba SAAJ; sin {@code Code} o sin {@code Value},
     * {@code JBS-RESP-03}.
     */
    private static String faultCode(Element fault) throws SifenException {
        Element value = soapChild(soapChild(fault, "Code"), "Value");
        if (value == null) {
            throw SifenException.ofResponse(ErrorCode.JBS_RESP_03, "SOAP Fault sin Code o sin su Value", null);
        }
        return firstTextValue(value);
    }

    /**
     * Texto del primer {@code Text} del {@code Reason} del {@code Fault}, como lo daba SAAJ; sin {@code Reason},
     * {@code JBS-RESP-03}.
     */
    private static String faultString(Element fault) throws SifenException {
        Element reason = soapChild(fault, "Reason");
        if (reason == null) {
            throw SifenException.ofResponse(ErrorCode.JBS_RESP_03, "SOAP Fault sin Reason", null);
        }
        Element text = soapChild(reason, "Text");
        return text == null ? null : firstTextValue(text);
    }

    /** El valor del primer hijo de texto del elemento, o {@code null}: es {@code getValue()} de SAAJ. */
    private static String firstTextValue(Element e) {
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.TEXT_NODE || n.getNodeType() == Node.CDATA_SECTION_NODE) {
                return n.getNodeValue();
            }
        }
        return null;
    }

    /** Texto recortado del primer descendiente con ese nombre local; {@code null} si no hay o está vacío. */
    private static String primerTexto(Element raiz, String nombreLocal) {
        NodeList nodos = raiz.getElementsByTagNameNS("*", nombreLocal);
        if (nodos.getLength() == 0) {
            nodos = raiz.getElementsByTagName(nombreLocal);
        }
        if (nodos.getLength() == 0) {
            return null;
        }
        String texto = nodos.item(0).getTextContent();
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
