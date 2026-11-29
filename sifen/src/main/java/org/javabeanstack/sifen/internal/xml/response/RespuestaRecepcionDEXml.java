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

import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionDE;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Respuesta a la recepción de un DE, {@code rRetEnviDe} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. Su
 * dato propio no tiene setter y se guarda en la base (paso (r0), I7-74).
 *
 * <p>Como hoy, no carga la parte común: {@code RespuestaRecepcionDE.setValueFromChildNode} no llama a
 * {@code super}, así que {@code dCodRes} y {@code dMsgRes} quedan sin cargar. Corregirlo es de §7.2.8.</p>
 */
public final class RespuestaRecepcionDEXml {

    private static final String R_PROT_DE = "rProtDe";

    private RespuestaRecepcionDEXml() {
    }

    /**
     * Lee la respuesta desde su elemento: la crea con su constructor y le carga cada hijo con {@link #readChild}. Era
     * {@code SifenObjectFactory.getFromNode(node, RespuestaRecepcionDE.class)}, sin reflexión (E0-11) y con la misma
     * ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rRetEnviDe}.
     * @return la respuesta leída.
     * @throws SifenException lo que lanza la lectura del protocolo, como hoy.
     */
    public static RespuestaRecepcionDE read(Node node) throws SifenException {
        return XmlIn.read(node, RespuestaRecepcionDE::new, RespuestaRecepcionDEXml::readChild);
    }

    /**
     * Carga en la respuesta un hijo: era el cuerpo de {@code RespuestaRecepcionDE.setValueFromChildNode}, con la misma
     * forma. {@code rProtDe}, leído con {@link TxProtDeXml}, se guarda en la base con la clave {@code xProtDE}, la que
     * lee el getter. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param response la respuesta que se está leyendo.
     * @param value    el elemento hijo.
     * @throws SifenException lo que lanza la lectura del protocolo, como hoy.
     */
    public static void readChild(RespuestaRecepcionDE response, Node value) throws SifenException {
        if (value.getLocalName().equals(R_PROT_DE)) {
            response.internalStore("xProtDE", TxProtDeXml.read(value));
        }
    }
}
