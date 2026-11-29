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

import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.de.TgCamEntXml;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

public class TgCamEnt extends SifenObjectBase {
    private String dDirLocEnt;
    private short dNumCasEnt;
    private String dComp1Ent;
    private String dComp2Ent;
    private TDepartamento cDepEnt;
    private short cDisEnt;
    private String dDesDisEnt;
    private int cCiuEnt;
    private String dDesCiuEnt;
    private String dTelEnt;

    public void setupSOAPElements(SOAPElement gTransp) throws SOAPException {
        TgCamEntXml.write(this, gTransp, new XmlOut());
    }

    public String getdDirLocEnt() {
        return dDirLocEnt;
    }

    public void setdDirLocEnt(String dDirLocEnt) {
        this.dDirLocEnt = dDirLocEnt;
    }

    public short getdNumCasEnt() {
        return dNumCasEnt;
    }

    public void setdNumCasEnt(short dNumCasEnt) {
        this.dNumCasEnt = dNumCasEnt;
    }

    public String getdComp1Ent() {
        return dComp1Ent;
    }

    public void setdComp1Ent(String dComp1Ent) {
        this.dComp1Ent = dComp1Ent;
    }

    public String getdComp2Ent() {
        return dComp2Ent;
    }

    public void setdComp2Ent(String dComp2Ent) {
        this.dComp2Ent = dComp2Ent;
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

    public int getcCiuEnt() {
        return cCiuEnt;
    }

    public void setcCiuEnt(int cCiuEnt) {
        this.cCiuEnt = cCiuEnt;
    }

    public String getdDesCiuEnt() {
        return dDesCiuEnt;
    }

    public void setdDesCiuEnt(String dDesCiuEnt) {
        this.dDesCiuEnt = dDesCiuEnt;
    }

    public String getdTelEnt() {
        return dTelEnt;
    }

    public void setdTelEnt(String dTelEnt) {
        this.dTelEnt = dTelEnt;
    }
}
