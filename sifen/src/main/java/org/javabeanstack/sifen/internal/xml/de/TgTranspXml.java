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

import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gTransp}, transporte de las mercaderías (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Es la escritura de
 * {@code TgTransp.setupSOAPElements}, sin cambios. La salida se escribe con {@link TgCamSalXml}, cada entrega con
 * {@link TgCamEntXml}, cada vehículo con {@link TgVehTrasXml} y el transportista con {@link TgCamTransXml}.
 */
public final class TgTranspXml {

    private static final String G_TRANSP = "gTransp";
    private static final String I_TIP_TRANS = "iTipTrans";
    private static final String D_DES_TIP_TRANS = "dDesTipTrans";
    private static final String I_MOD_TRANS = "iModTrans";
    private static final String D_DES_MOD_TRANS = "dDesModTrans";
    private static final String I_RESP_FLETE = "iRespFlete";
    private static final String C_COND_NEG = "cCondNeg";
    private static final String D_NU_MANIF = "dNuManif";
    private static final String D_NU_DESP_IMP = "dNuDespImp";
    private static final String D_INI_TRAS = "dIniTras";
    private static final String D_FIN_TRAS = "dFinTras";
    private static final String C_PAIS_DEST = "cPaisDest";
    private static final String D_DES_PAIS_DEST = "dDesPaisDest";

    private TgTranspXml() {
    }

    /**
     * Escribe {@code gTransp} dentro de {@code gDtipDE}. En la nota de remisión ({@code iTiDE} 7) van siempre el
     * tipo de transporte, las fechas del traslado, la salida, las entregas, los vehículos y el transportista; en los
     * demás tipos, cada uno según si está cargado, con las condiciones de hoy. El despacho de importación va solo
     * con el motivo de traslado 5.
     *
     * @param gTransp   el grupo.
     * @param gDtipDE   elemento padre (E001).
     * @param iTiDE     tipo de DE (C002).
     * @param iMotEmiNR motivo de emisión de la nota de remisión; puede ser {@code null}.
     * @param out       escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iModTrans} o sin {@code iRespFlete}; en la nota de remisión, sin el
     *                              tipo de transporte, sin las fechas, sin la salida, sin las listas de entregas o de
     *                              vehículos o sin el transportista; sin la fecha de fin con la de inicio; o con una
     *                              entrega o un vehículo nulo, como hoy.
     */
    public static void write(TgTransp gTransp, SOAPElement gDtipDE, TTiDE iTiDE, TiMotivTras iMotEmiNR, XmlOut out)
            throws SOAPException {
        Objects.requireNonNull(gTransp); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_TRANSP);

        if (iTiDE.getVal() == 7 || gTransp.getiTipTrans() != null) {
            out.value(out.add(g, I_TIP_TRANS), gTransp.getiTipTrans().getVal());
            out.text(out.add(g, D_DES_TIP_TRANS), gTransp.getiTipTrans().getDescripcion());
        }

        out.value(out.add(g, I_MOD_TRANS), gTransp.getiModTrans().getVal());
        out.text(out.add(g, D_DES_MOD_TRANS), gTransp.getiModTrans().getDescripcion());
        out.value(out.add(g, I_RESP_FLETE), gTransp.getiRespFlete().getVal());

        if (gTransp.getcCondNeg() != null)
            out.text(out.add(g, C_COND_NEG), gTransp.getcCondNeg().name());

        if (gTransp.getdNuManif() != null)
            out.text(out.add(g, D_NU_MANIF), gTransp.getdNuManif());

        if (iMotEmiNR != null && iMotEmiNR.getVal() == 5)
            out.text(out.add(g, D_NU_DESP_IMP), gTransp.getdNuDespImp());

        if (iTiDE.getVal() == 7 || (iTiDE.getVal() == 1 && gTransp.getdIniTras() != null)) {
            out.date(out.add(g, D_INI_TRAS), gTransp.getdIniTras());
            out.date(out.add(g, D_FIN_TRAS), gTransp.getdFinTras());
        }

        if (gTransp.getcPaisDest() != null) {
            out.text(out.add(g, C_PAIS_DEST), gTransp.getcPaisDest().name());
            out.text(out.add(g, D_DES_PAIS_DEST), gTransp.getcPaisDest().getNombre());
        }

        if (iTiDE.getVal() == 7 || (iTiDE.getVal() == 1 && gTransp.getgCamSal() != null))
            TgCamSalXml.write(gTransp.getgCamSal(), g, out);

        if (iTiDE.getVal() == 7 || (iTiDE.getVal() != 4 && iTiDE.getVal() != 5 && iTiDE.getVal() != 6
                && gTransp.getgCamEntList() != null)) {
            for (TgCamEnt gCamEnt : gTransp.getgCamEntList()) {
                TgCamEntXml.write(gCamEnt, g, out);
            }
        }

        if (iTiDE.getVal() == 7 || (iTiDE.getVal() != 4 && iTiDE.getVal() != 5 && iTiDE.getVal() != 6
                && gTransp.getgVehTrasList() != null)) {
            for (TgVehTras gVehTras : gTransp.getgVehTrasList()) {
                TgVehTrasXml.write(gVehTras, g, gTransp.getiModTrans(), out);
            }
        }

        if (iTiDE.getVal() == 7 || (gTransp.getiModTrans().getVal() == 1 && gTransp.getgCamTrans() != null)) {
            TgCamTransXml.write(gTransp.getgCamTrans(), g, out);
        }
    }
}
