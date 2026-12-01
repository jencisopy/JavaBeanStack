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
package org.javabeanstack.sifen.internal.xml.event;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeCCFF;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Evento {@code rGeVeCCFF} (plan JBSSIF, Fase 7, §7.2.4, renglón 3; I7-61, I7-74): solo la lectura. Es uno de
 * los siete eventos de {@code gGroupTiEvt} que el armado de hoy no escribe: {@code TrGeVeCCFF} no tiene
 * {@code setupSOAPElements} ni setters, y sus datos se guardan en la base del grupo.
 */
public final class TrGeVeCCFFXml {

    private static final String ID = "Id";
    private static final String D_NUM_TRA_CCFF = "dNumTraCCFF";
    private static final String D_FE_ACE_TRA_CCFF = "dFeAceTraCCFF";

    private TrGeVeCCFFXml() {
    }

    /**
     * Lee {@code rGeVeCCFF} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeCCFF.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeVeCCFF}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeCCFF read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeCCFF::new, TrGeVeCCFFXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeVeCCFF}: era el cuerpo de {@code TrGeVeCCFF.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Sus datos no tienen setter: los guarda en la base del grupo
     * ({@code internalStore}, I7-74), con la clave que lee el getter. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeVeCCFF el grupo que se está leyendo.
     * @param value el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeCCFF rGeVeCCFF, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rGeVeCCFF.internalStore("Id", XmlIn.text(value));
                break;
            case D_NUM_TRA_CCFF:
                rGeVeCCFF.internalStore("dNumTraCCFF", XmlIn.text(value));
                break;
            case D_FE_ACE_TRA_CCFF:
                rGeVeCCFF.internalStore("dFeAceTraCCFF", XmlIn.dateTime(value));
                break;
        }
    }
}
