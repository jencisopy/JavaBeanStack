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

import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de inutilización {@code rGeVeInu} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Es la escritura de
 * {@code TrGeVeInu.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeInuXml {

    private static final String R_GE_VE_INU = "rGeVeInu";
    private static final String D_NUM_TIM = "dNumTim";
    private static final String D_EST = "dEst";
    private static final String D_PUN_EXP = "dPunExp";
    private static final String D_NUM_IN = "dNumIn";
    private static final String D_NUM_FIN = "dNumFin";
    private static final String I_TI_DE = "iTiDE";
    private static final String M_OT_EVE = "mOtEve";

    private TrGeVeInuXml() {
    }

    /**
     * Escribe {@code rGeVeInu} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeInu    el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento o sin {@code iTiDE}, como hoy.
     */
    public static void write(TrGeVeInu rGeVeInu, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeInu); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_INU);

        out.value(out.add(g, D_NUM_TIM), rGeVeInu.getdNumTim());
        out.text(out.add(g, D_EST), rGeVeInu.getdEst());
        out.text(out.add(g, D_PUN_EXP), rGeVeInu.getdPunExp());
        out.text(out.add(g, D_NUM_IN), rGeVeInu.getdNumIn());
        out.text(out.add(g, D_NUM_FIN), rGeVeInu.getdNumFin());
        out.value(out.add(g, I_TI_DE), rGeVeInu.getiTiDE().getVal());
        out.text(out.add(g, M_OT_EVE), rGeVeInu.getmOtEve());
    }
}
