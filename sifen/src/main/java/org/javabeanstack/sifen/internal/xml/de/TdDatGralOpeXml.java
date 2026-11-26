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

import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D001 {@code gDatGralOpe}, datos generales de la operación (plan JBSSIF, Fase 7, §7.2.3, lote (a)). Es la
 * escritura de {@code TdDatGralOpe.setupSOAPElements}, sin cambios. Los hijos se escriben con
 * {@link TgOpeComXml}, {@link TgEmisXml} y {@link TgDatRecXml}.
 */
public final class TdDatGralOpeXml {

    private static final String G_DAT_GRAL_OPE = "gDatGralOpe";
    private static final String D_FE_EMI_DE = "dFeEmiDE";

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
}
