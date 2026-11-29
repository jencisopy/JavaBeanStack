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

import org.javabeanstack.sifen.internal.response.SifenObjectBase;

import java.time.LocalDateTime;

public class TrGeVeRetAnu extends SifenObjectBase {
    // Los datos de este evento no tienen setter: los carga la lectura y se guardan en la base (plan JBSSIF, §7.2.4,
    // I7-74, paso (r0)); los getters leen de ahí.

    public String getId() {
        return internalRead("Id", String.class);
    }

    public int getdNumTimRet() {
        Integer v = internalRead("dNumTimRet", Integer.class);
        return v == null ? 0 : v;
    }

    public String getdEstRet() {
        return internalRead("dEstRet", String.class);
    }

    public String getdPunExpRet() {
        return internalRead("dPunExpRet", String.class);
    }

    public String getdNumDocRet() {
        return internalRead("dNumDocRet", String.class);
    }

    public String getdCodConRet() {
        return internalRead("dCodConRet", String.class);
    }

    public LocalDateTime getdFeEmiRet() {
        return internalRead("dFeEmiRet", LocalDateTime.class);
    }

    public LocalDateTime getdFecAnRet() {
        return internalRead("dFecAnRet", LocalDateTime.class);
    }
}