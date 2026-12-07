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

import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTipDocAso;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.util.SifenUtil;

import java.math.BigInteger;
import java.time.LocalDate;

public class TgCamDEAsoc extends SifenObjectBase {
    private TiTipDocAso iTipDocAso;
    private String dCdCDERef;
    private String dNTimDI;
    private String dEstDocAso;
    private String dPExpDocAso;
    private String dNumDocAso;
    private TiTIpoDoc iTipoDocAso;
    private LocalDate dFecEmiDI;
    private String dNumComRet;
    private String dNumResCF;
    private TdTipCons iTipCons;
    private BigInteger dNumCons;
    private String dNumControl;
    /** H018 {@code dRucFus}: RUC fusionado del emisor del CDC asociado (NT 023; plan JBSSIF, §6.2, I0-13). */
    private String dRucFus;

    public TiTipDocAso getiTipDocAso() {
        return iTipDocAso;
    }

    public void setiTipDocAso(TiTipDocAso iTipDocAso) {
        this.iTipDocAso = iTipDocAso;
    }

    public String getdCdCDERef() {
        return dCdCDERef;
    }

    public void setdCdCDERef(String dCdCDERef) {
        this.dCdCDERef = dCdCDERef;
    }

    public String getdNTimDI() {
        return dNTimDI;
    }

    public void setdNTimDI(String dNTimDI) {
        this.dNTimDI = dNTimDI;
    }

    public String getdEstDocAso() {
        return dEstDocAso;
    }

    public void setdEstDocAso(String dEstDocAso) {
        // I7-73 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dEstDocAso = internalRawOr(String.class, dEstDocAso == null ? null : SifenUtil.leftPadDigits(dEstDocAso, 3));
    }

    public String getdPExpDocAso() {
        return dPExpDocAso;
    }

    public void setdPExpDocAso(String dPExpDocAso) {
        // I7-73 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dPExpDocAso = internalRawOr(String.class, dPExpDocAso == null ? null : SifenUtil.leftPadDigits(dPExpDocAso, 3));
    }

    public String getdNumDocAso() {
        return dNumDocAso;
    }

    public void setdNumDocAso(String dNumDocAso) {
        // I7-73 (§7.8): null queda null, como en setdDncpG (la línea base dejaba «null» acolchado)
        // I7-280: completa con ceros solo si son todos dígitos ("-1" quedaba "0-1"); si no, lo informa la regla de formato
        this.dNumDocAso = internalRawOr(String.class, dNumDocAso == null ? null : SifenUtil.leftPadDigits(dNumDocAso, 7));
    }

    public TiTIpoDoc getiTipoDocAso() {
        return iTipoDocAso;
    }

    public void setiTipoDocAso(TiTIpoDoc iTipoDocAso) {
        this.iTipoDocAso = iTipoDocAso;
    }

    public LocalDate getdFecEmiDI() {
        return dFecEmiDI;
    }

    public void setdFecEmiDI(LocalDate dFecEmiDI) {
        this.dFecEmiDI = dFecEmiDI;
    }

    public String getdNumComRet() {
        return dNumComRet;
    }

    public void setdNumComRet(String dNumComRet) {
        this.dNumComRet = dNumComRet;
    }

    public String getdNumResCF() {
        return dNumResCF;
    }

    public void setdNumResCF(String dNumResCF) {
        this.dNumResCF = dNumResCF;
    }

    public TdTipCons getiTipCons() {
        return iTipCons;
    }

    public void setiTipCons(TdTipCons iTipCons) {
        this.iTipCons = iTipCons;
    }

    public BigInteger getdNumCons() {
        return dNumCons;
    }

    public void setdNumCons(BigInteger dNumCons) {
        this.dNumCons = dNumCons;
    }

    public String getdNumControl() {
        return dNumControl;
    }

    public void setdNumControl(String dNumControl) {
        this.dNumControl = dNumControl;
    }

    /**
     * Devuelve el RUC fusionado ({@code dRucFus}, H018, NT 023).
     *
     * @return el RUC sin DV, o {@code null} si no se cargó.
     */
    public String getdRucFus() {
        return dRucFus;
    }

    /**
     * Fija el RUC fusionado ({@code dRucFus}, H018, A3-8, NT 023): obligatorio cuando el CDC asociado es de un RUC
     * fusionado, y solo en nota de crédito, nota de débito o nota de remisión (H018a).
     *
     * @param dRucFus el RUC sin DV.
     */
    public void setdRucFus(String dRucFus) {
        this.dRucFus = dRucFus;
    }
}
