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

import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D200 {@code gDatRec}, datos del receptor (plan JBSSIF, Fase 7, §7.2.3, lote (a)). Es la escritura de
 * {@code TgDatRec.setupSOAPElements}, sin cambios, con sus condiciones de E3-07 (B2F sin tipo de documento) e
 * I12-27 (sin dirección no se escribe {@code dDirRec}).
 */
public final class TgDatRecXml {

    private static final String G_DAT_REC = "gDatRec";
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

    private TgDatRecXml() {
    }

    /**
     * Escribe {@code gDatRec} dentro de {@code gDatGralOpe}, con las condiciones de hoy: el RUC si el receptor es
     * contribuyente ({@code iNatRec} 1); el documento de identidad si no lo es, salvo en B2F sin tipo de documento,
     * donde solo va {@code dNumIDRec} si viene; {@code dNomRec} nulo como «Sin Nombre»; el bloque de la dirección
     * con dirección, en la nota de remisión ({@code iTiDE} 7) o en B2F ({@code iTiOpe} 4), y la ciudad en ese mismo
     * caso salvo en B2F.
     *
     * @param gDatRec     el grupo.
     * @param gDatGralOpe elemento padre (D001).
     * @param iTiDE       tipo de DE (C002).
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iNatRec}, sin {@code iTiOpe}, sin {@code cPaisRec}, sin
     *                              {@code iTiContRec} con {@code iNatRec} 1, sin {@code cDepRec} cuando se escribe o
     *                              sin {@code iTiDE} cuando no hay dirección, como hoy.
     */
    public static void write(TgDatRec gDatRec, SOAPElement gDatGralOpe, TTiDE iTiDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gDatRec); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDatGralOpe, G_DAT_REC);
        out.value(out.add(g, I_NAT_REC), gDatRec.getiNatRec().getVal());
        out.value(out.add(g, I_TI_OPE), gDatRec.getiTiOpe().getVal());
        out.text(out.add(g, C_PAIS_REC), gDatRec.getcPaisRec().name());
        out.text(out.add(g, D_DES_PAIS_RE), gDatRec.getcPaisRec().getNombre());

        if (gDatRec.getiNatRec().getVal() == 1) {
            out.value(out.add(g, I_TI_CONT_REC), gDatRec.getiTiContRec().getVal());
            out.text(out.add(g, D_RUC_REC), gDatRec.getdRucRec());
            out.value(out.add(g, D_DV_REC), gDatRec.getdDVRec());
        }

        if (gDatRec.getiNatRec().getVal() == 2 && gDatRec.getiTipIDRec() == null && gDatRec.getiTiOpe().getVal() == 4) {
            // E3-07 (plan JBSSIF, §3.8, D33 §4.4): en B2F el MT con la NT 023 hace opcionales D208-D210
            // («obligatorio si D201 = 2 y D202 ≠ 4»); sin tipo de documento no se escriben iTipIDRec ni
            // dDTipIDRec, y dNumIDRec solo si viene (el «0» es el del innominado, que pide D208 = 5).
            if (gDatRec.getdNumIDRec() != null) {
                out.text(out.add(g, D_NUM_ID_REC), gDatRec.getdNumIDRec());
            }
        } else if (gDatRec.getiNatRec().getVal() == 2) {
            out.value(out.add(g, I_TIP_ID_REC), gDatRec.getiTipIDRec().getVal());
            // E3-23: con 9 («Otro», D209) el texto libre del consumidor; antes ganaba siempre «Otro documento» (I0-09)
            out.text(out.add(g, D_D_TIP_ID_REC), SifenUtil.describeWithOther(gDatRec.getiTipIDRec().getVal() == 9,
                    gDatRec.getiTipIDRec().getDescripcion(), gDatRec.getdDTipIDRec()));
            out.text(out.add(g, D_NUM_ID_REC), SifenUtil.coalesce(gDatRec.getdNumIDRec(), "0"));
        }

        out.text(out.add(g, D_NOM_REC), SifenUtil.coalesce(gDatRec.getdNomRec(), "Sin Nombre"));
        if (gDatRec.getdNomFanRec() != null)
            out.text(out.add(g, D_NOM_FAN_REC), gDatRec.getdNomFanRec());

        if (gDatRec.getdDirRec() != null || iTiDE.getVal() == 7 || gDatRec.getiTiOpe().getVal() == 4) {
            // I12-27 (plan JBSSIF, ESC-47): sin dirección no se escribe dDirRec; el resto del bloque no cambia
            if (gDatRec.getdDirRec() != null)
                out.text(out.add(g, D_DIR_REC), gDatRec.getdDirRec());
            out.value(out.add(g, D_NUM_CAS_REC), gDatRec.getdNumCasRec());

            if (gDatRec.getiTiOpe().getVal() != 4) {
                out.value(out.add(g, C_DEP_REC), gDatRec.getcDepRec().getVal());
                out.text(out.add(g, D_DES_DEP_REC), gDatRec.getcDepRec().getDescripcion());
            }
        }

        if (gDatRec.getcDisRec() != 0) {
            out.value(out.add(g, C_DIS_REC), gDatRec.getcDisRec());
            out.text(out.add(g, D_DES_DIS_REC), gDatRec.getdDesDisRec());
        }

        if ((gDatRec.getdDirRec() != null || iTiDE.getVal() == 7 || gDatRec.getiTiOpe().getVal() == 4)
                && gDatRec.getiTiOpe().getVal() != 4) {
            out.value(out.add(g, C_CIU_REC), gDatRec.getcCiuRec());
            out.text(out.add(g, D_DES_CIU_REC), gDatRec.getdDesCiuRec());
        }

        if (gDatRec.getdTelRec() != null)
            out.text(out.add(g, D_TEL_REC), gDatRec.getdTelRec());
        if (gDatRec.getdCelRec() != null)
            out.text(out.add(g, D_CEL_REC), gDatRec.getdCelRec());
        if (gDatRec.getdEmailRec() != null)
            out.text(out.add(g, D_EMAIL_REC), gDatRec.getdEmailRec());
        if (gDatRec.getdCodCliente() != null)
            out.text(out.add(g, D_COD_CLIENTE), gDatRec.getdCodCliente());
    }
}
