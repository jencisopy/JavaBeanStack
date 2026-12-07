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
import org.javabeanstack.sifen.core.fields.request.de.TgCuotas;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCuotas}, una cuota de la operación a crédito (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgCuotas.setupSOAPElements}, sin cambios.
 */
public final class TgCuotasXml {

    private static final String G_CUOTAS = "gCuotas";
    private static final String C_MONE_CUO = "cMoneCuo";
    private static final String D_D_MONE_CUO = "dDMoneCuo";
    private static final String D_MON_CUOTA = "dMonCuota";
    private static final String D_VENC_CUO = "dVencCuo";

    private TgCuotasXml() {
    }

    /**
     * Escribe {@code gCuotas} dentro de {@code gPagCred}. Sin monto lanza {@code FieldRuleException} ({@code JBS-E-54};
     * antes salía el texto {@code null}, E3-03 de §7.8); el vencimiento, si tiene valor.
     *
     * @param gCuotas  el grupo.
     * @param gPagCred elemento padre.
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code cMoneCuo}, como hoy.
     */
    public static void write(TgCuotas gCuotas, SOAPElement gPagCred, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCuotas); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gPagCred, G_CUOTAS);
        out.text(out.add(g, C_MONE_CUO), gCuotas.getcMoneCuo().name());
        out.text(out.add(g, D_D_MONE_CUO), gCuotas.getcMoneCuo().getDescripcion());
        out.required(g, D_MON_CUOTA, gCuotas.getdMonCuota(), "JBS-E-54", "gDtipDE.gCamCond.gPagCred.gCuotas[].dMonCuota"); // E3-03 (§7.8)

        if (gCuotas.getdVencCuo() != null)
            out.date(out.add(g, D_VENC_CUO), gCuotas.getdVencCuo());
    }

    /**
     * Lee {@code gCuotas} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCuotas.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCuotas}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCuotas read(Node node) throws SifenException {
        return XmlIn.read(node, TgCuotas::new, TgCuotasXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCuotas}: era el cuerpo de {@code TgCuotas.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCuotas el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCuotas gCuotas, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case C_MONE_CUO:
                gCuotas.setcMoneCuo(CMondT.getByName(XmlIn.text(value)));
                break;
            case D_MON_CUOTA:
                gCuotas.setdMonCuota(new BigDecimal(XmlIn.text(value)));
                break;
            case D_VENC_CUO:
                gCuotas.setdVencCuo(XmlIn.date(value));
                break;
        }
    }
}
