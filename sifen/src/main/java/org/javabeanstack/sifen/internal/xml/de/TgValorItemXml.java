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
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.internal.calc.ItemCalculator;
import org.javabeanstack.sifen.internal.calc.ValorItemAmounts;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E720 {@code gValorItem}, valores del ítem (plan JBSSIF, Fase 7, §7.2.3, lote (c)). Era la escritura de
 * {@code TgValorItem.setupSOAPElements}, sin cambios. Los descuentos, anticipos y el total del ítem (EA001
 * {@code gValorRestaItem}) se escriben con {@link TgValorRestaItemXml}.
 *
 * <p>{@code dTotBruOpeItem} se pide a {@code internal.calc.ItemCalculator} en el punto donde se escribe (Q56 (a)), se
 * entrega al grupo por la base interna ({@code SifenObjectBase.internalDerived}) en el mismo punto que hoy —después
 * de escribir {@code dPUniProSer} y, si va, {@code dTiCamIt}; antes de crear su elemento— y se escribe leyendo el
 * getter («Cómo vuelven los calculados al modelo desde el lote (c) de §7.2.3», punto 1). Si el cálculo lanza, no se
 * entrega nada (I7-29).</p>
 */
public final class TgValorItemXml {

    private static final String G_VALOR_ITEM = "gValorItem";
    private static final String D_P_UNI_PRO_SER = "dPUniProSer";
    private static final String D_TI_CAM_IT = "dTiCamIt";
    private static final String D_TOT_BRU_OPE_ITEM = "dTotBruOpeItem";
    private static final String G_VALOR_RESTA_ITEM = "gValorRestaItem";

    private TgValorItemXml() {
    }

    /**
     * Escribe {@code gValorItem} dentro de {@code gCamItem} y deja en el grupo el total bruto que escribe. El tipo de
     * cambio del ítem va solo con la condición del tipo de cambio 2 (por ítem).
     *
     * @param gValorItem  el grupo.
     * @param gCamItem    elemento padre (E700).
     * @param iTiDE       tipo de documento (C002); lo usa {@code gValorRestaItem}.
     * @param dCondTiCam  condición del tipo de cambio (D017); puede ser {@code null}.
     * @param iTImp       tipo de impuesto afectado (D013); lo usa {@code gValorRestaItem}; puede ser {@code null}.
     * @param dCantProSer cantidad del ítem (E711).
     * @param cMoneOpe    moneda de la operación (D015); puede ser {@code null}.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, sin {@code gValorRestaItem}, o con los datos que hacen lanzar a
     *                              {@code ItemCalculator.totBruOpeItem} o a {@link TgValorRestaItemXml#write}, como
     *                              hoy.
     */
    public static void write(TgValorItem gValorItem, SOAPElement gCamItem, TTiDE iTiDE, TdCondTiCam dCondTiCam,
                             TTImp iTImp, BigDecimal dCantProSer, CMondT cMoneOpe, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gValorItem); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamItem, G_VALOR_ITEM);
        out.required(g, D_P_UNI_PRO_SER, gValorItem.getdPUniProSer(), "JBS-E-80", "gDtipDE.gCamItem[].gValorItem.dPUniProSer"); // E3-03 (§7.8)

        if (dCondTiCam != null && dCondTiCam.getVal() == 2)
            out.required(g, D_TI_CAM_IT, gValorItem.getdTiCamIt(), "E725", "gDtipDE.gCamItem[].gValorItem.dTiCamIt"); // E3-03 (§7.8)

        // Punto 1: se pide a calc, se entrega por la base y se escribe desde el getter (escala 0 en PYG, 2 en otra
        // moneda; am2811)
        gValorItem.internalDerived(new ValorItemAmounts(ItemCalculator.totBruOpeItem(gValorItem.getdPUniProSer(),
                dCantProSer, cMoneOpe)));
        out.value(out.add(g, D_TOT_BRU_OPE_ITEM), gValorItem.getdTotBruOpeItem());

        TgValorRestaItemXml.write(gValorItem.getgValorRestaItem(), g, iTiDE, iTImp, dCondTiCam, gValorItem.getdTiCamIt(),
                gValorItem.getdPUniProSer(), dCantProSer, cMoneOpe, out);
    }

    /**
     * Lee {@code gValorItem} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgValorItem.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gValorItem}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de {@code gValorRestaItem}, como hoy.
     */
    public static TgValorItem read(Node node) throws SifenException {
        return XmlIn.read(node, TgValorItem::new, TgValorItemXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gValorItem}: era el cuerpo de {@code TgValorItem.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Los datos van por los setters públicos; {@code dTotBruOpeItem}, que no tiene setter,
     * va a la base interna como un {@code ValorItemAmounts}, como desde el paso (c0) de §7.2.3; {@code gValorRestaItem}
     * se lee con {@link TgValorRestaItemXml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gValorItem el grupo que se está leyendo.
     * @param value      el elemento hijo.
     * @throws SifenException lo que lanza la lectura de {@code gValorRestaItem}, como hoy.
     */
    public static void readChild(TgValorItem gValorItem, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_P_UNI_PRO_SER:
                gValorItem.setdPUniProSer(new BigDecimal(XmlIn.text(value)));
                break;
            case D_TI_CAM_IT:
                gValorItem.setdTiCamIt(new BigDecimal(XmlIn.text(value)));
                break;
            case D_TOT_BRU_OPE_ITEM:
                gValorItem.internalDerived(new ValorItemAmounts(new BigDecimal(XmlIn.text(value))));
                break;
            case G_VALOR_RESTA_ITEM:
                gValorItem.setgValorRestaItem(TgValorRestaItemXml.read(value));
                break;
        }
    }
}
