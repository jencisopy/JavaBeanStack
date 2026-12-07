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

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupPolSeg;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGrupPolSeg}, una póliza del sector de seguros (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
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
     * Escribe {@code gGrupPolSeg} dentro de {@code gGrupSeg}. Sin vigencia lanza {@code FieldRuleException}
     * ({@code JBS-E-131}; antes salía el texto {@code null}, E3-03 de §7.8); las fechas y el código interno, si no son nulos.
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
        out.required(g, D_VIGENCIA, gGrupPolSeg.getdVigencia(), "JBS-E-131", "gDtipDE.gCamEsp.gGrupSeg.gGrupPolSeg[].dVigencia"); // E3-03 (§7.8)
        out.text(out.add(g, D_NUM_POLIZA), gGrupPolSeg.getdNumPoliza());

        if (gGrupPolSeg.getdFecIniVig() != null)
            out.dateTime(out.add(g, D_FEC_INI_VIG), gGrupPolSeg.getdFecIniVig());

        if (gGrupPolSeg.getdFecFinVig() != null)
            out.dateTime(out.add(g, D_FEC_FIN_VIG), gGrupPolSeg.getdFecFinVig());

        if (gGrupPolSeg.getdCodInt() != null)
            out.text(out.add(g, D_COD_INT), gGrupPolSeg.getdCodInt());
    }

    /**
     * Lee {@code gGrupPolSeg} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgGrupPolSeg.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gGrupPolSeg}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgGrupPolSeg read(Node node) throws SifenException {
        return XmlIn.read(node, TgGrupPolSeg::new, TgGrupPolSegXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gGrupPolSeg}: era el cuerpo de {@code TgGrupPolSeg.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gGrupPolSeg el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgGrupPolSeg gGrupPolSeg, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_POLIZA:
                gGrupPolSeg.setdPoliza(XmlIn.text(value));
                break;
            case D_UNID_VIG:
                gGrupPolSeg.setdUnidVig(XmlIn.text(value));
                break;
            case D_VIGENCIA:
                gGrupPolSeg.setdVigencia(new BigDecimal(XmlIn.text(value)));
                break;
            case D_NUM_POLIZA:
                gGrupPolSeg.setdNumPoliza(XmlIn.text(value));
                break;
            case D_FEC_INI_VIG:
                gGrupPolSeg.setdFecIniVig(XmlIn.dateTime(value));
                break;
            case D_FEC_FIN_VIG:
                gGrupPolSeg.setdFecFinVig(XmlIn.dateTime(value));
                break;
            case D_COD_INT:
                gGrupPolSeg.setdCodInt(XmlIn.text(value));
                break;
        }
    }
}
