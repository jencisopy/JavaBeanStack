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
package org.javabeanstack.sifen.internal.xml.de;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.w3c.dom.Node;

/**
 * Grupo D2.1 {@code gActEco}, actividad económica del emisor (plan JBSSIF, Fase 7, §7.2.4): solo la
 * lectura. La escritura de {@code gActEco} está dentro de {@link TgEmisXml}, como hoy: {@code TgActEco} no tiene
 * {@code setupSOAPElements} (decisión 4 del lote (a) de §7.2.3). Esta clase existe para que la lectura de cada
 * grupo esté en su clase {@code Xml} (ADR, árbol de paquetes: 42 clases en {@code de}).
 */
public final class TgActEcoXml {

    private static final String C_ACT_ECO = "cActEco";
    private static final String D_DES_ACT_ECO = "dDesActEco";

    private TgActEcoXml() {
    }

    /**
     * Lee {@code gActEco} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgActEco.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gActEco}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgActEco read(Node node) throws SifenException {
        return XmlIn.read(node, TgActEco::new, TgActEcoXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gActEco}: era el cuerpo de {@code TgActEco.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gActEco el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgActEco gActEco, Node value) throws SifenException {
        if (value.getLocalName().equals(C_ACT_ECO)) {
            gActEco.setcActEco(XmlIn.text(value));
        } else if (value.getLocalName().equals(D_DES_ACT_ECO)) {
            gActEco.setdDesActEco(XmlIn.text(value));
        }
    }
}
