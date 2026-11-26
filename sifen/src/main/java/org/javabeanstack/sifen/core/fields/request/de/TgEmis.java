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
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipReg;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.response.SifenObjectFactory;
import org.javabeanstack.sifen.internal.util.ResponseUtil;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgEmisXml;
import org.w3c.dom.Node;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.util.ArrayList;
import java.util.List;

public class TgEmis extends SifenObjectBase {
    private String dRucEm;
    private String dDVEmi;
    private TiTipCont iTipCont;
    private TTipReg cTipReg;    // optional
    private String dNomEmi;
    private String dNomFanEmi;
    private String dDirEmi;
    private String dNumCas;
    private String dCompDir1;
    private String dCompDir2;
    private TDepartamento cDepEmi;
    private short cDisEmi;
    private String dDesDisEmi;
    private int cCiuEmi;
    private String dDesCiuEmi;
    private String dTelEmi;
    private String dEmailE;
    private String dDenSuc;
    private List<TgActEco> gActEcoList;
    private TgRespDE gRespDE;

    public void setupSOAPElements(SOAPElement gDatGralOpe) throws SOAPException {
        TgEmisXml.write(this, gDatGralOpe, new XmlOut());
    }

    @Override
    public void setValueFromChildNode(Node value) throws SifenException {
        switch (value.getLocalName()) {
            case "dRucEm":
                this.dRucEm = ResponseUtil.getTextValue(value);
                break;
            case "dDVEmi":
                this.dDVEmi = ResponseUtil.getTextValue(value);
                break;
            case "iTipCont":
                this.iTipCont = TiTipCont.getByVal(Short.parseShort(ResponseUtil.getTextValue(value)));
                break;
            case "cTipReg":
                this.cTipReg = TTipReg.getByVal(Short.parseShort(ResponseUtil.getTextValue(value)));
                break;
            case "dNomEmi":
                this.dNomEmi = ResponseUtil.getTextValue(value);
                break;
            case "dNomFanEmi":
                this.dNomFanEmi = ResponseUtil.getTextValue(value);
                break;
            case "dDirEmi":
                this.dDirEmi = ResponseUtil.getTextValue(value);
                break;
            case "dNumCas":
                this.dNumCas = ResponseUtil.getTextValue(value);
                break;
            case "dCompDir1":
                this.dCompDir1 = ResponseUtil.getTextValue(value);
                break;
            case "dCompDir2":
                this.dCompDir2 = ResponseUtil.getTextValue(value);
                break;
            case "cDepEmi":
                this.cDepEmi = TDepartamento.getByVal(Short.parseShort(ResponseUtil.getTextValue(value)));
                break;
            case "cDisEmi":
                this.cDisEmi = Short.parseShort(ResponseUtil.getTextValue(value));
                break;
            case "dDesDisEmi":
                this.dDesDisEmi = ResponseUtil.getTextValue(value);
                break;
            case "cCiuEmi":
                this.cCiuEmi = Integer.parseInt(ResponseUtil.getTextValue(value));
                break;
            case "dDesCiuEmi":
                this.dDesCiuEmi = ResponseUtil.getTextValue(value);
                break;
            case "dTelEmi":
                this.dTelEmi = ResponseUtil.getTextValue(value);
                break;
            case "dEmailE":
                this.dEmailE = ResponseUtil.getTextValue(value);
                break;
            case "dDenSuc":
                this.dDenSuc = ResponseUtil.getTextValue(value);
                break;
            case "gActEco":
                if (this.gActEcoList == null) {
                    this.gActEcoList = new ArrayList<>();
                }
                this.gActEcoList.add(SifenObjectFactory.getFromNode(value, TgActEco.class));
                break;
            case "gRespDE":
                this.gRespDE = SifenObjectFactory.getFromNode(value, TgRespDE.class);
                break;
        }
    }

    public String getdRucEm() {
        return dRucEm;
    }

    public void setdRucEm(String dRucEm) {
        this.dRucEm = dRucEm;
    }

    public String getdDVEmi() {
        return dDVEmi;
    }

    public void setdDVEmi(String dDVEmi) {
        this.dDVEmi = dDVEmi;
    }

    public TiTipCont getiTipCont() {
        return iTipCont;
    }

    public void setiTipCont(TiTipCont iTipCont) {
        this.iTipCont = iTipCont;
    }

    public TTipReg getcTipReg() {
        return cTipReg;
    }

    public void setcTipReg(TTipReg cTipReg) {
        this.cTipReg = cTipReg;
    }

    public String getdNomEmi() {
        return dNomEmi;
    }

    public void setdNomEmi(String dNomEmi) {
        this.dNomEmi = dNomEmi;
    }

    public String getdNomFanEmi() {
        return dNomFanEmi;
    }

    public void setdNomFanEmi(String dNomFanEmi) {
        this.dNomFanEmi = dNomFanEmi;
    }

    public String getdDirEmi() {
        return dDirEmi;
    }

    public void setdDirEmi(String dDirEmi) {
        this.dDirEmi = dDirEmi;
    }

    public String getdNumCas() {
        return dNumCas;
    }

    public void setdNumCas(String dNumCas) {
        this.dNumCas = dNumCas;
    }

    public String getdCompDir1() {
        return dCompDir1;
    }

    public void setdCompDir1(String dCompDir1) {
        this.dCompDir1 = dCompDir1;
    }

    public String getdCompDir2() {
        return dCompDir2;
    }

    public void setdCompDir2(String dCompDir2) {
        this.dCompDir2 = dCompDir2;
    }

    public TDepartamento getcDepEmi() {
        return cDepEmi;
    }

    public void setcDepEmi(TDepartamento cDepEmi) {
        this.cDepEmi = cDepEmi;
    }

    public short getcDisEmi() {
        return cDisEmi;
    }

    public void setcDisEmi(short cDisEmi) {
        this.cDisEmi = cDisEmi;
    }

    public String getdDesDisEmi() {
        return dDesDisEmi;
    }

    public void setdDesDisEmi(String dDesDisEmi) {
        this.dDesDisEmi = dDesDisEmi;
    }

    public int getcCiuEmi() {
        return cCiuEmi;
    }

    public void setcCiuEmi(int cCiuEmi) {
        this.cCiuEmi = cCiuEmi;
    }

    public String getdDesCiuEmi() {
        return dDesCiuEmi;
    }

    public void setdDesCiuEmi(String dDesCiuEmi) {
        this.dDesCiuEmi = dDesCiuEmi;
    }

    public String getdTelEmi() {
        return dTelEmi;
    }

    public void setdTelEmi(String dTelEmi) {
        this.dTelEmi = dTelEmi;
    }

    public String getdEmailE() {
        return dEmailE;
    }

    public void setdEmailE(String dEmailE) {
        this.dEmailE = dEmailE;
    }

    public String getdDenSuc() {
        return dDenSuc;
    }

    public void setdDenSuc(String dDenSuc) {
        this.dDenSuc = dDenSuc;
    }

    public List<TgActEco> getgActEcoList() {
        return gActEcoList;
    }

    public void setgActEcoList(List<TgActEco> gActEcoList) {
        this.gActEcoList = gActEcoList;
    }

    public TgRespDE getgRespDE() {
        return gRespDE;
    }

    public void setgRespDE(TgRespDE gRespDE) {
        this.gRespDE = gRespDE;
    }
}
