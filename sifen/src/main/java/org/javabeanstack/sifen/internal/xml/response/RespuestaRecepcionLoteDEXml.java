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

import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionLoteDE;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Respuesta a la recepción de un lote, {@code rResEnviLoteDe} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la
 * lectura. Sus tres datos propios no tienen setter y se guardan en la base (paso (r0), I7-74); lo demás es la parte
 * común, {@link BaseResponseXml}.
 */
public final class RespuestaRecepcionLoteDEXml {

    private static final String D_FEC_PROC = "dFecProc";
    private static final String D_PROT_CONS_LOTE = "dProtConsLote";
    private static final String D_TPO_PROCES = "dTpoProces";

    private RespuestaRecepcionLoteDEXml() {
    }

    /**
     * Lee la respuesta desde su elemento: la crea con su constructor y le carga cada hijo con {@link #readChild}. Era
     * {@code SifenObjectFactory.getFromNode(node, RespuestaRecepcionLoteDE.class)}, sin reflexión (E0-11) y con la
     * misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rResEnviLoteDe}.
     * @return la respuesta leída.
     * @throws SifenException con {@code dTpoProces} que no es número, como hoy (la convierte {@link XmlIn#children}).
     */
    public static RespuestaRecepcionLoteDE read(Node node) throws SifenException {
        return XmlIn.read(node, RespuestaRecepcionLoteDE::new, RespuestaRecepcionLoteDEXml::readChild);
    }

    /**
     * Carga en la respuesta un hijo: era el cuerpo de {@code RespuestaRecepcionLoteDE.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Guarda los tres datos en la base, con la clave que lee el getter
     * ({@code dTpoProces} como {@code Integer}, convertido con {@code Integer.parseInt}); cualquier otro hijo va a
     * {@link BaseResponseXml#readChild}, que es la rama {@code default} con {@code super} de hoy.
     *
     * @param response la respuesta que se está leyendo.
     * @param value    el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(RespuestaRecepcionLoteDE response, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_FEC_PROC:
                response.internalStore("dFecProc", XmlIn.dateTime(value));
                break;
            case D_PROT_CONS_LOTE:
                response.internalStore("dProtConsLote", XmlIn.text(value));
                break;
            case D_TPO_PROCES:
                response.internalStore("dTpoProces", Integer.parseInt(XmlIn.text(value)));
                break;
            default:
                BaseResponseXml.readChild(response, value);
        }
    }
}
