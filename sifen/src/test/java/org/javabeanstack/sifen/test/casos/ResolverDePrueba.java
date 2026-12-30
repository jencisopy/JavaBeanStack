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
package org.javabeanstack.sifen.test.casos;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.net.spi.InetAddressResolver;
import java.net.spi.InetAddressResolverProvider;
import java.security.Security;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.stream.Stream;

/**
 * Resolver de nombres de los tests (M3-62; JEP 418): los nombres {@code *.invalid} (RFC 6761) fallan con
 * {@link UnknownHostException} sin consultar al resolver del sistema, así la fila DNS de
 * {@code FachadaFallasTest} no depende de la red ni de la configuración de la máquina. El resto se
 * delega en el resolver del JDK. Se registra en
 * {@code META-INF/services/java.net.spi.InetAddressResolverProvider} (solo en el classpath de test).
 *
 * <p>Es también la mitad de la guarda «sin red» (plan MKSIF, M8-105): con {@link #bloquear(boolean)} activo, un nombre
 * que no es de esta máquina no se consulta, falla y queda anotado; {@link GuardaSinRed} hace fallar la prueba que lo
 * pidió. Todo pedido por nombre pasa por acá, use el proxy o la conexión que use. No ve una dirección IP escrita como
 * número, que no se resuelve. Sin JUnit (los {@code main} de diagnóstico) no bloquea.</p>
 */
public class ResolverDePrueba extends InetAddressResolverProvider {
    /** Sufijo que nunca se resuelve. */
    public static final String SUFIJO = ".invalid";
    /** Nombre testigo que solo este resolver conoce (a la dirección de loopback): prueba que está activo. */
    public static final String TESTIGO = "resolver-de-prueba.jbs-sifen.test";

    private static volatile boolean bloqueado;
    private static final Set<String> INTENTOS = new ConcurrentSkipListSet<>();

    /** Si se rechazan y anotan los nombres que no son de esta máquina. */
    static void bloquear(boolean si) {
        bloqueado = si;
    }

    /** Los nombres rechazados desde la última vez; los olvida. */
    static Set<String> tomarIntentos() {
        Set<String> r = new TreeSet<>(INTENTOS);
        INTENTOS.removeAll(r);
        return r;
    }

    @Override
    public InetAddressResolver get(Configuration configuration) {
        // sin esto, un segundo intento con el mismo nombre dentro de los 10 s sale de la caché y no se anota
        Security.setProperty("networkaddress.cache.negative.ttl", "0");
        InetAddressResolver jdk = configuration.builtinResolver();
        return new InetAddressResolver() {
            @Override
            public Stream<InetAddress> lookupByName(String host, LookupPolicy lookupPolicy) throws UnknownHostException {
                if (host != null && host.toLowerCase(Locale.ROOT).endsWith(SUFIJO)) {
                    throw new UnknownHostException(host + ": nombre de prueba que no se resuelve (M3-62)");
                }
                if (TESTIGO.equalsIgnoreCase(host)) {
                    return Stream.of(InetAddress.getLoopbackAddress());
                }
                if (bloqueado && !"localhost".equalsIgnoreCase(host)
                        && !configuration.lookupLocalHostName().equalsIgnoreCase(host)) {
                    INTENTOS.add(String.valueOf(host));
                    throw new UnknownHostException(host + ": las pruebas no salen a la red (M8-105)");
                }
                return jdk.lookupByName(host, lookupPolicy);
            }

            @Override
            public String lookupByAddress(byte[] addr) throws UnknownHostException {
                return jdk.lookupByAddress(addr);
            }
        };
    }

    @Override
    public String name() {
        return "jbs-sifen-tests";
    }
}
