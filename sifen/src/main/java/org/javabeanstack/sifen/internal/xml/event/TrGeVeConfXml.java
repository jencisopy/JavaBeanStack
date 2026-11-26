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

import org.javabeanstack.sifen.core.fields.request.event.TrGeVeConf;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de conformidad {@code rGeVeConf} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Es la escritura de
 * {@code TrGeVeConf.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeConfXml {

    private static final String R_GE_VE_CONF = "rGeVeConf";
    private static final String ID = "Id";
    private static final String I_TIP_CONF = "iTipConf";
    private static final String D_FEC_RECEP = "dFecRecep";

    private TrGeVeConfXml() {
    }

    /**
     * Escribe {@code rGeVeConf} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeConf   el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, sin {@code iTipConf}, o sin {@code dFecRecep} con la conformidad parcial (2), como hoy.
     */
    public static void write(TrGeVeConf rGeVeConf, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeConf); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_CONF);

        out.text(out.add(g, ID), rGeVeConf.getId());
        out.value(out.add(g, I_TIP_CONF), rGeVeConf.getiTipConf().getVal());

        if (rGeVeConf.getdFecRecep() != null || rGeVeConf.getiTipConf().getVal() == 2)
            out.dateTime(out.add(g, D_FEC_RECEP), rGeVeConf.getdFecRecep());
    }
}
