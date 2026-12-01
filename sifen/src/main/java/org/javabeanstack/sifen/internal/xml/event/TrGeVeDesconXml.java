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
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeDescon;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de desconocimiento {@code rGeVeDescon} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TrGeVeDescon.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeDesconXml {

    private static final String R_GE_VE_DESCON = "rGeVeDescon";
    private static final String ID = "Id";
    private static final String D_FEC_EMI = "dFecEmi";
    private static final String D_FEC_RECEP = "dFecRecep";
    private static final String I_TIP_REC = "iTipRec";
    private static final String D_NOM_REC = "dNomRec";
    private static final String D_RUC_REC = "dRucRec";
    private static final String D_DV_REC = "dDVRec";
    private static final String D_TIP_ID_REC = "dTipIDRec";
    private static final String D_NUM_ID = "dNumID";
    private static final String M_OT_EVE = "mOtEve";

    private TrGeVeDesconXml() {
    }

    /**
     * Escribe {@code rGeVeDescon} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeDescon el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, sin las fechas, sin {@code iTipRec} o, si no es contribuyente, sin {@code dTipIDRec}, como hoy.
     */
    public static void write(TrGeVeDescon rGeVeDescon, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeDescon); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_DESCON);

        out.text(out.add(g, ID), rGeVeDescon.getId());
        out.dateTime(out.add(g, D_FEC_EMI), rGeVeDescon.getdFecEmi());
        out.dateTime(out.add(g, D_FEC_RECEP), rGeVeDescon.getdFecRecep());
        out.value(out.add(g, I_TIP_REC), rGeVeDescon.getiTipRec().getVal());
        out.text(out.add(g, D_NOM_REC), rGeVeDescon.getdNomRec());

        if (rGeVeDescon.getiTipRec().getVal() == 1) {
            out.text(out.add(g, D_RUC_REC), rGeVeDescon.getdRucRec());
            out.text(out.add(g, D_DV_REC), rGeVeDescon.getdDVRec());
        } else {
            out.value(out.add(g, D_TIP_ID_REC), rGeVeDescon.getdTipIDRec().getVal());
            out.text(out.add(g, D_NUM_ID), rGeVeDescon.getdNumID());
        }

        out.text(out.add(g, M_OT_EVE), rGeVeDescon.getmOtEve());
    }

    /**
     * Lee {@code rGeVeDescon} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeDescon.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeVeDescon}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeDescon read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeDescon::new, TrGeVeDesconXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeVeDescon}: era el cuerpo de {@code TrGeVeDescon.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeVeDescon el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeDescon rGeVeDescon, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rGeVeDescon.setId(XmlIn.text(value));
                break;
            case D_FEC_EMI:
                rGeVeDescon.setdFecEmi(XmlIn.dateTime(value));
                break;
            case D_FEC_RECEP:
                rGeVeDescon.setdFecRecep(XmlIn.dateTime(value));
                break;
            case I_TIP_REC:
                rGeVeDescon.setiTipRec(TiNatRec.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NOM_REC:
                rGeVeDescon.setdNomRec(XmlIn.text(value));
                break;
            case D_RUC_REC:
                rGeVeDescon.setdRucRec(XmlIn.text(value));
                break;
            case D_DV_REC:
                rGeVeDescon.setdDVRec(XmlIn.text(value));
                break;
            case D_TIP_ID_REC:
                rGeVeDescon.setdTipIDRec(TiTipDocRec.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NUM_ID:
                rGeVeDescon.setdNumID(XmlIn.text(value));
                break;
            case M_OT_EVE:
                rGeVeDescon.setmOtEve(XmlIn.text(value));
                break;
        }
    }
}
