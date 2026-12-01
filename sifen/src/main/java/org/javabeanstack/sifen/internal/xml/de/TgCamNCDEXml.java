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
import org.javabeanstack.sifen.core.fields.request.de.TgCamNCDE;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamNCDE}, campos de la nota de crédito y de débito (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgCamNCDE.setupSOAPElements}, sin cambios.
 */
public final class TgCamNCDEXml {

    private static final String G_CAM_NCDE = "gCamNCDE";
    private static final String I_MOT_EMI = "iMotEmi";
    private static final String D_DES_MOT_EMI = "dDesMotEmi";

    private TgCamNCDEXml() {
    }

    /**
     * Escribe {@code gCamNCDE} dentro de {@code gDtipDE}: el motivo de emisión y su descripción.
     *
     * @param gCamNCDE el grupo.
     * @param gDtipDE  elemento padre (E001).
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iMotEmi}, como hoy.
     */
    public static void write(TgCamNCDE gCamNCDE, SOAPElement gDtipDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamNCDE); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_CAM_NCDE);
        out.value(out.add(g, I_MOT_EMI), gCamNCDE.getiMotEmi().getVal());
        out.text(out.add(g, D_DES_MOT_EMI), gCamNCDE.getiMotEmi().getDescripcion());
    }

    /**
     * Lee {@code gCamNCDE} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamNCDE.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamNCDE}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamNCDE read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamNCDE::new, TgCamNCDEXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamNCDE}: era el cuerpo de {@code TgCamNCDE.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamNCDE el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamNCDE gCamNCDE, Node value) throws SifenException {
        if (value.getLocalName().equals(I_MOT_EMI)) {
            gCamNCDE.setiMotEmi(TiMotEmi.getByVal(Short.parseShort(XmlIn.text(value))));
        }
    }
}
