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

import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.Constants;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

/**
 * El paso entre el texto y el DOM (plan JBSSIF, Fase 7, §7.2.4, renglón 5; ADR {@code Jbs_sifen_arquitectura.md},
 * «I7-76 — {@code XmlText}, {@code SignedRDE} y {@code SignedRDEReader}»): leer el {@code rDE} de un texto con el
 * parser endurecido y serializar un elemento.
 *
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> {@link #parseRDE} y {@link #serialize} son
 * {@code SifenUtil.parseRDE} y {@code SifenUtil.serialize}, copiados sin cambios: los mismos códigos de error, el
 * mismo {@code rDE} elegido y la misma serialización. Lo único distinto es de dónde sale el parser:
 * {@link XmlSecurity#newDocumentBuilder()}, que es {@code SifenUtil.newSecureDocumentBuilder} copiado sin cambios. Los
 * dos métodos viejos de {@code SifenUtil} quedan delegando acá hasta §7.2.9.</p>
 */
public final class XmlText {

    private XmlText() {
    }

    /**
     * Lee el {@code rDE} de un XML con un parser endurecido (sin DOCTYPE ni entidades externas) para
     * insertarlo tal cual en un pedido (plan JBSSIF, §4.1): devuelve el elemento {@code rDE} —la raíz o el
     * primero que encuentre— de un documento nuevo; quien lo usa lo importa con {@code importNode}.
     *
     * @param xml el XML que contiene el {@code rDE}.
     * @return el elemento {@code rDE}.
     * @throws SifenException {@code JBS-XML-01} vacío, {@code JBS-XML-03} mal formado, {@code JBS-XML-02}
     *                        sin {@code rDE} ni {@code DE}.
     */
    public static Element parseRDE(String xml) throws SifenException {
        if (xml == null || xml.isBlank()) {
            throw SifenException.of(ErrorCode.JBS_XML_01, "XML " + (xml == null ? "nulo" : "en blanco"), null);
        }
        Document doc;
        try {
            doc = XmlSecurity.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (ParserConfigurationException | IOException | SAXException e) {
            throw SifenException.of(ErrorCode.JBS_XML_03, e.getClass().getName() + ": " + e.getMessage(), e);
        }
        Element root = doc.getDocumentElement();
        if ("rDE".equals(root.getLocalName()) && Constants.SIFEN_NS_URI.equals(root.getNamespaceURI())) {
            return root;
        }
        NodeList l = doc.getElementsByTagNameNS(Constants.SIFEN_NS_URI, "rDE");
        if (l.getLength() == 0) {
            throw SifenException.of(ErrorCode.JBS_XML_02, "sin nodo rDE", null);
        }
        return (Element) l.item(0);
    }

    /**
     * Serializa un elemento sin declaración XML ni sangría: el texto que se guarda es el que se firmó (los
     * espacios de nombres que usa se declaran en él).
     *
     * @param element elemento.
     * @return el XML del elemento.
     * @throws SifenException {@code JBS-INT-02} si falla la serialización.
     */
    public static String serialize(Element element) throws SifenException {
        try {
            Transformer t = TransformerFactory.newInstance().newTransformer();
            t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            t.setOutputProperty(OutputKeys.INDENT, "no");
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            StringWriter sw = new StringWriter();
            t.transform(new DOMSource(element), new StreamResult(sw));
            return sw.toString();
        } catch (TransformerException e) {
            throw SifenException.of(ErrorCode.JBS_INT_02, "serialización del rDE: " + e.getClass().getName(), e);
        }
    }
}
