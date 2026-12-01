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
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeCan;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de cancelación {@code rGeVeCan} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TrGeVeCan.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeCanXml {

    private static final String R_GE_VE_CAN = "rGeVeCan";
    private static final String ID = "Id";
    private static final String M_OT_EVE = "mOtEve";

    private TrGeVeCanXml() {
    }

    /**
     * Escribe {@code rGeVeCan} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeCan    el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, como hoy.
     */
    public static void write(TrGeVeCan rGeVeCan, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeCan); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_CAN);

        out.text(out.add(g, ID), rGeVeCan.getId());
        out.text(out.add(g, M_OT_EVE), rGeVeCan.getmOtEve());
    }

    /**
     * Lee {@code rGeVeCan} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeCan.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeVeCan}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeCan read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeCan::new, TrGeVeCanXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeVeCan}: era el cuerpo de {@code TrGeVeCan.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeVeCan el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeCan rGeVeCan, Node value) throws SifenException {
        if (value.getLocalName().equals(ID)) {
            rGeVeCan.setId(XmlIn.text(value));
        } else if (value.getLocalName().equals(M_OT_EVE)) {
            rGeVeCan.setmOtEve(XmlIn.text(value));
        }
    }
}
