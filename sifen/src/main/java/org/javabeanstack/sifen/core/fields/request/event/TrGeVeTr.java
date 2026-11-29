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
package org.javabeanstack.sifen.core.fields.request.event;

import org.javabeanstack.sifen.core.types.*;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeTrXml;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

public class TrGeVeTr extends SifenObjectBase {
    private String Id;
    private TdMotEv dMotEv;
    private TDepartamento cDepEnt;
    private short cDisEnt;
    private String dDesDisEnt;
    private short cCiuEnt;
    private String dDesCiuEnt;
    private String dDirEnt;
    private int dNumCas;
    private String dCompDir1;
    private String dNomChof;
    private String dNumIDChof;
    private TiNatRec iNatTrans;
    private String dRucTrans;
    private String dDVTrans;
    private String dNomTrans;
    private TiTipDocRec iTipIDTrans;
    private String dNumIDTrans;
    private TiTTrans iTipTrans;
    private TiModTrans iModTrans;
    private String dTiVehTras;
    private String dMarVeh;
    private TdTipIdenVeh dTipIdenVeh;
    private String dNroIDVeh;
    private String dNroMatVeh;

    public void setupSOAPElements(SOAPElement gGroupTiEvt) throws SOAPException {
        TrGeVeTrXml.write(this, gGroupTiEvt, new XmlOut());
    }

    public String getId() {
        return Id;
    }

    public void setId(String id) {
        Id = id;
    }

    public TdMotEv getdMotEv() {
        return dMotEv;
    }

    public void setdMotEv(TdMotEv dMotEv) {
        this.dMotEv = dMotEv;
    }

    public TDepartamento getcDepEnt() {
        return cDepEnt;
    }

    public void setcDepEnt(TDepartamento cDepEnt) {
        this.cDepEnt = cDepEnt;
    }

    public short getcDisEnt() {
        return cDisEnt;
    }

    public void setcDisEnt(short cDisEnt) {
        this.cDisEnt = cDisEnt;
    }

    public String getdDesDisEnt() {
        return dDesDisEnt;
    }

    public void setdDesDisEnt(String dDesDisEnt) {
        this.dDesDisEnt = dDesDisEnt;
    }

    public short getcCiuEnt() {
        return cCiuEnt;
    }

    public void setcCiuEnt(short cCiuEnt) {
        this.cCiuEnt = cCiuEnt;
    }

    public String getdDesCiuEnt() {
        return dDesCiuEnt;
    }

    public void setdDesCiuEnt(String dDesCiuEnt) {
        this.dDesCiuEnt = dDesCiuEnt;
    }

    public String getdDirEnt() {
        return dDirEnt;
    }

    public void setdDirEnt(String dDirEnt) {
        this.dDirEnt = dDirEnt;
    }

    public int getdNumCas() {
        return dNumCas;
    }

    public void setdNumCas(int dNumCas) {
        this.dNumCas = dNumCas;
    }

    public String getdCompDir1() {
        return dCompDir1;
    }

    public void setdCompDir1(String dCompDir1) {
        this.dCompDir1 = dCompDir1;
    }

    public String getdNomChof() {
        return dNomChof;
    }

    public void setdNomChof(String dNomChof) {
        this.dNomChof = dNomChof;
    }

    public String getdNumIDChof() {
        return dNumIDChof;
    }

    public void setdNumIDChof(String dNumIDChof) {
        this.dNumIDChof = dNumIDChof;
    }

    public TiNatRec getiNatTrans() {
        return iNatTrans;
    }

    public void setiNatTrans(TiNatRec iNatTrans) {
        this.iNatTrans = iNatTrans;
    }

    public String getdRucTrans() {
        return dRucTrans;
    }

    public void setdRucTrans(String dRucTrans) {
        this.dRucTrans = dRucTrans;
    }

    public String getdDVTrans() {
        return dDVTrans;
    }

    public void setdDVTrans(String dDVTrans) {
        this.dDVTrans = dDVTrans;
    }

    public String getdNomTrans() {
        return dNomTrans;
    }

    public void setdNomTrans(String dNomTrans) {
        this.dNomTrans = dNomTrans;
    }

    public TiTipDocRec getiTipIDTrans() {
        return iTipIDTrans;
    }

    public void setiTipIDTrans(TiTipDocRec iTipIDTrans) {
        this.iTipIDTrans = iTipIDTrans;
    }

    public String getdNumIDTrans() {
        return dNumIDTrans;
    }

    public void setdNumIDTrans(String dNumIDTrans) {
        this.dNumIDTrans = dNumIDTrans;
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

    public String getdTiVehTras() {
        return dTiVehTras;
    }

    public void setdTiVehTras(String dTiVehTras) {
        this.dTiVehTras = dTiVehTras;
    }

    public String getdMarVeh() {
        return dMarVeh;
    }

    public void setdMarVeh(String dMarVeh) {
        this.dMarVeh = dMarVeh;
    }

    public TdTipIdenVeh getdTipIdenVeh() {
        return dTipIdenVeh;
    }

    public void setdTipIdenVeh(TdTipIdenVeh dTipIdenVeh) {
        this.dTipIdenVeh = dTipIdenVeh;
    }

    public String getdNroIDVeh() {
        return dNroIDVeh;
    }

    public void setdNroIDVeh(String dNroIDVeh) {
        this.dNroIDVeh = dNroIDVeh;
    }

    public String getdNroMatVeh() {
        return dNroMatVeh;
    }

    public void setdNroMatVeh(String dNroMatVeh) {
        this.dNroMatVeh = dNroMatVeh;
    }
}