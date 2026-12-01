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
package org.javabeanstack.sifen.core.beans.response;

import org.javabeanstack.sifen.core.fields.response.batch.TgResProcLote;
import org.javabeanstack.sifen.internal.response.BaseResponse;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Clase principal que contiene la respuesta de Sifen a la consulta de estado de un lote de Documentos Electrónicos.
 *
 * <p>Deprecada en favor de {@link org.javabeanstack.sifen.ISifenClient} (D42): se mantiene sin cambios de
 * firma en 2.x y se retira en 3.0; no recibe operaciones nuevas. Su reemplazo es {@link
 * org.javabeanstack.sifen.api.BatchQueryResult}.</p>
 */
public class RespuestaConsultaLoteDE extends BaseResponse {
    // Los datos sin setter de esta respuesta los carga la lectura y se guardan en la base (plan JBSSIF, §7.2.4,
    // I7-74, paso (r0)); los getters leen de ahí.
    private final List<TgResProcLote> gResProcLoteList = new ArrayList<>();

    public LocalDateTime getdFecProc() {
        return internalRead("dFecProc", LocalDateTime.class);
    }

    public String getdCodResLot() {
        return internalRead("dCodResLot", String.class);
    }

    public String getdMsgResLot() {
        return internalRead("dMsgResLot", String.class);
    }

    public List<TgResProcLote> getgResProcLoteList() {
        return gResProcLoteList;
    }
}