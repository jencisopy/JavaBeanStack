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
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamNRE}, campos de la nota de remisión (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgCamNRE.setupSOAPElements}, sin cambios.
 */
public final class TgCamNREXml {

    private static final String G_CAM_NRE = "gCamNRE";
    private static final String I_MOT_EMI_NR = "iMotEmiNR";
    private static final String D_DES_MOT_EMI_NR = "dDesMotEmiNR";
    private static final String I_RESP_EMI_NR = "iRespEmiNR";
    private static final String D_DES_RESP_EMI_NR = "dDesRespEmiNR";
    private static final String D_KM_R = "dKmR";
    private static final String D_FEC_EM = "dFecEm";

    private TgCamNREXml() {
    }

    /**
     * Escribe {@code gCamNRE} dentro de {@code gDtipDE}. Con el motivo 99 («Otro») la descripción es el texto libre
     * del consumidor (I3-17); los kilómetros, si no son 0, y la fecha futura de emisión, si tiene valor.
     *
     * @param gCamNRE el grupo.
     * @param gDtipDE elemento padre (E001).
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iMotEmiNR} o sin {@code iRespEmiNR}, como hoy.
     */
    public static void write(TgCamNRE gCamNRE, SOAPElement gDtipDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamNRE); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_CAM_NRE);
        out.value(out.add(g, I_MOT_EMI_NR), gCamNRE.getiMotEmiNR().getVal());
        // I3-17: con 99 («Otro») va el texto libre; la línea base escribía siempre «Otro» (4 caracteres < 5)
        out.text(out.add(g, D_DES_MOT_EMI_NR), SifenUtil.describeWithOther(gCamNRE.getiMotEmiNR().getVal() == 99,
                gCamNRE.getiMotEmiNR().getDescripcion(), gCamNRE.getdDesMotEmiNR()));
        out.value(out.add(g, I_RESP_EMI_NR), gCamNRE.getiRespEmiNR().getVal());
        out.text(out.add(g, D_DES_RESP_EMI_NR), gCamNRE.getiRespEmiNR().getDescripcion());

        if (gCamNRE.getdKmR() != 0)
            out.value(out.add(g, D_KM_R), gCamNRE.getdKmR());

        if (gCamNRE.getdFecEm() != null)
            out.date(out.add(g, D_FEC_EM), gCamNRE.getdFecEm());
    }

    /**
     * Lee {@code gCamNRE} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamNRE.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamNRE}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamNRE read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamNRE::new, TgCamNREXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamNRE}: era el cuerpo de {@code TgCamNRE.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamNRE el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamNRE gCamNRE, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_MOT_EMI_NR:
                gCamNRE.setiMotEmiNR(TiMotivTras.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_DES_MOT_EMI_NR:
                gCamNRE.setdDesMotEmiNR(XmlIn.text(value));
                break;
            case I_RESP_EMI_NR:
                gCamNRE.setiRespEmiNR(TiRespEmiNR.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_KM_R:
                gCamNRE.setdKmR(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_FEC_EM:
                gCamNRE.setdFecEm(XmlIn.date(value));
                break;
        }
    }
}
