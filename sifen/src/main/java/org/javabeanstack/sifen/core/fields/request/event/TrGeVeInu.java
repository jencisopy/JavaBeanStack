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

import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.util.SifenUtil;

public class TrGeVeInu extends SifenObjectBase {
    private int dNumTim;
    private String dEst;
    private String dPunExp;
    private String dNumIn;
    private String dNumFin;
    private TTiDE iTiDE;
    private String mOtEve;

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

    public String getdNumIn() {
        return dNumIn;
    }

    public void setdNumIn(String dNumIn) {
        // E3-06 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dNumIn = internalRawOr(String.class, dNumIn == null ? null : SifenUtil.leftPadDigits(dNumIn, 7));
    }

    public String getdNumFin() {
        return dNumFin;
    }

    public void setdNumFin(String dNumFin) {
        // E3-06 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dNumFin = internalRawOr(String.class, dNumFin == null ? null : SifenUtil.leftPadDigits(dNumFin, 7));
    }

    public TTiDE getiTiDE() {
        return iTiDE;
    }

    public void setiTiDE(TTiDE iTiDE) {
        this.iTiDE = iTiDE;
    }

    public String getmOtEve() {
        return mOtEve;
    }

    public void setmOtEve(String mOtEve) {
        this.mOtEve = mOtEve;
    }
}