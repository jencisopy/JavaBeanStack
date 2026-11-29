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
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeRetAnu;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Evento {@code rGeVeRetAnu} (plan JBSSIF, Fase 7, §7.2.4, renglón 3; I7-61, I7-74): solo la lectura. Es uno de
 * los siete eventos de {@code gGroupTiEvt} que el armado de hoy no escribe: {@code TrGeVeRetAnu} no tiene
 * {@code setupSOAPElements} ni setters, y sus datos se guardan en la base del grupo.
 */
public final class TrGeVeRetAnuXml {

    private static final String ID = "Id";
    private static final String D_NUM_TIM_RET = "dNumTimRet";
    private static final String D_EST_RET = "dEstRet";
    private static final String D_PUN_EXP_RET = "dPunExpRet";
    private static final String D_NUM_DOC_RET = "dNumDocRet";
    private static final String D_COD_CON_RET = "dCodConRet";
    private static final String D_FE_EMI_RET = "dFeEmiRet";
    private static final String D_FEC_AN_RET = "dFecAnRet";

    private TrGeVeRetAnuXml() {
    }

    /**
     * Lee {@code rGeVeRetAnu} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TrGeVeRetAnu.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rGeVeRetAnu}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TrGeVeRetAnu read(Node node) throws SifenException {
        return XmlIn.read(node, TrGeVeRetAnu::new, TrGeVeRetAnuXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code rGeVeRetAnu}: era el cuerpo de {@code TrGeVeRetAnu.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Sus datos no tienen setter: los guarda en la base del grupo
     * ({@code internalStore}, I7-74), con la clave que lee el getter. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rGeVeRetAnu el grupo que se está leyendo.
     * @param value el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TrGeVeRetAnu rGeVeRetAnu, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rGeVeRetAnu.internalStore("Id", XmlIn.text(value));
                break;
            case D_NUM_TIM_RET:
                rGeVeRetAnu.internalStore("dNumTimRet", Integer.parseInt(XmlIn.text(value)));
                break;
            case D_EST_RET:
                rGeVeRetAnu.internalStore("dEstRet", XmlIn.text(value));
                break;
            case D_PUN_EXP_RET:
                rGeVeRetAnu.internalStore("dPunExpRet", XmlIn.text(value));
                break;
            case D_NUM_DOC_RET:
                rGeVeRetAnu.internalStore("dNumDocRet", XmlIn.text(value));
                break;
            case D_COD_CON_RET:
                rGeVeRetAnu.internalStore("dCodConRet", XmlIn.text(value));
                break;
            case D_FE_EMI_RET:
                rGeVeRetAnu.internalStore("dFeEmiRet", XmlIn.dateTime(value));
                break;
            case D_FEC_AN_RET:
                rGeVeRetAnu.internalStore("dFecAnRet", XmlIn.dateTime(value));
                break;
        }
    }
}
