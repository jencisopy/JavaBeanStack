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

import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.xml.event.TrGesEveXml;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * Lectura de la raíz de eventos {@code EventosDE} (plan JBSSIF, Fase 7, §7.2.4, renglón 4; ADR
 * {@code Jbs_sifen_arquitectura.md}, «I7-75 — Despacho de la base y las 76 redefiniciones»): lo que era el cuerpo de
 * {@code EventosDE.setValueFromChildNode}. Solo la lectura: la escritura y la firma de los eventos están en
 * {@code EventPipeline}, con {@code TrGesEveXml} (§7.2.6).
 *
 * <p>Hoy la lee la consulta de un DE ({@code xEvento} de {@code rContEv}), que crea el objeto: por eso
 * {@link #read} lo carga con {@link #readChild}, directo (regla 2 de I7-75).</p>
 *
 * <p>Desde el renglón 4 de §7.2.4, cuando la prueba diferencial dio cero diferencias (I7-22, D62), es la lectura de
 * la librería: la redefinición de {@code setValueFromChildNode} de {@code EventosDE} se quitó y la raíz está
 * registrada en {@link XmlReaders}.</p>
 */
public final class EventsXml {

    private static final String R_GES_EVE = "rGesEve";

    private EventsXml() {
    }

    /**
     * Lee los eventos desde su elemento: crea el objeto con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, EventosDE.class)}, sin reflexión (E0-11) y
     * con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento de los eventos ({@code xEvento} en la consulta de un DE).
     * @return los eventos leídos.
     * @throws SifenException lo que lanza la lectura de un {@code rGesEve}, como hoy.
     */
    public static EventosDE read(Node node) throws SifenException {
        return XmlIn.read(node, EventosDE::new, EventsXml::readChild);
    }

    /**
     * Carga en los eventos un hijo: era el cuerpo de {@code EventosDE.setValueFromChildNode}, con la misma forma. Cada
     * {@code rGesEve}, leído con {@link TrGesEveXml#read}, se agrega a la lista, que se crea por el setter si todavía
     * no está. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param eventos los eventos que se están leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un {@code rGesEve}, como hoy.
     */
    public static void readChild(EventosDE eventos, Node value) throws SifenException {
        if (value.getLocalName().equals(R_GES_EVE)) {
            List<TrGesEve> rGesEveList = eventos.getrGesEveList();
            if (rGesEveList == null) {
                rGesEveList = new ArrayList<>();
                eventos.setrGesEveList(rGesEveList);
            }
            rGesEveList.add(TrGesEveXml.read(value));
        }
    }
}
