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
import org.javabeanstack.sifen.core.validation.ValidationError;

/**
 * Un error o un aviso de la validación de una entrada neutra, con la ruta de la entrada (D35). Lo arma
 * {@link ComprobanteValidado}; no tiene fábrica pública.
 *
 * <p>Hay dos clases: el que viene de una regla del catálogo ({@link #getError()} con el {@code ValidationError} de
 * {@code DEValidator}, su código y la ruta del MT) y el de un <b>valor no admitido</b> (D26: un código desconocido, un
 * número fuera de rango, un importe en texto que no es un número), que no viene de ninguna regla y por eso no tiene
 * código ({@link #getError()} es {@code null}, D8). Inmutable; {@code equals} y {@code hashCode} por valor; su
 * {@code toString} muestra la ruta y el mensaje.</p>
 */
@Provisional
public final class ErrorComprobante {
    /** Largo máximo del valor original que se guarda y se muestra en el mensaje. */
    static final int MAX_VALOR = 40;

    private final String ruta;
    private final String mensaje;
    private final ValidationError error;
    private final boolean valorNoAdmitido;
    private final String valor;

    private ErrorComprobante(String ruta, String mensaje, ValidationError error, boolean valorNoAdmitido, String valor) {
        this.ruta = ruta;
        this.mensaje = mensaje;
        this.error = error;
        this.valorNoAdmitido = valorNoAdmitido;
        this.valor = valor;
    }

    /** El error o aviso de una regla, con la ruta traducida por {@link Comprobante#pathOf(String)}. */
    static ErrorComprobante deRegla(ValidationError error) {
        return new ErrorComprobante(Comprobante.pathOf(error.getPath()), error.getMessage(), error, false, null);
    }

    /** El error de un valor no admitido (D26): la ruta de la entrada y el valor original, hasta 40 caracteres. */
    static ErrorComprobante deValorNoAdmitido(String ruta, String original) {
        String v = original == null ? "" : original;
        if (v.length() > MAX_VALOR) {
            v = v.substring(0, MAX_VALOR);
        }
        String mensaje = "El valor «" + v + "» no se puede cargar en este dato: no es un código de la tabla del manual "
                + "técnico, no es un número válido o está fuera del rango admitido.";
        return new ErrorComprobante(ruta, mensaje, null, true, v);
    }

    /**
     * Devuelve la ruta de la entrada ({@code items[0].cantidad}); la del MT si no tiene equivalente en la entrada.
     *
     * @return la ruta.
     */
    public String getRuta() {
        return ruta;
    }

    /**
     * Devuelve el mensaje para el usuario, en español.
     *
     * @return el mensaje.
     */
    public String getMensaje() {
        return mensaje;
    }

    /**
     * Devuelve el error de {@code DEValidator}, con su código, su severidad y la ruta del MT.
     *
     * @return el error, o {@code null} en un valor no admitido.
     */
    public ValidationError getError() {
        return error;
    }

    /**
     * Devuelve si es un valor no admitido (D26): un código desconocido, un número fuera de rango o un importe en texto
     * que no es un número.
     *
     * @return {@code true} en un valor no admitido.
     */
    public boolean isValorNoAdmitido() {
        return valorNoAdmitido;
    }

    /**
     * Devuelve el valor original de un valor no admitido, hasta 40 caracteres.
     *
     * <p>Es el texto completo de la clave (DA13): en {@code credito.cantidadCuotas} puede traer dos valores separados
     * por {@code "; "} (la cantidad de {@code enCuotas(...)} que pasó el tope de 999 y la de {@code cantidadCuotas(n)},
     * DA4). El tope de 40 caracteres se aplica a ese texto completo, no a cada valor. Un importe rechazado por la cota
     * (DA9) se guarda como se cargó: el texto o el {@code toString()} del {@code BigDecimal}.</p>
     *
     * @return el valor, o {@code null} si no es un valor no admitido.
     */
    public String getValor() {
        return valor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ErrorComprobante)) {
            return false;
        }
        ErrorComprobante e = (ErrorComprobante) o;
        return valorNoAdmitido == e.valorNoAdmitido && Objects.equals(ruta, e.ruta) && Objects.equals(mensaje, e.mensaje)
                && Objects.equals(error, e.error) && Objects.equals(valor, e.valor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ruta, mensaje, error, valorNoAdmitido, valor);
    }

    @Override
    public String toString() {
        return "ErrorComprobante[" + ruta + ": " + mensaje + "]";
    }
}
