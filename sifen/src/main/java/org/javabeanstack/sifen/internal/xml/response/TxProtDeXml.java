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
import org.javabeanstack.sifen.core.fields.response.TxProtDe;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Protocolo de procesamiento del DE {@code rProtDe} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. Sus
 * datos no tienen setter y se guardan en la base del tipo (paso (r0), I7-74); los resultados {@code gResProc} van a
 * su lista {@code final}.
 */
public final class TxProtDeXml {

    private static final String ID = "Id";
    private static final String D_FEC_PROC = "dFecProc";
    private static final String D_DIG_VAL = "dDigVal";
    private static final String D_EST_RES = "dEstRes";
    private static final String D_PROT_AUT = "dProtAut";
    private static final String G_RES_PROC = "gResProc";

    private TxProtDeXml() {
    }

    /**
     * Lee {@code rProtDe} desde su elemento: crea el tipo con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TxProtDe.class)}, sin reflexión (E0-11) y
     * con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code rProtDe}.
     * @return el protocolo leído.
     * @throws SifenException lo que lanza la lectura de un hijo, como hoy.
     */
    public static TxProtDe read(Node node) throws SifenException {
        return XmlIn.read(node, TxProtDe::new, TxProtDeXml::readChild);
    }

    /**
     * Carga en el tipo un hijo de {@code rProtDe}: era el cuerpo de {@code TxProtDe.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Guarda los datos en la base ({@code internalStore}), con la clave que lee el
     * getter ({@code id}, aunque el elemento sea {@code Id}), y agrega cada {@code gResProc}, leído con
     * {@link TgResProcXml}, a la lista del getter. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param rProtDe el protocolo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un hijo, como hoy.
     */
    public static void readChild(TxProtDe rProtDe, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                rProtDe.internalStore("id", XmlIn.text(value));
                break;
            case D_FEC_PROC:
                rProtDe.internalStore("dFecProc", XmlIn.dateTime(value));
                break;
            case D_DIG_VAL:
                rProtDe.internalStore("dDigVal", XmlIn.text(value));
                break;
            case D_EST_RES:
                rProtDe.internalStore("dEstRes", XmlIn.text(value));
                break;
            case D_PROT_AUT:
                rProtDe.internalStore("dProtAut", XmlIn.text(value));
                break;
            case G_RES_PROC:
                rProtDe.getgResProc().add(TgResProcXml.read(value));
                break;
        }
    }
}
