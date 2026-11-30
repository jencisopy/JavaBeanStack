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
import org.javabeanstack.sifen.core.fields.request.de.TgGrupEner;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGrupEner}, sector de energía eléctrica (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgGrupEner.setupSOAPElements}, sin cambios.
 */
public final class TgGrupEnerXml {

    private static final String G_GRUP_ENER = "gGrupEner";
    private static final String D_NRO_MED = "dNroMed";
    private static final String D_ACTIV = "dActiv";
    private static final String D_CATEG = "dCateg";
    private static final String D_LEC_ANT = "dLecAnt";
    private static final String D_LEC_ACT = "dLecAct";
    private static final String D_CON_KWH = "dConKwh";

    private TgGrupEnerXml() {
    }

    /**
     * Escribe {@code gGrupEner} dentro de {@code gCamEsp}. Cada dato va si no es nulo; la actividad, si no es 0.
     *
     * @param gGrupEner el grupo.
     * @param gCamEsp   elemento padre.
     * @param out       escritor.
     * @throws SOAPException si SAAJ no puede crear un elemento.
     */
    public static void write(TgGrupEner gGrupEner, SOAPElement gCamEsp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGrupEner); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamEsp, G_GRUP_ENER);
        if (gGrupEner.getdNroMed() != null)
            out.text(out.add(g, D_NRO_MED), gGrupEner.getdNroMed());

        if (gGrupEner.getdActiv() != 0)
            out.value(out.add(g, D_ACTIV), gGrupEner.getdActiv());

        if (gGrupEner.getdCateg() != null)
            out.text(out.add(g, D_CATEG), gGrupEner.getdCateg());

        if (gGrupEner.getdLecAnt() != null)
            out.value(out.add(g, D_LEC_ANT), gGrupEner.getdLecAnt());

        if (gGrupEner.getdLecAct() != null)
            out.value(out.add(g, D_LEC_ACT), gGrupEner.getdLecAct());

        if (gGrupEner.getdConKwh() != null)
            out.value(out.add(g, D_CON_KWH), gGrupEner.getdConKwh());
    }

    /**
     * Lee {@code gGrupEner} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgGrupEner.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gGrupEner}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgGrupEner read(Node node) throws SifenException {
        return XmlIn.read(node, TgGrupEner::new, TgGrupEnerXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gGrupEner}: era el cuerpo de {@code TgGrupEner.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gGrupEner el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgGrupEner gGrupEner, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_NRO_MED:
                gGrupEner.setdNroMed(XmlIn.text(value));
                break;
            case D_ACTIV:
                gGrupEner.setdActiv(Short.parseShort(XmlIn.text(value)));
                break;
            case D_CATEG:
                gGrupEner.setdCateg(XmlIn.text(value));
                break;
            case D_LEC_ANT:
                gGrupEner.setdLecAnt(new BigDecimal(XmlIn.text(value)));
                break;
            case D_LEC_ACT:
                gGrupEner.setdLecAct(new BigDecimal(XmlIn.text(value)));
                break;
            case D_CON_KWH:
                gGrupEner.setdConKwh(new BigDecimal(XmlIn.text(value)));
                break;
        }
    }
}
