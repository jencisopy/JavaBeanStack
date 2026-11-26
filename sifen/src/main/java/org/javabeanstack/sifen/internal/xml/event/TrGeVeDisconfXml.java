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

import org.javabeanstack.sifen.core.fields.request.event.TrGeVeDisconf;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de disconformidad {@code rGeVeDisconf} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Es la escritura de
 * {@code TrGeVeDisconf.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeDisconfXml {

    private static final String R_GE_VE_DISCONF = "rGeVeDisconf";
    private static final String ID = "Id";
    private static final String M_OT_EVE = "mOtEve";

    private TrGeVeDisconfXml() {
    }

    /**
     * Escribe {@code rGeVeDisconf} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeDisconf el evento.
     * @param gGroupTiEvt  elemento padre.
     * @param out          escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, como hoy.
     */
    public static void write(TrGeVeDisconf rGeVeDisconf, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeDisconf); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_DISCONF);

        out.text(out.add(g, ID), rGeVeDisconf.getId());
        out.text(out.add(g, M_OT_EVE), rGeVeDisconf.getmOtEve());
    }
}
