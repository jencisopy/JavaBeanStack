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

import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaRUC;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Respuesta a la consulta de un RUC, {@code rResEnviConsRuc} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la
 * lectura. Su dato propio no tiene setter y se guarda en la base (paso (r0), I7-74); lo demás es la parte común,
 * {@link BaseResponseXml}.
 */
public final class RespuestaConsultaRUCXml {

    private static final String X_CONT_RUC = "xContRUC";

    private RespuestaConsultaRUCXml() {
    }

    /**
     * Lee la respuesta desde su elemento: la crea con su constructor y le carga cada hijo con {@link #readChild}. Era
     * {@code SifenObjectFactory.getFromNode(node, RespuestaConsultaRUC.class)}, sin reflexión (E0-11).
     *
     * @param node el elemento {@code rResEnviConsRuc}.
     * @return la respuesta leída.
     * @throws SifenException no la lanza hoy: la firma es la de la lectura vieja.
     */
    public static RespuestaConsultaRUC read(Node node) throws SifenException {
        return XmlIn.read(node, RespuestaConsultaRUC::new, RespuestaConsultaRUCXml::readChild);
    }

    /**
     * Carga en la respuesta un hijo: era el cuerpo de {@code RespuestaConsultaRUC.setValueFromChildNode}, con la misma
     * forma y el mismo orden. {@code xContRUC}, leído con {@link TxContRucXml}, se guarda en la base; cualquier otro
     * hijo va a {@link BaseResponseXml#readChild}, que es la llamada a {@code super} de hoy.
     *
     * @param response la respuesta que se está leyendo.
     * @param value    el elemento hijo.
     * @throws SifenException no la lanza hoy: la firma es la de la lectura vieja.
     */
    public static void readChild(RespuestaConsultaRUC response, Node value) throws SifenException {
        if (value.getLocalName().equals(X_CONT_RUC)) {
            response.internalStore("xContRUC", TxContRucXml.read(value));
        } else {
            BaseResponseXml.readChild(response, value);
        }
    }
}
