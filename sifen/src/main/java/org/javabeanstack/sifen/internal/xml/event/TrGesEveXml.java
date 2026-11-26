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
package org.javabeanstack.sifen.internal.xml.event;

import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.xml.XmlOut;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Evento {@code rGesEve} con su {@code rEve} (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Es la escritura de
 * {@code TrGesEve.setupSOAPElements}, sin cambios, salvo la firma: la clase no firma.
 *
 * <p><b>La firma no se mueve.</b> El armado de hoy firma el evento al final, con la configuración que recibe. Las
 * clases {@code Xml} no leen configuración ni usan la firma (R3 de {@code LayerRulesTest}; ADR, «Precisiones a la
 * regla de dependencias», punto 1: «{@code TrGesEve} la recibe solo para firmar, y esa firma pasa a
 * {@code EventPipeline} en §7.2.6»). Por eso {@link #write} devuelve el elemento {@code rGesEve} escrito, para que
 * quien llama lo firme como hoy, con el {@code Id} del evento.</p>
 *
 * <p>El atributo {@code Id} de {@code rEve} se marca como identificador con {@link XmlOut#idAttribute}: es lo que
 * deja a la firma resolver la referencia {@code #Id}.</p>
 */
public final class TrGesEveXml {

    private static final String R_GES_EVE = "rGesEve";
    private static final String R_EVE = "rEve";
    private static final String D_FEC_FIRMA = "dFecFirma";
    private static final String D_VER_FOR = "dVerFor";

    /** Atributo {@code Id} de {@code rEve}, la referencia de la firma. */
    private static final String ID_ATTRIBUTE = "Id";

    private TrGesEveXml() {
    }

    /**
     * Escribe {@code rGesEve} dentro de {@code gGroupGesEve}, sin firmar.
     *
     * @param rGesEve      el evento.
     * @param gGroupGesEve elemento padre.
     * @param out          escritor.
     * @return el elemento {@code rGesEve} escrito, el que se firma.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el evento, sin {@code dFecFirma} o sin {@code gGroupTiEvt}, como hoy.
     */
    public static SOAPElement write(TrGesEve rGesEve, SOAPElement gGroupGesEve, XmlOut out) throws SOAPException {
        Objects.requireNonNull(rGesEve); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gGroupGesEve, R_GES_EVE);

        SOAPElement rEve = out.add(g, R_EVE);
        out.idAttribute(rEve, ID_ATTRIBUTE, rGesEve.getId());

        out.dateTime(out.add(rEve, D_FEC_FIRMA), rGesEve.getdFecFirma());
        out.text(out.add(rEve, D_VER_FOR), Constants.SIFEN_CURRENT_VERSION);
        TgGroupTiEvtXml.write(rGesEve.getgGroupTiEvt(), rEve, out);
        return g;
    }
}
