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

import org.javabeanstack.sifen.core.fields.request.event.TgGroupTiEvt;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGroupTiEvt}, el tipo de evento (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Es la escritura de
 * {@code TgGroupTiEvt.setupSOAPElements}, sin cambios.
 *
 * <p>Escribe un solo evento: el primero cargado, en el orden de hoy (cancelación, inutilización, notificación de
 * recepción, conformidad, disconformidad, desconocimiento, actualización de datos del transporte y nominación). Los
 * otros siete grupos del modelo no se escriben: hoy solo se leen.</p>
 */
public final class TgGroupTiEvtXml {

    private static final String G_GROUP_TI_EVT = "gGroupTiEvt";

    private TgGroupTiEvtXml() {
    }

    /**
     * Escribe {@code gGroupTiEvt} dentro de {@code rEve}, con el evento cargado; sin ninguno, el grupo queda vacío,
     * como hoy.
     *
     * @param gGroupTiEvt el grupo.
     * @param rEve        elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, o con los datos que hacen lanzar al evento, como hoy.
     */
    public static void write(TgGroupTiEvt gGroupTiEvt, SOAPElement rEve, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGroupTiEvt); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(rEve, G_GROUP_TI_EVT);

        if (gGroupTiEvt.getrGeVeCan() != null) {
            TrGeVeCanXml.write(gGroupTiEvt.getrGeVeCan(), g, out);

        } else if (gGroupTiEvt.getrGeVeInu() != null) {
            TrGeVeInuXml.write(gGroupTiEvt.getrGeVeInu(), g, out);

        } else if (gGroupTiEvt.getrGeVeNotRec() != null) {
            TrGeVeNotRecXml.write(gGroupTiEvt.getrGeVeNotRec(), g, out);

        } else if (gGroupTiEvt.getrGeVeConf() != null) {
            TrGeVeConfXml.write(gGroupTiEvt.getrGeVeConf(), g, out);

        } else if (gGroupTiEvt.getrGeVeDisconf() != null) {
            TrGeVeDisconfXml.write(gGroupTiEvt.getrGeVeDisconf(), g, out);

        } else if (gGroupTiEvt.getrGeVeDescon() != null) {
            TrGeVeDesconXml.write(gGroupTiEvt.getrGeVeDescon(), g, out);

        } else if (gGroupTiEvt.getrGeVeTr() != null) {
            TrGeVeTrXml.write(gGroupTiEvt.getrGeVeTr(), g, out);

        } else if (gGroupTiEvt.getrGeVeNom() != null) {
            TrGeVeNomXml.write(gGroupTiEvt.getrGeVeNom(), g, out);
        }
    }
}
