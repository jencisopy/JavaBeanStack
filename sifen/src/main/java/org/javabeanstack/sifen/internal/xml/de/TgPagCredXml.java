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

import org.javabeanstack.sifen.core.fields.request.de.TgCuotas;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCred;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gPagCred}, operación a crédito (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Es la escritura de
 * {@code TgPagCred.setupSOAPElements}, sin cambios. Las cuotas se escriben con {@link TgCuotasXml}.
 */
public final class TgPagCredXml {

    private static final String G_PAG_CRED = "gPagCred";
    private static final String I_COND_CRED = "iCondCred";
    private static final String D_D_COND_CRED = "dDCondCred";
    private static final String D_PLAZO_CRE = "dPlazoCre";
    private static final String D_CUOTAS = "dCuotas";
    private static final String D_MON_ENT = "dMonEnt";

    private TgPagCredXml() {
    }

    /**
     * Escribe {@code gPagCred} dentro de {@code gCamCond}. El plazo va si tiene valor o con la condición 1 (plazo);
     * la cantidad de cuotas, si no es 0 o con la condición 2 (cuota); la entrega inicial, si tiene valor; y una
     * {@code gCuotas} por cada cuota de la lista, si la lista está cargada.
     *
     * @param gPagCred el grupo.
     * @param gCamCond elemento padre.
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iCondCred}, con una cuota nula o con un dato que falta en una cuota,
     *                              como hoy.
     */
    public static void write(TgPagCred gPagCred, SOAPElement gCamCond, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gPagCred); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamCond, G_PAG_CRED);
        out.value(out.add(g, I_COND_CRED), gPagCred.getiCondCred().getVal());
        out.text(out.add(g, D_D_COND_CRED), gPagCred.getiCondCred().getDescripcion());

        if (gPagCred.getdPlazoCre() != null || gPagCred.getiCondCred().getVal() == 1)
            out.text(out.add(g, D_PLAZO_CRE), gPagCred.getdPlazoCre());

        if (gPagCred.getdCuotas() != 0 || gPagCred.getiCondCred().getVal() == 2)
            out.value(out.add(g, D_CUOTAS), gPagCred.getdCuotas());

        if (gPagCred.getdMonEnt() != null)
            out.value(out.add(g, D_MON_ENT), gPagCred.getdMonEnt());

        if (gPagCred.getgCuotasList() != null) {
            for (TgCuotas gCuotas : gPagCred.getgCuotasList()) {
                TgCuotasXml.write(gCuotas, g, out);
            }
        }
    }
}
