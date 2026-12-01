/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso Email: jorge.enciso.r@gmail.com jenciso@javabeanstack.org
*
* This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General
* Public License as published by the Free Software Foundation; either version 3 of the License, or (at your option) any
* later version.
*
* This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied
* warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License for more
* details.
*
* You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the
* Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA
 */
package org.javabeanstack.sifen.internal.http;

import org.javabeanstack.sifen.core.SifenConfig;

/**
 * Un intercambio con SIFEN, para los receptores de eventos de transporte (plan JBSSIF, Fase 7, §7.2.8; D66): la etapa a
 * la que llegó, la duración y el resultado, con lo que necesita la traza para escribirlo.
 *
 * <p>Los arreglos son los de la conexión, sin copiar: el receptor no los modifica.</p>
 *
 * @param config     configuración del pedido.
 * @param url        URL del servicio.
 * @param stage      la última etapa a la que llegó el intercambio.
 * @param durationMs duración, en milisegundos.
 * @param httpStatus estado HTTP; 0 si no lo hubo.
 * @param errorCode  código de la falla; {@code null} si salió bien.
 * @param request    bytes enviados (o que se iban a enviar).
 * @param response   bytes de la respuesta; {@code null} o vacío si no la hubo.
 */
public record ExchangeEvent(SifenConfig config, String url, Stage stage, long durationMs, int httpStatus,
        String errorCode, byte[] request, byte[] response) {

    /** Etapas de un intercambio, en orden. */
    public enum Stage {
        /** Armado de la conexión y conexión (proxy, TLS). */
        CONNECT,
        /** Escritura del pedido: desde acá una falla deja el resultado de una recepción desconocido. */
        SEND,
        /** Lectura e interpretación del sobre de la respuesta. */
        RECEIVE,
        /** La respuesta se leyó como sobre SOAP. */
        COMPLETED
    }

    /**
     * Indica si el intercambio salió bien.
     *
     * @return {@code true} si no hubo código de falla.
     */
    public boolean succeeded() {
        return errorCode == null;
    }
}
