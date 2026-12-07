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

import java.util.Objects;
import org.javabeanstack.sifen.Provisional;

/**
 * Lo que hizo el gestor de eventos de la entrada con un campo (D46): la librería lo arma sola comparando el valor de
 * antes con el de después; el gestor no lo declara. Se leen en {@link Comprobante#getAjustes()} y en
 * {@link ComprobanteValidado#getAjustes()}.
 *
 * <table>
 *   <caption>Datos de cada resultado</caption>
 *   <tr><th>Resultado</th><th>{@code getValorAnterior()}</th><th>{@code getValorNuevo()}</th><th>{@code getMotivo()}</th></tr>
 *   <tr><td>{@code ASIGNADO}</td><td>{@code null}</td><td>el valor</td><td>{@code null}</td></tr>
 *   <tr><td>{@code MODIFICADO}</td><td>el de antes</td><td>el nuevo</td><td>{@code null}</td></tr>
 *   <tr><td>{@code VACIADO}</td><td>el de antes</td><td>{@code null}</td><td>{@code null}</td></tr>
 *   <tr><td>{@code IGNORADO_NO_PERMITIDO}</td><td>el del campo en el primer intento, con lo ya escrito (el de
 *       {@code VistaComprobante.get})</td><td>el último que se quiso poner, ya normalizado; {@code null} si era un
 *       vaciado</td><td>el texto fijo del motivo</td></tr>
 *   <tr><td>{@code GESTOR_FALLIDO}</td><td>{@code null}</td><td>{@code null}</td><td>«El gestor lanzó una excepción:
 *       {clase}.», sin el mensaje de la excepción</td></tr>
 * </table>
 *
 * <p>Inmutable. {@code equals} y {@code hashCode} por sus cinco datos. El {@code toString} muestra solo la ruta y el
 * resultado, nunca los valores ni el motivo: los campos que puede tocar un gestor son datos de personas.</p>
 */
@Provisional
public final class Ajuste {
    /** Texto del motivo de {@code GESTOR_FALLIDO}, sin la clase ni el punto final. */
    private static final String GESTOR_FALLIDO = "El gestor lanzó una excepción: ";

    private final String ruta;
    private final ResultadoAjuste resultado;
    private final Object valorAnterior;
    private final Object valorNuevo;
    private final String motivo;

    private Ajuste(String ruta, ResultadoAjuste resultado, Object valorAnterior, Object valorNuevo, String motivo) {
        this.ruta = ruta;
        this.resultado = resultado;
        this.valorAnterior = valorAnterior;
        this.valorNuevo = valorNuevo;
        this.motivo = motivo;
    }

    /**
     * Un cambio aplicado: {@code ASIGNADO}, {@code MODIFICADO} o {@code VACIADO}, según los valores.
     *
     * @param ruta la ruta, con índice.
     * @param antes el valor del paso 1.
     * @param despues el valor que quedó (distinto de {@code antes}).
     * @return el ajuste.
     */
    static Ajuste aplicado(String ruta, Object antes, Object despues) {
        ResultadoAjuste r;
        if (antes == null) {
            r = ResultadoAjuste.ASIGNADO;
        } else if (despues == null) {
            r = ResultadoAjuste.VACIADO;
        } else {
            r = ResultadoAjuste.MODIFICADO;
        }
        return new Ajuste(ruta, r, antes, despues, null);
    }

    /**
     * Una escritura que no se pudo hacer.
     *
     * @param ruta la ruta, como la escribió el gestor.
     * @param antes el valor del campo en el primer intento.
     * @param nuevo el valor que se quiso poner, o {@code null} si era un vaciado.
     * @param motivo el texto fijo del motivo.
     * @return el ajuste.
     */
    static Ajuste ignorado(String ruta, Object antes, Object nuevo, String motivo) {
        return new Ajuste(ruta, ResultadoAjuste.IGNORADO_NO_PERMITIDO, antes, nuevo, motivo);
    }

    /**
     * El único ajuste de un gestor que lanzó una excepción (D47).
     *
     * @param error la excepción.
     * @return el ajuste, sin ruta ni valores, con la clase de la excepción y sin su mensaje.
     */
    static Ajuste fallido(Throwable error) {
        return new Ajuste(null, ResultadoAjuste.GESTOR_FALLIDO, null, null,
                GESTOR_FALLIDO + error.getClass().getName() + ".");
    }

    /**
     * Devuelve la ruta del campo, con índice ({@code transporte.entregas[0].telefono}).
     *
     * @return la ruta; {@code null} en {@code GESTOR_FALLIDO} o si el gestor escribió en una ruta nula.
     */
    public String getRuta() {
        return ruta;
    }

    /**
     * Devuelve qué pasó con el campo.
     *
     * @return el resultado.
     */
    public ResultadoAjuste getResultado() {
        return resultado;
    }

    /**
     * Devuelve el valor de antes: un {@code String}, el {@code Integer} del número de casa o la {@link Ubicacion}.
     *
     * @return el valor, o {@code null} si el campo estaba sin cargar o el resultado no lo lleva.
     */
    public Object getValorAnterior() {
        return valorAnterior;
    }

    /**
     * Devuelve el valor que quedó o, si se ignoró, el que se quiso poner.
     *
     * @return el valor, o {@code null} si quedó sin cargar o si el intento era un vaciado.
     */
    public Object getValorNuevo() {
        return valorNuevo;
    }

    /**
     * Devuelve por qué se ignoró la escritura o por qué falló el gestor: el texto fijo, sin la ruta ni ningún valor.
     *
     * @return el motivo; {@code null} en {@code ASIGNADO}, {@code MODIFICADO} y {@code VACIADO}.
     */
    public String getMotivo() {
        return motivo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ajuste)) {
            return false;
        }
        Ajuste a = (Ajuste) o;
        return Objects.equals(ruta, a.ruta) && resultado == a.resultado && Objects.equals(valorAnterior, a.valorAnterior)
                && Objects.equals(valorNuevo, a.valorNuevo) && Objects.equals(motivo, a.motivo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ruta, resultado, valorAnterior, valorNuevo, motivo);
    }

    @Override
    public String toString() {
        return "Ajuste[ruta=" + ruta + ", resultado=" + resultado + "]";
    }
}
