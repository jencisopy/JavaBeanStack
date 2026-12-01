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
import org.javabeanstack.sifen.core.fields.request.de.TgOblAfe;
import org.javabeanstack.sifen.core.types.TcOblAfe;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D030 {@code gOblAfe}, una obligación afectada (NT 018; plan JBSSIF, Fase 7, §7.2.3, lote (a)). Era la
 * escritura de {@code TgOblAfe.setupSOAPElements}, sin cambios: el código (D031) y su descripción de la Tabla 12
 * (D032). Los accesores deprecados que {@code TgOblAfe} conserva por el contrato v1 no se escriben.
 */
public final class TgOblAfeXml {

    private static final String G_OBL_AFE = "gOblAfe";
    private static final String C_OBL_AFE = "cOblAfe";
    private static final String D_DES_OBL_AFE = "dDesOblAfe";

    private TgOblAfeXml() {
    }

    /**
     * Escribe {@code gOblAfe} dentro de {@code gOpeCom}.
     *
     * @param gOblAfe el grupo.
     * @param gOpeCom elemento padre (D010).
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code cOblAfe}, como hoy ({@link TgOpeComXml} no lo llama en ese caso).
     */
    public static void write(TgOblAfe gOblAfe, SOAPElement gOpeCom, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gOblAfe); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gOpeCom, G_OBL_AFE);
        out.value(out.add(g, C_OBL_AFE), gOblAfe.getcOblAfe().getVal());
        out.text(out.add(g, D_DES_OBL_AFE), gOblAfe.getcOblAfe().getDescripcion());
    }

    /**
     * Lee {@code gOblAfe} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgOblAfe.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gOblAfe}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgOblAfe read(Node node) throws SifenException {
        return XmlIn.read(node, TgOblAfe::new, TgOblAfeXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gOblAfe}: era el cuerpo de {@code TgOblAfe.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gOblAfe el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgOblAfe gOblAfe, Node value) throws SifenException {
        // dDesOblAfe se deriva del código (D032)
        if (C_OBL_AFE.equals(value.getLocalName())) {
            gOblAfe.setcOblAfe(TcOblAfe.getByVal(Short.parseShort(XmlIn.text(value))));
        }
    }
}
