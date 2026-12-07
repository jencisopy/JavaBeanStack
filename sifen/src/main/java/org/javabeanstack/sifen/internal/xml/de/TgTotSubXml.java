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
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.internal.calc.DETotals;
import org.javabeanstack.sifen.internal.calc.TotalsCalculator;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo F001 {@code gTotSub}, subtotales y totales del DE (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TgTotSub.setupSOAPElements}, sin cambios.
 *
 * <p>Los 24 totales se piden a {@code internal.calc.TotalsCalculator} en el punto donde se calculan hoy (Q56 (a)), se
 * entregan al grupo por la base interna ({@code SifenObjectBase.internalDerived}) en los mismos dos puntos que hoy y se
 * escriben leyendo los getters («Cómo vuelven los calculados al modelo desde el lote (c) de §7.2.3», puntos 7 y 8):</p>
 * <ul>
 * <li>punto 7, lo primero: los 24 en cero ({@code DETotals.zeros()}) y, si {@code dComi} es nulo, cero por su setter.
 * Es lo que hacía {@code resetValues()}, antes de leer {@code gOpeCom} y de crear {@code gTotSub}: sin {@code gOpeCom},
 * la {@code NullPointerException} sale con los totales ya en cero;</li>
 * <li>punto 8: el resultado de {@code TotalsCalculator.compute}, después de crear {@code gTotSub} y antes de su primer
 * hijo. Si el cálculo lanza (por ejemplo, E7-02: {@code dPorcDescTotal} con el divisor en cero), el elemento ya está
 * creado y el grupo se queda con los ceros del punto 7, como hoy.</li>
 * </ul>
 *
 * <p>{@code dRedon} se escribe con {@link XmlOut#rounding}, el mismo formato de {@code FieldFormatUtil.formattdCRed}
 * (hasta 4 decimales y 4 enteros). {@code dTotDesc} y {@code dDescTotal} se escriben con {@code toPlainString()}, como
 * hoy.</p>
 */
public final class TgTotSubXml {

    private static final String G_TOT_SUB = "gTotSub";
    private static final String D_SUB_EXE = "dSubExe";
    private static final String D_SUB_EXO = "dSubExo";
    private static final String D_SUB5 = "dSub5";
    private static final String D_SUB10 = "dSub10";
    private static final String D_TOT_OPE = "dTotOpe";
    private static final String D_TOT_DESC = "dTotDesc";
    private static final String D_TOT_DESC_GLOTEM = "dTotDescGlotem";
    private static final String D_TOT_ANT_ITEM = "dTotAntItem";
    private static final String D_TOT_ANT = "dTotAnt";
    private static final String D_PORC_DESC_TOTAL = "dPorcDescTotal";
    private static final String D_DESC_TOTAL = "dDescTotal";
    private static final String D_ANTICIPO = "dAnticipo";
    private static final String D_REDON = "dRedon";
    private static final String D_COMI = "dComi";
    private static final String D_TOT_GRAL_OPE = "dTotGralOpe";
    private static final String D_IVA5 = "dIVA5";
    private static final String D_IVA10 = "dIVA10";
    private static final String D_LIQ_TOT_IVA5 = "dLiqTotIVA5";
    private static final String D_LIQ_TOT_IVA10 = "dLiqTotIVA10";
    private static final String D_IVA_COMI = "dIVAComi";
    private static final String D_TOT_IVA = "dTotIVA";
    private static final String D_BASE_GRAV5 = "dBaseGrav5";
    private static final String D_BASE_GRAV10 = "dBaseGrav10";
    private static final String D_T_BAS_GRA_IVA = "dTBasGraIVA";
    private static final String D_TOTAL_GS = "dTotalGs";

    private TgTotSubXml() {
    }

    /**
     * Escribe {@code gTotSub} dentro de {@code DE} y deja en el grupo los 24 totales que escribe.
     *
     * @param gTotSub el grupo.
     * @param DE      elemento padre (A002).
     * @param iTiDE   tipo de documento (C002).
     * @param gDtipDE campos del tipo de documento (E001), con los ítems que se suman.
     * @param gOpeCom operación comercial (D010), con el impuesto, la moneda y el tipo de cambio.
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, sin {@code gOpeCom}, sin {@code gDtipDE}, o con los datos que hacen
     *                              lanzar a {@code TotalsCalculator.compute}, como hoy (el descuento nulo ya no: vale
     *                              0 desde §7.8, E2-03).
     * @throws org.javabeanstack.sifen.internal.calc.FieldRuleException en los casos de {@code TotalsCalculator.compute}
     *                              (E7-01 y E7-02, §7.8; antes, {@code ArithmeticException}).
     */
    public static void write(TgTotSub gTotSub, SOAPElement DE, TTiDE iTiDE, TgDtipDE gDtipDE, TgOpeCom gOpeCom,
                             XmlOut out) throws SOAPException {
        Objects.requireNonNull(gTotSub); // NPE antes de escribir nada, como la llamada sobre null

        // Punto 7 (resetValues() de hoy): los 24 en cero y dComi nulo a cero, antes de leer gOpeCom
        gTotSub.internalDerived(DETotals.zeros());
        // E12-01: dComi es dato de entrada; solo el nulo pasa a cero, como antes, para que dComi y dIVAComi se escriban
        if (gTotSub.getdComi() == null) {
            gTotSub.setdComi(BigDecimal.ZERO);
        }

        TTImp iTImp = gOpeCom.getiTImp();
        CMondT cMoneOpe = gOpeCom.getcMoneOpe();
        TdCondTiCam dCondTiCam = gOpeCom.getdCondTiCam();
        BigDecimal dTiCam = gOpeCom.getdTiCam();

        SOAPElement g = out.add(DE, G_TOT_SUB);

        // Punto 8. CALCULOS: internal.calc sin cambios (escalas de Scales: 2 decimales en el IVA y los subtotales
        // también en PYG, D38 a, I3-41, M3-41). Los ítems se leen de a uno, en el recorrido, como antes
        gTotSub.internalDerived(TotalsCalculator.compute(iTiDE, iTImp, cMoneOpe, dCondTiCam, dTiCam,
                gTotSub.getRedondeo(), gTotSub.getdComi(), gDtipDE.getgCamItemList(), TotalsCalculator.Line::of));

        // INSERCIONES
        if (iTiDE.getVal() != 4) {
            out.value(out.add(g, D_SUB_EXE), gTotSub.getdSubExe());
            out.value(out.add(g, D_SUB_EXO), gTotSub.getdSubExo());

            if (iTImp.getVal() == 1 || iTImp.getVal() == 5) {
                out.value(out.add(g, D_SUB5), gTotSub.getdSub5());
                out.value(out.add(g, D_SUB10), gTotSub.getdSub10());
            }
        }

        out.value(out.add(g, D_TOT_OPE), gTotSub.getdTotOpe());
        out.value(out.add(g, D_TOT_DESC), gTotSub.getdTotDesc().toPlainString());
        out.value(out.add(g, D_TOT_DESC_GLOTEM), gTotSub.getdTotDescGlotem());
        out.value(out.add(g, D_TOT_ANT_ITEM), gTotSub.getdTotAntItem());
        out.value(out.add(g, D_TOT_ANT), gTotSub.getdTotAnt());
        out.value(out.add(g, D_PORC_DESC_TOTAL), gTotSub.getdPorcDescTotal());
        out.value(out.add(g, D_DESC_TOTAL), gTotSub.getdDescTotal().toPlainString());
        out.value(out.add(g, D_ANTICIPO), gTotSub.getdAnticipo());
        // hasta 4 decimales (FieldFormatUtil.formattdCRed)
        out.rounding(out.add(g, D_REDON), gTotSub.getdRedon());

        if (iTiDE.getVal() != 4) {
            if (gTotSub.getdComi() != null)
                out.value(out.add(g, D_COMI), gTotSub.getdComi());
        }

        out.value(out.add(g, D_TOT_GRAL_OPE), gTotSub.getdTotGralOpe());

        if (iTiDE.getVal() != 4) {
            if (iTImp.getVal() == 1 || iTImp.getVal() == 5) {
                out.value(out.add(g, D_IVA5), gTotSub.getdIVA5());
                out.value(out.add(g, D_IVA10), gTotSub.getdIVA10());
            }
        }

        if (iTImp.getVal() == 1 || iTImp.getVal() == 5) {
            out.value(out.add(g, D_LIQ_TOT_IVA5), gTotSub.getdLiqTotIVA5());
            out.value(out.add(g, D_LIQ_TOT_IVA10), gTotSub.getdLiqTotIVA10());
        }

        if (iTiDE.getVal() != 4) {
            if (gTotSub.getdComi() != null)
                out.value(out.add(g, D_IVA_COMI), gTotSub.getdIVAComi());

            if (iTImp.getVal() == 1 || iTImp.getVal() == 5) {
                out.value(out.add(g, D_TOT_IVA), gTotSub.getdTotIVA());
                out.value(out.add(g, D_BASE_GRAV5), gTotSub.getdBaseGrav5());
                out.value(out.add(g, D_BASE_GRAV10), gTotSub.getdBaseGrav10());
                out.value(out.add(g, D_T_BAS_GRA_IVA), gTotSub.getdTBasGraIVA());
            }

            if (!cMoneOpe.name().equals("PYG"))
                out.value(out.add(g, D_TOTAL_GS), gTotSub.getdTotalGs());
        }
    }

    /**
     * Lee {@code gTotSub} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor vacío
     * (con el redondeo por omisión) y le carga cada hijo con {@link #readChild}. Era
     * {@code SifenObjectFactory.getFromNode(node, TgTotSub.class)}, sin reflexión (E0-11) y con la misma ruta en el error
     * de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gTotSub}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgTotSub read(Node node) throws SifenException {
        return XmlIn.read(node, TgTotSub::new, TgTotSubXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gTotSub}: era el cuerpo de {@code TgTotSub.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Los 24 calculados, que no tienen setter, van a la base interna como un
     * {@code DETotals} que reemplaza al anterior, como desde el paso (c0) de §7.2.3: el valor leído cambia su
     * componente y los otros 23 se toman de los getters del grupo, que leen la base ({@link #totals}). {@code dComi} va
     * por su setter. Después de {@code dRedon}, el flag {@code redondeo} se fija por su setter con el mismo valor que
     * asignaba la lectura vieja: nunca es nulo, así que el setter no aplica su valor por omisión. Un hijo que no
     * reconoce se ignora, como hoy.
     *
     * @param gTotSub el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgTotSub gTotSub, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_SUB_EXE:
                gTotSub.internalDerived(totals(gTotSub).dSubExe(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_SUB_EXO:
                gTotSub.internalDerived(totals(gTotSub).dSubExo(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_SUB5:
                gTotSub.internalDerived(totals(gTotSub).dSub5(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_SUB10:
                gTotSub.internalDerived(totals(gTotSub).dSub10(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_TOT_OPE:
                gTotSub.internalDerived(totals(gTotSub).dTotOpe(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_TOT_DESC:
                gTotSub.internalDerived(totals(gTotSub).dTotDesc(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_TOT_DESC_GLOTEM:
                gTotSub.internalDerived(totals(gTotSub).dTotDescGlotem(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_TOT_ANT_ITEM:
                gTotSub.internalDerived(totals(gTotSub).dTotAntItem(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_TOT_ANT:
                gTotSub.internalDerived(totals(gTotSub).dTotAnt(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_PORC_DESC_TOTAL:
                gTotSub.internalDerived(totals(gTotSub).dPorcDescTotal(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_DESC_TOTAL:
                gTotSub.internalDerived(totals(gTotSub).dDescTotal(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_ANTICIPO:
                gTotSub.internalDerived(totals(gTotSub).dAnticipo(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_REDON:
                gTotSub.internalDerived(totals(gTotSub).dRedon(new BigDecimal(XmlIn.text(value))).build());
                // §4.2 (E0-01): el flag sobrevive a la lectura; antes quedaba en true y el DE releído
                // salía redondeado (y firmado de nuevo con otros totales)
                gTotSub.setRedondeo(gTotSub.getdRedon().signum() != 0);
                break;
            case D_COMI:
                gTotSub.setdComi(new BigDecimal(XmlIn.text(value)));
                break;
            case D_TOT_GRAL_OPE:
                gTotSub.internalDerived(totals(gTotSub).dTotGralOpe(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_IVA5:
                gTotSub.internalDerived(totals(gTotSub).dIVA5(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_IVA10:
                gTotSub.internalDerived(totals(gTotSub).dIVA10(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_LIQ_TOT_IVA5:
                gTotSub.internalDerived(totals(gTotSub).dLiqTotIVA5(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_LIQ_TOT_IVA10:
                gTotSub.internalDerived(totals(gTotSub).dLiqTotIVA10(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_IVA_COMI:
                gTotSub.internalDerived(totals(gTotSub).dIVAComi(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_TOT_IVA:
                gTotSub.internalDerived(totals(gTotSub).dTotIVA(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_BASE_GRAV5:
                gTotSub.internalDerived(totals(gTotSub).dBaseGrav5(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_BASE_GRAV10:
                gTotSub.internalDerived(totals(gTotSub).dBaseGrav10(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_T_BAS_GRA_IVA:
                gTotSub.internalDerived(totals(gTotSub).dTBasGraIVA(new BigDecimal(XmlIn.text(value))).build());
                break;
            case D_TOTAL_GS:
                gTotSub.internalDerived(totals(gTotSub).dTotalGs(new BigDecimal(XmlIn.text(value))).build());
                break;
        }
    }

    /**
     * Los totales que tiene el grupo, leídos por sus 24 getters, en un armador para cambiar uno. Es lo que la lectura
     * vieja tomaba de la base ({@code TgTotSub.totals()}): los getters leen la base y, si está vacía o tiene otro
     * tipo, contestan cero, como ese método. El orden de los 24 argumentos sigue solo en {@code DETotals.Builder.build}.
     */
    private static DETotals.Builder totals(TgTotSub gTotSub) {
        return new DETotals.Builder()
                .dSubExe(gTotSub.getdSubExe())
                .dSubExo(gTotSub.getdSubExo())
                .dSub5(gTotSub.getdSub5())
                .dSub10(gTotSub.getdSub10())
                .dTotOpe(gTotSub.getdTotOpe())
                .dTotDesc(gTotSub.getdTotDesc())
                .dTotDescGlotem(gTotSub.getdTotDescGlotem())
                .dTotAntItem(gTotSub.getdTotAntItem())
                .dTotAnt(gTotSub.getdTotAnt())
                .dPorcDescTotal(gTotSub.getdPorcDescTotal())
                .dDescTotal(gTotSub.getdDescTotal())
                .dAnticipo(gTotSub.getdAnticipo())
                .dRedon(gTotSub.getdRedon())
                .dTotGralOpe(gTotSub.getdTotGralOpe())
                .dIVA5(gTotSub.getdIVA5())
                .dIVA10(gTotSub.getdIVA10())
                .dLiqTotIVA5(gTotSub.getdLiqTotIVA5())
                .dLiqTotIVA10(gTotSub.getdLiqTotIVA10())
                .dIVAComi(gTotSub.getdIVAComi())
                .dTotIVA(gTotSub.getdTotIVA())
                .dBaseGrav5(gTotSub.getdBaseGrav5())
                .dBaseGrav10(gTotSub.getdBaseGrav10())
                .dTBasGraIVA(gTotSub.getdTBasGraIVA())
                .dTotalGs(gTotSub.getdTotalGs());
    }
}
