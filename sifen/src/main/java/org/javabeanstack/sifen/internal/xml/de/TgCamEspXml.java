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

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEsp;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamEsp}, campos complementarios de los sectores (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgCamEsp.setupSOAPElements}, sin cambios: energía ({@link TgGrupEnerXml}), seguros
 * ({@link TgGrupSegXml}), supermercados ({@link TgGrupSupXml}) y datos adicionales ({@link TgGrupAdiXml}), cada uno
 * si está cargado.
 */
public final class TgCamEspXml {

    private static final String G_CAM_ESP = "gCamEsp";
    private static final String G_GRUP_ENER = "gGrupEner";
    private static final String G_GRUP_SEG = "gGrupSeg";
    private static final String G_GRUP_SUP = "gGrupSup";
    private static final String G_GRUP_ADI = "gGrupAdi";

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

    /**
     * Lee {@code gCamEsp} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamEsp.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamEsp}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgCamEsp read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamEsp::new, TgCamEspXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamEsp}: era el cuerpo de {@code TgCamEsp.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamEsp el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgCamEsp gCamEsp, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case G_GRUP_ENER:
                gCamEsp.setgGrupEner(TgGrupEnerXml.read(value));
                break;
            case G_GRUP_SEG:
                gCamEsp.setgGrupSeg(TgGrupSegXml.read(value));
                break;
            case G_GRUP_SUP:
                gCamEsp.setgGrupSup(TgGrupSupXml.read(value));
                break;
            case G_GRUP_ADI:
                gCamEsp.setgGrupAdi(TgGrupAdiXml.read(value));
                break;
        }
    }
}
