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

import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNom;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de nominación {@code rGEveNom} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Es la escritura de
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
        out.value(out.add(g, I_NAT_REC), rGEveNom.getiNatRec());
        out.value(out.add(g, I_TI_OPE), rGEveNom.getiTiOpe());
        out.text(out.add(g, C_PAIS_REC), rGEveNom.getcPaisRec());
        out.text(out.add(g, D_DES_PAIS_RE), rGEveNom.getdDesPaisRe());
        if (rGEveNom.getiNatRec() == 1) {
            out.value(out.add(g, I_TI_CONT_REC), rGEveNom.getiTiContRec());
            out.text(out.add(g, D_RUC_REC), rGEveNom.getdRucRec());
            out.value(out.add(g, D_DV_REC), rGEveNom.getdDVRec());
        } else {
            out.value(out.add(g, I_TIP_ID_REC), rGEveNom.getiTipIDRec());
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
}
