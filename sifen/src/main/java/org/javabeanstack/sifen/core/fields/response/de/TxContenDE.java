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
package org.javabeanstack.sifen.core.fields.response.de;

import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;

/**
 * Contenido del DE consultado ({@code xContenDE}) de la respuesta de SIFEN a la consulta de un DE por CDC.
 *
 * <p>Lo expone {@link org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE#getxContenDE()}, deprecada en
 * favor de {@link org.javabeanstack.sifen.ISifenClient} (D42): por eso se mantiene sin cambios de firma en 2.x y se
 * retira en 3.0 con ella; no recibe operaciones nuevas (ESC-33, I8-28). Su reemplazo es
 * {@link org.javabeanstack.sifen.api.DEQueryResult}.</p>
 */
public class TxContenDE extends SifenObjectBase {
    // Los datos sin setter de esta respuesta los carga la lectura y se guardan en la base (plan JBSSIF, §7.2.4,
    // I7-74, paso (r0)); los getters leen de ahí.

    public DocumentoElectronico getDE() {
        return internalRead("DE", DocumentoElectronico.class);
    }

    public String getdProtAut() {
        return internalRead("dProtAut", String.class);
    }

    public TxContenEv getxContEv() {
        return internalRead("xContEv", TxContenEv.class);
    }
}