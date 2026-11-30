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
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D001 {@code gDatGralOpe}, datos generales de la operación (plan JBSSIF, Fase 7, §7.2.3, lote (a)). Era la
 * escritura de {@code TdDatGralOpe.setupSOAPElements}, sin cambios. Los hijos se escriben con
 * {@link TgOpeComXml}, {@link TgEmisXml} y {@link TgDatRecXml}.
 */
public final class TdDatGralOpeXml {

    private static final String G_DAT_GRAL_OPE = "gDatGralOpe";
    private static final String D_FE_EMI_DE = "dFeEmiDE";
    private static final String G_OPE_COM = "gOpeCom";
    private static final String G_EMIS = "gEmis";
    private static final String G_DAT_REC = "gDatRec";

    private TdDatGralOpeXml() {
    }

    /**
     * Escribe {@code gDatGralOpe} dentro de {@code DE}: la fecha de emisión, {@code gOpeCom} salvo en la nota de
     * remisión ({@code iTiDE} 7), {@code gEmis} y {@code gDatRec}.
     *
     * @param gDatGralOpe el grupo.
     * @param de          elemento padre ({@code DE}, A001).
     * @param iTiDE       tipo de DE (C002).
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code dFeEmiDE}, sin {@code iTiDE}, sin un grupo hijo que se escribe o con
     *                              un dato que falta en un hijo, como hoy.
     */
    public static void write(TdDatGralOpe gDatGralOpe, SOAPElement de, TTiDE iTiDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gDatGralOpe); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(de, G_DAT_GRAL_OPE);
        out.dateTime(out.add(g, D_FE_EMI_DE), gDatGralOpe.getdFeEmiDE());
        if (iTiDE.getVal() != 7)
            TgOpeComXml.write(gDatGralOpe.getgOpeCom(), g, iTiDE, out);
        TgEmisXml.write(gDatGralOpe.getgEmis(), g, out);
        TgDatRecXml.write(gDatGralOpe.getgDatRec(), g, iTiDE, out);
    }

    /**
     * Lee {@code gDatGralOpe} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TdDatGralOpe.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gDatGralOpe}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TdDatGralOpe read(Node node) throws SifenException {
        return XmlIn.read(node, TdDatGralOpe::new, TdDatGralOpeXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gDatGralOpe}: era el cuerpo de {@code TdDatGralOpe.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gDatGralOpe el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TdDatGralOpe gDatGralOpe, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_FE_EMI_DE:
                gDatGralOpe.setdFeEmiDE(XmlIn.dateTime(value));
                break;
            case G_OPE_COM:
                gDatGralOpe.setgOpeCom(TgOpeComXml.read(value));
                break;
            case G_EMIS:
                gDatGralOpe.setgEmis(TgEmisXml.read(value));
                break;
            case G_DAT_REC:
                gDatGralOpe.setgDatRec(TgDatRecXml.read(value));
                break;
        }
    }
}
