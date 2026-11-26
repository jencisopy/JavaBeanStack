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
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.internal.calc.ValorRestaItemAmounts;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.util.ResponseUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgValorRestaItemXml;
import org.w3c.dom.Node;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.math.BigDecimal;

/**
 * Grupo EA001 {@code gValorRestaItem}: descuentos, anticipos y valor total del ítem.
 *
 * <p>Delta del fork 2.0.0-SNAPSHOT (plan JBSSIF, §1.4.6; ficha 6 del informe de línea base):
 * {@code dTotOpeItem} se escribe con escala 2 también en PYG (E0-13). Se porta tal cual (D10).</p>
 *
 * <p>Fase 7 (plan JBSSIF, paso (c0) de §7.2.3, D60): {@code dPorcDesIt}, {@code dTotOpeItem} y {@code dTotOpeGs}, que
 * no tienen setter, no son campos: viven en la base interna ({@code SifenObjectBase.internalDerived}) como un
 * {@code internal.calc.ValorRestaItemAmounts}, y sus getters leen de ahí. Cada asignación de antes reemplaza ese
 * objeto en la misma línea, con los otros dos valores que ya tenía.</p>
 *
 * <p>Desde que el lote (c) de §7.2.3 delega, el armado es el de {@code internal.xml.de.TgValorRestaItemXml}, que pide
 * los calculados a {@code internal.calc} y los entrega por la base; acá los reemplaza solo la lectura del XML.</p>
 */
public class TgValorRestaItem extends SifenObjectBase {
    private BigDecimal dDescItem;
    private BigDecimal dDescGloItem;
    private BigDecimal dAntPreUniIt;
    private BigDecimal dAntGloPreUniIt;

    public TgValorRestaItem() {
        this.dDescItem = BigDecimal.ZERO;
    }

    public void setupSOAPElements(SOAPElement gValorItem, TTiDE iTiDE, TTImp iTImp, TdCondTiCam dCondTiCam, BigDecimal dTiCamIt,
                                  BigDecimal dPUniProSer, BigDecimal dCantProSer, CMondT cMoneOpe) throws SOAPException {
        TgValorRestaItemXml.write(this, gValorItem, iTiDE, iTImp, dCondTiCam, dTiCamIt, dPUniProSer, dCantProSer, cMoneOpe, new XmlOut());
    }

    @Override
    public void setValueFromChildNode(Node value) throws SifenException {
        switch (value.getLocalName()) {
            case "dDescItem":
                this.dDescItem = new BigDecimal(ResponseUtil.getTextValue(value));
                break;
            case "dPorcDesIt":
                internalDerived(new ValorRestaItemAmounts(new BigDecimal(ResponseUtil.getTextValue(value)), amounts().dTotOpeItem(), amounts().dTotOpeGs()));
                break;
            case "dDescGloItem":
                this.dDescGloItem = new BigDecimal(ResponseUtil.getTextValue(value));
                break;
            case "dAntPreUniIt":
                this.dAntPreUniIt = new BigDecimal(ResponseUtil.getTextValue(value));
                break;
            case "dAntGloPreUniIt":
                this.dAntGloPreUniIt = new BigDecimal(ResponseUtil.getTextValue(value));
                break;
            case "dTotOpeItem":
                internalDerived(new ValorRestaItemAmounts(amounts().dPorcDesIt(), new BigDecimal(ResponseUtil.getTextValue(value)), amounts().dTotOpeGs()));
                break;
            case "dTotOpeGs":
                internalDerived(new ValorRestaItemAmounts(amounts().dPorcDesIt(), amounts().dTotOpeItem(), new BigDecimal(ResponseUtil.getTextValue(value))));
                break;
        }
    }

    public BigDecimal getdDescItem() {
        return dDescItem;
    }

    public void setdDescItem(BigDecimal dDescItem) {
        this.dDescItem = dDescItem;
    }

    public BigDecimal getdPorcDesIt() {
        return amounts().dPorcDesIt();
    }

    public BigDecimal getdDescGloItem() {
        return dDescGloItem;
    }

    public void setdDescGloItem(BigDecimal dDescGloItem) {
        this.dDescGloItem = dDescGloItem;
    }

    public BigDecimal getdAntPreUniIt() {
        return dAntPreUniIt;
    }

    public void setdAntPreUniIt(BigDecimal dAntPreUniIt) {
        this.dAntPreUniIt = dAntPreUniIt;
    }

    public BigDecimal getdAntGloPreUniIt() {
        return dAntGloPreUniIt;
    }

    public void setdAntGloPreUniIt(BigDecimal dAntGloPreUniIt) {
        this.dAntGloPreUniIt = dAntGloPreUniIt;
    }

    public BigDecimal getdTotOpeItem() {
        return amounts().dTotOpeItem();
    }

    public BigDecimal getdTotOpeGs() {
        return amounts().dTotOpeGs();
    }

    /**
     * Lo calculado que guarda la base; con la base vacía, o con un objeto de otro tipo, lo de un grupo recién creado
     * (los tres nulos). Nunca lanza.
     */
    private ValorRestaItemAmounts amounts() {
        return internalDerived() instanceof ValorRestaItemAmounts a ? a : new ValorRestaItemAmounts(null, null, null);
    }
}
