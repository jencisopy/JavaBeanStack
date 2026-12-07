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

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNotRec;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de notificación de recepción {@code rGeVeNotRec} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TrGeVeNotRec.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeNotRecXml {

    private static final String R_GE_VE_NOT_REC = "rGeVeNotRec";
    private static final String ID = "Id";
    private static final String D_FEC_EMI = "dFecEmi";
    private static final String D_FEC_RECEP = "dFecRecep";
    private static final String I_TIP_REC = "iTipRec";
    private static final String D_NOM_REC = "dNomRec";
    private static final String D_RUC_REC = "dRucRec";
    private static final String D_DV_REC = "dDVRec";
    private static final String D_TIP_ID_REC = "dTipIDRec";
    private static final String D_NUM_ID = "dNumID";
    private static final String D_TOTAL_GS = "dTotalGs";

    private TrGeVeNotRecXml() {
    }

    /**
     * Escribe {@code rGeVeNotRec} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeNotRec el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, sin las fechas, sin {@code iTipRec} o, si no es contribuyente, sin {@code dTipIDRec}, como hoy.
     */
    public static void write(TrGeVeNotRec rGeVeNotRec, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeNotRec); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_NOT_REC);

        out.text(out.add(g, ID), rGeVeNotRec.getId());
        out.dateTime(out.add(g, D_FEC_EMI), rGeVeNotRec.getdFecEmi());
        out.dateTime(out.add(g, D_FEC_RECEP), rGeVeNotRec.getdFecRecep());
        out.value(out.add(g, I_TIP_REC), rGeVeNotRec.getiTipRec().getVal());
        out.text(out.add(g, D_NOM_REC), rGeVeNotRec.getdNomRec());

        if (rGeVeNotRec.getiTipRec().getVal() == 1) {
            out.text(out.add(g, D_RUC_REC), rGeVeNotRec.getdRucRec());
            out.text(out.add(g, D_DV_REC), rGeVeNotRec.getdDVRec());
        } else {
            out.value(out.add(g, D_TIP_ID_REC), rGeVeNotRec.getdTipIDRec().getVal());
            out.text(out.add(g, D_NUM_ID), rGeVeNotRec.getdNumID());
        }

        out.required(g, D_TOTAL_GS, rGeVeNotRec.getdTotalGs(), "JBS-EVENTO-19", "rEve.gGroupTiEvt.rGeVeNotRec.dTotalGs"); // E3-03 (§7.8)
    }

    /**
     * Lee {@code rGeVeNotRec} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeNotRec.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeVeNotRec}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeNotRec read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeNotRec::new, TrGeVeNotRecXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeVeNotRec}: era el cuerpo de {@code TrGeVeNotRec.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeVeNotRec el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeNotRec rGeVeNotRec, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rGeVeNotRec.setId(XmlIn.text(value));
                break;
            case D_FEC_EMI:
                rGeVeNotRec.setdFecEmi(XmlIn.dateTime(value));
                break;
            case D_FEC_RECEP:
                rGeVeNotRec.setdFecRecep(XmlIn.dateTime(value));
                break;
            case I_TIP_REC:
                rGeVeNotRec.setiTipRec(TiNatRec.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NOM_REC:
                rGeVeNotRec.setdNomRec(XmlIn.text(value));
                break;
            case D_RUC_REC:
                rGeVeNotRec.setdRucRec(XmlIn.text(value));
                break;
            case D_DV_REC:
                rGeVeNotRec.setdDVRec(XmlIn.text(value));
                break;
            case D_TIP_ID_REC:
                rGeVeNotRec.setdTipIDRec(TiTipDocRec.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NUM_ID:
                rGeVeNotRec.setdNumID(XmlIn.text(value));
                break;
            case D_TOTAL_GS:
                rGeVeNotRec.setdTotalGs(new BigDecimal(XmlIn.text(value)));
                break;
        }
    }
}
