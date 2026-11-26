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
package org.javabeanstack.sifen.internal.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.internal.util.SifenUtil;

/**
 * Importes de un ítem (grupos E720 {@code gValorItem} y EA001 {@code gValorRestaItem}; plan JBSSIF, §7.2.2): las
 * fórmulas que estaban en {@code TgValorItem.setupSOAPElements} y {@code TgValorRestaItem.setupSOAPElements}, y la
 * que {@code core.validation.support.DEData} tenía copiada a mano (I7-02).
 *
 * <p>Cada método es la expresión de origen, sin cambios: mismos operandos, mismo orden y mismo trato de los nulos.
 * Un operando nulo que hoy da {@code NullPointerException} lo sigue dando.</p>
 */
public final class ItemCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private ItemCalculator() {
    }

    /**
     * {@code dTotBruOpeItem} (E727): precio unitario × cantidad, con la escala de {@link Scales#totBruOpeItem}
     * (HALF_UP).
     *
     * @param dPUniProSer precio unitario (E721).
     * @param dCantProSer cantidad (E711).
     * @param cMoneOpe    moneda de la operación.
     * @return el total bruto del ítem.
     * @throws NullPointerException si falta el precio, la cantidad o la moneda, como hoy.
     */
    public static BigDecimal totBruOpeItem(BigDecimal dPUniProSer, BigDecimal dCantProSer, CMondT cMoneOpe) {
        return dPUniProSer.multiply(dCantProSer).setScale(Scales.totBruOpeItem(cMoneOpe), RoundingMode.HALF_UP);
    }

    /**
     * {@code dPorcDesIt} (EA003): descuento × 100 / precio unitario, con 2 decimales (HALF_UP). Con precio 0 da
     * {@code 0.00} (E3-11). Hoy se calcula solo cuando hay {@code dDescItem}: el llamador lo comprueba.
     *
     * @param dDescItem   descuento del ítem (EA002); no nulo.
     * @param dPUniProSer precio unitario.
     * @return el porcentaje.
     * @throws NullPointerException si falta el precio, como hoy.
     */
    public static BigDecimal porcDesIt(BigDecimal dDescItem, BigDecimal dPUniProSer) {
        return dPUniProSer.signum() == 0 ? BigDecimal.ZERO.setScale(Scales.porcDesIt())
                : dDescItem.multiply(HUNDRED).divide(dPUniProSer, Scales.porcDesIt(), RoundingMode.HALF_UP);
    }

    /**
     * {@code dTotOpeItem} (EA008) como lo calcula el armado: en la autofactura ({@code iTiDE} 4),
     * {@link #undiscountedTotal}; con {@code iTImp} 1, 3, 4 o 5, {@link #netTotal}; en otro caso no se calcula y
     * el modelo conserva el valor que tenía.
     *
     * @param iTiDE           tipo de DE (C002).
     * @param iTImp           tipo de impuesto (D013); puede ser {@code null}.
     * @param dPUniProSer     precio unitario.
     * @param dCantProSer     cantidad.
     * @param dDescItem       descuento del ítem; puede ser {@code null}.
     * @param dDescGloItem    descuento global del ítem; puede ser {@code null}.
     * @param dAntPreUniIt    anticipo del ítem; puede ser {@code null}.
     * @param dAntGloPreUniIt anticipo global del ítem; puede ser {@code null}.
     * @return el total sin escala, o vacío si el armado de hoy no lo calcula.
     * @throws NullPointerException sin tipo de DE, o sin precio o cantidad en una rama que los usa, como hoy.
     */
    public static Optional<BigDecimal> totOpeItem(TTiDE iTiDE, TTImp iTImp, BigDecimal dPUniProSer,
                                                  BigDecimal dCantProSer, BigDecimal dDescItem, BigDecimal dDescGloItem,
                                                  BigDecimal dAntPreUniIt, BigDecimal dAntGloPreUniIt) {
        if (iTiDE.getVal() == 4) {
            return Optional.of(undiscountedTotal(dPUniProSer, dCantProSer));
        } else if (iTImp != null && (iTImp.getVal() == 1 || iTImp.getVal() == 3 || iTImp.getVal() == 4 || iTImp.getVal() == 5)) {
            return Optional.of(netTotal(dPUniProSer, dCantProSer, dDescItem, dDescGloItem, dAntPreUniIt, dAntGloPreUniIt));
        }
        return Optional.empty();
    }

    /**
     * Total del ítem sin descuentos ni anticipos: precio × cantidad, sin escala (la autofactura).
     *
     * @param dPUniProSer precio unitario.
     * @param dCantProSer cantidad.
     * @return el producto.
     * @throws NullPointerException si falta el precio o la cantidad.
     */
    public static BigDecimal undiscountedTotal(BigDecimal dPUniProSer, BigDecimal dCantProSer) {
        return dPUniProSer.multiply(dCantProSer);
    }

    /**
     * Total del ítem: (precio − descuento − descuento global − anticipo − anticipo global) × cantidad, sin escala;
     * un descuento o anticipo nulo vale cero.
     *
     * @param dPUniProSer     precio unitario.
     * @param dCantProSer     cantidad.
     * @param dDescItem       descuento del ítem; puede ser {@code null}.
     * @param dDescGloItem    descuento global del ítem; puede ser {@code null}.
     * @param dAntPreUniIt    anticipo del ítem; puede ser {@code null}.
     * @param dAntGloPreUniIt anticipo global del ítem; puede ser {@code null}.
     * @return el total.
     * @throws NullPointerException si falta el precio o la cantidad.
     */
    public static BigDecimal netTotal(BigDecimal dPUniProSer, BigDecimal dCantProSer, BigDecimal dDescItem,
                                      BigDecimal dDescGloItem, BigDecimal dAntPreUniIt, BigDecimal dAntGloPreUniIt) {
        return (dPUniProSer.subtract(SifenUtil.coalesce(dDescItem, BigDecimal.ZERO))
                .subtract(SifenUtil.coalesce(dDescGloItem, BigDecimal.ZERO))
                .subtract(SifenUtil.coalesce(dAntPreUniIt, BigDecimal.ZERO))
                .subtract(SifenUtil.coalesce(dAntGloPreUniIt, BigDecimal.ZERO)))
                .multiply(dCantProSer);
    }

    /**
     * {@code dTotOpeGs} (EA009): total del ítem × tipo de cambio del ítem, sin escala.
     *
     * @param dTotOpeItem total del ítem.
     * @param dTiCamIt    tipo de cambio del ítem (E725).
     * @return el total en guaraníes.
     * @throws NullPointerException si falta el total o el tipo de cambio, como hoy.
     */
    public static BigDecimal totOpeGs(BigDecimal dTotOpeItem, BigDecimal dTiCamIt) {
        return dTotOpeItem.multiply(dTiCamIt);
    }

    /**
     * Los importes de un ítem como los deja el armado ({@code TgValorItem} y {@code TgValorRestaItem}), sin tocar
     * el modelo: los mismos cálculos, con las mismas guardas. Lo que el armado no recalcula vale lo que tiene el
     * modelo. Supone, como el armado, que el ítem tiene {@code gValorItem} con {@code gValorRestaItem}.
     *
     * @param item       ítem del DE.
     * @param iTiDE      tipo de DE.
     * @param dCondTiCam condición del tipo de cambio (D017); puede ser {@code null}.
     * @param iTImp      tipo de impuesto; puede ser {@code null}.
     * @param cMoneOpe   moneda de la operación.
     * @return los importes. Si ninguna rama calcula {@code dTotOpeItem} ({@code iTImp} nulo, o 2 fuera de la
     *         autofactura) y el modelo lo tiene en {@code null}, el {@code dTotOpeItem} del resultado es
     *         {@code null}: este método no lanza por eso, y el armado lanza la {@code NullPointerException} al
     *         escribirlo ({@code TgValorRestaItem}).
     * @throws NullPointerException si falta un dato que usan las fórmulas de este método, como el armado de hoy:
     *         el ítem, su {@code gValorItem} o su {@code gValorRestaItem}, el tipo de DE, el precio, la cantidad o
     *         la moneda; o, con {@code dCondTiCam} 2, el total del ítem o su tipo de cambio.
     */
    public static ItemAmounts compute(TgCamItem item, TTiDE iTiDE, TdCondTiCam dCondTiCam, TTImp iTImp,
                                      CMondT cMoneOpe) {
        TgValorItem v = item.getgValorItem();
        TgValorRestaItem r = v.getgValorRestaItem();
        BigDecimal dCantProSer = item.getdCantProSer();
        BigDecimal dTotBruOpeItem = totBruOpeItem(v.getdPUniProSer(), dCantProSer, cMoneOpe);
        BigDecimal dPorcDesIt = r.getdDescItem() != null ? porcDesIt(r.getdDescItem(), v.getdPUniProSer())
                : r.getdPorcDesIt();
        BigDecimal dTotOpeItem = totOpeItem(iTiDE, iTImp, v.getdPUniProSer(), dCantProSer, r.getdDescItem(),
                r.getdDescGloItem(), r.getdAntPreUniIt(), r.getdAntGloPreUniIt()).orElse(r.getdTotOpeItem());
        BigDecimal dTotOpeGs = dCondTiCam != null && dCondTiCam.getVal() == 2
                ? totOpeGs(dTotOpeItem, v.getdTiCamIt()) : r.getdTotOpeGs();
        return new ItemAmounts(dTotBruOpeItem, dPorcDesIt, dTotOpeItem, dTotOpeGs);
    }
}
