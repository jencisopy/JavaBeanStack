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
import org.javabeanstack.sifen.core.fields.request.event.TrGeDevCCFFDev;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Evento {@code rGeDevCCFFDev} (plan JBSSIF, Fase 7, §7.2.4, renglón 3; I7-61, I7-74): solo la lectura. Es uno de
 * los siete eventos de {@code gGroupTiEvt} que el armado de hoy no escribe: {@code TrGeDevCCFFDev} no tiene
 * {@code setupSOAPElements} ni setters, y sus datos se guardan en la base del grupo.
 */
public final class TrGeDevCCFFDevXml {

    private static final String ID = "Id";
    private static final String D_NUM_DEV_SOL = "dNumDevSol";
    private static final String D_NUM_DEV_INF = "dNumDevInf";
    private static final String D_NUM_DEV_RES = "dNumDevRes";
    private static final String D_FE_EMI_SOL = "dFeEmiSol";
    private static final String D_FE_EMI_INF = "dFeEmiInf";
    private static final String D_FE_EMI_RES = "dFeEmiRes";

    private TrGeDevCCFFDevXml() {
    }

    /**
     * Lee {@code rGeDevCCFFDev} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeDevCCFFDev.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeDevCCFFDev}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeDevCCFFDev read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeDevCCFFDev::new, TrGeDevCCFFDevXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeDevCCFFDev}: era el cuerpo de {@code TrGeDevCCFFDev.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Sus datos no tienen setter: los guarda en la base del grupo
     * ({@code internalStore}, I7-74), con la clave que lee el getter. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeDevCCFFDev el grupo que se está leyendo.
     * @param value el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeDevCCFFDev rGeDevCCFFDev, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rGeDevCCFFDev.internalStore("Id", XmlIn.text(value));
                break;
            case D_NUM_DEV_SOL:
                rGeDevCCFFDev.internalStore("dNumDevSol", XmlIn.text(value));
                break;
            case D_NUM_DEV_INF:
                rGeDevCCFFDev.internalStore("dNumDevInf", XmlIn.text(value));
                break;
            case D_NUM_DEV_RES:
                rGeDevCCFFDev.internalStore("dNumDevRes", XmlIn.text(value));
                break;
            case D_FE_EMI_SOL:
                rGeDevCCFFDev.internalStore("dFeEmiSol", XmlIn.dateTime(value));
                break;
            case D_FE_EMI_INF:
                rGeDevCCFFDev.internalStore("dFeEmiInf", XmlIn.dateTime(value));
                break;
            case D_FE_EMI_RES:
                rGeDevCCFFDev.internalStore("dFeEmiRes", XmlIn.dateTime(value));
                break;
        }
    }
}
