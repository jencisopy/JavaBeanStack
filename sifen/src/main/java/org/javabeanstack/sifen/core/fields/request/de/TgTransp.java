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
import org.javabeanstack.sifen.core.types.*;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.response.SifenObjectFactory;
import org.javabeanstack.sifen.internal.util.ResponseUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgTranspXml;
import org.w3c.dom.Node;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TgTransp extends SifenObjectBase {
    private TiTTrans iTipTrans;
    private TiModTrans iModTrans;
    private TiRespFlete iRespFlete;
    private TcCondNeg cCondNeg;
    private String dNuManif;
    private String dNuDespImp;
    private LocalDate dIniTras;
    private LocalDate dFinTras;
    private PaisType cPaisDest;
    private TgCamSal gCamSal;
    private List<TgCamEnt> gCamEntList;
    private List<TgVehTras> gVehTrasList;
    private TgCamTrans gCamTrans;

    public void setupSOAPElements(SOAPElement gDtipDE, TTiDE iTiDE, TiMotivTras iMotEmiNR) throws SOAPException {
        TgTranspXml.write(this, gDtipDE, iTiDE, iMotEmiNR, new XmlOut());
    }

    @Override
    public void setValueFromChildNode(Node value) throws SifenException {
        switch (value.getLocalName()) {
            case "iTipTrans":
                this.iTipTrans = TiTTrans.getByVal(Short.parseShort(ResponseUtil.getTextValue(value)));
                break;
            case "iModTrans":
                this.iModTrans = TiModTrans.getByVal(Short.parseShort(ResponseUtil.getTextValue(value)));
                break;
            case "iRespFlete":
                this.iRespFlete = TiRespFlete.getByVal(Short.parseShort(ResponseUtil.getTextValue(value)));
                break;
            case "cCondNeg":
                this.cCondNeg = TcCondNeg.getByDescription(ResponseUtil.getTextValue(value));
                break;
            case "dNuManif":
                this.dNuManif = ResponseUtil.getTextValue(value);
                break;
            case "dNuDespImp":
                this.dNuDespImp = ResponseUtil.getTextValue(value);
                break;
            case "dIniTras":
                this.dIniTras = ResponseUtil.getDateValue(value);
                break;
            case "dFinTras":
                this.dFinTras = ResponseUtil.getDateValue(value);
                break;
            case "cPaisDest":
                this.cPaisDest = PaisType.getByName(ResponseUtil.getTextValue(value));
                break;
            case "gCamSal":
                this.gCamSal = SifenObjectFactory.getFromNode(value, TgCamSal.class);
                break;
            case "gCamEnt":
                if (this.gCamEntList == null) {
                    this.gCamEntList = new ArrayList<>();
                }
                this.gCamEntList.add(SifenObjectFactory.getFromNode(value, TgCamEnt.class));
                break;
            case "gVehTras":
                if (this.gVehTrasList == null) {
                    this.gVehTrasList = new ArrayList<>();
                }
                this.gVehTrasList.add(SifenObjectFactory.getFromNode(value, TgVehTras.class));
                break;
            case "gCamTrans":
                this.gCamTrans = SifenObjectFactory.getFromNode(value, TgCamTrans.class);
                break;
        }
    }

    public TiTTrans getiTipTrans() {
        return iTipTrans;
    }

    public void setiTipTrans(TiTTrans iTipTrans) {
        this.iTipTrans = iTipTrans;
    }

    public TiModTrans getiModTrans() {
        return iModTrans;
    }

    public void setiModTrans(TiModTrans iModTrans) {
        this.iModTrans = iModTrans;
    }

    public TiRespFlete getiRespFlete() {
        return iRespFlete;
    }

    public void setiRespFlete(TiRespFlete iRespFlete) {
        this.iRespFlete = iRespFlete;
    }

    public TcCondNeg getcCondNeg() {
        return cCondNeg;
    }

    public void setcCondNeg(TcCondNeg cCondNeg) {
        this.cCondNeg = cCondNeg;
    }

    public String getdNuManif() {
        return dNuManif;
    }

    public void setdNuManif(String dNuManif) {
        this.dNuManif = dNuManif;
    }

    public String getdNuDespImp() {
        return dNuDespImp;
    }

    public void setdNuDespImp(String dNuDespImp) {
        this.dNuDespImp = dNuDespImp;
    }

    public LocalDate getdIniTras() {
        return dIniTras;
    }

    public void setdIniTras(LocalDate dIniTras) {
        this.dIniTras = dIniTras;
    }

    public LocalDate getdFinTras() {
        return dFinTras;
    }

    public void setdFinTras(LocalDate dFinTras) {
        this.dFinTras = dFinTras;
    }

    public PaisType getcPaisDest() {
        return cPaisDest;
    }

    public void setcPaisDest(PaisType cPaisDest) {
        this.cPaisDest = cPaisDest;
    }

    public TgCamSal getgCamSal() {
        return gCamSal;
    }

    public void setgCamSal(TgCamSal gCamSal) {
        this.gCamSal = gCamSal;
    }

    public List<TgCamEnt> getgCamEntList() {
        return gCamEntList;
    }

    public void setgCamEntList(List<TgCamEnt> gCamEntList) {
        this.gCamEntList = gCamEntList;
    }

    public List<TgVehTras> getgVehTrasList() {
        return gVehTrasList;
    }

    public void setgVehTrasList(List<TgVehTras> gVehTrasList) {
        this.gVehTrasList = gVehTrasList;
    }

    public TgCamTrans getgCamTrans() {
        return gCamTrans;
    }

    public void setgCamTrans(TgCamTrans gCamTrans) {
        this.gCamTrans = gCamTrans;
    }

}
