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
package org.javabeanstack.sifen.api.extended;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.javabeanstack.sifen.Provisional;

/**
 * Qué puede escribir el gestor de eventos de la entrada en un documento, <b>dentro del techo</b> (D45). Se asigna con
 * {@code Comprobante.Builder.politica(...)}; sin política rige {@link #todoElTecho()}.
 *
 * <p><b>El techo</b> es la lista fija de la librería ({@link #getTecho()}): 15 datos opcionales que no entran en el CDC
 * ni en ningún cálculo. Ninguna política lo amplía. Tres solo se pueden vaciar, porque SIFEN los coteja contra sus
 * tablas o contra el RUC: {@code emisor.nombreFantasia}, {@code receptor.numeroCasa} y {@code receptor.ubicacion}. La
 * dirección del receptor, con su número de casa y su ubicación, no se vacía en la remisión ni en una operación con el
 * exterior (B2F), donde la dirección es obligatoria.</p>
 *
 * <ul>
 *   <li>{@link #create()} empieza vacía: no permite nada.</li>
 *   <li>{@link Builder#campo(String)} permite todo lo que el techo deja hacer con esa ruta (en una de solo vaciar,
 *       vaciar); {@link Builder#campoSoloVaciado(String)} permite vaciar y nada más. Si una ruta se nombra de las dos
 *       formas, gana la última.</li>
 *   <li>{@link #getCampos()} y {@link #getCamposSoloVaciado()} devuelven las rutas tal como se declararon; lo que de
 *       verdad se puede hacer sale de cruzar la política con el techo.</li>
 *   <li>Una política vale para cualquier tipo de documento: las excepciones por documento son del techo.</li>
 * </ul>
 *
 * <p>Una ruta nula, vacía, que no existe, con índice o fuera del techo, al armar la política, es un error de uso:
 * lanza {@code IllegalArgumentException} con un mensaje que nombra el método, la ruta y la lista del techo (D43). Es
 * configuración que escribe el programador y conviene que falle al arrancar, no en silencio en cada documento.</p>
 *
 * <p>Inmutable y apta para compartir entre hilos. {@code equals} y {@code hashCode} por valor; el {@code toString}
 * lista sus rutas.</p>
 *
 * <pre>{@code
 * PoliticaComprobante soloLimpieza = PoliticaComprobante.create()
 *         .campoSoloVaciado("receptor.telefono")
 *         .campoSoloVaciado("receptor.celular")
 *         .campoSoloVaciado("receptor.direccion")
 *         .campo("receptor.numeroCasa")
 *         .campo("receptor.ubicacion")
 *         .build();
 * }</pre>
 */
@Provisional
public final class PoliticaComprobante {
    /**
     * Las declaraciones de {@link #todoElTecho()}: las 15 rutas como {@code campo(...)}. Se guarda el mapa inmodificable
     * y no la política, para no tener un estático de un tipo propio en el camino del cliente.
     */
    private static final Map<String, Boolean> TODAS = todas();

    /** Qué permite la política sobre una ruta del techo. */
    enum Nivel {
        /** No la tiene. */
        NINGUNO,
        /** {@code campo(...)}: lo que el techo deje hacer. */
        TODO,
        /** {@code campoSoloVaciado(...)}: solo vaciar. */
        SOLO_VACIAR
    }

    private final Set<String> campos;
    private final Set<String> camposSoloVaciado;

    private PoliticaComprobante(Map<String, Boolean> declaradas) {
        Set<String> c = new LinkedHashSet<>();
        Set<String> v = new LinkedHashSet<>();
        for (String ruta : Techo.RUTAS) {
            Boolean soloVaciado = declaradas.get(ruta);
            if (Boolean.TRUE.equals(soloVaciado)) {
                v.add(ruta);
            } else if (Boolean.FALSE.equals(soloVaciado)) {
                c.add(ruta);
            }
        }
        this.campos = Collections.unmodifiableSet(c);
        this.camposSoloVaciado = Collections.unmodifiableSet(v);
    }

    private static Map<String, Boolean> todas() {
        Map<String, Boolean> m = new LinkedHashMap<>();
        for (String ruta : Techo.RUTAS) {
            m.put(ruta, Boolean.FALSE);
        }
        return Collections.unmodifiableMap(m);
    }

    /**
     * Devuelve la política que rige si no se asigna ninguna: las 15 rutas del techo, cada una con lo que el techo deja
     * hacer. Las 15 están en {@link #getCampos()} y {@link #getCamposSoloVaciado()} está vacío.
     *
     * @return la política; dos llamadas dan políticas iguales ({@code equals}).
     */
    public static PoliticaComprobante todoElTecho() {
        return new PoliticaComprobante(TODAS);
    }

    /**
     * Empieza una política vacía: sin ninguna llamada a {@code campo(...)} o {@code campoSoloVaciado(...)} no permite
     * nada.
     *
     * @return el <i>builder</i>.
     */
    public static Builder create() {
        return new Builder();
    }

    /**
     * Devuelve las rutas del techo, en su orden, con {@code []} en las listas
     * ({@code transporte.entregas[].telefono}).
     *
     * @return una lista inmodificable de 15 rutas.
     */
    public static List<String> getTecho() {
        return Techo.RUTAS;
    }

    /**
     * Devuelve las rutas nombradas con {@code campo(...)}, tal como se declararon, en el orden del techo.
     *
     * @return un conjunto inmodificable.
     */
    public Set<String> getCampos() {
        return campos;
    }

    /**
     * Devuelve las rutas nombradas con {@code campoSoloVaciado(...)}, en el orden del techo.
     *
     * @return un conjunto inmodificable.
     */
    public Set<String> getCamposSoloVaciado() {
        return camposSoloVaciado;
    }

    /**
     * Qué permite la política sobre una ruta del techo.
     *
     * @param forma la ruta con {@code []}.
     * @return el nivel.
     */
    Nivel nivel(String forma) {
        if (campos.contains(forma)) {
            return Nivel.TODO;
        }
        return camposSoloVaciado.contains(forma) ? Nivel.SOLO_VACIAR : Nivel.NINGUNO;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PoliticaComprobante)) {
            return false;
        }
        PoliticaComprobante p = (PoliticaComprobante) o;
        return campos.equals(p.campos) && camposSoloVaciado.equals(p.camposSoloVaciado);
    }

    @Override
    public int hashCode() {
        return Objects.hash(campos, camposSoloVaciado);
    }

    @Override
    public String toString() {
        return "PoliticaComprobante[campos=" + campos + ", camposSoloVaciado=" + camposSoloVaciado + "]";
    }

    /**
     * <i>Builder</i> de {@link PoliticaComprobante}. Cada método devuelve el mismo <i>builder</i>; si una ruta se nombra
     * dos veces, gana la última. No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Map<String, Boolean> declaradas = new LinkedHashMap<>();

        private Builder() {
        }

        /**
         * Permite todo lo que el techo deja hacer con la ruta: asignar, modificar y vaciar, o solo vaciar en las tres
         * rutas de solo vaciado.
         *
         * @param ruta una ruta de {@link PoliticaComprobante#getTecho()}, con {@code []} en las listas.
         * @return este <i>builder</i>.
         * @throws IllegalArgumentException si la ruta es nula, vacía, no existe, tiene índice o no es del techo (D43).
         */
        public Builder campo(String ruta) {
            declaradas.put(delTecho("campo", ruta), Boolean.FALSE);
            return this;
        }

        /**
         * Permite solo vaciar la ruta: {@code clear(ruta)}, {@code set(ruta, null)} o {@code set(ruta, "   ")}.
         *
         * @param ruta una ruta de {@link PoliticaComprobante#getTecho()}, con {@code []} en las listas.
         * @return este <i>builder</i>.
         * @throws IllegalArgumentException si la ruta es nula, vacía, no existe, tiene índice o no es del techo (D43).
         */
        public Builder campoSoloVaciado(String ruta) {
            declaradas.put(delTecho("campoSoloVaciado", ruta), Boolean.TRUE);
            return this;
        }

        /** La ruta si es del techo; si no, el error de uso de D43. */
        private static String delTecho(String metodo, String ruta) {
            if (ruta == null || Techo.fila(ruta) == null) {
                throw new IllegalArgumentException("PoliticaComprobante." + metodo + ": la ruta \"" + ruta + "\" no es un "
                        + "campo que un gestor pueda modificar. Los campos permitidos son los de "
                        + "PoliticaComprobante.getTecho(): " + String.join(", ", Techo.RUTAS) + ".");
            }
            return ruta;
        }

        /**
         * Construye la política. No lanza.
         *
         * @return la política.
         */
        public PoliticaComprobante build() {
            return new PoliticaComprobante(declaradas);
        }
    }
}
