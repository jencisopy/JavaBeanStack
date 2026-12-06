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
package org.javabeanstack.sifen.test.http;

import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.internal.facade.LegacyCores;
import org.javabeanstack.sifen.test.SifenTestEnv;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/**
 * Test en vivo contra el ambiente de pruebas de SIFEN (plan JBSSIF, §1.8): requiere la configuración
 * de {@link SifenTestEnv}; sin ella la clase queda saltada.
 *
 * <p>§2.5 (M1-04): el test original no afirmaba nada y, con {@code null} como fábrica de sockets,
 * {@code HttpsURLConnection.setSSLSocketFactory} lanzaba {@code IllegalArgumentException} que
 * {@code HttpHelper} no capturaba. Ahora usa el contexto TLS de la librería (con el certificado de
 * cliente) y afirma que la respuesta es el WSDL. Desde §7.3.3 (M0-05) pide el WSDL con
 * {@code HttpsURLConnection} y el contexto TLS de la conexión del motor ({@code SifenConnection.tlsContext}):
 * {@code HttpHelper}, que escribía en {@code System.out}, se borró, y ya no hay salida que capturar.</p>
 */
@Tag("sifen-live")
public class HTTPTests {
    private SifenConfig config;

    @BeforeEach
    public void verificarConfiguracion() {
        config = SifenTestEnv.configuracionOSaltar();
    }

    @Test
    public void testWSDLConnection() throws Exception {
        String url = "https://sifen-test.set.gov.py/de/ws/consultas/consulta-ruc.wsdl?wsdl";
        HttpsURLConnection connection = (HttpsURLConnection) URI.create(url).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setSSLSocketFactory(LegacyCores.of(config).connection().tlsContext(config).getSocketFactory());
        String salida;
        try (InputStream in = connection.getInputStream()) {
            salida = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
        Assertions.assertTrue(salida.contains("definitions"),
                "La respuesta de " + url + " no es un WSDL (primeros 300 caracteres): "
                        + salida.substring(0, Math.min(300, salida.length())));
    }
}
