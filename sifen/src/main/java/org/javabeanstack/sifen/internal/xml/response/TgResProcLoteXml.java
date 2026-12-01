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
import org.javabeanstack.sifen.core.fields.response.batch.TgResProcLote;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Resultado de un DE del lote {@code gResProcLote} (plan JBSSIF, Fase 7, §7.2.4, renglón 4): solo la lectura. Sus
 * datos no tienen setter y se guardan en la base del tipo (paso (r0), I7-74); los resultados {@code gResProc} van a
 * su lista {@code final}.
 */
public final class TgResProcLoteXml {

    private static final String ID = "id";
    private static final String D_EST_RES = "dEstRes";
    private static final String D_PROT_AUT = "dProtAut";
    private static final String G_RES_PROC = "gResProc";

    private TgResProcLoteXml() {
    }

    /**
     * Lee {@code gResProcLote} desde su elemento: crea el tipo con su constructor y le carga cada hijo con
     * {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgResProcLote.class)}, sin reflexión
     * (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gResProcLote}.
     * @return el resultado leído.
     * @throws SifenException lo que lanza la lectura de un hijo, como hoy.
     */
    public static TgResProcLote read(Node node) throws SifenException {
        return XmlIn.read(node, TgResProcLote::new, TgResProcLoteXml::readChild);
    }

    /**
     * Carga en el tipo un hijo de {@code gResProcLote}: era el cuerpo de {@code TgResProcLote.setValueFromChildNode},
     * con la misma forma y el mismo orden (el elemento del identificador es {@code id}, en minúscula, como hoy).
     * Guarda los datos en la base ({@code internalStore}), con la clave que lee el getter, y agrega cada
     * {@code gResProc}, leído con {@link TgResProcXml}, a la lista del getter. Un hijo que no reconoce se ignora,
     * como hoy.
     *
     * @param gResProcLote el resultado que se está leyendo.
     * @param value        el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un hijo, como hoy.
     */
    public static void readChild(TgResProcLote gResProcLote, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case ID:
                gResProcLote.internalStore("id", XmlIn.text(value));
                break;
            case D_EST_RES:
                gResProcLote.internalStore("dEstRes", XmlIn.text(value));
                break;
            case D_PROT_AUT:
                gResProcLote.internalStore("dProtAut", XmlIn.text(value));
                break;
            case G_RES_PROC:
                gResProcLote.getgResProc().add(TgResProcXml.read(value));
                break;
        }
    }
}
