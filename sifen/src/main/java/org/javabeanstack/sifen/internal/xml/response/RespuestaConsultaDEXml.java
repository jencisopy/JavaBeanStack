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

import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Respuesta a la consulta de un DE por CDC, {@code rEnviConsDeResponse} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo
 * la lectura. Sus dos datos propios no tienen setter y se guardan en la base (paso (r0), I7-74); lo demás es la parte
 * común, {@link BaseResponseXml}.
 */
public final class RespuestaConsultaDEXml {

    private static final String D_FEC_PROC = "dFecProc";
    private static final String X_CONTEN_DE = "xContenDE";

    private RespuestaConsultaDEXml() {
    }

    /**
     * Lee la respuesta desde su elemento: la crea con su constructor y le carga cada hijo con {@link #readChild}. Era
     * {@code SifenObjectFactory.getFromNode(node, RespuestaConsultaDE.class)}, sin reflexión (E0-11) y con la misma
     * ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rEnviConsDeResponse}.
     * @return la respuesta leída.
     * @throws SifenException lo que lanza la lectura del contenido, como hoy.
     */
    public static RespuestaConsultaDE read(Node node) throws SifenException {
        return XmlIn.read(node, RespuestaConsultaDE::new, RespuestaConsultaDEXml::readChild);
    }

    /**
     * Carga en la respuesta un hijo: era el cuerpo de {@code RespuestaConsultaDE.setValueFromChildNode}, con la misma
     * forma y el mismo orden. {@code dFecProc} y {@code xContenDE} (leído con {@link TxContenDEXml}) se guardan en la
     * base; cualquier otro hijo va a {@link BaseResponseXml#readChild}, que es la llamada a {@code super} de hoy. Desde
     * §7.2.8 el contenido de {@code xContenDE} se toma con {@link EmbeddedContentXml#read}: si viene escapado se lee
     * aparte, y si no se puede leer avisa con {@code JBS-RESP-03} y queda vacío, como hoy.
     *
     * @param response la respuesta que se está leyendo.
     * @param value    el elemento hijo.
     * @throws SifenException lo que lanza la lectura del contenido, como hoy.
     */
    public static void readChild(RespuestaConsultaDE response, Node value) throws SifenException {
        if (value.getLocalName().equals(D_FEC_PROC)) {
            response.internalStore("dFecProc", XmlIn.dateTime(value));
        } else if (value.getLocalName().equals(X_CONTEN_DE)) {
            // §7.2.8 (E3-13): el contenido, en línea o escapado, se lee aparte con EmbeddedContentXml
            response.internalStore("xContenDE", TxContenDEXml.read(EmbeddedContentXml.read(value, true)));
        } else {
            BaseResponseXml.readChild(response, value);
        }
    }
}
