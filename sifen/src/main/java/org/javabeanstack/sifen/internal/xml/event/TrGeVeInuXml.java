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
package org.javabeanstack.sifen.internal.xml.event;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento de inutilización {@code rGeVeInu} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TrGeVeInu.setupSOAPElements}, sin cambios.
 */
public final class TrGeVeInuXml {

    private static final String R_GE_VE_INU = "rGeVeInu";
    private static final String D_NUM_TIM = "dNumTim";
    private static final String D_EST = "dEst";
    private static final String D_PUN_EXP = "dPunExp";
    private static final String D_NUM_IN = "dNumIn";
    private static final String D_NUM_FIN = "dNumFin";
    private static final String I_TI_DE = "iTiDE";
    private static final String M_OT_EVE = "mOtEve";

    private TrGeVeInuXml() {
    }

    /**
     * Escribe {@code rGeVeInu} dentro de {@code gGroupTiEvt}.
     *
     * @param rGeVeInu    el evento.
     * @param gGroupTiEvt elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento o sin {@code iTiDE}, como hoy.
     */
    public static void write(TrGeVeInu rGeVeInu, SOAPElement gGroupTiEvt, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGeVeInu); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupTiEvt, R_GE_VE_INU);

        out.requiredNonZero(g, D_NUM_TIM, rGeVeInu.getdNumTim(), "JBS-EVENTO-05", "rEve.gGroupTiEvt.rGeVeInu.dNumTim"); // E3-04 (§7.8)
        out.text(out.add(g, D_EST), rGeVeInu.getdEst());
        out.text(out.add(g, D_PUN_EXP), rGeVeInu.getdPunExp());
        out.text(out.add(g, D_NUM_IN), rGeVeInu.getdNumIn());
        out.text(out.add(g, D_NUM_FIN), rGeVeInu.getdNumFin());
        out.value(out.add(g, I_TI_DE), rGeVeInu.getiTiDE().getVal());
        out.text(out.add(g, M_OT_EVE), rGeVeInu.getmOtEve());
    }

    /**
     * Lee {@code rGeVeInu} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeInu.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeVeInu}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeInu read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeInu::new, TrGeVeInuXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeVeInu}: era el cuerpo de {@code TrGeVeInu.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo; los que el setter
     * rellena con ceros o no admite, con el valor tal como vino del XML, por la carga cruda de la base
     * ({@code internalRaw}, I7-73). Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeVeInu el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeInu rGeVeInu, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_NUM_TIM:
                rGeVeInu.setdNumTim(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_EST:
                {
                    String raw = XmlIn.text(value);
                    rGeVeInu.internalRaw(raw, () -> rGeVeInu.setdEst(raw));
                }
                break;
            case D_PUN_EXP:
                {
                    String raw = XmlIn.text(value);
                    rGeVeInu.internalRaw(raw, () -> rGeVeInu.setdPunExp(raw));
                }
                break;
            case D_NUM_IN:
                {
                    String raw = XmlIn.text(value);
                    rGeVeInu.internalRaw(raw, () -> rGeVeInu.setdNumIn(raw));
                }
                break;
            case D_NUM_FIN:
                {
                    String raw = XmlIn.text(value);
                    rGeVeInu.internalRaw(raw, () -> rGeVeInu.setdNumFin(raw));
                }
                break;
            case I_TI_DE:
                rGeVeInu.setiTiDE(TTiDE.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case M_OT_EVE:
                rGeVeInu.setmOtEve(XmlIn.text(value));
                break;
        }
    }
}
