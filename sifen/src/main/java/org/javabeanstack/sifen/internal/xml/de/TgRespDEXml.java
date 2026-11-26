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

import org.javabeanstack.sifen.core.fields.request.de.TgRespDE;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D140 {@code gRespDE}, responsable de la generación del DE (plan JBSSIF, Fase 7, §7.2.3, lote (a)). Es la
 * escritura de {@code TgRespDE.setupSOAPElements}, sin cambios.
 */
public final class TgRespDEXml {

    private static final String G_RESP_DE = "gRespDE";
    private static final String I_TIP_ID_RESP_DE = "iTipIDRespDE";
    private static final String D_D_TIP_ID_RESP_DE = "dDTipIDRespDE";
    private static final String D_NUM_ID_RESP_DE = "dNumIDRespDE";
    private static final String D_NOM_RESP_DE = "dNomRespDE";
    private static final String D_CAR_RESP_DE = "dCarRespDE";

    private TgRespDEXml() {
    }

    /**
     * Escribe {@code gRespDE} dentro de {@code gEmis}. Con el tipo de documento 9 («Otro») la descripción es el
     * texto libre del consumidor (E3-23).
     *
     * @param gRespDE el grupo.
     * @param gEmis   elemento padre (D100).
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iTipIDRespDE}, como hoy.
     */
    public static void write(TgRespDE gRespDE, SOAPElement gEmis, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gRespDE); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gEmis, G_RESP_DE);
        out.value(out.add(g, I_TIP_ID_RESP_DE), gRespDE.getiTipIDRespDE().getVal());
        // E3-23: con 9 («Otro») el texto libre del consumidor
        out.text(out.add(g, D_D_TIP_ID_RESP_DE), SifenUtil.describeWithOther(gRespDE.getiTipIDRespDE().getVal() == 9,
                gRespDE.getiTipIDRespDE().getDescripcion(), gRespDE.getdDTipIDRespDE()));
        out.text(out.add(g, D_NUM_ID_RESP_DE), gRespDE.getdNumIDRespDE());
        out.text(out.add(g, D_NOM_RESP_DE), gRespDE.getdNomRespDE());
        out.text(out.add(g, D_CAR_RESP_DE), gRespDE.getdCarRespDE());
    }
}
