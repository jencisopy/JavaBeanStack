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

import org.javabeanstack.sifen.core.fields.request.de.TgCamCarg;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo G050 {@code gCamCarg}, datos de la carga (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Es la escritura de
 * {@code TgCamCarg.setupSOAPElements}, sin cambios.
 */
public final class TgCamCargXml {

    private static final String G_CAM_CARG = "gCamCarg";
    private static final String C_UNI_MED_TOT_VOL = "cUniMedTotVol";
    private static final String D_DES_UNI_MED_TOT_VOL = "dDesUniMedTotVol";
    private static final String D_TOT_VOL_MERC = "dTotVolMerc";
    private static final String C_UNI_MED_TOT_PES = "cUniMedTotPes";
    private static final String D_DES_UNI_MED_TOT_PES = "dDesUniMedTotPes";
    private static final String D_TOT_PES_MERC = "dTotPesMerc";
    private static final String I_CAR_CARGA = "iCarCarga";
    private static final String D_DES_CAR_CARGA = "dDesCarCarga";

    private TgCamCargXml() {
    }

    /**
     * Escribe {@code gCamCarg} dentro de {@code gCamGen}. Cada dato va si no es nulo; con la característica de la
     * carga 3 («Otro»), su descripción es el texto libre cargado (E3-23).
     *
     * @param gCamCarg el grupo.
     * @param gCamGen  elemento padre (G001).
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, como hoy.
     */
    public static void write(TgCamCarg gCamCarg, SOAPElement gCamGen, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamCarg); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamGen, G_CAM_CARG);
        if (gCamCarg.getcUniMedTotVol() != null) {
            out.value(out.add(g, C_UNI_MED_TOT_VOL), gCamCarg.getcUniMedTotVol().getVal());
            out.text(out.add(g, D_DES_UNI_MED_TOT_VOL), gCamCarg.getcUniMedTotVol().getAbreviatura());
        }
        if (gCamCarg.getdTotVolMerc() != null)
            out.value(out.add(g, D_TOT_VOL_MERC), gCamCarg.getdTotVolMerc());

        if (gCamCarg.getcUniMedTotPes() != null) {
            out.value(out.add(g, C_UNI_MED_TOT_PES), gCamCarg.getcUniMedTotPes().getVal());
            out.text(out.add(g, D_DES_UNI_MED_TOT_PES), gCamCarg.getcUniMedTotPes().getAbreviatura());
        }
        if (gCamCarg.getdTotPesMerc() != null)
            out.value(out.add(g, D_TOT_PES_MERC), gCamCarg.getdTotPesMerc());

        if (gCamCarg.getiCarCarga() != null) {
            out.value(out.add(g, I_CAR_CARGA), gCamCarg.getiCarCarga().getVal());
            // E3-23: con 3 («Otro») el texto libre del consumidor
            out.text(out.add(g, D_DES_CAR_CARGA), SifenUtil.describeWithOther(gCamCarg.getiCarCarga().getVal() == 3,
                    gCamCarg.getiCarCarga().getDescripcion(), gCamCarg.getdDesCarCarga()));
        }
    }
}
