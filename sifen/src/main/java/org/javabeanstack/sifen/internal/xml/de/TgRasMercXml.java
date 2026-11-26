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

import org.javabeanstack.sifen.core.fields.request.de.TgRasMerc;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E750 {@code gRasMerc}, rastreo de la mercadería (plan JBSSIF, Fase 7, §7.2.3, lote (c)). Es la escritura de
 * {@code TgRasMerc.setupSOAPElements}, sin cambios: cada dato se escribe si tiene valor. {@code dNomImp},
 * {@code dDirImp} y {@code dNumFir} no se escriben (E12-08).
 */
public final class TgRasMercXml {

    private static final String G_RAS_MERC = "gRasMerc";
    private static final String D_NUM_LOTE = "dNumLote";
    private static final String D_VENC_MERC = "dVencMerc";
    private static final String D_N_SERIE = "dNSerie";
    private static final String D_NUM_PEDI = "dNumPedi";
    private static final String D_NUM_SEGUI = "dNumSegui";
    private static final String D_NUM_REG = "dNumReg";
    private static final String D_NUM_REG_ENT_COM = "dNumRegEntCom";

    private TgRasMercXml() {
    }

    /**
     * Escribe {@code gRasMerc} dentro de {@code gCamItem}.
     *
     * @param gRasMerc el grupo.
     * @param gCamItem elemento padre (E700).
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, como la llamada sobre {@code null}.
     */
    public static void write(TgRasMerc gRasMerc, SOAPElement gCamItem, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gRasMerc); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamItem, G_RAS_MERC);
        if (gRasMerc.getdNumLote() != null)
            out.text(out.add(g, D_NUM_LOTE), gRasMerc.getdNumLote());

        if (gRasMerc.getdVencMerc() != null)
            out.date(out.add(g, D_VENC_MERC), gRasMerc.getdVencMerc());

        if (gRasMerc.getdNSerie() != null)
            out.text(out.add(g, D_N_SERIE), gRasMerc.getdNSerie());

        if (gRasMerc.getdNumPedi() != null)
            out.text(out.add(g, D_NUM_PEDI), gRasMerc.getdNumPedi());

        if (gRasMerc.getdNumSegui() != null)
            out.text(out.add(g, D_NUM_SEGUI), gRasMerc.getdNumSegui());

        // E12-08: dNomImp, dDirImp y dNumFir no se escriben; la NT 010 los eliminó del grupo (SIFEN rechaza con 0160)

        if (gRasMerc.getdNumReg() != null)
            out.text(out.add(g, D_NUM_REG), gRasMerc.getdNumReg());

        if (gRasMerc.getdNumRegEntCom() != null)
            out.text(out.add(g, D_NUM_REG_ENT_COM), gRasMerc.getdNumRegEntCom());
    }
}
