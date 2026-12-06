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
package org.javabeanstack.sifen.internal.xml.event;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento {@code rGesEve} con su {@code rEve} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TrGesEve.setupSOAPElements}, sin cambios, salvo la firma: la clase no firma.
 *
 * <p><b>La firma está en {@code EventPipeline}</b>, que firma cada {@code rGesEve} después de escribirlo y antes de
 * escribir el siguiente. Las clases {@code Xml} no leen configuración ni usan la firma (R3 de
 * {@code LayerRulesTest}; ADR, «Precisiones a la regla de dependencias», punto 1). Por eso {@link #write} devuelve
 * el elemento {@code rGesEve} escrito, para que {@code EventPipeline} lo firme en el árbol, con el {@code Id} del
 * evento.</p>
 *
 * <p>El atributo {@code Id} de {@code rEve} se marca como identificador con {@link XmlOut#idAttribute}: es lo que
 * deja a la firma resolver la referencia {@code #Id}.</p>
 */
public final class TrGesEveXml {

    private static final String R_GES_EVE = "rGesEve";
    private static final String R_EVE = "rEve";
    private static final String D_FEC_FIRMA = "dFecFirma";
    private static final String D_VER_FOR = "dVerFor";
    private static final String G_GROUP_TI_EVT = "gGroupTiEvt";

    /** Atributo {@code Id} de {@code rEve}, la referencia de la firma. */
    private static final String ID_ATTRIBUTE = "Id";

    private TrGesEveXml() {
    }

    /**
     * Escribe {@code rGesEve} dentro de {@code gGroupGesEve}, sin firmar.
     *
     * @param rGesEve      el evento.
     * @param gGroupGesEve elemento padre.
     * @param out          escritor.
     * @return el elemento {@code rGesEve} escrito, el que se firma.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, sin {@code dFecFirma} o sin {@code gGroupTiEvt}, como hoy.
     */
    public static SOAPElement write(TrGesEve rGesEve, SOAPElement gGroupGesEve, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGesEve); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupGesEve, R_GES_EVE);

        SOAPElement rEve = out.add(g, R_EVE);
        out.idAttribute(rEve, ID_ATTRIBUTE, rGesEve.getId());

        out.dateTime(out.add(rEve, D_FEC_FIRMA), rGesEve.getdFecFirma());
        out.text(out.add(rEve, D_VER_FOR), Constants.SIFEN_CURRENT_VERSION);
        TgGroupTiEvtXml.write(rGesEve.getgGroupTiEvt(), rEve, out);
        return g;
    }

    /**
     * Lee {@code rGesEve} desde su elemento (plan JBSSIF, Fase 7, §7.2.4, renglón 3): crea el evento con su
     * constructor y le carga cada hijo con {@link #readChild}. Era
     * {@code SifenObjectFactory.getFromNode(node, TrGesEve.class)}, sin reflexión (E0-11) y con la misma ruta en el
     * error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGesEve}.
     * @return el evento leído.
     * @throws SifenException lo que lanza la lectura de {@code gGroupTiEvt}, como hoy.
     */
    public static TrGesEve read(Node node) throws SifenException {
        return XmlIn.read(node, TrGesEve::new, TrGesEveXml::readChild);
    }

    /**
     * Carga en el evento un hijo de {@code rGesEve}: era el cuerpo de {@code TrGesEve.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Solo reconoce {@code rEve}: toma su atributo {@code Id} y recorre sus hijos
     * directamente, sin {@link XmlIn#children}, como hoy, pero salteando los que no son elementos, como {@link
     * XmlIn#children} (§7.3.3, E7-03: hasta 2.2 el espacio entre dos hijos daba {@code NullPointerException}). Una
     * fecha que no se puede convertir sale con la ruta
     * {@code rGesEve.rEve} y un dato de {@code gGroupTiEvt}, con {@code rGesEve.gGroupTiEvt.<dato>}. Carga los datos
     * por los setters públicos del evento y lee {@code gGroupTiEvt} con {@link TgGroupTiEvtXml#read}. Un hijo que no
     * reconoce se ignora, como hoy.
     *
     * @param rGesEve el evento que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de {@code gGroupTiEvt}, como hoy.
     */
    public static void readChild(TrGesEve rGesEve, Node value) throws SifenException {
        if (value.getLocalName().equals(R_EVE)) {
            Element rEve = (Element) value;
            rGesEve.setId(rEve.getAttribute(ID_ATTRIBUTE));

            NodeList childNodes = value.getChildNodes();
            for (int i = 0; i < childNodes.getLength(); i++) {
                Node node = childNodes.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                if (node.getLocalName().equals(D_FEC_FIRMA)) {
                    rGesEve.setdFecFirma(XmlIn.dateTime(node));
                } else if (node.getLocalName().equals(G_GROUP_TI_EVT)) {
                    rGesEve.setgGroupTiEvt(TgGroupTiEvtXml.read(node));
                }
            }
        }
    }
}
