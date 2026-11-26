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
import org.javabeanstack.sifen.internal.calc.ValorItemAmounts;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.response.SifenObjectFactory;
import org.javabeanstack.sifen.internal.util.ResponseUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgValorItemXml;
import org.w3c.dom.Node;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.math.BigDecimal;

/**
 * Grupo E720 {@code gValorItem}: precio, tipo de cambio y total bruto del ítem.
 *
 * <p>Fase 7 (plan JBSSIF, paso (c0) de §7.2.3, D60): {@code dTotBruOpeItem}, que no tiene setter, no es un campo: vive
 * en la base interna ({@code SifenObjectBase.internalDerived}) como un {@code internal.calc.ValorItemAmounts}, y su
 * getter lee de ahí. Cada asignación de antes reemplaza ese objeto en la misma línea.</p>
 *
 * <p>Desde que el lote (c) de §7.2.3 delega, el armado es el de {@code internal.xml.de.TgValorItemXml}, que pide el
 * calculado a {@code internal.calc} y lo entrega por la base; acá lo reemplaza solo la lectura del XML.</p>
 */
public class TgValorItem extends SifenObjectBase {
    private BigDecimal dPUniProSer;
    private BigDecimal dTiCamIt;
    private TgValorRestaItem gValorRestaItem;

    public void setupSOAPElements(SOAPElement gCamItem, TTiDE iTiDE, TdCondTiCam dCondTiCam, TTImp iTImp, BigDecimal dCantProSer, CMondT cMoneOpe) throws SOAPException {
        TgValorItemXml.write(this, gCamItem, iTiDE, dCondTiCam, iTImp, dCantProSer, cMoneOpe, new XmlOut());
    }

    @Override
    public void setValueFromChildNode(Node value) throws SifenException {
        switch (value.getLocalName()) {
            case "dPUniProSer":
                this.dPUniProSer = new BigDecimal(ResponseUtil.getTextValue(value));
                break;
            case "dTiCamIt":
                this.dTiCamIt = new BigDecimal(ResponseUtil.getTextValue(value));
                break;
            case "dTotBruOpeItem":
                internalDerived(new ValorItemAmounts(new BigDecimal(ResponseUtil.getTextValue(value))));
                break;
            case "gValorRestaItem":
                this.gValorRestaItem = SifenObjectFactory.getFromNode(value, TgValorRestaItem.class);
                break;
        }
    }

    public BigDecimal getdPUniProSer() {
        return dPUniProSer;
    }

    public void setdPUniProSer(BigDecimal dPUniProSer) {
        this.dPUniProSer = dPUniProSer;
    }

    public BigDecimal getdTiCamIt() {
        return dTiCamIt;
    }

    public void setdTiCamIt(BigDecimal dTiCamIt) {
        this.dTiCamIt = dTiCamIt;
    }

    public BigDecimal getdTotBruOpeItem() {
        return amounts().dTotBruOpeItem();
    }

    /**
     * Lo calculado que guarda la base; con la base vacía, o con un objeto de otro tipo, lo de un grupo recién creado
     * ({@code dTotBruOpeItem} nulo). Nunca lanza.
     */
    private ValorItemAmounts amounts() {
        return internalDerived() instanceof ValorItemAmounts a ? a : new ValorItemAmounts(null);
    }

    public TgValorRestaItem getgValorRestaItem() {
        return gValorRestaItem;
    }

    public void setgValorRestaItem(TgValorRestaItem gValorRestaItem) {
        this.gValorRestaItem = gValorRestaItem;
    }
}
