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
import org.javabeanstack.sifen.core.fields.request.de.TgCamGen;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo G001 {@code gCamGen}, campos complementarios comerciales de uso general (plan JBSSIF, Fase 7, §7.2.3, lote
 * (d)). Era la escritura de {@code TgCamGen.setupSOAPElements}, sin cambios. La carga se escribe con
 * {@link TgCamCargXml}.
 */
public final class TgCamGenXml {

    private static final String G_CAM_GEN = "gCamGen";
    private static final String D_ORD_COMPRA = "dOrdCompra";
    private static final String D_ORD_VTA = "dOrdVta";
    private static final String D_ASIENTO = "dAsiento";
    private static final String G_CAM_CARG = "gCamCarg";

    private TgCamGenXml() {
    }

    /**
     * Escribe {@code gCamGen} dentro de {@code DE}. Los tres textos van si no son nulos; {@code gCamCarg}, solo en la
     * factura (1) y la nota de remisión (7), y si está cargado.
     *
     * @param gCamGen el grupo.
     * @param DE      elemento padre (A002).
     * @param iTiDE   tipo de documento (C002).
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo o sin {@code iTiDE}, como hoy.
     */
    public static void write(TgCamGen gCamGen, SOAPElement DE, TTiDE iTiDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamGen); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(DE, G_CAM_GEN);
        if (gCamGen.getdOrdCompra() != null)
            out.text(out.add(g, D_ORD_COMPRA), gCamGen.getdOrdCompra());

        if (gCamGen.getdOrdVta() != null)
            out.text(out.add(g, D_ORD_VTA), gCamGen.getdOrdVta());

        if (gCamGen.getdAsiento() != null)
            out.text(out.add(g, D_ASIENTO), gCamGen.getdAsiento());

        if ((iTiDE.getVal() == 1 || iTiDE.getVal() == 7) && gCamGen.getgCamCarg() != null)
            TgCamCargXml.write(gCamGen.getgCamCarg(), g, out);
    }

    /**
     * Lee {@code gCamGen} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamGen.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamGen}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgCamGen read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamGen::new, TgCamGenXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamGen}: era el cuerpo de {@code TgCamGen.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamGen el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgCamGen gCamGen, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_ORD_COMPRA:
                gCamGen.setdOrdCompra(XmlIn.text(value));
                break;
            case D_ORD_VTA:
                gCamGen.setdOrdVta(XmlIn.text(value));
                break;
            case D_ASIENTO:
                gCamGen.setdAsiento(XmlIn.text(value));
                break;
            case G_CAM_CARG:
                gCamGen.setgCamCarg(TgCamCargXml.read(value));
                break;
        }
    }
}
