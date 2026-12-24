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
package org.javabeanstack.sifen.internal;

import java.net.HttpURLConnection;
import org.w3c.dom.Document;

/**
 * Clase interna que almacena la respuesta SOAP proveída por Sifen.
 *
 * <p>Plan JBSSIF, §7.2.8: {@link #getSoapResponse()} conserva el nombre y devuelve el documento que leyó la conexión
 * con el parser de la librería ({@code internal.http.ResponseEnvelope}), en lugar del mensaje de SAAJ.</p>
 */
public class SOAPResponse {
    private int status;
    private Document soapResponse;
    private byte[] rawData;

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public Document getSoapResponse() {
        return soapResponse;
    }

    public void setSoapResponse(Document soapResponse) {
        this.soapResponse = soapResponse;
    }

    public byte[] getRawData() {
        return rawData;
    }

    public void setRawData(byte[] rawData) {
        this.rawData = rawData;
    }

    public boolean isRequestSuccessful() {
        return isSuccessful(status);
    }

    /**
     * Si un estado HTTP es el de una respuesta del servicio. Es el único criterio: lo usan el pedido y el diagnóstico
     * de conexión.
     *
     * @param status estado HTTP.
     * @return {@code true} con 200 y 202.
     */
    public static boolean isSuccessful(int status) {
        return status == HttpURLConnection.HTTP_ACCEPTED || status == HttpURLConnection.HTTP_OK;
    }
}