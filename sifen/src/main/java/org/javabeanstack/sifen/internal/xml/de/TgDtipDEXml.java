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

import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E001 {@code gDtipDE}, campos específicos por tipo de documento (plan JBSSIF, Fase 7, §7.2.3, lote (c); I7-41).
 * Es la escritura de {@code TgDtipDE.setupSOAPElements}, sin cambios. Escribe sus hijos con la clase {@code Xml} de
 * cada uno: los del lote (b) ({@link TgCamFEXml}, {@link TgCamAEXml}, {@link TgCamNCDEXml}, {@link TgCamNREXml},
 * {@link TgCamCondXml}, {@link TgCamEspXml} y {@link TgTranspXml}) y los ítems ({@link TgCamItemXml}), que van entre
 * la condición y los sectores. Por eso esta clase es del lote (c) y no del (b).
 *
 * <p>Como el armado de hoy, lee el tipo de operación ({@code iTiOpe}) antes de crear {@code gDtipDE}. No recibe el
 * {@code GenerationCtx} que el armado de hoy pasa a los ítems sin leerlo (ver {@link TgCamItemXml}).</p>
 */
public final class TgDtipDEXml {

    private static final String G_DTIP_DE = "gDtipDE";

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

        if (iTiDE.getVal() == 7 || (iTiDE.getVal() == 1 && gDtipDE.getgTransp() != null))
            TgTranspXml.write(gDtipDE.getgTransp(), g, iTiDE,
                    gDtipDE.getgCamNRE() != null ? gDtipDE.getgCamNRE().getiMotEmiNR() : null, out);
    }
}
