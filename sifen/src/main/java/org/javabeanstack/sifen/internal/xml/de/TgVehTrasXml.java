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

import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gVehTras}, un vehículo del traslado (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Es la escritura de
 * {@code TgVehTras.setupSOAPElements}, sin cambios.
 */
public final class TgVehTrasXml {

    private static final String G_VEH_TRAS = "gVehTras";
    private static final String D_TI_VEH_TRAS = "dTiVehTras";
    private static final String D_MAR_VEH = "dMarVeh";
    private static final String D_TIP_IDEN_VEH = "dTipIdenVeh";
    private static final String D_NRO_ID_VEH = "dNroIDVeh";
    private static final String D_ADIC_VEH = "dAdicVeh";
    private static final String D_NRO_MAT_VEH = "dNroMatVeh";
    private static final String D_NRO_VUELO = "dNroVuelo";

    private TgVehTrasXml() {
    }

    /**
     * Escribe {@code gVehTras} dentro de {@code gTransp}. Con el tipo de identificación 1 va el número de
     * identificación y con el 2, la matrícula; los datos adicionales, si no son nulos; y el número de vuelo, solo con
     * la modalidad de transporte 3 (aérea).
     *
     * @param gVehTras  el grupo.
     * @param gTransp   elemento padre.
     * @param iModTrans modalidad de transporte del grupo {@code gTransp}; se lee al final.
     * @param out       escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iModTrans}, después de escribir los demás datos, como hoy.
     */
    public static void write(TgVehTras gVehTras, SOAPElement gTransp, TiModTrans iModTrans, XmlOut out)
            throws SOAPException {
        Objects.requireNonNull(gVehTras); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gTransp, G_VEH_TRAS);
        out.text(out.add(g, D_TI_VEH_TRAS), gVehTras.getdTiVehTras());
        out.text(out.add(g, D_MAR_VEH), gVehTras.getdMarVeh());
        out.value(out.add(g, D_TIP_IDEN_VEH), gVehTras.getdTipIdenVeh());

        if (gVehTras.getdTipIdenVeh() == 1)
            out.text(out.add(g, D_NRO_ID_VEH), gVehTras.getdNroIDVeh());

        if (gVehTras.getdAdicVeh() != null)
            out.text(out.add(g, D_ADIC_VEH), gVehTras.getdAdicVeh());

        if (gVehTras.getdTipIdenVeh() == 2)
            out.text(out.add(g, D_NRO_MAT_VEH), gVehTras.getdNroMatVeh());

        if (iModTrans.getVal() == 3)
            out.text(out.add(g, D_NRO_VUELO), gVehTras.getdNroVuelo());
    }
}
