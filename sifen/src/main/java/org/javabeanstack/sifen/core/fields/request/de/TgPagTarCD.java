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

import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiForProPa;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;

public class TgPagTarCD extends SifenObjectBase {
    private TiDenTarj iDenTarj;
    private String dDesDenTarj;
    private String dRSProTar;
    private String dRUCProTar;
    private short dDVProTar;
    private TiForProPa iForProPa;
    private long dCodAuOpe;
    private String dNomTit;
    private short dNumTarj;

    public TiDenTarj getiDenTarj() {
        return iDenTarj;
    }

    public void setiDenTarj(TiDenTarj iDenTarj) {
        this.iDenTarj = iDenTarj;
    }

    public String getdDesDenTarj() {
        return dDesDenTarj;
    }

    public void setdDesDenTarj(String dDesDenTarj) {
        this.dDesDenTarj = dDesDenTarj;
    }

    public String getdRSProTar() {
        return dRSProTar;
    }

    public void setdRSProTar(String dRSProTar) {
        this.dRSProTar = dRSProTar;
    }

    public String getdRUCProTar() {
        return dRUCProTar;
    }

    public void setdRUCProTar(String dRUCProTar) {
        this.dRUCProTar = dRUCProTar;
    }

    public short getdDVProTar() {
        return dDVProTar;
    }

    public void setdDVProTar(short dDVProTar) {
        this.dDVProTar = dDVProTar;
    }

    public TiForProPa getiForProPa() {
        return iForProPa;
    }

    public void setiForProPa(TiForProPa iForProPa) {
        this.iForProPa = iForProPa;
    }

    public long getdCodAuOpe() {
        return dCodAuOpe;
    }

    /**
     * Carga el código de autorización con un {@code int}: no admite los códigos de 10 dígitos que pide el MT (N 6-10)
     * por encima de {@code 2147483647}; para esos está {@link #setdCodAuOpe(long)}, en la que delega.
     *
     * @param dCodAuOpe el código de autorización; 0 lo deja sin cargar.
     */
    public void setdCodAuOpe(int dCodAuOpe) {
        setdCodAuOpe((long) dCodAuOpe);
    }

    /**
     * Carga el código de autorización de la operación (MT: N 6-10), también los de 10 dígitos que no entran en un
     * {@code int} (plan JBSSIF, §7.8, ESC-90; D71, I12-02). Guarda el valor sin normalizar: 0 lo deja sin cargar (no se
     * escribe en el XML) y el largo lo controla la validación previa ({@code JBS-E-41}, de 6 a 10 dígitos).
     *
     * @param dCodAuOpe el código de autorización; 0 lo deja sin cargar.
     */
    public void setdCodAuOpe(long dCodAuOpe) {
        this.dCodAuOpe = internalRawOr(Long.class, dCodAuOpe);
    }

    public String getdNomTit() {
        return dNomTit;
    }

    public void setdNomTit(String dNomTit) {
        this.dNomTit = dNomTit;
    }

    public short getdNumTarj() {
        return dNumTarj;
    }

    public void setdNumTarj(short dNumTarj) {
        this.dNumTarj = dNumTarj;
    }
}
