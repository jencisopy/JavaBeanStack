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
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E010 {@code gCamFE}, campos de la factura electrónica (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgCamFE.setupSOAPElements}, sin cambios. Las compras públicas (E020 {@code gCompPub}) se
 * escriben con {@link TgCompPubXml}, solo si el grupo está cargado y la operación es B2G (E0-14).
 */
public final class TgCamFEXml {

    private static final String G_CAM_FE = "gCamFE";
    private static final String I_IND_PRES = "iIndPres";
    private static final String D_DES_IND_PRES = "dDesIndPres";
    private static final String D_FEC_EM_NR = "dFecEmNR";
    private static final String G_COMP_PUB = "gCompPub";

    private TgCamFEXml() {
    }

    /**
     * Escribe {@code gCamFE} dentro de {@code gDtipDE}. Con el indicador de presencia 9 («Otro») la descripción es
     * el texto libre del consumidor (E3-23); la fecha de la nota de remisión, si tiene valor.
     *
     * @param gCamFE  el grupo.
     * @param gDtipDE elemento padre (E001).
     * @param iTiOpe  tipo de operación (D202); solo se lee si hay {@code gCompPub}.
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iIndPres}, o con {@code gCompPub} y sin {@code iTiOpe}, como hoy.
     */
    public static void write(TgCamFE gCamFE, SOAPElement gDtipDE, TiTiOpe iTiOpe, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamFE); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_CAM_FE);
        out.value(out.add(g, I_IND_PRES), gCamFE.getiIndPres().getVal());
        // E3-23: con 9 («Otro», E012) el texto libre del consumidor
        out.text(out.add(g, D_DES_IND_PRES), SifenUtil.describeWithOther(gCamFE.getiIndPres().getVal() == 9,
                gCamFE.getiIndPres().getDescripcion(), gCamFE.getdDesIndPres()));

        if (gCamFE.getdFecEmNR() != null)
            out.date(out.add(g, D_FEC_EM_NR), gCamFE.getdFecEmNR());

        if (gCamFE.getgCompPub() != null && iTiOpe.getVal() == 3) {
            TgCompPubXml.write(Objects.requireNonNull(gCamFE.getgCompPub()), g, out);
        }
    }

    /**
     * Lee {@code gCamFE} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamFE.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamFE}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgCamFE read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamFE::new, TgCamFEXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamFE}: era el cuerpo de {@code TgCamFE.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamFE el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgCamFE gCamFE, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_IND_PRES:
                gCamFE.setiIndPres(TiIndPres.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_DES_IND_PRES:
                gCamFE.setdDesIndPres(XmlIn.text(value));
                break;
            case D_FEC_EM_NR:
                gCamFE.setdFecEmNR(XmlIn.date(value));
                break;
            case G_COMP_PUB:
                gCamFE.setgCompPub(TgCompPubXml.read(value));
                break;
        }
    }
}
