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

import org.javabeanstack.sifen.internal.response.SifenObjectBase;

import java.time.LocalDateTime;

public class TdDatGralOpe extends SifenObjectBase {
    private LocalDateTime dFeEmiDE;
    private TgOpeCom gOpeCom;
    private TgEmis gEmis;
    private TgDatRec gDatRec;

    /**
     * Devuelve la fecha y hora de emisión ({@code dFeEmiDE}, D002): la hora civil de Asunción, sin zona, que es la que
     * escribe el XML (M3-23).
     *
     * @return la fecha de emisión, o {@code null} si no se cargó.
     */
    public LocalDateTime getdFeEmiDE() {
        return dFeEmiDE;
    }

    /**
     * Fija la fecha y hora de emisión ({@code dFeEmiDE}, D002). La librería la toma como hora civil de Asunción, sin
     * zona y sin convertirla: el valor se escribe tal cual en el XML y las reglas de plazo la comparan con el reloj de
     * Asunción (M3-23).
     *
     * @param dFeEmiDE la fecha de emisión en hora de Asunción.
     */
    public void setdFeEmiDE(LocalDateTime dFeEmiDE) {
        this.dFeEmiDE = dFeEmiDE;
    }

    public TgOpeCom getgOpeCom() {
        return gOpeCom;
    }

    public void setgOpeCom(TgOpeCom gOpeCom) {
        this.gOpeCom = gOpeCom;
    }

    public TgEmis getgEmis() {
        return gEmis;
    }

    public void setgEmis(TgEmis gEmis) {
        this.gEmis = gEmis;
    }

    public TgDatRec getgDatRec() {
        return gDatRec;
    }

    public void setgDatRec(TgDatRec gDatRec) {
        this.gDatRec = gDatRec;
    }
}