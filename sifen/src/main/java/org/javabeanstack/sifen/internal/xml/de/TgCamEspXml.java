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

import org.javabeanstack.sifen.core.fields.request.de.TgCamEsp;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamEsp}, campos complementarios de los sectores (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Es la
 * escritura de {@code TgCamEsp.setupSOAPElements}, sin cambios: energía ({@link TgGrupEnerXml}), seguros
 * ({@link TgGrupSegXml}), supermercados ({@link TgGrupSupXml}) y datos adicionales ({@link TgGrupAdiXml}), cada uno
 * si está cargado.
 */
public final class TgCamEspXml {

    private static final String G_CAM_ESP = "gCamEsp";

    private TgCamEspXml() {
    }

    /**
     * Escribe {@code gCamEsp} dentro de {@code gDtipDE}, con los grupos de sector que estén cargados.
     *
     * @param gCamEsp el grupo.
     * @param gDtipDE elemento padre (E001).
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException con un dato que falta en un grupo de sector, como hoy.
     */
    public static void write(TgCamEsp gCamEsp, SOAPElement gDtipDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamEsp); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_CAM_ESP);
        if (gCamEsp.getgGrupEner() != null)
            TgGrupEnerXml.write(gCamEsp.getgGrupEner(), g, out);

        if (gCamEsp.getgGrupSeg() != null)
            TgGrupSegXml.write(gCamEsp.getgGrupSeg(), g, out);

        if (gCamEsp.getgGrupSup() != null)
            TgGrupSupXml.write(gCamEsp.getgGrupSup(), g, out);

        if (gCamEsp.getgGrupAdi() != null)
            TgGrupAdiXml.write(gCamEsp.getgGrupAdi(), g, out);
    }
}
