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
package org.javabeanstack.sifen.api.entrada;

import java.util.Objects;
import org.javabeanstack.sifen.Provisional;

/**
 * Datos del cheque de un pago ({@code gPagCheq}) en la entrada neutra (plan JBSENT): número y banco emisor. Va en
 * un {@link Pago} de tipo cheque ({@code Pago.Builder.cheque(...)}, E630).
 *
 * <p>Inmutable y apta para compartir entre hilos; se crea con {@link #create(String, String)}. El número se completa
 * con ceros a la izquierda hasta 8 dígitos si tiene solo dígitos (N1). Su {@code toString} no muestra datos.</p>
 */
@Provisional
public final class PagoCheque {
    /** Largo del número de cheque en el MT ({@code dNumCheq}). */
    private static final int LARGO_NUMERO = 8;

    private final String numero;
    private final String banco;

    private PagoCheque(String numero, String banco) {
        this.numero = Valores.ceros(numero, LARGO_NUMERO);
        this.banco = Valores.texto(banco);
    }

    /**
     * Crea los datos de un cheque.
     *
     * @param numero el número del cheque ({@code dNumCheq}; obligatorio, JBS-E-44); con solo dígitos se completa
     *        con ceros a la izquierda hasta 8.
     * @param banco el banco emisor ({@code dBcoEmi}; obligatorio, JBS-E-45).
     * @return los datos del cheque.
     */
    public static PagoCheque create(String numero, String banco) {
        return new PagoCheque(numero, banco);
    }

    /**
     * Devuelve el número del cheque ({@code dNumCheq}), ya normalizado.
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumero() {
        return numero;
    }

    /**
     * Devuelve el banco emisor ({@code dBcoEmi}).
     *
     * @return el banco, o {@code null} si no se cargó.
     */
    public String getBanco() {
        return banco;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PagoCheque)) {
            return false;
        }
        PagoCheque c = (PagoCheque) o;
        return Objects.equals(numero, c.numero) && Objects.equals(banco, c.banco);
    }

    @Override
    public int hashCode() {
        return Objects.hash(numero, banco);
    }

    @Override
    public String toString() {
        return "PagoCheque[]";
    }
}
