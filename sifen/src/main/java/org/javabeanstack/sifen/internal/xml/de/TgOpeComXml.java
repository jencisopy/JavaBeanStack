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

import org.javabeanstack.sifen.core.fields.request.de.TgOblAfe;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D010 {@code gOpeCom}, campos inherentes a la operación comercial (plan JBSSIF, Fase 7, §7.2.3, lote (a)).
 * Es la escritura de {@code TgOpeCom.setupSOAPElements}, sin cambios. Las obligaciones afectadas (D030) se
 * escriben con {@link TgOblAfeXml}.
 */
public final class TgOpeComXml {

    private static final String G_OPE_COM = "gOpeCom";
    private static final String I_TIP_TRA = "iTipTra";
    private static final String D_DES_TIP_TRA = "dDesTipTra";
    private static final String I_T_IMP = "iTImp";
    private static final String D_DES_T_IMP = "dDesTImp";
    private static final String C_MONE_OPE = "cMoneOpe";
    private static final String D_DES_MONE_OPE = "dDesMoneOpe";
    private static final String D_COND_TI_CAM = "dCondTiCam";
    private static final String D_TI_CAM = "dTiCam";
    private static final String I_COND_ANT = "iCondAnt";
    private static final String D_DES_COND_ANT = "dDesCondAnt";

    private TgOpeComXml() {
    }

    /**
     * Escribe {@code gOpeCom} dentro de {@code gDatGralOpe}. El tipo de transacción va solo en la factura y en la
     * autofactura ({@code iTiDE} 1 o 4); la condición y el tipo de cambio, solo fuera de guaraníes; la condición
     * del anticipo, si tiene valor. Después de los campos, una {@code gOblAfe} por cada obligación de la lista con
     * código; las nulas o sin código se saltean.
     *
     * @param gOpeCom     el grupo.
     * @param gDatGralOpe elemento padre (D001).
     * @param iTiDE       tipo de DE (C002).
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iTipTra} en la factura o la autofactura, sin {@code iTImp}, sin
     *                              {@code cMoneOpe} o sin {@code dCondTiCam} fuera de guaraníes, como hoy. Un
     *                              {@code dTiCam} nulo con {@code dCondTiCam} 1 sale como el texto {@code null}.
     */
    public static void write(TgOpeCom gOpeCom, SOAPElement gDatGralOpe, TTiDE iTiDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gOpeCom); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDatGralOpe, G_OPE_COM);
        if (iTiDE.getVal() == 1 || iTiDE.getVal() == 4) {
            out.value(out.add(g, I_TIP_TRA), gOpeCom.getiTipTra().getVal());
            out.text(out.add(g, D_DES_TIP_TRA), gOpeCom.getiTipTra().getDescripcion());
        }

        out.value(out.add(g, I_T_IMP), gOpeCom.getiTImp().getVal());
        out.text(out.add(g, D_DES_T_IMP), gOpeCom.getiTImp().getDescripcion());
        out.text(out.add(g, C_MONE_OPE), gOpeCom.getcMoneOpe().name());
        out.text(out.add(g, D_DES_MONE_OPE), gOpeCom.getcMoneOpe().getDescripcion());

        if (!gOpeCom.getcMoneOpe().name().equals("PYG")) {
            out.value(out.add(g, D_COND_TI_CAM), gOpeCom.getdCondTiCam().getVal());
            if (gOpeCom.getdCondTiCam().getVal() == 1) {
                out.value(out.add(g, D_TI_CAM), gOpeCom.getdTiCam());
            }
        }

        if (gOpeCom.getiCondAnt() != null) {
            out.value(out.add(g, I_COND_ANT), gOpeCom.getiCondAnt().getVal());
            out.text(out.add(g, D_DES_COND_ANT), gOpeCom.getiCondAnt().getDescripcion());
        }

        // NT 018 (D030): obligaciones afectadas, después de los campos de gOpeCom (§6.1, I0-01)
        if (gOpeCom.getgOblAfeList() != null) {
            for (TgOblAfe gOblAfe : gOpeCom.getgOblAfeList()) {
                if (gOblAfe != null && gOblAfe.getcOblAfe() != null) { // sin la validación previa, un nulo no da NPE (D031 lo reporta)
                    TgOblAfeXml.write(gOblAfe, g, out);
                }
            }
        }
    }
}
