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
import org.javabeanstack.sifen.core.fields.request.event.TgGroupTiEvt;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGroupTiEvt}, el tipo de evento (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TgGroupTiEvt.setupSOAPElements}, sin cambios.
 *
 * <p>Escribe un solo evento: el primero cargado, en el orden de hoy (cancelación, inutilización, notificación de
 * recepción, conformidad, disconformidad, desconocimiento, actualización de datos del transporte y nominación). Los
 * otros siete grupos del modelo no se escriben: hoy solo se leen.</p>
 *
 * <p><b>Lectura (§7.2.4, renglón 3).</b> {@link #read} y {@link #readChild} leen los quince eventos, cada uno con
 * su clase {@code Xml}: los ocho que se escriben, por sus setters, y los siete automáticos, que no tienen setter,
 * en la base del grupo (I7-74).</p>
 */
public final class TgGroupTiEvtXml {

    private static final String G_GROUP_TI_EVT = "gGroupTiEvt";
    private static final String R_GE_VE_CAN = "rGeVeCan";
    private static final String R_G_EVE_NOM = "rGEveNom";
    private static final String R_GE_VE_INU = "rGeVeInu";
    private static final String R_GE_VE_NOT_REC = "rGeVeNotRec";
    private static final String R_GE_VE_CONF = "rGeVeConf";
    private static final String R_GE_VE_DISCONF = "rGeVeDisconf";
    private static final String R_GE_VE_DESCON = "rGeVeDescon";
    private static final String R_GE_VE_TR = "rGeVeTr";
    private static final String R_GE_VE_RET_ACE = "rGeVeRetAce";
    private static final String R_GE_VE_RET_ANU = "rGeVeRetAnu";
    private static final String R_GE_VE_CCFF = "rGeVeCCFF";
    private static final String R_GE_DEV_CCFF_CUE = "rGeDevCCFFCue";
    private static final String R_GE_DEV_CCFF_DEV = "rGeDevCCFFDev";
    private static final String R_GE_VE_ANT = "rGeVeAnt";
    private static final String R_GE_VE_REM = "rGeVeRem";

    private TgGroupTiEvtXml() {
    }

    /**
     * Escribe {@code gGroupTiEvt} dentro de {@code rEve}, con el evento cargado; sin ninguno, el grupo queda vacío,
     * como hoy.
     *
     * @param gGroupTiEvt el grupo.
     * @param rEve        elemento padre.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, o con los datos que hacen lanzar al evento, como hoy.
     */
    public static void write(TgGroupTiEvt gGroupTiEvt, SOAPElement rEve, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGroupTiEvt); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(rEve, G_GROUP_TI_EVT);

        if (gGroupTiEvt.getrGeVeCan() != null) {
            TrGeVeCanXml.write(gGroupTiEvt.getrGeVeCan(), g, out);

        } else if (gGroupTiEvt.getrGeVeInu() != null) {
            TrGeVeInuXml.write(gGroupTiEvt.getrGeVeInu(), g, out);

        } else if (gGroupTiEvt.getrGeVeNotRec() != null) {
            TrGeVeNotRecXml.write(gGroupTiEvt.getrGeVeNotRec(), g, out);

        } else if (gGroupTiEvt.getrGeVeConf() != null) {
            TrGeVeConfXml.write(gGroupTiEvt.getrGeVeConf(), g, out);

        } else if (gGroupTiEvt.getrGeVeDisconf() != null) {
            TrGeVeDisconfXml.write(gGroupTiEvt.getrGeVeDisconf(), g, out);

        } else if (gGroupTiEvt.getrGeVeDescon() != null) {
            TrGeVeDesconXml.write(gGroupTiEvt.getrGeVeDescon(), g, out);

        } else if (gGroupTiEvt.getrGeVeTr() != null) {
            TrGeVeTrXml.write(gGroupTiEvt.getrGeVeTr(), g, out);

        } else if (gGroupTiEvt.getrGeVeNom() != null) {
            TrGeVeNomXml.write(gGroupTiEvt.getrGeVeNom(), g, out);
        }
    }

    /**
     * Lee {@code gGroupTiEvt} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgGroupTiEvt.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gGroupTiEvt}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un evento, como hoy.
     */
    public static TgGroupTiEvt read(Node node) throws SifenException {
        return XmlIn.read(node, TgGroupTiEvt::new, TgGroupTiEvtXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gGroupTiEvt}: era el cuerpo de {@code TgGroupTiEvt.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los ocho eventos que se escriben por sus setters públicos y los siete automáticos,
     * que no tienen setter, en la base del grupo ({@code internalStore}, I7-74); cada evento se lee con el
     * {@code read} de su clase {@code Xml} ({@code rGeVeInu}, con la carga cruda de I7-73). Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gGroupTiEvt el grupo que se está leyendo.
     * @param value el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un evento, como hoy.
     */
    public static void readChild(TgGroupTiEvt gGroupTiEvt, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case R_GE_VE_CAN:
                gGroupTiEvt.setrGeVeCan(TrGeVeCanXml.read(value));
                break;
            case R_G_EVE_NOM:
                gGroupTiEvt.setrGeVeNom(TrGeVeNomXml.read(value));
                break;
            case R_GE_VE_INU:
                gGroupTiEvt.setrGeVeInu(TrGeVeInuXml.read(value));
                break;
            case R_GE_VE_NOT_REC:
                gGroupTiEvt.setrGeVeNotRec(TrGeVeNotRecXml.read(value));
                break;
            case R_GE_VE_CONF:
                gGroupTiEvt.setrGeVeConf(TrGeVeConfXml.read(value));
                break;
            case R_GE_VE_DISCONF:
                gGroupTiEvt.setrGeVeDisconf(TrGeVeDisconfXml.read(value));
                break;
            case R_GE_VE_DESCON:
                gGroupTiEvt.setrGeVeDescon(TrGeVeDesconXml.read(value));
                break;
            case R_GE_VE_TR:
                gGroupTiEvt.setrGeVeTr(TrGeVeTrXml.read(value));
                break;
            case R_GE_VE_RET_ACE:
                gGroupTiEvt.internalStore("rGeVeRetAce", TrGeVeRetAceXml.read(value));
                break;
            case R_GE_VE_RET_ANU:
                gGroupTiEvt.internalStore("rGeVeRetAnu", TrGeVeRetAnuXml.read(value));
                break;
            case R_GE_VE_CCFF:
                gGroupTiEvt.internalStore("rGeVeCCFF", TrGeVeCCFFXml.read(value));
                break;
            case R_GE_DEV_CCFF_CUE:
                gGroupTiEvt.internalStore("rGeDevCCFFCue", TrGeDevCCFFCueXml.read(value));
                break;
            case R_GE_DEV_CCFF_DEV:
                gGroupTiEvt.internalStore("rGeDevCCFFDev", TrGeDevCCFFDevXml.read(value));
                break;
            case R_GE_VE_ANT:
                gGroupTiEvt.internalStore("rGeVeAnt", TrGeVeAntXml.read(value));
                break;
            case R_GE_VE_REM:
                gGroupTiEvt.internalStore("rGeVeRem", TrGeVeRemXml.read(value));
                break;
        }
    }
}
