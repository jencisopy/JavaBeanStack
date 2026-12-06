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
package org.javabeanstack.sifen;

import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.http.ServidoresFase5;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * El lado {@code SifenClient} de una respuesta con una codificación que el parser lee y Java no conoce
 * ({@code ISO-10646-UCS-4}, bytes en UTF-32BE) (plan JBSSIF, Fase 7, §7.3.3, I7-217): {@link ISifenClient#queryDE} da
 * {@code JBS-RESP-03}, porque la relectura parte de la respuesta cruda decodificada como UTF-8. La fachada heredada
 * ({@code Sifen.consultaDE}) sí la lee: lo fija {@link LecturaRespuestasCasosBordeTest}. Se documenta y no se cambia:
 * SIFEN responde en UTF-8 (el manual rechaza otra codificación con 0107).
 *
 * <p>La respuesta es la de {@code LecturaRespuestasCasosBordeTest}: {@code query-de-found.xml} del simulador, con la
 * declaración cambiada, servida por un HTTPS local.</p>
 */
class RespuestaUcs4ClienteTest {

    private static final String RESPUESTA = "org/javabeanstack/sifen/simulator/responses/query-de-found.xml";

    @Test
    void queryDeWithAnUnknownEncodingGivesResp03() throws Exception {
        // Given: un HTTPS local que responde la consulta en UCS-4
        Assertions.assertFalse(Charset.isSupported("ISO-10646-UCS-4"), "Java no conoce el nombre");
        String enLinea = recurso();
        String ucs4 = enLinea.replace("encoding=\"UTF-8\"", "encoding=\"ISO-10646-UCS-4\"");
        Assertions.assertNotEquals(enLinea, ucs4);
        byte[] bytes = ucs4.getBytes("UTF-32BE");
        ServidoresFase5.confiarEnElAutofirmado();
        HttpsServer s = ServidoresFase5.https(0, x -> {
            try (InputStream in = x.getRequestBody()) {
                in.readAllBytes();
            }
            x.getResponseHeaders().add("Content-Type", "application/soap+xml");
            x.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = x.getResponseBody()) {
                out.write(bytes);
            }
        });
        try {
            SifenConfig cfg = FixturesSifen.configuracion();
            cfg.setBaseUrl("https://127.0.0.1:" + s.getAddress().getPort());
            cfg.setMaxRetries(0);
            cfg.setRetryBackoffMs(0);
            ISifenClient client = SifenClient.create(cfg);

            // When
            SifenException e = Assertions.assertThrows(SifenException.class,
                    () -> client.queryDE(CasosDePrueba.CDC_FACTURA_SIMPLE));

            // Then: la relectura no la entiende
            Assertions.assertEquals("JBS-RESP-03", e.getCode());
        } finally {
            s.stop(0);
            ServidoresFase5.restaurar();
        }
    }

    private static String recurso() throws IOException {
        try (InputStream in = RespuestaUcs4ClienteTest.class.getClassLoader().getResourceAsStream(RESPUESTA)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
