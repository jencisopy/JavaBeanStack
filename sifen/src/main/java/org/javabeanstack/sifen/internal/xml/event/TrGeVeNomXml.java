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
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNom;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de nominación {@code rGEveNom} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TrGeVeNom.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeNomXml {

    private static final String R_G_EVE_NOM = "rGEveNom";
    private static final String ID = "Id";
    private static final String M_OT_EVE = "mOtEve";
    private static final String I_NAT_REC = "iNatRec";
    private static final String I_TI_OPE = "iTiOpe";
    private static final String C_PAIS_REC = "cPaisRec";
    private static final String D_DES_PAIS_RE = "dDesPaisRe";
    private static final String I_TI_CONT_REC = "iTiContRec";
    private static final String D_RUC_REC = "dRucRec";
    private static final String D_DV_REC = "dDVRec";
    private static final String I_TIP_ID_REC = "iTipIDRec";
    private static final String D_D_TIP_ID_REC = "dDTipIDRec";
    private static final String D_NUM_ID_REC = "dNumIDRec";
    private static final String D_NOM_REC = "dNomRec";
    private static final String D_NOM_FAN_REC = "dNomFanRec";
    private static final String D_DIR_REC = "dDirRec";
    private static final String D_NUM_CAS_REC = "dNumCasRec";
    private static final String C_DEP_REC = "cDepRec";
    private static final String D_DES_DEP_REC = "dDesDepRec";
    private static final String C_DIS_REC = "cDisRec";
    private static final String D_DES_DIS_REC = "dDesDisRec";
    private static final String C_CIU_REC = "cCiuRec";
    private static final String D_DES_CIU_REC = "dDesCiuRec";
    private static final String D_TEL_REC = "dTelRec";
    private static final String D_CEL_REC = "dCelRec";
    private static final String D_EMAIL_REC = "dEmailRec";
    private static final String D_COD_CLIENTE = "dCodCliente";

    private TrGeVeNomXml() {
    }

    /**
     * Escribe {@code rGEveNom} dentro de {@code gGroupTiEvt}.
     *
     * @param rGEveNom    el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, como hoy.
     */
    public static void write(TrGeVeNom rGEveNom, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGEveNom); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_G_EVE_NOM);

        out.text(out.add(g, ID), rGEveNom.getId());
        out.text(out.add(g, M_OT_EVE), rGEveNom.getmOtEve());
        out.requiredNonZero(g, I_NAT_REC, rGEveNom.getiNatRec(), "JBS-EVENTO-31", "rEve.gGroupTiEvt.rGeVeNom.iNatRec"); // E3-04 (§7.8)
        out.requiredNonZero(g, I_TI_OPE, rGEveNom.getiTiOpe(), "JBS-EVENTO-32", "rEve.gGroupTiEvt.rGeVeNom.iTiOpe"); // E3-04 (§7.8)
        out.text(out.add(g, C_PAIS_REC), rGEveNom.getcPaisRec());
        out.text(out.add(g, D_DES_PAIS_RE), rGEveNom.getdDesPaisRe());
        if (rGEveNom.getiNatRec() == 1) {
            out.requiredNonZero(g, I_TI_CONT_REC, rGEveNom.getiTiContRec(), "GENFE007", "rEve.gGroupTiEvt.rGeVeNom.iTiContRec"); // E3-04 (§7.8)
            out.text(out.add(g, D_RUC_REC), rGEveNom.getdRucRec());
            out.value(out.add(g, D_DV_REC), rGEveNom.getdDVRec());
        } else {
            out.requiredNonZero(g, I_TIP_ID_REC, rGEveNom.getiTipIDRec(), "GENFE010", "rEve.gGroupTiEvt.rGeVeNom.iTipIDRec"); // E3-04 (§7.8)
            // I0-12: sin el literal «null» (GENFE011 es obligatorio con GENFE010: lo exige la validación de eventos)
            if (rGEveNom.getdDTipIDRec() != null) {
                out.text(out.add(g, D_D_TIP_ID_REC), rGEveNom.getdDTipIDRec());
            }
            out.text(out.add(g, D_NUM_ID_REC), rGEveNom.getdNumIDRec());
        }
        out.text(out.add(g, D_NOM_REC), rGEveNom.getdNomRec());
        if (rGEveNom.getdNomFanRec() != null && !rGEveNom.getdNomFanRec().isEmpty()) {
            out.text(out.add(g, D_NOM_FAN_REC), rGEveNom.getdNomFanRec());
        }
        if (rGEveNom.getdDirRec() != null && !rGEveNom.getdDirRec().isEmpty()) {
            out.text(out.add(g, D_DIR_REC), rGEveNom.getdDirRec());
            out.value(out.add(g, D_NUM_CAS_REC), rGEveNom.getdNumCasRec());
            if (rGEveNom.getcDepRec() != null) {
                out.value(out.add(g, C_DEP_REC), rGEveNom.getcDepRec());
                out.text(out.add(g, D_DES_DEP_REC), rGEveNom.getdDesDepRec());
            }
            // E0-18: primero el null (la línea base hacía el unboxing antes y daba NPE)
            if (rGEveNom.getcDisRec() != null && rGEveNom.getcDisRec() != 0) {
                out.value(out.add(g, C_DIS_REC), rGEveNom.getcDisRec());
                out.text(out.add(g, D_DES_DIS_REC), rGEveNom.getdDesDisRec());
            }
            if (rGEveNom.getcCiuRec() != 0 && rGEveNom.getdDesCiuRec() != null) {
                out.value(out.add(g, C_CIU_REC), rGEveNom.getcCiuRec());
                // E0-12: GENFE022 es dDesCiuRec (la línea base escribía dDesCiuEnt, copiado de gCamEnt)
                out.text(out.add(g, D_DES_CIU_REC), rGEveNom.getdDesCiuRec());
            }
        }
        if (rGEveNom.getdTelRec() != null) {
            out.text(out.add(g, D_TEL_REC), rGEveNom.getdTelRec());
        }
        if (rGEveNom.getdCelRec() != null) {
            out.text(out.add(g, D_CEL_REC), rGEveNom.getdCelRec());
        }
        if (rGEveNom.getdEmailRec() != null) {
            out.text(out.add(g, D_EMAIL_REC), rGEveNom.getdEmailRec());
        }
        if (rGEveNom.getdCodCliente() != null) {
            out.text(out.add(g, D_COD_CLIENTE), rGEveNom.getdCodCliente());
        }
    }

    /**
     * Lee {@code rGEveNom} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeNom.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGEveNom}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeNom read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeNom::new, TrGeVeNomXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGEveNom}: era el cuerpo de {@code TrGeVeNom.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGEveNom el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeNom rGEveNom, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rGEveNom.setId(XmlIn.text(value));
                break;
            case M_OT_EVE:
                rGEveNom.setmOtEve(XmlIn.text(value));
                break;
            case I_NAT_REC:
                rGEveNom.setiNatRec(Short.parseShort(XmlIn.text(value)));
                break;
            case I_TI_OPE:
                rGEveNom.setiTiOpe(Short.parseShort(XmlIn.text(value)));
                break;
            case C_PAIS_REC:
                rGEveNom.setcPaisRec(XmlIn.text(value));
                break;
            case D_DES_PAIS_RE:
                rGEveNom.setdDesPaisRe(XmlIn.text(value));
                break;
            case I_TI_CONT_REC:
                rGEveNom.setiTiContRec(Short.parseShort(XmlIn.text(value)));
                break;
            case D_RUC_REC:
                rGEveNom.setdRucRec(XmlIn.text(value));
                break;
            case D_DV_REC:
                rGEveNom.setdDVRec(Short.parseShort(XmlIn.text(value)));
                break;
            case I_TIP_ID_REC:
                rGEveNom.setiTipIDRec(Short.parseShort(XmlIn.text(value)));
                break;
            case D_D_TIP_ID_REC:
                rGEveNom.setdDTipIDRec(XmlIn.text(value));
                break;
            case D_NUM_ID_REC:
                rGEveNom.setdNumIDRec(XmlIn.text(value));
                break;
            case D_NOM_REC:
                rGEveNom.setdNomRec(XmlIn.text(value));
                break;
            case D_NOM_FAN_REC:
                rGEveNom.setdNomFanRec(XmlIn.text(value));
                break;
            case D_DIR_REC:
                rGEveNom.setdDirRec(XmlIn.text(value));
                break;
            case D_NUM_CAS_REC:
                rGEveNom.setdNumCasRec(Integer.parseInt(XmlIn.text(value)));
                break;
            case C_CIU_REC:
                rGEveNom.setcCiuRec(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_CIU_REC:
                rGEveNom.setdDesCiuRec(XmlIn.text(value));
                break;
            case C_DEP_REC:
                rGEveNom.setcDepRec(Short.valueOf(XmlIn.text(value)));
                break;
            case D_DES_DEP_REC:
                rGEveNom.setdDesDepRec(XmlIn.text(value));
                break;
            case C_DIS_REC:
                rGEveNom.setcDisRec(Short.valueOf(XmlIn.text(value)));
                break;
            case D_DES_DIS_REC:
                rGEveNom.setdDesDisRec(XmlIn.text(value));
                break;
            case D_TEL_REC:
                rGEveNom.setdTelRec(XmlIn.text(value));
                break;
            case D_CEL_REC:
                rGEveNom.setdCelRec(XmlIn.text(value));
                break;
            case D_EMAIL_REC:
                rGEveNom.setdEmailRec(XmlIn.text(value));
                break;
            case D_COD_CLIENTE:
                rGEveNom.setdCodCliente(XmlIn.text(value));
                break;
        }
    }
}
