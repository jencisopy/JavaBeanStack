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
import org.javabeanstack.sifen.core.fields.response.de.TxContenEv;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Eventos del DE consultado {@code xContEv} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. No tiene
 * datos propios: cada {@code rContEv} va a su lista {@code final}.
 */
public final class TxContenEvXml {

    private static final String R_CONT_EV = "rContEv";

    private TxContenEvXml() {
    }

    /**
     * Lee {@code xContEv} desde su elemento: crea el tipo con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TxContenEv.class)}, sin reflexión (E0-11) y
     * con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code xContEv}.
     * @return los eventos leídos.
     * @throws SifenException lo que lanza la lectura de un evento, como hoy.
     */
    public static TxContenEv read(Node node) throws SifenException {
        return XmlIn.read(node, TxContenEv::new, TxContenEvXml::readChild);
    }

    /**
     * Carga en el tipo un hijo de {@code xContEv}: era el cuerpo de {@code TxContenEv.setValueFromChildNode}, con la
     * misma forma. Agrega cada {@code rContEv}, leído con {@link TrContEvXml}, a la lista del getter. Un hijo que no
     * reconoce se ignora, como hoy.
     *
     * @param xContEv los eventos que se están leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un evento, como hoy.
     */
    public static void readChild(TxContenEv xContEv, Node value) throws SifenException {
        if (value.getLocalName().equals(R_CONT_EV)) {
            xContEv.getrContEvList().add(TrContEvXml.read(value));
        }
    }
}
