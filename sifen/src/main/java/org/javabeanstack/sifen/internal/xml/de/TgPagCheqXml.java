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
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gPagCheq}, pago con cheque (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgPagCheq.setupSOAPElements}, sin cambios. El número de cheque se escribe como lo devuelve su getter; el
 * relleno con ceros lo hace el setter.
 */
public final class TgPagCheqXml {

    private static final String G_PAG_CHEQ = "gPagCheq";
    private static final String D_NUM_CHEQ = "dNumCheq";
    private static final String D_BCO_EMI = "dBcoEmi";

    private TgPagCheqXml() {
    }

    /**
     * Escribe {@code gPagCheq} dentro de {@code gPaConEIni}.
     *
     * @param gPagCheq   el grupo.
     * @param gPaConEIni elemento padre.
     * @param out        escritor.
     * @throws SOAPException si SAAJ no puede crear un elemento.
     */
    public static void write(TgPagCheq gPagCheq, SOAPElement gPaConEIni, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gPagCheq); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gPaConEIni, G_PAG_CHEQ);
        out.text(out.add(g, D_NUM_CHEQ), gPagCheq.getdNumCheq());
        out.text(out.add(g, D_BCO_EMI), gPagCheq.getdBcoEmi());
    }

    /**
     * Lee {@code gPagCheq} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgPagCheq.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gPagCheq}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgPagCheq read(Node node) throws SifenException {
        return XmlIn.read(node, TgPagCheq::new, TgPagCheqXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gPagCheq}: era el cuerpo de {@code TgPagCheq.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo; los que el setter
     * rellena con ceros o no admite, con el valor tal como vino del XML, por la carga cruda de la base
     * ({@code internalRaw}, I7-73). Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gPagCheq el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgPagCheq gPagCheq, Node value) throws SifenException {
        if (value.getLocalName().equals(D_NUM_CHEQ)) {
            String raw = XmlIn.text(value);
            gPagCheq.internalRaw(raw, () -> gPagCheq.setdNumCheq(raw));
        } else if (value.getLocalName().equals(D_BCO_EMI)) {
            gPagCheq.setdBcoEmi(XmlIn.text(value));
        }
    }
}
