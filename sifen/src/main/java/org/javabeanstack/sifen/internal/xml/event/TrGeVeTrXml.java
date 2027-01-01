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
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeTr;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TdMotEv;
import org.javabeanstack.sifen.core.types.TdTipIdenVeh;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de actualización de datos del transporte {@code rGeVeTr} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TrGeVeTr.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeTrXml {

    private static final String R_GE_VE_TR = "rGeVeTr";
    private static final String ID = "Id";
    private static final String D_MOT_EV = "dMotEv";
    private static final String C_DEP_ENT = "cDepEnt";
    private static final String D_DES_DEP_ENT = "dDesDepEnt";
    private static final String C_DIS_ENT = "cDisEnt";
    private static final String D_DES_DIS_ENT = "dDesDisEnt";
    private static final String C_CIU_ENT = "cCiuEnt";
    private static final String D_DES_CIU_ENT = "dDesCiuEnt";
    private static final String D_DIR_ENT = "dDirEnt";
    private static final String D_NUM_CAS = "dNumCas";
    private static final String D_COMP_DIR1 = "dCompDir1";
    private static final String D_NOM_CHOF = "dNomChof";
    private static final String D_NUM_ID_CHOF = "dNumIDChof";
    private static final String I_NAT_TRANS = "iNatTrans";
    private static final String D_RUC_TRANS = "dRucTrans";
    private static final String D_DV_TRANS = "dDVTrans";
    private static final String D_NOM_TRANS = "dNomTrans";
    private static final String I_TIP_ID_TRANS = "iTipIDTrans";
    private static final String D_D_TIP_ID_TRANS = "dDTipIDTrans";
    private static final String D_NUM_ID_TRANS = "dNumIDTrans";
    private static final String I_TIP_TRANS = "iTipTrans";
    private static final String D_DES_TIP_TRANS = "dDesTipTrans";
    private static final String I_MOD_TRANS = "iModTrans";
    private static final String D_DES_MOD_TRANS = "dDesModTrans";
    private static final String D_TI_VEH_TRAS = "dTiVehTras";
    private static final String D_MAR_VEH = "dMarVeh";
    private static final String D_TIP_IDEN_VEH = "dTipIdenVeh";
    private static final String D_NRO_ID_VEH = "dNroIDVeh";
    private static final String D_NRO_MAT_VEH = "dNroMatVeh";

    private TrGeVeTrXml() {
    }

    /**
     * Escribe {@code rGeVeTr} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeTr     el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, sin {@code dMotEv}, o sin el dato que el motivo exige, como hoy.
     */
    public static void write(TrGeVeTr rGeVeTr, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeTr); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_TR);

        out.text(out.add(g, ID), rGeVeTr.getId());
        out.value(out.add(g, D_MOT_EV), rGeVeTr.getdMotEv().getVal());

        if (rGeVeTr.getcDepEnt() != null || rGeVeTr.getdMotEv().getVal() == 1) {
            out.value(out.add(g, C_DEP_ENT), rGeVeTr.getcDepEnt().getVal());
            out.text(out.add(g, D_DES_DEP_ENT), rGeVeTr.getcDepEnt().getDescripcion());
        }

        if ((rGeVeTr.getcDisEnt() != 0 && rGeVeTr.getdDesDisEnt() != null) || rGeVeTr.getdMotEv().getVal() == 1) {
            out.value(out.add(g, C_DIS_ENT), rGeVeTr.getcDisEnt());
            out.text(out.add(g, D_DES_DIS_ENT), rGeVeTr.getdDesDisEnt());
        }

        if ((rGeVeTr.getcCiuEnt() != 0 && rGeVeTr.getdDesCiuEnt() != null) || rGeVeTr.getdMotEv().getVal() == 1) {
            // E3-04 (§7.8): con cambio del local de entrega la ciudad es obligatoria (GET008); sin cargar valía 0
            out.requiredNonZero(g, C_CIU_ENT, rGeVeTr.getcCiuEnt(), "GET008", "rEve.gGroupTiEvt.rGeVeTr.cCiuEnt");
            out.text(out.add(g, D_DES_CIU_ENT), rGeVeTr.getdDesCiuEnt());
        }

        if (rGeVeTr.getdDirEnt() != null || rGeVeTr.getdMotEv().getVal() == 1) {
            out.text(out.add(g, D_DIR_ENT), rGeVeTr.getdDirEnt());
            out.value(out.add(g, D_NUM_CAS), rGeVeTr.getdNumCas());
        }

        if (rGeVeTr.getdCompDir1() != null)
            out.text(out.add(g, D_COMP_DIR1), rGeVeTr.getdCompDir1());

        if ((rGeVeTr.getdNomChof() != null && rGeVeTr.getdNumIDChof() != null) || rGeVeTr.getdMotEv().getVal() == 2) {
            out.text(out.add(g, D_NOM_CHOF), rGeVeTr.getdNomChof());
            out.text(out.add(g, D_NUM_ID_CHOF), rGeVeTr.getdNumIDChof());
        }

        if (rGeVeTr.getiNatTrans() != null || rGeVeTr.getdMotEv().getVal() == 3) {
            out.value(out.add(g, I_NAT_TRANS), rGeVeTr.getiNatTrans().getVal());
            if (rGeVeTr.getiNatTrans().getVal() == 1) {
                // Solo el contribuyente lleva RUC y dígito (GET016c, 4317): vacíos no cumplen el esquema (SIFEVT E6-01)
                out.text(out.add(g, D_RUC_TRANS), rGeVeTr.getdRucTrans());
                out.text(out.add(g, D_DV_TRANS), rGeVeTr.getdDVTrans());
            }
        }

        if (rGeVeTr.getdNomTrans() != null || rGeVeTr.getdMotEv().getVal() == 3)
            out.text(out.add(g, D_NOM_TRANS), rGeVeTr.getdNomTrans());

        if (rGeVeTr.getiNatTrans() != null && rGeVeTr.getiNatTrans().getVal() == 2) {
            out.value(out.add(g, I_TIP_ID_TRANS), rGeVeTr.getiTipIDTrans().getVal());
            out.text(out.add(g, D_D_TIP_ID_TRANS), rGeVeTr.getiTipIDTrans().getDescripcion());
            out.text(out.add(g, D_NUM_ID_TRANS), rGeVeTr.getdNumIDTrans());
        }

        if (rGeVeTr.getiTipTrans() != null || rGeVeTr.getdMotEv().getVal() == 4) {
            out.value(out.add(g, I_TIP_TRANS), rGeVeTr.getiTipTrans().getVal());
            out.text(out.add(g, D_DES_TIP_TRANS), rGeVeTr.getiTipTrans().getDescripcion());
        }

        if (rGeVeTr.getiModTrans() != null || rGeVeTr.getdMotEv().getVal() == 4) {
            out.value(out.add(g, I_MOD_TRANS), rGeVeTr.getiModTrans().getVal());
            out.text(out.add(g, D_DES_MOD_TRANS), rGeVeTr.getiModTrans().getDescripcion());
        }

        if (rGeVeTr.getdTiVehTras() != null || rGeVeTr.getdMotEv().getVal() == 4)
            out.text(out.add(g, D_TI_VEH_TRAS), rGeVeTr.getdTiVehTras());

        if (rGeVeTr.getdMarVeh() != null || rGeVeTr.getdMotEv().getVal() == 4)
            out.text(out.add(g, D_MAR_VEH), rGeVeTr.getdMarVeh());

        if (rGeVeTr.getdTipIdenVeh() != null || rGeVeTr.getdMotEv().getVal() == 4) {
            out.value(out.add(g, D_TIP_IDEN_VEH), rGeVeTr.getdTipIdenVeh().getVal());

            if (rGeVeTr.getdTipIdenVeh().getVal() == 1) {
                out.text(out.add(g, D_NRO_ID_VEH), rGeVeTr.getdNroIDVeh());
            } else {
                out.text(out.add(g, D_NRO_MAT_VEH), rGeVeTr.getdNroMatVeh());
            }
        }
    }

    /**
     * Lee {@code rGeVeTr} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeTr.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeVeTr}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeTr read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeTr::new, TrGeVeTrXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeVeTr}: era el cuerpo de {@code TrGeVeTr.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeVeTr el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeTr rGeVeTr, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rGeVeTr.setId(XmlIn.text(value));
                break;
            case D_MOT_EV:
                rGeVeTr.setdMotEv(TdMotEv.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_DEP_ENT:
                rGeVeTr.setcDepEnt(TDepartamento.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_DIS_ENT:
                rGeVeTr.setcDisEnt(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_DIS_ENT:
                rGeVeTr.setdDesDisEnt(XmlIn.text(value));
                break;
            case C_CIU_ENT:
                rGeVeTr.setcCiuEnt(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_CIU_ENT:
                rGeVeTr.setdDesCiuEnt(XmlIn.text(value));
                break;
            case D_DIR_ENT:
                rGeVeTr.setdDirEnt(XmlIn.text(value));
                break;
            case D_NUM_CAS:
                rGeVeTr.setdNumCas(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_COMP_DIR1:
                rGeVeTr.setdCompDir1(XmlIn.text(value));
                break;
            case D_NOM_CHOF:
                rGeVeTr.setdNomChof(XmlIn.text(value));
                break;
            case D_NUM_ID_CHOF:
                rGeVeTr.setdNumIDChof(XmlIn.text(value));
                break;
            case I_NAT_TRANS:
                rGeVeTr.setiNatTrans(TiNatRec.getByVal(Short.parseShort(XmlIn.text(value))));;
                break;
            case D_RUC_TRANS:
                rGeVeTr.setdRucTrans(XmlIn.text(value));
                break;
            case D_DV_TRANS:
                rGeVeTr.setdDVTrans(XmlIn.text(value));
                break;
            case D_NOM_TRANS:
                rGeVeTr.setdNomTrans(XmlIn.text(value));
                break;
            case I_TIP_ID_TRANS:
                rGeVeTr.setiTipIDTrans(TiTipDocRec.getByVal(Short.parseShort(XmlIn.text(value))));;
                break;
            case D_NUM_ID_TRANS:
                rGeVeTr.setdNumIDTrans(XmlIn.text(value));
                break;
            case I_TIP_TRANS:
                rGeVeTr.setiTipTrans(TiTTrans.getByVal(Short.parseShort(XmlIn.text(value))));;
                break;
            case I_MOD_TRANS:
                rGeVeTr.setiModTrans(TiModTrans.getByVal(Short.parseShort(XmlIn.text(value))));;
                break;
            case D_TI_VEH_TRAS:
                rGeVeTr.setdTiVehTras(XmlIn.text(value));
                break;
            case D_MAR_VEH:
                rGeVeTr.setdMarVeh(XmlIn.text(value));
                break;
            case D_TIP_IDEN_VEH:
                rGeVeTr.setdTipIdenVeh(TdTipIdenVeh.getByVal(Short.parseShort(XmlIn.text(value))));;
                break;
            case D_NRO_ID_VEH:
                rGeVeTr.setdNroIDVeh(XmlIn.text(value));
                break;
            case D_NRO_MAT_VEH:
                rGeVeTr.setdNroMatVeh(XmlIn.text(value));
                break;
        }
    }
}
