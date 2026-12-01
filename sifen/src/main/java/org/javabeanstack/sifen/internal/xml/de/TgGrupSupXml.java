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
import org.javabeanstack.sifen.core.fields.request.de.TgGrupSup;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gGrupSup}, sector de supermercados (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgGrupSup.setupSOAPElements}, sin cambios.
 */
public final class TgGrupSupXml {

    private static final String G_GRUP_SUP = "gGrupSup";
    private static final String D_NOM_CAJ = "dNomCaj";
    private static final String D_EFECTIVO = "dEfectivo";
    private static final String D_VUELTO = "dVuelto";
    private static final String D_DONAC = "dDonac";
    private static final String D_DES_DONAC = "dDesDonac";

    private TgGrupSupXml() {
    }

    /**
     * Escribe {@code gGrupSup} dentro de {@code gCamEsp}. Cada dato va si no es nulo.
     *
     * @param gGrupSup el grupo.
     * @param gCamEsp  elemento padre.
     * @param out      escritor.
     * @throws SOAPException si SAAJ no puede crear un elemento.
     */
    public static void write(TgGrupSup gGrupSup, SOAPElement gCamEsp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gGrupSup); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamEsp, G_GRUP_SUP);
        if (gGrupSup.getdNomCaj() != null)
            out.text(out.add(g, D_NOM_CAJ), gGrupSup.getdNomCaj());

        if (gGrupSup.getdEfectivo() != null)
            out.value(out.add(g, D_EFECTIVO), gGrupSup.getdEfectivo());

        if (gGrupSup.getdVuelto() != null)
            out.value(out.add(g, D_VUELTO), gGrupSup.getdVuelto());

        if (gGrupSup.getdDonac() != null)
            out.value(out.add(g, D_DONAC), gGrupSup.getdDonac());

        if (gGrupSup.getdDesDonac() != null)
            out.text(out.add(g, D_DES_DONAC), gGrupSup.getdDesDonac());
    }

    /**
     * Lee {@code gGrupSup} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgGrupSup.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gGrupSup}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgGrupSup read(Node node) throws SifenException {
        return XmlIn.read(node, TgGrupSup::new, TgGrupSupXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gGrupSup}: era el cuerpo de {@code TgGrupSup.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gGrupSup el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgGrupSup gGrupSup, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_NOM_CAJ:
                gGrupSup.setdNomCaj(XmlIn.text(value));
                break;
            case D_EFECTIVO:
                gGrupSup.setdEfectivo(new BigDecimal(XmlIn.text(value)));
                break;
            case D_VUELTO:
                gGrupSup.setdVuelto(new BigDecimal(XmlIn.text(value)));
                break;
            case D_DONAC:
                gGrupSup.setdDonac(new BigDecimal(XmlIn.text(value)));
                break;
            case D_DES_DONAC:
                gGrupSup.setdDesDonac(XmlIn.text(value));
                break;
        }
    }
}
