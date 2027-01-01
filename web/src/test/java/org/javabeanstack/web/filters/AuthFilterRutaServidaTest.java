/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2018 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.web.filters;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.function.Function;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas unitarias de {@link AuthFilter} con pedidos sin sesión: lo que es
 * público se decide con la ruta que sirve el contenedor y no con la dirección
 * cruda (plan SIFPAN, E1-09).
 *
 * @author Jorge Enciso
 */
public class AuthFilterRutaServidaTest {

    private boolean siguio;
    private String redireccion;

    /** Proxy que responde con los valores dados y, si no hay, con nulo o falso. */
    private static <T> T simulado(Class<T> tipo, Map<String, Function<Object[], Object>> valores) {
        return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo},
                (p, m, a) -> valores.containsKey(m.getName()) ? valores.get(m.getName()).apply(a)
                        : m.getReturnType() == boolean.class ? Boolean.FALSE : null));
    }

    /** Pasa un pedido sin usuario, con la dirección cruda y la ruta que entrega el contenedor. */
    private void pasar(String cruda, String servida) throws Exception {
        HttpSession http = simulado(HttpSession.class, Map.of());
        HttpServletRequest req = simulado(HttpServletRequest.class, Map.of(
                "getRequestURL", a -> new StringBuffer("http://h/app" + cruda),
                "getRequestURI", a -> "/app" + cruda,
                "getRemoteAddr", a -> "127.0.0.1",
                "getContextPath", a -> "/app",
                "getServletPath", a -> servida,
                "getSession", a -> http));
        HttpServletResponse res = simulado(HttpServletResponse.class, Map.of("sendRedirect", a -> {
            redireccion = (String) a[0];
            return null;
        }));
        new AuthFilter().doFilter(req, res, (q, r) -> siguio = true);
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Una dirección armada que termina en una página protegida exige sesión")
    @CsvSource({
        "/home.xhtml, /home.xhtml",
        "/jakarta.faces.resource/../home.xhtml, /home.xhtml",
        "/jakarta.faces.resource/%2e%2e/home.xhtml, /home.xhtml",
        "/jakarta.faces.resource/../home.xhtml, /jakarta.faces.resource/../home.xhtml",
        "/login.xhtml;x/../home.xhtml, /home.xhtml",
        "/webresources/../home.xhtml, /webresources/../home.xhtml",
        "/noautorizado.xhtml;x/../home.xhtml, /home.xhtml",
        "/404.xhtml;x/../secure/forms/moneda.xhtml, /secure/forms/moneda.xhtml"})
    void protegida(String cruda, String servida) throws Exception {
        pasar(cruda, servida);
        assertFalse(siguio, "no llega a la página");
        assertEquals("/app/login.xhtml", redireccion);
    }

    @ParameterizedTest(name = "«{0}»")
    @DisplayName("normalizePath resuelve los segmentos sin subir de la raíz")
    @CsvSource({
        "/home.xhtml, /home.xhtml",
        "/a/../home.xhtml, /home.xhtml",
        "/a/b/../../home.xhtml, /home.xhtml",
        "/../../home.xhtml, /home.xhtml",
        "//a/./b//c.xhtml, /a/b/c.xhtml",
        "/a\\..\\home.xhtml, /home.xhtml",
        "/a..b/x...xhtml, /a..b/x...xhtml",
        "/, /",
        "'', /"})
    void normaliza(String ruta, String esperada) {
        assertEquals(esperada, AuthFilter.normalizePath(ruta));
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Lo público se sirve sin sesión, también con el jsessionid de la primera visita")
    @CsvSource({
        "/login.xhtml, /login.xhtml",
        "/login.xhtml;jsessionid=abc.nodo, /login.xhtml",
        "/noautorizado.xhtml, /noautorizado.xhtml",
        "/404.xhtml, /404.xhtml",
        "/jakarta.faces.resource/core.js.xhtml, /jakarta.faces.resource/core.js.xhtml",
        "/webresources/x, /webresources/x"})
    void publica(String cruda, String servida) throws Exception {
        pasar(cruda, servida);
        assertTrue(siguio);
        assertNull(redireccion);
    }
}
