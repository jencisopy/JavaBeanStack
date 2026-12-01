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
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.internal.calc.ItemCalculator;
import org.javabeanstack.sifen.internal.calc.Scales;
import org.javabeanstack.sifen.internal.calc.ValorRestaItemAmounts;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo EA001 {@code gValorRestaItem}, descuentos, anticipos y valor total del ítem (plan JBSSIF, Fase 7, §7.2.3, lote
 * (c)). Era la escritura de {@code TgValorRestaItem.setupSOAPElements}, sin cambios.
 *
 * <p>Los tres calculados se piden a {@code internal.calc.ItemCalculator} en el punto donde se escriben (Q56 (a)), se
 * entregan al grupo por la base interna ({@code SifenObjectBase.internalDerived}) en el mismo punto que hoy y se
 * escriben leyendo el getter («Cómo vuelven los calculados al modelo desde el lote (c) de §7.2.3», puntos 2 a 4).
 * Cada entrega reemplaza el objeto de la base con los otros dos valores tomados de los getters del grupo:</p>
 * <ul>
 * <li>{@code dPorcDesIt}, solo con {@code dDescItem} no nulo, después de escribir {@code dDescItem};</li>
 * <li>{@code dTotOpeItem}, después de escribir {@code dAntGloPreUniIt} y antes de crear su elemento, también cuando
 * ninguna rama lo calcula y queda el valor que tenía. Con ese valor nulo, la {@code NullPointerException} sale después,
 * con el elemento ya creado (I7-31);</li>
 * <li>{@code dTotOpeGs}, solo con la condición del tipo de cambio 2, después de escribir {@code dTotOpeItem}.</li>
 * </ul>
 */
public final class TgValorRestaItemXml {

    private static final String G_VALOR_RESTA_ITEM = "gValorRestaItem";
    private static final String D_DESC_ITEM = "dDescItem";
    private static final String D_PORC_DES_IT = "dPorcDesIt";
    private static final String D_DESC_GLO_ITEM = "dDescGloItem";
    private static final String D_ANT_PRE_UNI_IT = "dAntPreUniIt";
    private static final String D_ANT_GLO_PRE_UNI_IT = "dAntGloPreUniIt";
    private static final String D_TOT_OPE_ITEM = "dTotOpeItem";
    private static final String D_TOT_OPE_GS = "dTotOpeGs";

    private TgValorRestaItemXml() {
    }

    /**
     * Escribe {@code gValorRestaItem} dentro de {@code gValorItem} y deja en el grupo los calculados que escribe.
     * {@code dTotOpeItem} queda sin escala en el grupo y se escribe con la de {@code Scales.totOpeItem} (2 en todas
     * las monedas, E0-13).
     *
     * @param gValorRestaItem el grupo.
     * @param gValorItem      elemento padre (E720).
     * @param iTiDE           tipo de documento (C002).
     * @param iTImp           tipo de impuesto afectado (D013); puede ser {@code null}.
     * @param dCondTiCam      condición del tipo de cambio (D017); puede ser {@code null}.
     * @param dTiCamIt        tipo de cambio del ítem (E725).
     * @param dPUniProSer     precio unitario (E721).
     * @param dCantProSer     cantidad del ítem (E711).
     * @param cMoneOpe        moneda de la operación (D015); puede ser {@code null}.
     * @param out             escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo; con {@code dTotOpeItem} nulo cuando ninguna rama lo calcula (I7-31);
     *                              o con los datos que hacen lanzar a {@code ItemCalculator}, como hoy.
     */
    public static void write(TgValorRestaItem gValorRestaItem, SOAPElement gValorItem, TTiDE iTiDE, TTImp iTImp,
                             TdCondTiCam dCondTiCam, BigDecimal dTiCamIt, BigDecimal dPUniProSer, BigDecimal dCantProSer,
                             CMondT cMoneOpe, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gValorRestaItem); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gValorItem, G_VALOR_RESTA_ITEM);

        if (gValorRestaItem.getdDescItem() != null) {
            out.value(out.add(g, D_DESC_ITEM), gValorRestaItem.getdDescItem());

            // Punto 2. E3-11 (§3.8, ciclo 2): con precio unitario 0 el porcentaje es 0.00
            gValorRestaItem.internalDerived(new ValorRestaItemAmounts(
                    ItemCalculator.porcDesIt(gValorRestaItem.getdDescItem(), dPUniProSer),
                    gValorRestaItem.getdTotOpeItem(), gValorRestaItem.getdTotOpeGs()));
            out.value(out.add(g, D_PORC_DES_IT), gValorRestaItem.getdPorcDesIt());
        }

        if (gValorRestaItem.getdDescGloItem() != null)
            out.value(out.add(g, D_DESC_GLO_ITEM), gValorRestaItem.getdDescGloItem());

        out.value(out.add(g, D_ANT_PRE_UNI_IT), SifenUtil.coalesce(gValorRestaItem.getdAntPreUniIt(), BigDecimal.ZERO));
        out.value(out.add(g, D_ANT_GLO_PRE_UNI_IT), SifenUtil.coalesce(gValorRestaItem.getdAntGloPreUniIt(), BigDecimal.ZERO));

        // Punto 3: sin rama que lo calcule (iTImp nulo o 2 fuera de la autofactura), queda el valor que tenía
        gValorRestaItem.internalDerived(new ValorRestaItemAmounts(gValorRestaItem.getdPorcDesIt(),
                ItemCalculator.totOpeItem(iTiDE, iTImp, dPUniProSer, dCantProSer, gValorRestaItem.getdDescItem(),
                        gValorRestaItem.getdDescGloItem(), gValorRestaItem.getdAntPreUniIt(),
                        gValorRestaItem.getdAntGloPreUniIt()).orElse(gValorRestaItem.getdTotOpeItem()),
                gValorRestaItem.getdTotOpeGs()));
        //am 22_11: en el modelo queda sin escala; se escribe con la de Scales.totOpeItem (2 en todas las monedas)
        int scale = Scales.totOpeItem(cMoneOpe);
        out.value(out.add(g, D_TOT_OPE_ITEM), gValorRestaItem.getdTotOpeItem().setScale(scale, RoundingMode.HALF_UP));

        if (dCondTiCam != null && dCondTiCam.getVal() == 2) {
            // Punto 4
            gValorRestaItem.internalDerived(new ValorRestaItemAmounts(gValorRestaItem.getdPorcDesIt(),
                    gValorRestaItem.getdTotOpeItem(), ItemCalculator.totOpeGs(gValorRestaItem.getdTotOpeItem(), dTiCamIt)));
            out.value(out.add(g, D_TOT_OPE_GS), gValorRestaItem.getdTotOpeGs());
        }
    }

    /**
     * Lee {@code gValorRestaItem} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y
     * le carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgValorRestaItem.class)},
     * sin reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gValorRestaItem}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgValorRestaItem read(Node node) throws SifenException {
        return XmlIn.read(node, TgValorRestaItem::new, TgValorRestaItemXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gValorRestaItem}: era el cuerpo de
     * {@code TgValorRestaItem.setValueFromChildNode}, con la misma forma y el mismo orden. Los datos van por los setters
     * públicos. {@code dPorcDesIt}, {@code dTotOpeItem} y {@code dTotOpeGs}, que no tienen setter, van a la base
     * interna como un {@code ValorRestaItemAmounts} que reemplaza al anterior, como desde el paso (c0) de §7.2.3: el
     * valor leído cambia su componente y los otros dos se toman de los getters del grupo, que leen la base. Un hijo que
     * no reconoce se ignora, como hoy.
     *
     * @param gValorRestaItem el grupo que se está leyendo.
     * @param value           el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgValorRestaItem gValorRestaItem, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_DESC_ITEM:
                gValorRestaItem.setdDescItem(new BigDecimal(XmlIn.text(value)));
                break;
            case D_PORC_DES_IT:
                gValorRestaItem.internalDerived(new ValorRestaItemAmounts(new BigDecimal(XmlIn.text(value)),
                        gValorRestaItem.getdTotOpeItem(), gValorRestaItem.getdTotOpeGs()));
                break;
            case D_DESC_GLO_ITEM:
                gValorRestaItem.setdDescGloItem(new BigDecimal(XmlIn.text(value)));
                break;
            case D_ANT_PRE_UNI_IT:
                gValorRestaItem.setdAntPreUniIt(new BigDecimal(XmlIn.text(value)));
                break;
            case D_ANT_GLO_PRE_UNI_IT:
                gValorRestaItem.setdAntGloPreUniIt(new BigDecimal(XmlIn.text(value)));
                break;
            case D_TOT_OPE_ITEM:
                gValorRestaItem.internalDerived(new ValorRestaItemAmounts(gValorRestaItem.getdPorcDesIt(),
                        new BigDecimal(XmlIn.text(value)), gValorRestaItem.getdTotOpeGs()));
                break;
            case D_TOT_OPE_GS:
                gValorRestaItem.internalDerived(new ValorRestaItemAmounts(gValorRestaItem.getdPorcDesIt(),
                        gValorRestaItem.getdTotOpeItem(), new BigDecimal(XmlIn.text(value))));
                break;
        }
    }
}
