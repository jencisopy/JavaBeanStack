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
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E001 {@code gDtipDE}, campos específicos por tipo de documento (plan JBSSIF, Fase 7, §7.2.3, lote (c); I7-41).
 * Era la escritura de {@code TgDtipDE.setupSOAPElements}, sin cambios. Escribe sus hijos con la clase {@code Xml} de
 * cada uno: los del lote (b) ({@link TgCamFEXml}, {@link TgCamAEXml}, {@link TgCamNCDEXml}, {@link TgCamNREXml},
 * {@link TgCamCondXml}, {@link TgCamEspXml} y {@link TgTranspXml}) y los ítems ({@link TgCamItemXml}), que van entre
 * la condición y los sectores. Por eso esta clase es del lote (c) y no del (b).
 *
 * <p>Como el armado de hoy, lee el tipo de operación ({@code iTiOpe}) antes de crear {@code gDtipDE}. No recibe el
 * {@code GenerationCtx} que el armado de hoy pasa a los ítems sin leerlo (ver {@link TgCamItemXml}).</p>
 */
public final class TgDtipDEXml {

    private static final String G_DTIP_DE = "gDtipDE";
    private static final String G_CAM_FE = "gCamFE";
    private static final String G_CAM_AE = "gCamAE";
    private static final String G_CAM_NCDE = "gCamNCDE";
    private static final String G_CAM_NRE = "gCamNRE";
    private static final String G_CAM_COND = "gCamCond";
    private static final String G_CAM_ITEM = "gCamItem";
    private static final String G_CAM_ESP = "gCamEsp";
    private static final String G_TRANSP = "gTransp";

    private TgDtipDEXml() {
    }

    /**
     * Escribe {@code gDtipDE} dentro de {@code DE}: el grupo de su tipo de documento (1 factura, 4 autofactura, 5 y 6
     * notas de crédito y débito, 7 nota de remisión), la condición (1 y 4), los ítems, los sectores si hay y el
     * transporte (7, o 1 con {@code gTransp}).
     *
     * @param gDtipDE     el grupo.
     * @param DE          elemento padre (A001).
     * @param iTiDE       tipo de documento (C002).
     * @param gDatGralOpe datos generales; de él salen el tipo de operación (D202) y lo que leen los ítems.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, sin {@code gDatRec}, sin {@code iTiDE}, sin el grupo de su tipo de
     *                              documento, sin la lista de ítems o con un ítem nulo, o lo que lancen los hijos,
     *                              como hoy.
     */
    public static void write(TgDtipDE gDtipDE, SOAPElement DE, TTiDE iTiDE, TdDatGralOpe gDatGralOpe, XmlOut out)
            throws SOAPException {
        Objects.requireNonNull(gDtipDE); // NPE antes de escribir nada, como la llamada sobre null
        TiTiOpe iTiOpe = gDatGralOpe.getgDatRec().getiTiOpe(); // antes de crear gDtipDE, como hoy (I7-41)

        SOAPElement g = out.add(DE, G_DTIP_DE);
        if (iTiDE.getVal() == 1)
            TgCamFEXml.write(gDtipDE.getgCamFE(), g, iTiOpe, out);
        else if (iTiDE.getVal() == 4)
            TgCamAEXml.write(gDtipDE.getgCamAE(), g, out);
        else if (iTiDE.getVal() == 5 || iTiDE.getVal() == 6)
            TgCamNCDEXml.write(gDtipDE.getgCamNCDE(), g, out);
        else if (iTiDE.getVal() == 7)
            TgCamNREXml.write(gDtipDE.getgCamNRE(), g, out);

        if (iTiDE.getVal() == 1 || iTiDE.getVal() == 4)
            TgCamCondXml.write(gDtipDE.getgCamCond(), g, out);

        for (TgCamItem gCamItem : gDtipDE.getgCamItemList()) {
            TgCamItemXml.write(gCamItem, g, iTiDE, gDatGralOpe, out);
        }

        if (gDtipDE.getgCamEsp() != null)
            TgCamEspXml.write(gDtipDE.getgCamEsp(), g, out);

        // E7-17: el motivo de la remisión solo cuenta en la remisión; un gCamNRE ajeno en una factura no se escribe y no
        // puede llevar dNuDespImp (motivo 5) a su gTransp
        if (iTiDE.getVal() == 7 || (iTiDE.getVal() == 1 && gDtipDE.getgTransp() != null))
            TgTranspXml.write(gDtipDE.getgTransp(), g, iTiDE,
                    iTiDE.getVal() == 7 && gDtipDE.getgCamNRE() != null ? gDtipDE.getgCamNRE().getiMotEmiNR() : null, out);
    }

    /**
     * Lee {@code gDtipDE} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgDtipDE.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gDtipDE}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgDtipDE read(Node node) throws SifenException {
        return XmlIn.read(node, TgDtipDE::new, TgDtipDEXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gDtipDE}: era el cuerpo de {@code TgDtipDE.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gDtipDE el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgDtipDE gDtipDE, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case G_CAM_FE:
                gDtipDE.setgCamFE(TgCamFEXml.read(value));
                break;
            case G_CAM_AE:
                gDtipDE.setgCamAE(TgCamAEXml.read(value));
                break;
            case G_CAM_NCDE:
                gDtipDE.setgCamNCDE(TgCamNCDEXml.read(value));
                break;
            case G_CAM_NRE:
                gDtipDE.setgCamNRE(TgCamNREXml.read(value));
                break;
            case G_CAM_COND:
                gDtipDE.setgCamCond(TgCamCondXml.read(value));
                break;
            case G_CAM_ITEM:
                {
                    List<TgCamItem> gCamItemList = gDtipDE.getgCamItemList();
                    if (gCamItemList == null) {
                        gCamItemList = new ArrayList<>();
                        gDtipDE.setgCamItemList(gCamItemList);
                    }
                    gCamItemList.add(TgCamItemXml.read(value));
                }
                break;
            case G_CAM_ESP:
                gDtipDE.setgCamEsp(TgCamEspXml.read(value));
                break;
            case G_TRANSP:
                gDtipDE.setgTransp(TgTranspXml.read(value));
                break;
        }
    }
}
