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
import org.javabeanstack.sifen.core.fields.response.de.TrContEv;
import org.javabeanstack.sifen.internal.xml.EventsXml;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Un evento del DE consultado {@code rContEv} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. Sus dos
 * datos no tienen setter y se guardan en la base del tipo (paso (r0), I7-74): el evento, leído con
 * {@link EventsXml}, y la respuesta a su recepción, leída con {@link RespuestaRecepcionEventoXml}.
 */
public final class TrContEvXml {

    private static final String X_EVENTO = "xEvento";
    private static final String R_RES_ENVI_EVENTO_DE = "rResEnviEventoDe";
    private static final String R_RET_ENVI_EVENTO_DE = "rRetEnviEventoDe";

    private TrContEvXml() {
    }

    /**
     * Lee {@code rContEv} desde su elemento: crea el tipo con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrContEv.class)}, sin reflexión (E0-11) y
     * con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rContEv}.
     * @return el evento leído.
     * @throws SifenException lo que lanza la lectura del evento o de la respuesta, como hoy.
     */
    public static TrContEv read(Node node) throws SifenException {
        return XmlIn.read(node, TrContEv::new, TrContEvXml::readChild);
    }

    /**
     * Carga en el tipo un hijo de {@code rContEv}: era el cuerpo de {@code TrContEv.setValueFromChildNode}, con la
     * misma forma y el mismo orden. {@code xEvento} se lee con {@link EventsXml#read}. En {@code rResEnviEventoDe}
     * recorre sus hijos directamente, sin {@link XmlIn#children}, y saltea los que no son elementos (§7.3.3, E7-04:
     * hasta 2.2 un espacio o un salto de línea entre ellos daba {@code NullPointerException}). Cada
     * {@code rRetEnviEventoDe} se lee con {@link RespuestaRecepcionEventoXml#read} y queda el último. Un hijo que no
     * reconoce se ignora, como hoy.
     *
     * @param rContEv el evento que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura del evento o de la respuesta, como hoy.
     */
    public static void readChild(TrContEv rContEv, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case X_EVENTO:
                rContEv.internalStore("xEvento", EventsXml.read(value));
                break;
            case R_RES_ENVI_EVENTO_DE:
                NodeList childNodes = value.getChildNodes();
                for (int i = 0; i < childNodes.getLength(); i++) {
                    Node node = childNodes.item(i);
                    if (node.getNodeType() != Node.ELEMENT_NODE) {
                        continue;
                    }
                    if (node.getLocalName().equals(R_RET_ENVI_EVENTO_DE)) {
                        rContEv.internalStore("rResEnviEventoDe", RespuestaRecepcionEventoXml.read(node));
                    }
                }
                break;
        }
    }
}
