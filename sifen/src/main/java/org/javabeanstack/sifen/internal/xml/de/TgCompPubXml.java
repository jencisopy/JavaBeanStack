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
import org.javabeanstack.sifen.core.fields.request.de.TgCompPub;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E020 {@code gCompPub}, compras públicas (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgCompPub.setupSOAPElements}, sin cambios.
 */
public final class TgCompPubXml {

    private static final String G_COMP_PUB = "gCompPub";
    private static final String D_MOD_CONT = "dModCont";
    private static final String D_ENT_CONT = "dEntCont";
    private static final String D_ANO_CONT = "dAnoCont";
    private static final String D_SEC_CONT = "dSecCont";
    private static final String D_FE_COD_CONT = "dFeCodCont";

    private TgCompPubXml() {
    }

    /**
     * Escribe {@code gCompPub} dentro de {@code gCamFE}. {@code dSecCont} nulo sale como el texto {@code null}, como
     * hoy.
     *
     * @param gCompPub el grupo.
     * @param gCamFE   elemento padre (E010).
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code dFeCodCont}, como hoy.
     */
    public static void write(TgCompPub gCompPub, SOAPElement gCamFE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCompPub); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamFE, G_COMP_PUB);
        out.text(out.add(g, D_MOD_CONT), gCompPub.getdModCont());
        out.requiredNonZero(g, D_ENT_CONT, gCompPub.getdEntCont(), "JBS-E-06", "gDtipDE.gCamFE.gCompPub.dEntCont"); // E3-04 (§7.8)
        out.requiredNonZero(g, D_ANO_CONT, gCompPub.getdAnoCont(), "JBS-E-07", "gDtipDE.gCamFE.gCompPub.dAnoCont"); // E3-04 (§7.8)
        out.value(out.add(g, D_SEC_CONT), gCompPub.getdSecCont());
        out.date(out.add(g, D_FE_COD_CONT), gCompPub.getdFeCodCont());
    }

    /**
     * Lee {@code gCompPub} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCompPub.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCompPub}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCompPub read(Node node) throws SifenException {
        return XmlIn.read(node, TgCompPub::new, TgCompPubXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCompPub}: era el cuerpo de {@code TgCompPub.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCompPub el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCompPub gCompPub, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_MOD_CONT:
                gCompPub.setdModCont(XmlIn.text(value));
                break;
            case D_ENT_CONT:
                gCompPub.setdEntCont(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_ANO_CONT:
                gCompPub.setdAnoCont(Short.parseShort(XmlIn.text(value)));
                break;
            case D_SEC_CONT:
                gCompPub.setdSecCont(XmlIn.text(value));
                break;
            case D_FE_COD_CONT:
                gCompPub.setdFeCodCont(XmlIn.date(value));
                break;
        }
    }
}
