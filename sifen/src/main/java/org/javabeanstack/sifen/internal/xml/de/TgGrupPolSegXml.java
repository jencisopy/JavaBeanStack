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

import org.javabeanstack.sifen.core.fields.request.de.TgGrupPolSeg;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGrupPolSeg}, una póliza del sector de seguros (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Es la
 * escritura de {@code TgGrupPolSeg.setupSOAPElements}, sin cambios. Las fechas de vigencia van con el patrón
 * {@code yyyy-MM-dd'T'HH:mm:ss} de {@link XmlOut#dateTime}, el mismo del armado de hoy.
 */
public final class TgGrupPolSegXml {

    private static final String G_GRUP_POL_SEG = "gGrupPolSeg";
    private static final String D_POLIZA = "dPoliza";
    private static final String D_UNID_VIG = "dUnidVig";
    private static final String D_VIGENCIA = "dVigencia";
    private static final String D_NUM_POLIZA = "dNumPoliza";
    private static final String D_FEC_INI_VIG = "dFecIniVig";
    private static final String D_FEC_FIN_VIG = "dFecFinVig";
    private static final String D_COD_INT = "dCodInt";

    private TgGrupPolSegXml() {
    }

    /**
     * Escribe {@code gGrupPolSeg} dentro de {@code gGrupSeg}. Una vigencia nula sale como el texto {@code null}, como
     * hoy; las fechas y el código interno, si no son nulos.
     *
     * @param gGrupPolSeg el grupo.
     * @param gGrupSeg    elemento padre.
     * @param out         escritor.
     * @throws SOAPException si SAAJ no puede crear un elemento.
     */
    public static void write(TgGrupPolSeg gGrupPolSeg, SOAPElement gGrupSeg, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGrupPolSeg); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGrupSeg, G_GRUP_POL_SEG);
        out.text(out.add(g, D_POLIZA), gGrupPolSeg.getdPoliza());
        out.text(out.add(g, D_UNID_VIG), gGrupPolSeg.getdUnidVig());
        out.value(out.add(g, D_VIGENCIA), gGrupPolSeg.getdVigencia());
        out.text(out.add(g, D_NUM_POLIZA), gGrupPolSeg.getdNumPoliza());

        if (gGrupPolSeg.getdFecIniVig() != null)
            out.dateTime(out.add(g, D_FEC_INI_VIG), gGrupPolSeg.getdFecIniVig());

        if (gGrupPolSeg.getdFecFinVig() != null)
            out.dateTime(out.add(g, D_FEC_FIN_VIG), gGrupPolSeg.getdFecFinVig());

        if (gGrupPolSeg.getdCodInt() != null)
            out.text(out.add(g, D_COD_INT), gGrupPolSeg.getdCodInt());
    }
}
