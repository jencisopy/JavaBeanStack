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
package org.javabeanstack.sifen.internal.http;

import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.request.SoapHelper;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Una URL de servicio que no sirve es un error de configuración y no llega a conectar (plan JBSSIF, Fase 7, §7.3.3,
 * D12). Desde 2.2.0 {@link UrlSifenConnection} arma la URL con {@code URI.create(…).toURL()}, en vez de
 * {@code new URL(String)}, que está deprecado: una URL relativa o con un protocolo desconocido da
 * {@code JBS-CFG-03}, como antes; un protocolo conocido que no es HTTP da {@code JBS-CFG-04}, como antes; y una URL
 * con un carácter que {@code URI} no admite (un espacio en la ruta) da {@code JBS-CFG-03} antes de conectar, cuando
 * antes fallaba al conectar (I7-251).
 */
class UrlSifenConnectionUrlTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
        "relativo/ruta|JBS-CFG-03",
        "foo://127.0.0.1/ruta|JBS-CFG-03",
        "ftp://127.0.0.1/ruta|JBS-CFG-04",
        "https://127.0.0.1:1/ruta con espacio|JBS-CFG-03"})
    void invalidUrlIsAConfigurationError(String url, String codigo) throws Exception {
        // Given
        SifenConfig cfg = FixturesSifen.configuracion();
        UrlSifenConnection connection = new UrlSifenConnection();

        // When
        SifenException e = Assertions.assertThrows(SifenException.class,
                () -> connection.exchange(cfg, url, SoapHelper.createSoapMessage()));

        // Then
        Assertions.assertEquals(codigo, e.getCode(), url);
    }
}
