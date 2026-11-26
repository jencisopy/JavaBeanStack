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
package org.javabeanstack.sifen.internal.xml.de;

import org.javabeanstack.sifen.core.fields.request.de.TgGrupEner;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGrupEner}, sector de energía eléctrica (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Es la escritura de
 * {@code TgGrupEner.setupSOAPElements}, sin cambios.
 */
public final class TgGrupEnerXml {

    private static final String G_GRUP_ENER = "gGrupEner";
    private static final String D_NRO_MED = "dNroMed";
    private static final String D_ACTIV = "dActiv";
    private static final String D_CATEG = "dCateg";
    private static final String D_LEC_ANT = "dLecAnt";
    private static final String D_LEC_ACT = "dLecAct";
    private static final String D_CON_KWH = "dConKwh";

    private TgGrupEnerXml() {
    }

    /**
     * Escribe {@code gGrupEner} dentro de {@code gCamEsp}. Cada dato va si no es nulo; la actividad, si no es 0.
     *
     * @param gGrupEner el grupo.
     * @param gCamEsp   elemento padre.
     * @param out       escritor.
     * @throws SOAPException si SAAJ no puede crear un elemento.
     */
    public static void write(TgGrupEner gGrupEner, SOAPElement gCamEsp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGrupEner); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamEsp, G_GRUP_ENER);
        if (gGrupEner.getdNroMed() != null)
            out.text(out.add(g, D_NRO_MED), gGrupEner.getdNroMed());

        if (gGrupEner.getdActiv() != 0)
            out.value(out.add(g, D_ACTIV), gGrupEner.getdActiv());

        if (gGrupEner.getdCateg() != null)
            out.text(out.add(g, D_CATEG), gGrupEner.getdCateg());

        if (gGrupEner.getdLecAnt() != null)
            out.value(out.add(g, D_LEC_ANT), gGrupEner.getdLecAnt());

        if (gGrupEner.getdLecAct() != null)
            out.value(out.add(g, D_LEC_ACT), gGrupEner.getdLecAct());

        if (gGrupEner.getdConKwh() != null)
            out.value(out.add(g, D_CON_KWH), gGrupEner.getdConKwh());
    }
}
