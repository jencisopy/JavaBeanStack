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
import java.util.function.Function;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.internal.util.SifenUtil;

/**
 * Totales del DE (grupo F001 {@code gTotSub}; plan JBSSIF, §7.2.2): el cálculo que estaba en
 * {@code TgTotSub.setupSOAPElements}, sin cambios.
 *
 * <p>Conserva lo que el ADR deja para §7.3: las escalas mezcladas (M4-01), el {@code setScale(2)} sin redondeo de
 * los subtotales y la comisión con {@code iTImp} 3 o 4 (I3-20).</p>
 *
 * <p>Desde §7.8 (tanda de defectos): un descuento nulo vale 0 en {@code dTotDesc} y {@code dTotDescGlotem}, como en el
 * total del ítem (E2-03; antes daba {@code NullPointerException}); un subtotal que no cabe en 2 decimales —un
 * {@code dBasExe} de más decimales que el armado no recalcula— da {@link FieldRuleException} con la regla que explica
 * por qué no se recalcula ({@code E730a} en la autofactura, {@code JBS-D-03} con ISC; E7-01); y {@code dPorcDescTotal}
 * con un total más descuentos que suma 0 da {@code JBS-F-05} (E7-02). Las dos antes daban {@code ArithmeticException}.</p>
 *
 * <p>Las líneas de los ítems se leen de a una, dentro del recorrido, como antes: un dato que falta en el ítem 2
 * lanza después de lo que lanzaría el ítem 1.</p>
 */
public final class TotalsCalculator {

    private TotalsCalculator() {
    }

    /**
     * Lo que el total usa de un ítem: los importes de {@code gValorRestaItem}, la cantidad y el IVA del ítem.
     *
     * @param dTotOpeItem     EA008, sin escala.
     * @param dDescItem       EA002.
     * @param dDescGloItem    EA004.
     * @param dAntPreUniIt    EA006.
     * @param dAntGloPreUniIt EA007.
     * @param dTotOpeGs       EA009.
     * @param dCantProSer     E711.
     * @param withVat         el ítem tiene {@code gCamIVA}.
     * @param iAfecIVA        E731, o {@code null} sin {@code gCamIVA}.
     * @param dTasaIVA        E734, o {@code null} sin {@code gCamIVA}.
     * @param dLiqIVAItem     E736, o {@code null} sin {@code gCamIVA}.
     * @param dBasExe         E737, o {@code null} sin {@code gCamIVA}.
     * @param dBasGravIVA     E735, o {@code null} sin {@code gCamIVA}.
     */
    public record Line(BigDecimal dTotOpeItem, BigDecimal dDescItem, BigDecimal dDescGloItem,
                       BigDecimal dAntPreUniIt, BigDecimal dAntGloPreUniIt, BigDecimal dTotOpeGs,
                       BigDecimal dCantProSer, boolean withVat, TiAfecIVA iAfecIVA, BigDecimal dTasaIVA,
                       BigDecimal dLiqIVAItem, BigDecimal dBasExe, BigDecimal dBasGravIVA) {

        /**
         * La línea tal como está en el modelo, que es lo que leía {@code TgTotSub}.
         *
         * @param item ítem del DE.
         * @return la línea.
         * @throws NullPointerException si el ítem no tiene {@code gValorItem} o {@code gValorRestaItem}, como hoy.
         */
        public static Line of(TgCamItem item) {
            TgCamIVA gCamIVA = item.getgCamIVA();
            TgValorRestaItem r = item.getgValorItem().getgValorRestaItem();
            return of(item, r.getdTotOpeItem(), r.getdTotOpeGs(), gCamIVA,
                    gCamIVA == null ? null : gCamIVA.getdLiqIVAItem(),
                    gCamIVA == null ? null : gCamIVA.getdBasExe(),
                    gCamIVA == null ? null : gCamIVA.getdBasGravIVA());
        }

        /**
         * La línea con los importes y el IVA ya calculados (los de {@link DECalculator}) en lugar de los del modelo.
         *
         * @param item    ítem del DE (de él salen los descuentos, los anticipos, la cantidad y la afectación).
         * @param amounts importes del ítem.
         * @param vat     IVA del ítem, o {@code null} si el ítem no tiene {@code gCamIVA}.
         * @return la línea.
         */
        public static Line of(TgCamItem item, ItemAmounts amounts, VatAmounts vat) {
            return of(item, amounts.dTotOpeItem(), amounts.dTotOpeGs(), item.getgCamIVA(),
                    vat == null ? null : vat.dLiqIVAItem(),
                    vat == null ? null : vat.dBasExe(),
                    vat == null ? null : vat.dBasGravIVA());
        }

        private static Line of(TgCamItem item, BigDecimal dTotOpeItem, BigDecimal dTotOpeGs, TgCamIVA gCamIVA,
                               BigDecimal dLiqIVAItem, BigDecimal dBasExe, BigDecimal dBasGravIVA) {
            TgValorRestaItem r = item.getgValorItem().getgValorRestaItem();
            return new Line(dTotOpeItem, r.getdDescItem(), r.getdDescGloItem(), r.getdAntPreUniIt(),
                    r.getdAntGloPreUniIt(), dTotOpeGs, item.getdCantProSer(), gCamIVA != null,
                    gCamIVA == null ? null : gCamIVA.getiAfecIVA(),
                    gCamIVA == null ? null : gCamIVA.getdTasaIVA(),
                    dLiqIVAItem, dBasExe, dBasGravIVA);
        }
    }

    /**
     * Comisión que suma al total general (F025, E12-01): en la autofactura ({@code iTiDE} 4) no se informa y vale 0;
     * en los demás, la cargada, o 0 si es nula.
     *
     * @param iTiDE código del tipo de DE.
     * @param dComi comisión; puede ser {@code null}.
     * @return la comisión que suma.
     */
    public static BigDecimal commission(int iTiDE, BigDecimal dComi) {
        return iTiDE == 4 ? BigDecimal.ZERO : SifenUtil.coalesce(dComi, BigDecimal.ZERO);
    }

    /**
     * {@code dTotalGs} con tipo de cambio global (F023, {@code dCondTiCam} 1): total × tipo de cambio, sin escala.
     *
     * @param total total de la operación.
     * @param dTiCam tipo de cambio (D018).
     * @return el total en guaraníes.
     * @throws NullPointerException si falta el total o el tipo de cambio.
     */
    public static BigDecimal totalGs(BigDecimal total, BigDecimal dTiCam) {
        return total.multiply(dTiCam);
    }

    /**
     * Calcula los totales del DE.
     *
     * @param <T>        tipo de los ítems.
     * @param iTiDE      tipo de DE.
     * @param iTImp      tipo de impuesto.
     * @param cMoneOpe   moneda de la operación.
     * @param dCondTiCam condición del tipo de cambio.
     * @param dTiCam     tipo de cambio global.
     * @param redondeo   redondeo SEDECO: {@code false} no redondea; {@code true} o {@code null}, sí.
     * @param dComi      comisión; {@code TgTotSub} la pasa ya sin nulo.
     * @param items      ítems del DE.
     * @param lineOf     lectura de cada ítem; se llama una vez por ítem, en el recorrido.
     * @return los totales.
     * @throws NullPointerException     donde el armado de hoy lo lanza.
     * @throws FieldRuleException       con un {@code dBasExe} de más de 2 decimales (E7-01) o un descuento global sobre
     *                                  un total con descuentos que suma 0 (E7-02).
     */
    public static <T> DETotals compute(TTiDE iTiDE, TTImp iTImp, CMondT cMoneOpe, TdCondTiCam dCondTiCam,
                                       BigDecimal dTiCam, Boolean redondeo, BigDecimal dComi, Iterable<T> items,
                                       Function<? super T, Line> lineOf) {
        BigDecimal dSubExe = BigDecimal.ZERO;
        BigDecimal dSubExo = BigDecimal.ZERO;
        BigDecimal dSub5 = BigDecimal.ZERO;
        BigDecimal dSub10 = BigDecimal.ZERO;
        BigDecimal dTotOpe = BigDecimal.ZERO;
        BigDecimal dTotDesc = BigDecimal.ZERO;
        BigDecimal dTotDescGlotem = BigDecimal.ZERO;
        BigDecimal dTotAntItem = BigDecimal.ZERO;
        BigDecimal dTotAnt = BigDecimal.ZERO;
        BigDecimal dPorcDescTotal = BigDecimal.ZERO;
        BigDecimal dDescTotal;
        BigDecimal dAnticipo;
        BigDecimal dRedon;
        BigDecimal dTotGralOpe;
        BigDecimal dIVA5 = BigDecimal.ZERO;
        BigDecimal dIVA10 = BigDecimal.ZERO;
        BigDecimal dLiqTotIVA5 = BigDecimal.ZERO;
        BigDecimal dLiqTotIVA10 = BigDecimal.ZERO;
        BigDecimal dIVAComi = BigDecimal.ZERO;
        BigDecimal dTotIVA;
        BigDecimal dBaseGrav5 = BigDecimal.ZERO;
        BigDecimal dBaseGrav10 = BigDecimal.ZERO;
        BigDecimal dTBasGraIVA;
        BigDecimal dTotalGs = BigDecimal.ZERO;

        int scale = Scales.subtotals();

        for (T item : items) {
            Line line = lineOf.apply(item);
            BigDecimal dTotOpeItem = line.dTotOpeItem();

            dTotOpeItem = dTotOpeItem.setScale(scale, RoundingMode.HALF_UP);
            if (line.withVat()) {
                BigDecimal dLiqIVAItem = line.dLiqIVAItem();
                BigDecimal dBasExe = line.dBasExe();
                BigDecimal dBasGravIVA = line.dBasGravIVA();

                if (line.iAfecIVA().getVal() == 1 || line.iAfecIVA().getVal() == 4) {
                    // §4.5 (E0-17): por valor; con equals, una tasa 10.00 no sumaba a ningún subtotal
                    if (line.dTasaIVA().compareTo(BigDecimal.valueOf(10)) == 0) {
                        dSubExe = subtotal(dSubExe.add(dBasExe), scale, iTiDE);
                        dSub10 = subtotal(dSub10.add(dTotOpeItem.subtract(dBasExe)), scale, iTiDE);
                        dIVA10 = dIVA10.add(dLiqIVAItem);
                        dBaseGrav10 = dBaseGrav10.add(dBasGravIVA);
                        dLiqTotIVA10 = BigDecimal.ZERO;
                    } else if (line.dTasaIVA().compareTo(BigDecimal.valueOf(5)) == 0) {
                        dSubExe = subtotal(dSubExe.add(dBasExe), scale, iTiDE);
                        dSub5 = subtotal(dSub5.add(dTotOpeItem.subtract(dBasExe)), scale, iTiDE);
                        dIVA5 = dIVA5.add(dLiqIVAItem);
                        dBaseGrav5 = dBaseGrav5.add(dBasGravIVA);
                        dLiqTotIVA5 = BigDecimal.ZERO;
                    }
                } else if (line.iAfecIVA().getVal() == 2) {
                    dSubExo = dSubExo.add(dTotOpeItem);
                } else if (line.iAfecIVA().getVal() == 3) {
                    dSubExe = dSubExe.add(dTotOpeItem);
                }
            }

            if (iTiDE.getVal() == 4)
                dTotOpe = dTotOpe.add(dTotOpeItem);

            // E2-03 (§7.8): el descuento nulo vale 0, como en ItemCalculator (el coalesce envolvía el producto y no
            // evitaba la NPE); con 0 da lo mismo que con «indique 0»
            dTotDesc = dTotDesc.add(SifenUtil.coalesce(line.dDescItem(), BigDecimal.ZERO).multiply(line.dCantProSer()));
            dTotDescGlotem = dTotDescGlotem.add(SifenUtil.coalesce(line.dDescGloItem(), BigDecimal.ZERO).multiply(line.dCantProSer()));
            // E3-25 (I0-13, NT 001, F034/F035): cada anticipo por la cantidad del ítem (EA006 × E711 y
            // EA007 × E711); la línea base sumaba el unitario. Un anticipo 0 no se multiplica, para no
            // cambiar la escala del total en los DE sin anticipo (golden intactos).
            dTotAntItem = dTotAntItem.add(porCantidad(line.dAntPreUniIt(), line.dCantProSer()));
            dTotAnt = dTotAnt.add(porCantidad(line.dAntGloPreUniIt(), line.dCantProSer()));

            if (!cMoneOpe.name().equals("PYG") && dCondTiCam.getVal() == 2)
                dTotalGs = dTotalGs.add(line.dTotOpeGs());
        }

        if (iTiDE.getVal() != 4 && (iTImp.getVal() == 1 || iTImp.getVal() == 3 || iTImp.getVal() == 4 || iTImp.getVal() == 5)) {
            dTotOpe = dSub10.add(dSub5).add(dSubExo).add(dSubExe);
            dTotOpe = dTotOpe.setScale(Scales.totOpe(cMoneOpe), RoundingMode.HALF_UP);
        }
        dDescTotal = dTotDesc.add(dTotDescGlotem);
        if (dTotDescGlotem.compareTo(BigDecimal.ZERO) != 0) {
            // E7-02 (§7.8): sin base no hay porcentaje (precios en 0 con descuento global); antes, división por cero
            if (dTotOpe.add(dDescTotal).signum() == 0) {
                throw new FieldRuleException("JBS-F-05", "gTotSub.dPorcDescTotal");
            }
            dPorcDescTotal = dTotDescGlotem.multiply(BigDecimal.valueOf(100)).divide(dTotOpe.add(dDescTotal), Scales.porcDescTotal(), RoundingMode.HALF_UP);
        }
        dAnticipo = dTotAntItem.add(dTotAnt);

        // §4.2: null vale como el valor por omisión (con redondeo); la línea base daba NPE
        if (!Boolean.FALSE.equals(redondeo)) {
            dRedon = SedecoRounding.rounding(cMoneOpe, dTotOpe);
        } else {
            dRedon = BigDecimal.ZERO;
        }
        // E12-01 (Fase 12): la comisión es dato de entrada. F001: con C002 = 4 (autofactura) no se informan
        // F025/F026, así que tampoco entra al total
        BigDecimal comision = commission(iTiDE.getVal(), dComi);
        dTotGralOpe = dTotOpe.subtract(dRedon).add(comision);
        dRedon = dRedon.abs();

        if (dComi != null) {
            // I3-20 (decisión del usuario, 2026-11-25): F026 «se aplica la tasa del 10 % para comisiones» con el
            // IVA incluido en dComi, IVA = dComi / 11 (110000 → 10000.00); la línea base dividía por 1,1 (la base)
            dIVAComi = comision.divide(BigDecimal.valueOf(11), scale, RoundingMode.HALF_UP);
        }

        dTotIVA = dIVA5.add(dIVA10).subtract(dLiqTotIVA5).subtract(dLiqTotIVA10).add(dIVAComi);
        dTBasGraIVA = dBaseGrav5.add(dBaseGrav10);

        if (!cMoneOpe.name().equals("PYG") && dCondTiCam.getVal() == 1)
            dTotalGs = totalGs(dTotGralOpe, dTiCam);

        return new DETotals(dSubExe, dSubExo, dSub5, dSub10, dTotOpe, dTotDesc, dTotDescGlotem, dTotAntItem,
                dTotAnt, dPorcDescTotal, dDescTotal, dAnticipo, dRedon, dTotGralOpe, dIVA5, dIVA10, dLiqTotIVA5,
                dLiqTotIVA10, dIVAComi, dTotIVA, dBaseGrav5, dBaseGrav10, dTBasGraIVA, dTotalGs);
    }

    /**
     * Un subtotal a la escala de los subtotales, sin redondeo, como siempre (E7-01, §7.8). Solo puede no caber cuando la
     * base exenta del ítem es la que cargó el consumidor y el armado no la recalcula: en la autofactura, que no lleva
     * detalle de IVA ({@code E730a}), o con ISC, que la librería no soporta ({@code JBS-D-03}); el armado recalcula el
     * IVA en los demás casos, con 2 decimales.
     *
     * @param value el subtotal.
     * @param scale la escala de los subtotales.
     * @param iTiDE el tipo de documento.
     * @return el subtotal con la escala.
     * @throws FieldRuleException si no cabe sin redondear (antes, {@code ArithmeticException}).
     */
    private static BigDecimal subtotal(BigDecimal value, int scale, TTiDE iTiDE) {
        try {
            return value.setScale(scale);
        } catch (ArithmeticException e) {
            throw iTiDE.getVal() == 4
                    ? new FieldRuleException("E730a", "gDtipDE.gCamItem[].gCamIVA", e)
                    : new FieldRuleException("JBS-D-03", "gDatGralOpe.gOpeCom.iTImp", e);
        }
    }

    /** E3-25: anticipo unitario × cantidad; nulo o cero, cero sin escala. */
    private static BigDecimal porCantidad(BigDecimal anticipo, BigDecimal cantidad) {
        if (anticipo == null || anticipo.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return anticipo.multiply(cantidad);
    }
}
