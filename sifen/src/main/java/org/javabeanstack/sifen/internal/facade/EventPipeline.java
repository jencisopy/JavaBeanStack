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
package org.javabeanstack.sifen.internal.facade;

import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.signature.XmlSigner;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.event.TrGesEveXml;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Armado de los eventos del emisor o del receptor (plan JBSSIF, Fase 7, §7.2.6; I7-60, I7-115): escribe y firma cada
 * {@code rGesEve}.
 *
 * <p>No valida (la validación de los eventos está en la fachada), no calcula CDC y no arma QR. No traduce ni registra
 * errores. Sin estado: solo métodos estáticos.</p>
 */
public final class EventPipeline {

    private EventPipeline() {
    }

    /**
     * Escribe y firma, en {@code gGroupGesEve}, cada evento de la lista, en orden. Cada uno se escribe con
     * {@link TrGesEveXml#write} y se firma enseguida con {@link XmlSigner#sign}, con su {@code getId()} y el material de
     * la configuración, antes de escribir el siguiente: si un evento falla, los anteriores ya quedaron firmados en el
     * árbol.
     *
     * @param eventos      los eventos.
     * @param gGroupGesEve el elemento que recibe cada {@code rGesEve}.
     * @param sifenConfig  la configuración, con el certificado.
     * @throws SOAPException  si SAAJ no puede crear un elemento.
     * @throws SifenException {@code JBS-FIRMA-*} si falla una firma, o lo que lance la escritura.
     */
    public static void write(EventosDE eventos, SOAPElement gGroupGesEve, SifenConfig sifenConfig)
            throws SOAPException, SifenException {
        for (TrGesEve trGesEve : eventos.getrGesEveList()) {
            XmlSigner.sign(TrGesEveXml.write(trGesEve, gGroupGesEve, new XmlOut()), trGesEve.getId(),
                    DEPipeline.materialSource(sifenConfig));
        }
    }
}
