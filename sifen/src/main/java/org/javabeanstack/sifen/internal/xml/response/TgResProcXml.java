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
import org.javabeanstack.sifen.core.fields.response.TgResProc;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Resultado de procesamiento {@code gResProc} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. Sus dos
 * datos no tienen setter y se guardan en la base del tipo (paso (r0), I7-74).
 *
 * <p>{@code TgResProc} es una de las dos respuestas que conservan su redefinición de {@code setValueFromChildNode}
 * (G5: la redefine sin {@code throws}); desde el renglón 4 llama a la base, que despacha a {@link #readChild}.</p>
 */
public final class TgResProcXml {

    private static final String D_COD_RES = "dCodRes";
    private static final String D_MSG_RES = "dMsgRes";

    private TgResProcXml() {
    }

    /**
     * Lee {@code gResProc} desde su elemento: crea el tipo con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgResProc.class)}, sin reflexión (E0-11).
     *
     * @param node el elemento {@code gResProc}.
     * @return el resultado leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgResProc read(Node node) throws SifenException {
        return XmlIn.read(node, TgResProc::new, TgResProcXml::readChild);
    }

    /**
     * Carga en el tipo un hijo de {@code gResProc}: era el cuerpo de {@code TgResProc.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Guarda los dos datos en la base ({@code internalStore}), con la clave que lee el
     * getter. Un hijo que no reconoce se ignora, como hoy. Como la redefinición vieja, no declara {@code throws}.
     *
     * @param gResProc el resultado que se está leyendo.
     * @param value    el elemento hijo.
     */
    public static void readChild(TgResProc gResProc, Node value) {
        if (value.getLocalName().equals(D_COD_RES)) {
            gResProc.internalStore("dCodRes", XmlIn.text(value));
        } else if (value.getLocalName().equals(D_MSG_RES)) {
            gResProc.internalStore("dMsgRes", XmlIn.text(value));
        }
    }
}
