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
import org.javabeanstack.sifen.core.fields.response.ruc.TxContRuc;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Contenido de la consulta de RUC {@code xContRUC} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. Sus
 * cinco datos no tienen setter y se guardan en la base del tipo (paso (r0), I7-74).
 *
 * <p>{@code TxContRuc} es una de las dos respuestas que conservan su redefinición de {@code setValueFromChildNode}
 * (G5: la redefine sin {@code throws}); desde el renglón 4 llama a la base, que despacha a {@link #readChild}.</p>
 */
public final class TxContRucXml {

    private static final String D_RUC_CONS = "dRUCCons";
    private static final String D_RAZ_CONS = "dRazCons";
    private static final String D_COD_EST_CONS = "dCodEstCons";
    private static final String D_DES_EST_CONS = "dDesEstCons";
    private static final String D_RUC_FACT_ELEC = "dRUCFactElec";

    private TxContRucXml() {
    }

    /**
     * Lee {@code xContRUC} desde su elemento: crea el tipo con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TxContRuc.class)}, sin reflexión (E0-11).
     *
     * @param node el elemento {@code xContRUC}.
     * @return el contenido leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TxContRuc read(Node node) throws SifenException {
        return XmlIn.read(node, TxContRuc::new, TxContRucXml::readChild);
    }

    /**
     * Carga en el tipo un hijo de {@code xContRUC}: era el cuerpo de {@code TxContRuc.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Guarda los datos en la base ({@code internalStore}), con la clave que lee el
     * getter. Un hijo que no reconoce se ignora, como hoy. Como la redefinición vieja, no declara {@code throws}.
     *
     * @param xContRUC el contenido que se está leyendo.
     * @param value    el elemento hijo.
     */
    public static void readChild(TxContRuc xContRUC, Node value) {
        switch (value.getLocalName()) {
            case D_RUC_CONS:
                xContRUC.internalStore("dRUCCons", XmlIn.text(value));
                break;
            case D_RAZ_CONS:
                xContRUC.internalStore("dRazCons", XmlIn.text(value));
                break;
            case D_COD_EST_CONS:
                xContRUC.internalStore("dCodEstCons", XmlIn.text(value));
                break;
            case D_DES_EST_CONS:
                xContRUC.internalStore("dDesEstCons", XmlIn.text(value));
                break;
            case D_RUC_FACT_ELEC:
                xContRUC.internalStore("dRUCFactElec", XmlIn.text(value));
                break;
        }
    }
}
