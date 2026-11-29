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

import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgDtipDEXml;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.util.List;

public class TgDtipDE extends SifenObjectBase {
    private TgCamFE gCamFE;
    private TgCamAE gCamAE;
    private TgCamNCDE gCamNCDE;
    private TgCamNRE gCamNRE;
    private TgCamCond gCamCond;
    private List<TgCamItem> gCamItemList;
    private TgCamEsp gCamEsp;
    private TgTransp gTransp;

    public void setupSOAPElements(GenerationCtx generationCtx, SOAPElement DE, TTiDE iTiDE, TdDatGralOpe gDatGralOpe) throws SOAPException {
        TgDtipDEXml.write(this, DE, iTiDE, gDatGralOpe, new XmlOut());
    }

    public TgCamFE getgCamFE() {
        return gCamFE;
    }

    public void setgCamFE(TgCamFE gCamFE) {
        this.gCamFE = gCamFE;
    }

    public TgCamAE getgCamAE() {
        return gCamAE;
    }

    public void setgCamAE(TgCamAE gCamAE) {
        this.gCamAE = gCamAE;
    }

    public TgCamNCDE getgCamNCDE() {
        return gCamNCDE;
    }

    public void setgCamNCDE(TgCamNCDE gCamNCDE) {
        this.gCamNCDE = gCamNCDE;
    }

    public TgCamNRE getgCamNRE() {
        return gCamNRE;
    }

    public void setgCamNRE(TgCamNRE gCamNRE) {
        this.gCamNRE = gCamNRE;
    }

    public TgCamCond getgCamCond() {
        return gCamCond;
    }

    public void setgCamCond(TgCamCond gCamCond) {
        this.gCamCond = gCamCond;
    }

    public List<TgCamItem> getgCamItemList() {
        return gCamItemList;
    }

    public void setgCamItemList(List<TgCamItem> gCamItemList) {
        this.gCamItemList = gCamItemList;
    }

    public TgCamEsp getgCamEsp() {
        return gCamEsp;
    }

    public void setgCamEsp(TgCamEsp gCamEsp) {
        this.gCamEsp = gCamEsp;
    }

    public TgTransp getgTransp() {
        return gTransp;
    }

    public void setgTransp(TgTransp gTransp) {
        this.gTransp = gTransp;
    }

}
