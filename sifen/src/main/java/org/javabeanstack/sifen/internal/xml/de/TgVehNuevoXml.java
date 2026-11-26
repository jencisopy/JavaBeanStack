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

import org.javabeanstack.sifen.core.fields.request.de.TgVehNuevo;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E770 {@code gVehNuevo}, vehículos nuevos (plan JBSSIF, Fase 7, §7.2.3, lote (c)). Es la escritura de
 * {@code TgVehNuevo.setupSOAPElements}, sin cambios: los textos y números opcionales se escriben si tienen valor (los
 * primitivos, si son distintos de cero), y el tipo de combustible solo con el tipo de operación.
 */
public final class TgVehNuevoXml {

    private static final String G_VEH_NUEVO = "gVehNuevo";
    private static final String I_TIP_OP_VN = "iTipOpVN";
    private static final String D_DES_TIP_OP_VN = "dDesTipOpVN";
    private static final String D_CHASIS = "dChasis";
    private static final String D_COLOR = "dColor";
    private static final String D_POTENCIA = "dPotencia";
    private static final String D_CAP_MOT = "dCapMot";
    private static final String D_P_NET = "dPNet";
    private static final String D_P_BRUTO = "dPBruto";
    private static final String I_TIP_COM = "iTipCom";
    private static final String D_DES_TIP_COM = "dDesTipCom";
    private static final String D_NRO_MOTOR = "dNroMotor";
    private static final String D_CAP_TRACC = "dCapTracc";
    private static final String D_ANO_FAB = "dAnoFab";
    private static final String C_TIP_VEH = "cTipVeh";
    private static final String D_CAPAC = "dCapac";
    private static final String D_CILIN = "dCilin";

    private TgVehNuevoXml() {
    }

    /**
     * Escribe {@code gVehNuevo} dentro de {@code gCamItem}. Con el tipo de combustible 9 («Otro») la descripción es
     * el texto libre del consumidor (E3-23).
     *
     * @param gVehNuevo el grupo.
     * @param gCamItem  elemento padre (E700).
     * @param out       escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, o con {@code iTipOpVN} y sin {@code iTipCom}, como hoy.
     */
    public static void write(TgVehNuevo gVehNuevo, SOAPElement gCamItem, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gVehNuevo); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamItem, G_VEH_NUEVO);
        if (gVehNuevo.getiTipOpVN() != null) {
            out.value(out.add(g, I_TIP_OP_VN), gVehNuevo.getiTipOpVN().getVal());
            out.text(out.add(g, D_DES_TIP_OP_VN), gVehNuevo.getiTipOpVN().getDescripcion());
        }

        if (gVehNuevo.getdChasis() != null)
            out.text(out.add(g, D_CHASIS), gVehNuevo.getdChasis());

        if (gVehNuevo.getdColor() != null)
            out.text(out.add(g, D_COLOR), gVehNuevo.getdColor());

        if (gVehNuevo.getdPotencia() != 0)
            out.value(out.add(g, D_POTENCIA), gVehNuevo.getdPotencia());

        if (gVehNuevo.getdCapMot() != 0)
            out.value(out.add(g, D_CAP_MOT), gVehNuevo.getdCapMot());

        if (gVehNuevo.getdPNet() != null)
            out.value(out.add(g, D_P_NET), gVehNuevo.getdPNet());

        if (gVehNuevo.getdPBruto() != null)
            out.value(out.add(g, D_P_BRUTO), gVehNuevo.getdPBruto());

        if (gVehNuevo.getiTipOpVN() != null) {
            out.value(out.add(g, I_TIP_COM), gVehNuevo.getiTipCom().getVal());
            // E3-23: con 9 («Otro») el texto libre del consumidor
            out.text(out.add(g, D_DES_TIP_COM), SifenUtil.describeWithOther(gVehNuevo.getiTipCom().getVal() == 9,
                    gVehNuevo.getiTipCom().getDescripcion(), gVehNuevo.getdDesTipCom()));
        }

        if (gVehNuevo.getdNroMotor() != null)
            out.text(out.add(g, D_NRO_MOTOR), gVehNuevo.getdNroMotor());

        if (gVehNuevo.getdCapTracc() != null)
            out.value(out.add(g, D_CAP_TRACC), gVehNuevo.getdCapTracc());

        if (gVehNuevo.getdAnoFab() != 0)
            out.value(out.add(g, D_ANO_FAB), gVehNuevo.getdAnoFab());

        if (gVehNuevo.getcTipVeh() != null)
            out.text(out.add(g, C_TIP_VEH), gVehNuevo.getcTipVeh());

        if (gVehNuevo.getdCapac() != 0)
            out.value(out.add(g, D_CAPAC), gVehNuevo.getdCapac());

        if (gVehNuevo.getdCilin() != null)
            out.text(out.add(g, D_CILIN), gVehNuevo.getdCilin());
    }
}
