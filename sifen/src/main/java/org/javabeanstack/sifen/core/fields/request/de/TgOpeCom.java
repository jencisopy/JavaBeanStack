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

import org.javabeanstack.sifen.core.types.*;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgOpeComXml;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.math.BigDecimal;
import java.util.List;

public class TgOpeCom extends SifenObjectBase {
    private TTipTra iTipTra;
    private TTImp iTImp;
    private CMondT cMoneOpe;
    private TdCondTiCam dCondTiCam; // opcional
    private BigDecimal dTiCam;
    private TiCondAnt iCondAnt;
    /** D030 {@code gOblAfe}, 0 a 11 (NT 018; plan JBSSIF, §6.1, I0-01). */
    private List<TgOblAfe> gOblAfeList;

    public void setupSOAPElements(SOAPElement gDatGralOpe, TTiDE iTiDE) throws SOAPException {
        TgOpeComXml.write(this, gDatGralOpe, iTiDE, new XmlOut());
    }

    public TTipTra getiTipTra() {
        return iTipTra;
    }

    public void setiTipTra(TTipTra iTipTra) {
        this.iTipTra = iTipTra;
    }

    public TTImp getiTImp() {
        return iTImp;
    }

    public void setiTImp(TTImp iTImp) {
        this.iTImp = iTImp;
    }

    public CMondT getcMoneOpe() {
        return cMoneOpe;
    }

    public void setcMoneOpe(CMondT cMoneOpe) {
        this.cMoneOpe = cMoneOpe;
    }

    public TdCondTiCam getdCondTiCam() {
        return dCondTiCam;
    }

    public void setdCondTiCam(TdCondTiCam dCondTiCam) {
        this.dCondTiCam = dCondTiCam;
    }

    public BigDecimal getdTiCam() {
        return dTiCam;
    }

    public void setdTiCam(BigDecimal dTiCam) {
        this.dTiCam = dTiCam;
    }

    public TiCondAnt getiCondAnt() {
        return iCondAnt;
    }

    public void setiCondAnt(TiCondAnt iCondAnt) {
        this.iCondAnt = iCondAnt;
    }

    /**
     * Devuelve las obligaciones afectadas ({@code gOblAfe}, D030, NT 018).
     *
     * @return la lista, o {@code null} si no se cargó ninguna.
     */
    public List<TgOblAfe> getgOblAfeList() {
        return gOblAfeList;
    }

    /**
     * Fija las obligaciones afectadas ({@code gOblAfe}, D030, NT 018): de 0 a 11, sin códigos repetidos (D031a, NT 022).
     *
     * @param gOblAfeList la lista; {@code null} o vacía para no informar ninguna.
     */
    public void setgOblAfeList(List<TgOblAfe> gOblAfeList) {
        this.gOblAfeList = gOblAfeList;
    }
}