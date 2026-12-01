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
package org.javabeanstack.sifen.internal.xml.response;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.response.BaseResponse;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Parte común de las respuestas de SIFEN, {@code dCodRes} y {@code dMsgRes} (plan JBSSIF, Fase 7, §7.2.4, renglón 4):
 * solo la lectura. {@code BaseResponse} es abstracta, así que no hay {@code read}. Llaman a {@link #readChild}:
 * <ul>
 * <li>directo, los {@code readChild} de los tres {@code Respuesta*} cuya redefinición vieja llamaba a
 * {@code super.setValueFromChildNode}: {@code RespuestaConsultaDE}, {@code RespuestaConsultaRUC} y
 * {@code RespuestaRecepcionLoteDE}; y desde §7.2.8 (punto 8 del ADR, I7-75) los de las otras tres, que hasta ahí no
 * cargaban la parte común: {@code RespuestaRecepcionDE}, {@code RespuestaRecepcionEvento} y {@code
 * RespuestaConsultaLoteDE};</li>
 * <li>por la fila {@code BaseResponse} de {@code XmlReaders} (I7-88), las subclases de {@code BaseResponse} que no
 * son de la librería. Antes heredaban la redefinición de {@code BaseResponse} o la llamaban con {@code super}, y con
 * la fila siguen leyendo {@code dCodRes} y {@code dMsgRes}. Ninguna clase de la librería pasa por esa fila.</li>
 * </ul>
 */
public final class BaseResponseXml {

    private static final String D_COD_RES = "dCodRes";
    private static final String D_MSG_RES = "dMsgRes";

    private BaseResponseXml() {
    }

    /**
     * Carga en la respuesta un hijo común: era el cuerpo de {@code BaseResponse.setValueFromChildNode}, con la misma
     * forma y el mismo orden. Los dos datos tienen setter y se cargan por él. Un hijo que no reconoce se ignora, como
     * hoy.
     *
     * @param response la respuesta que se está leyendo.
     * @param value    el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(BaseResponse response, Node value) throws SifenException {
        if (value.getLocalName().equals(D_COD_RES)) {
            response.setdCodRes(XmlIn.text(value));
        } else if (value.getLocalName().equals(D_MSG_RES)) {
            response.setdMsgRes(XmlIn.text(value));
        }
    }
}
