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
package org.javabeanstack.sifen.internal.request;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import org.javabeanstack.sifen.core.exceptions.SifenException;

/**
 * Quien escribe el cuerpo de una recepción (plan JBSSIF, Fase 7, §7.2.7; I7-116, I7-181): escribe en el elemento que
 * recibe. Lo entrega el motor ({@code internal.facade.ClientCore}) a {@link ReqRecDe}, {@link ReqRecLoteDe} y
 * {@link ReqRecEventoDe}, con una lambda que llama al pipeline: así las peticiones no llaman a las raíces del modelo
 * ni a los pipelines, y la flecha va del motor a {@code client}.
 *
 * <p>Cada petición la llama en el punto donde antes llamaba a la raíz, dentro del mismo {@code try}: el orden de los
 * errores y su envoltura ({@code JBS-INT-01} para una {@link SOAPException}) no cambian.</p>
 */
@FunctionalInterface
public interface BodyWriter {

    /**
     * Escribe el cuerpo en el elemento.
     *
     * @param parent el elemento que recibe lo escrito ({@code xDE}, {@code rLoteDE} o {@code gGroupGesEve}).
     * @throws SOAPException  si SAAJ no puede crear un elemento.
     * @throws SifenException lo que lance el armado.
     */
    void write(SOAPElement parent) throws SOAPException, SifenException;
}
