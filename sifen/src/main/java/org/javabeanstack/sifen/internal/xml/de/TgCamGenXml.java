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

import org.javabeanstack.sifen.core.fields.request.de.TgCamGen;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo G001 {@code gCamGen}, campos complementarios comerciales de uso general (plan JBSSIF, Fase 7, §7.2.3, lote
 * (d)). Es la escritura de {@code TgCamGen.setupSOAPElements}, sin cambios. La carga se escribe con
 * {@link TgCamCargXml}.
 */
public final class TgCamGenXml {

    private static final String G_CAM_GEN = "gCamGen";
    private static final String D_ORD_COMPRA = "dOrdCompra";
    private static final String D_ORD_VTA = "dOrdVta";
    private static final String D_ASIENTO = "dAsiento";

    private TgCamGenXml() {
    }

    /**
     * Escribe {@code gCamGen} dentro de {@code DE}. Los tres textos van si no son nulos; {@code gCamCarg}, solo en la
     * factura (1) y la nota de remisión (7), y si está cargado.
     *
     * @param gCamGen el grupo.
     * @param DE      elemento padre (A002).
     * @param iTiDE   tipo de documento (C002).
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo o sin {@code iTiDE}, como hoy.
     */
    public static void write(TgCamGen gCamGen, SOAPElement DE, TTiDE iTiDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamGen); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(DE, G_CAM_GEN);
        if (gCamGen.getdOrdCompra() != null)
            out.text(out.add(g, D_ORD_COMPRA), gCamGen.getdOrdCompra());

        if (gCamGen.getdOrdVta() != null)
            out.text(out.add(g, D_ORD_VTA), gCamGen.getdOrdVta());

        if (gCamGen.getdAsiento() != null)
            out.text(out.add(g, D_ASIENTO), gCamGen.getdAsiento());

        if ((iTiDE.getVal() == 1 || iTiDE.getVal() == 7) && gCamGen.getgCamCarg() != null)
            TgCamCargXml.write(gCamGen.getgCamCarg(), g, out);
    }
}
