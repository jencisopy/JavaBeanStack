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

import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.xml.de.TdDatGralOpeXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamDEAsocXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamGenXml;
import org.javabeanstack.sifen.internal.xml.de.TgDtipDEXml;
import org.javabeanstack.sifen.internal.xml.de.TgOpeDEXml;
import org.javabeanstack.sifen.internal.xml.de.TgTimbXml;
import org.javabeanstack.sifen.internal.xml.de.TgTotSubXml;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Lectura de la raíz {@code DE} (plan JBSSIF, Fase 7, §7.2.4, renglón 4; ADR {@code Jbs_sifen_arquitectura.md},
 * «I7-75 — Despacho de la base y las 76 redefiniciones»): lo que era el cuerpo de {@code DocumentoElectronico.leer} y
 * el de su {@code setValueFromChildNode}. Solo la lectura: la escritura del DE sigue en el modelo hasta §7.2.6.
 *
 * <p><b>Dónde se llama al método virtual y dónde no</b> (regla 2 de I7-75). {@link #read(String, DocumentoElectronico)}
 * recibe un documento que llega de afuera (el que construye {@code new DocumentoElectronico(xml)}) y recorre sus
 * hijos llamando a su {@code setValueFromChildNode}, como {@code SifenObjectFactory.getFromNode(nodo, objeto)}: así
 * la redefinición de una subclase de la raíz se sigue usando. {@link #read(Node)} crea el documento (el {@code DE}
 * de la consulta, en {@code TxContenDE}) y lo carga con {@link #readChild}, directo.</p>
 *
 * <p>Desde el renglón 4 de §7.2.4, cuando la prueba diferencial dio cero diferencias (I7-22, D62), es la lectura de
 * la librería: {@code DocumentoElectronico.leer} es una línea que llama a {@link #read(String, DocumentoElectronico)},
 * la redefinición de {@code setValueFromChildNode} se quitó y la raíz está registrada en {@link XmlReaders}. Así
 * queda hasta que la lectura pase a {@code DEPipeline} en §7.2.6.</p>
 */
public final class DEXml {

    private static final String DE = "DE";
    private static final String D_CAR_QR = "dCarQR";
    private static final String D_DV_ID = "dDVId";
    private static final String D_FEC_FIRMA = "dFecFirma";
    private static final String D_SIS_FACT = "dSisFact";
    private static final String G_OPE_DE = "gOpeDE";
    private static final String G_TIMB = "gTimb";
    private static final String G_DAT_GRAL_OPE = "gDatGralOpe";
    private static final String G_DTIP_DE = "gDtipDE";
    private static final String G_TOT_SUB = "gTotSub";
    private static final String G_CAM_GEN = "gCamGen";
    private static final String G_CAM_DE_ASOC = "gCamDEAsoc";

    private DEXml() {
    }

    /**
     * Lee un XML en un documento que ya existe: era el cuerpo de {@code DocumentoElectronico.leer}, sin cambios.
     * <ul>
     * <li>XML nulo o en blanco ⇒ {@code JBS-XML-01}; mal formado o con DOCTYPE ⇒ {@code JBS-XML-03}; sin nodo
     * {@code DE} ⇒ {@code JBS-XML-02}.</li>
     * <li>Antes de leer se quitan los espacios entre elementos, con la misma expresión de hoy.</li>
     * <li>Parsea con {@link XmlSecurity#newDocumentBuilder()}, que es copia exacta de
     * {@code SifenUtil.newSecureDocumentBuilder} (condición 9 de la sección 28.4: no cambia lo que el parser acepta
     * ni rechaza).</li>
     * <li>Recorre los hijos del primer {@code DE} con {@link XmlIn#children} llamando al
     * {@code setValueFromChildNode} del documento (regla 2 de I7-75).</li>
     * <li>El {@code dCarQR} del XML firmado, hermano de {@code DE}, queda como enlace del QR del documento (§4.4,
     * E0-02), por su setter, que es una asignación simple.</li>
     * </ul>
     * La traducción a {@code READ_XML} y el cálculo del CDC siguen en el constructor de
     * {@code DocumentoElectronico}.
     *
     * @param xml el XML.
     * @param de  el documento que se carga.
     * @throws SifenException {@code JBS-XML-01}, {@code JBS-XML-02} o {@code JBS-XML-03}, o lo que lance la lectura
     *                        de un hijo, como hoy.
     */
    public static void read(String xml, DocumentoElectronico de) throws SifenException {
        if (xml == null || xml.isBlank()) {
            throw SifenException.of(ErrorCode.JBS_XML_01, "XML " + (xml == null ? "nulo" : "en blanco"), null);
        }
        xml = xml.replaceAll(">[\\s\r\n]*<", "><");

        Document xmlDocument;
        try {
            // E4-02 (= F:E10-03, E0-09): parser endurecido, sin DOCTYPE ni entidades externas (XXE)
            xmlDocument = XmlSecurity.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (ParserConfigurationException | IOException | SAXException e) {
            throw SifenException.of(ErrorCode.JBS_XML_03, e.getClass().getName() + ": " + e.getMessage(), e);
        }

        Node mainNode = xmlDocument.getElementsByTagName(DE).item(0);
        if (mainNode == null) {
            throw SifenException.of(ErrorCode.JBS_XML_02, "sin nodo DE", null);
        }

        XmlIn.children(mainNode, de, DocumentoElectronico::setValueFromChildNode);

        // §4.4 (E0-02): el QR del XML firmado (gCamFuFD/dCarQR, hermano de DE) es el del documento leído
        NodeList qr = xmlDocument.getElementsByTagNameNS(Constants.SIFEN_NS_URI, D_CAR_QR);
        if (qr.getLength() > 0) {
            de.setEnlaceQR(qr.item(0).getTextContent());
        }
    }

    /**
     * Lee un {@code DE} desde su elemento, creando el documento: era
     * {@code SifenObjectFactory.getFromNode(node, DocumentoElectronico.class)}, sin reflexión (E0-11). El documento
     * lo crea la librería, así que se carga con {@link #readChild}, directo (regla 2 de I7-75). No calcula el CDC:
     * eso lo hace quien llama, como hoy.
     *
     * @param node el elemento {@code DE}.
     * @return el documento leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static DocumentoElectronico read(Node node) throws SifenException {
        return XmlIn.read(node, DocumentoElectronico::new, DEXml::readChild);
    }

    /**
     * Carga en el documento un hijo de {@code DE}: era el cuerpo de {@code DocumentoElectronico.setValueFromChildNode},
     * con la misma forma y el mismo orden. {@code dDVId} no tiene setter y se guarda en la base
     * ({@code internalStore}, I7-74); {@code dFecFirma} y {@code dSisFact} van por sus setters; los grupos hijos se
     * leen con su clase {@code Xml} y van por su setter, y cada {@code gCamDEAsoc} se agrega a la lista, que se crea
     * por el setter si todavía no está. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param de    el documento que se está leyendo.
     * @param value el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(DocumentoElectronico de, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_DV_ID:
                de.internalStore("dDVId", XmlIn.text(value));
                break;
            case D_FEC_FIRMA:
                de.setdFecFirma(XmlIn.dateTime(value));
                break;
            case D_SIS_FACT:
                de.setdSisFact(Short.parseShort(XmlIn.text(value)));
                break;
            case G_OPE_DE:
                de.setgOpeDE(TgOpeDEXml.read(value));
                break;
            case G_TIMB:
                de.setgTimb(TgTimbXml.read(value));
                break;
            case G_DAT_GRAL_OPE:
                de.setgDatGralOpe(TdDatGralOpeXml.read(value));
                break;
            case G_DTIP_DE:
                de.setgDtipDE(TgDtipDEXml.read(value));
                break;
            case G_TOT_SUB:
                de.setgTotSub(TgTotSubXml.read(value));
                break;
            case G_CAM_GEN:
                de.setgCamGen(TgCamGenXml.read(value));
                break;
            case G_CAM_DE_ASOC:
                {
                    List<TgCamDEAsoc> gCamDEAsocList = de.getgCamDEAsocList();
                    if (gCamDEAsocList == null) {
                        gCamDEAsocList = new ArrayList<>();
                        de.setgCamDEAsocList(gCamDEAsocList);
                    }
                    gCamDEAsocList.add(TgCamDEAsocXml.read(value));
                }
                break;
        }
    }
}
