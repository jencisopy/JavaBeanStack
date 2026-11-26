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

import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamCond}, condición de la operación (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Es la escritura de
 * {@code TgCamCond.setupSOAPElements}, sin cambios. Los pagos al contado se escriben con {@link TgPaConEIniXml} y
 * el crédito con {@link TgPagCredXml}.
 */
public final class TgCamCondXml {

    private static final String G_CAM_COND = "gCamCond";
    private static final String I_COND_OPE = "iCondOpe";
    private static final String D_D_COND_OPE = "dDCondOpe";

    private TgCamCondXml() {
    }

    /**
     * Escribe {@code gCamCond} dentro de {@code gDtipDE}. Los pagos de la lista van con la condición contado, con una
     * entrega inicial o si la lista está cargada; el crédito, solo con la condición crédito.
     *
     * @param gCamCond el grupo.
     * @param gDtipDE  elemento padre (E001).
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iCondOpe}; sin {@code gPagCred} fuera del contado; con la condición
     *                              contado o una entrega inicial y sin la lista de pagos; con un pago nulo; o con la
     *                              condición crédito y sin {@code gPagCred}, como hoy.
     */
    public static void write(TgCamCond gCamCond, SOAPElement gDtipDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamCond); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_CAM_COND);
        out.value(out.add(g, I_COND_OPE), gCamCond.getiCondOpe().getVal());
        out.text(out.add(g, D_D_COND_OPE), gCamCond.getiCondOpe().getDescripcion());

        if (gCamCond.getiCondOpe().getVal() == 1 || gCamCond.getgPagCred().getdMonEnt() != null
                || gCamCond.getgPaConEIniList() != null) {
            for (TgPaConEIni gPaConEIni : Objects.requireNonNull(gCamCond.getgPaConEIniList())) {
                TgPaConEIniXml.write(gPaConEIni, g, out);
            }
        }

        if (gCamCond.getiCondOpe().getVal() == 2)
            TgPagCredXml.write(gCamCond.getgPagCred(), g, out);
    }
}
