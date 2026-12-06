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
package org.javabeanstack.sifen.internal.xml.response;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.response.de.TxContenDE;
import org.javabeanstack.sifen.internal.xml.DEXml;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Contenido del DE consultado {@code xContenDE} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. Sus tres
 * datos no tienen setter y se guardan en la base del tipo (paso (r0), I7-74): el DE, leído con {@link DEXml}, el
 * protocolo de autorización y los eventos, leídos con {@link TxContenEvXml}.
 */
public final class TxContenDEXml {

    private static final String R_DE = "rDE";
    private static final String DE = "DE";
    private static final String G_CAM_FU_FD = "gCamFuFD";
    private static final String D_CAR_QR = "dCarQR";
    private static final String D_PROT_AUT = "dProtAut";
    private static final String X_CONT_EV = "xContEv";

    private TxContenDEXml() {
    }

    /**
     * Lee {@code xContenDE} desde su elemento: crea el tipo con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TxContenDE.class)}, sin reflexión (E0-11) y
     * con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code xContenDE}.
     * @return el contenido leído.
     * @throws SifenException lo que lanza la lectura del DE, su CDC o los eventos, como hoy.
     */
    public static TxContenDE read(Node node) throws SifenException {
        return XmlIn.read(node, TxContenDE::new, TxContenDEXml::readChild);
    }

    /**
     * Carga en el tipo un hijo de {@code xContenDE}: era el cuerpo de {@code TxContenDE.setValueFromChildNode}, con
     * la misma forma y el mismo orden.
     * <ul>
     * <li>En {@code rDE} recorre sus hijos directamente, sin {@link XmlIn#children}, y saltea los que no son elementos
     * (§7.3.3, E7-04: hasta 2.2 un espacio entre ellos daba {@code NullPointerException}). El {@code DE} se lee con
     * {@link DEXml#read(Node)}, se guarda en la base y recién después se le calcula el CDC con su
     * {@code obtenerCDC()}: si el cálculo lanza, el DE queda guardado, como hoy queda asignado el campo. Del
     * {@code gCamFuFD} se toma el {@code dCarQR} como enlace del QR del DE guardado; si todavía no hay DE, da
     * {@code NullPointerException}, como hoy.</li>
     * <li>{@code dProtAut} y {@code xContEv} se guardan en la base, con la clave que lee el getter.</li>
     * </ul>
     * Un hijo que no reconoce se ignora, como hoy.
     *
     * @param xContenDE el contenido que se está leyendo.
     * @param value     el elemento hijo.
     * @throws SifenException lo que lanza la lectura del DE, su CDC o los eventos, como hoy.
     */
    public static void readChild(TxContenDE xContenDE, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case R_DE:
                NodeList childNodes = value.getChildNodes();
                for (int i = 0; i < childNodes.getLength(); i++) {
                    Node node = childNodes.item(i);
                    if (node.getNodeType() != Node.ELEMENT_NODE) {
                        continue;
                    }
                    if (node.getLocalName().equals(DE)) {
                        xContenDE.internalStore("DE", DEXml.read(node));
                        xContenDE.getDE().obtenerCDC();
                    } else if (node.getLocalName().equals(G_CAM_FU_FD)) {
                        qrLink(xContenDE, node);
                    }
                }
                break;
            case D_PROT_AUT:
                xContenDE.internalStore("dProtAut", XmlIn.text(value));
                break;
            case X_CONT_EV:
                xContenDE.internalStore("xContEv", TxContenEvXml.read(value));
                break;
        }
    }

    /**
     * Es {@code TxContenDE.getQrLink}: recorre los hijos de {@code gCamFuFD} y saltea los que no son elementos (§7.3.3,
     * E7-04: hasta 2.2 un espacio entre ellos daba {@code NullPointerException}).
     */
    private static void qrLink(TxContenDE xContenDE, Node gCamFuFD) {
        NodeList childNodes = gCamFuFD.getChildNodes();
        for (int i = 0; i < childNodes.getLength(); i++) {
            Node node = childNodes.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            if (node.getLocalName().equals(D_CAR_QR)) {
                xContenDE.getDE().setEnlaceQR(XmlIn.text(node));
            }
        }
    }
}
