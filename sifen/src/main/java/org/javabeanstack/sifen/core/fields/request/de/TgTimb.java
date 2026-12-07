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
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.util.SifenUtil;

import java.time.LocalDate;

public class TgTimb extends SifenObjectBase {
    private TTiDE iTiDE;        // este campo engloba a iTiDE y a dDesTiDE
    private int dNumTim;        // número de timbrado
    private String dEst;        // código de establecimiento: patron ej: 001
    private String dPunExp;     // punto de expedición: patron ej: 001
    private String dNumDoc;     // número de documento: patron ej: 0192312
    private String dSerieNum;   // número de serie del timbrado (opcional)
    private LocalDate dFeIniT;  // fecha de inicio de vigencia del timbrado

    public TTiDE getiTiDE() {
        return iTiDE;
    }

    public void setiTiDE(TTiDE iTiDE) {
        this.iTiDE = iTiDE;
    }

    public int getdNumTim() {
        return dNumTim;
    }

    public void setdNumTim(int dNumTim) {
        this.dNumTim = dNumTim;
    }

    public String getdEst() {
        return dEst;
    }

    public void setdEst(String dEst) {
        // E3-06 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dEst = internalRawOr(String.class, dEst == null ? null : SifenUtil.leftPadDigits(dEst, 3));
    }

    public String getdPunExp() {
        return dPunExp;
    }

    public void setdPunExp(String dPunExp) {
        // E3-06 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dPunExp = internalRawOr(String.class, dPunExp == null ? null : SifenUtil.leftPadDigits(dPunExp, 3));
    }

    public String getdNumDoc() {
        return dNumDoc;
    }

    public void setdNumDoc(String dNumDoc) {
        // E3-06 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dNumDoc = internalRawOr(String.class, dNumDoc == null ? null : SifenUtil.leftPadDigits(dNumDoc, 7));
    }

    public String getdSerieNum() {
        return dSerieNum;
    }

    public void setdSerieNum(String dSerieNum) {
        this.dSerieNum = dSerieNum;
    }

    public LocalDate getdFeIniT() {
        return dFeIniT;
    }

    public void setdFeIniT(LocalDate dFeIniT) {
        this.dFeIniT = dFeIniT;
    }
}