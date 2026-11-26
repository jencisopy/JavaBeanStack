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
package org.javabeanstack.sifen.core.fields.request.de;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.calc.DETotals;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.util.ResponseUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgTotSubXml;
import org.w3c.dom.Node;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.math.BigDecimal;

/**
 * Grupo F001 {@code gTotSub}: subtotales y totales del DE.
 *
 * <p>Delta del fork 2.0.0-SNAPSHOT (plan JBSSIF, §1.4.1; ficha 4 del informe de línea base):
 * campo {@code redondeo} (primero de la clase, {@code true} por omisión) y constructor
 * {@code TgTotSub(Boolean)}; en {@code setupSOAPElements}: (a) escala 2 también en PYG,
 * (b) {@code dSubExe += dBasExe} y {@code dSub10}/{@code dSub5} sin la base exenta (NT 013),
 * (c) {@code dTotDescGlotem} multiplicado por {@code dCantProSer} (NT 001), (d) {@code dTotOpe}
 * redondeado a 0 decimales en PYG y 2 en otras monedas, (e) {@code dPorcDescTotal} solo con
 * descuento global y con escala 8, (f) {@code dRedon} según {@code redondeo} (caso del redondeo SEDECO del relevamiento, E0-01),
 * (g) {@code dTotDesc} y {@code dDescTotal} con {@code toPlainString()}. Se porta tal cual (D10):
 * E0-01, E0-16, E0-17 y E0-19 quedan abiertos para las fases siguientes.</p>
 *
 * <p>Fase 4 (plan JBSSIF): el flag {@code redondeo} sobrevive a la lectura del XML —se deduce de
 * {@code dRedon} ≠ 0— y se puede fijar con {@link #setRedondeo(Boolean)} (§4.2, E0-01, M0-02); la tasa
 * del IVA se compara por valor, {@code 10.00} suma igual que {@code 10} (§4.5, E0-17); la escala de
 * cálculo es 2 en todas las monedas (D38 a, I3-41).</p>
 *
 * <p>Fase 12 (plan JBSSIF, E12-01): la comisión ({@code dComi}, F025) cargada con {@link #setdComi(BigDecimal)}
 * o leída del XML llega al XML y suma a {@code dTotGralOpe} (F014 = F008 − F013 + F025), salvo en la autofactura,
 * que no informa F025/F026. I3-20 (decisión del usuario del 2026-11-25): la comisión incluye el IVA al 10 %,
 * {@code dIVAComi} (F026) = {@code dComi / 11}, con la escala y el redondeo del IVA (2 decimales, HALF_UP; D38 a),
 * y {@code dTotIVA} (F017) lo suma.</p>
 *
 * <p>Fase 7 (plan JBSSIF, §7.2.2, I7-02): el cálculo de los totales está en {@code internal.calc.TotalsCalculator},
 * sin cambios; {@code setupSOAPElements} lo pide, guarda el resultado (en los campos hasta (c0); ver el párrafo
 * siguiente) y arma el XML como antes.</p>
 *
 * <p>Fase 7 (plan JBSSIF, paso (c0) de §7.2.3, D60): los 24 totales, que no tienen setter, no son campos: viven en la
 * base interna ({@code SifenObjectBase.internalDerived}) como un {@code internal.calc.DETotals}, y sus getters leen de
 * ahí. Un grupo nuevo, o con la base vacía, contesta los 24 en cero, como antes. Cada asignación de antes reemplaza
 * ese objeto en la misma línea. {@code redondeo} y {@code dComi} son datos de entrada y siguen como campos.</p>
 *
 * <p>Fase 7 (plan JBSSIF, lote (d) de §7.2.3): el armado del XML, con las tres entregas a la base en el mismo orden,
 * está en {@code internal.xml.de.TgTotSubXml}, que lee el grupo por sus getters; {@code setupSOAPElements} delega en
 * él. La base solo la reemplazan ese armado y la lectura.</p>
 */
public class TgTotSub extends SifenObjectBase {
    private Boolean redondeo = true;
    private BigDecimal dComi = BigDecimal.ZERO;

    /**
     * Crea el grupo con el redondeo SEDECO indicado.
     *
     * @param redondeo {@code true} aplica el redondeo (múltiplos de 50 Gs; 0,50 en otra moneda) a
     *                 {@code dTotGralOpe}; {@code false} no redondea; {@code null} redondea, como el
     *                 valor por omisión.
     */
    public TgTotSub(Boolean redondeo) {
        // I4-09: null se normaliza al valor por omisión, como en setRedondeo; getRedondeo() nunca da null
        this.redondeo = redondeo == null ? Boolean.TRUE : redondeo;
    }

    /** Crea el grupo con el redondeo SEDECO aplicado ({@code redondeo = true}, el valor por omisión). */
    public TgTotSub() {
    }

    /**
     * Indica si se aplica el redondeo SEDECO a {@code dTotGralOpe}. Por omisión {@code true}; al leer el DE
     * de un XML vale lo que dice su {@code dRedon}: distinto de cero ⇒ {@code true} (§4.2).
     *
     * <p>I4-09: el XML no guarda el flag, solo el redondeo que resultó. Un DE redondeado cuyo total era
     * múltiplo de 50 Gs (o de 0,50) se lee como «sin redondeo»: regenerarlo sin cambios da lo mismo, pero si
     * se le cambian ítems o importes el nuevo total no se redondea. Quien modifica un DE leído fija el
     * redondeo con {@link #setRedondeo(Boolean)} antes de regenerarlo.</p>
     *
     * @return el flag de redondeo.
     */
    public Boolean getRedondeo() {
        return redondeo;
    }

    /**
     * Fija si se aplica el redondeo SEDECO a {@code dTotGralOpe} (plan JBSSIF, §4.2, M0-02). Un DE con
     * total múltiplo de 50 Gs (o de 0,50) da {@code dRedon} 0 con o sin redondeo.
     *
     * @param redondeo {@code true} redondea; {@code false} no; {@code null} equivale a {@code true}, el
     *                 valor por omisión.
     */
    public void setRedondeo(Boolean redondeo) {
        this.redondeo = redondeo == null ? Boolean.TRUE : redondeo;
    }

    public void setupSOAPElements(SOAPElement DE, TTiDE iTiDE, TgDtipDE gDtipDE, TgOpeCom gOpeCom) throws SOAPException {
        TgTotSubXml.write(this, DE, iTiDE, gDtipDE, gOpeCom, new XmlOut());
    }

    @Override
    public void setValueFromChildNode(Node value) throws SifenException {
        switch (value.getLocalName()) {
            case "dSubExe":
                internalDerived(totals().toBuilder().dSubExe(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dSubExo":
                internalDerived(totals().toBuilder().dSubExo(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dSub5":
                internalDerived(totals().toBuilder().dSub5(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dSub10":
                internalDerived(totals().toBuilder().dSub10(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTotOpe":
                internalDerived(totals().toBuilder().dTotOpe(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTotDesc":
                internalDerived(totals().toBuilder().dTotDesc(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTotDescGlotem":
                internalDerived(totals().toBuilder().dTotDescGlotem(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTotAntItem":
                internalDerived(totals().toBuilder().dTotAntItem(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTotAnt":
                internalDerived(totals().toBuilder().dTotAnt(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dPorcDescTotal":
                internalDerived(totals().toBuilder().dPorcDescTotal(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dDescTotal":
                internalDerived(totals().toBuilder().dDescTotal(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dAnticipo":
                internalDerived(totals().toBuilder().dAnticipo(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dRedon":
                internalDerived(totals().toBuilder().dRedon(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                // §4.2 (E0-01): el flag sobrevive a la lectura; antes quedaba en true y el DE releído
                // salía redondeado (y firmado de nuevo con otros totales)
                this.redondeo = totals().dRedon().signum() != 0;
                break;
            case "dComi":
                this.dComi = new BigDecimal(ResponseUtil.getTextValue(value));
                break;
            case "dTotGralOpe":
                internalDerived(totals().toBuilder().dTotGralOpe(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dIVA5":
                internalDerived(totals().toBuilder().dIVA5(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dIVA10":
                internalDerived(totals().toBuilder().dIVA10(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dLiqTotIVA5":
                internalDerived(totals().toBuilder().dLiqTotIVA5(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dLiqTotIVA10":
                internalDerived(totals().toBuilder().dLiqTotIVA10(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dIVAComi":
                internalDerived(totals().toBuilder().dIVAComi(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTotIVA":
                internalDerived(totals().toBuilder().dTotIVA(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dBaseGrav5":
                internalDerived(totals().toBuilder().dBaseGrav5(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dBaseGrav10":
                internalDerived(totals().toBuilder().dBaseGrav10(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTBasGraIVA":
                internalDerived(totals().toBuilder().dTBasGraIVA(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
            case "dTotalGs":
                internalDerived(totals().toBuilder().dTotalGs(new BigDecimal(ResponseUtil.getTextValue(value))).build());
                break;
        }
    }

    private void resetValues() {
        internalDerived(DETotals.zeros());
        // E12-01: dComi es dato de entrada (setdComi o el XML leído), no un acumulado; solo el nulo pasa a
        // cero, como antes, para que dComi y dIVAComi se sigan escribiendo
        if (dComi == null) {
            dComi = BigDecimal.ZERO;
        }
    }

    public BigDecimal getdSubExe() {
        return totals().dSubExe();
    }

    public BigDecimal getdSubExo() {
        return totals().dSubExo();
    }

    public BigDecimal getdSub5() {
        return totals().dSub5();
    }

    public BigDecimal getdSub10() {
        return totals().dSub10();
    }

    public BigDecimal getdTotOpe() {
        return totals().dTotOpe();
    }

    public BigDecimal getdTotDesc() {
        return totals().dTotDesc();
    }

    public BigDecimal getdTotDescGlotem() {
        return totals().dTotDescGlotem();
    }

    public BigDecimal getdTotAntItem() {
        return totals().dTotAntItem();
    }

    public BigDecimal getdTotAnt() {
        return totals().dTotAnt();
    }

    public BigDecimal getdPorcDescTotal() {
        return totals().dPorcDescTotal();
    }

    public BigDecimal getdDescTotal() {
        return totals().dDescTotal();
    }

    public BigDecimal getdAnticipo() {
        return totals().dAnticipo();
    }

    public BigDecimal getdRedon() {
        return totals().dRedon();
    }

    public BigDecimal getdComi() {
        return dComi;
    }

    public void setdComi(BigDecimal dComi) {
        this.dComi = dComi;
    }

    public BigDecimal getdTotGralOpe() {
        return totals().dTotGralOpe();
    }

    public BigDecimal getdIVA5() {
        return totals().dIVA5();
    }

    public BigDecimal getdIVA10() {
        return totals().dIVA10();
    }

    public BigDecimal getdLiqTotIVA5() {
        return totals().dLiqTotIVA5();
    }

    public BigDecimal getdLiqTotIVA10() {
        return totals().dLiqTotIVA10();
    }

    public BigDecimal getdIVAComi() {
        return totals().dIVAComi();
    }

    public BigDecimal getdTotIVA() {
        return totals().dTotIVA();
    }

    public BigDecimal getdBaseGrav5() {
        return totals().dBaseGrav5();
    }

    public BigDecimal getdBaseGrav10() {
        return totals().dBaseGrav10();
    }

    public BigDecimal getdTBasGraIVA() {
        return totals().dTBasGraIVA();
    }

    public BigDecimal getdTotalGs() {
        return totals().dTotalGs();
    }

    /**
     * Los totales que guarda la base; con la base vacía, o con un objeto de otro tipo, los de un grupo recién creado
     * (los 24 en cero, {@link DETotals#zeros()}). Nunca lanza.
     */
    private DETotals totals() {
        return internalDerived() instanceof DETotals t ? t : DETotals.zeros();
    }
}
