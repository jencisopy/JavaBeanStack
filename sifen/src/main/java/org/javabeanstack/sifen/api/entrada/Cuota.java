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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;

/**
 * Una cuota de una operación a crédito ({@code gCuotas}) en la entrada neutra (plan JBSENT): monto y vencimiento.
 * La moneda es una sola por crédito ({@code Credito.Builder.monedaCuotas(...)}, D31, D39).
 *
 * <p>Inmutable y apta para compartir entre hilos; se crea con {@code create(...)}, con el monto como
 * {@code BigDecimal} o con los atajos {@code String} y {@code long} (D14). Un texto que no es un número no lanza:
 * el monto queda {@code null}, el valor original queda entre los valores no admitidos del {@link Credito} que la
 * contiene ({@code cuotas[i].monto}) y la validación lo informa (D26).</p>
 */
@Provisional
public final class Cuota {
    private final BigDecimal monto;
    private final LocalDate vencimiento;
    private final Map<String, String> noAdmitidos;

    private Cuota(BigDecimal monto, LocalDate vencimiento, Carga carga) {
        this.monto = monto;
        this.vencimiento = vencimiento;
        this.noAdmitidos = carga.mapa();
    }

    /**
     * Crea una cuota.
     *
     * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
     * admitido (DA9).</p>
     *
     * @param monto el monto de la cuota ({@code dMonCuota}; obligatorio, JBS-E-54); {@code null} es «no cargado».
     * @param vencimiento el vencimiento ({@code dVencCuo}). Una fecha con año fuera de 1 a 9999 no se carga: queda
     *        como valor no admitido (DA16). El crédito lo informa como
     *        {@code cuotas[i].vencimiento}.
     * @return la cuota.
     */
    public static Cuota create(BigDecimal monto, LocalDate vencimiento) {
        Carga carga = new Carga();
        return new Cuota(carga.importe("monto", monto), carga.fecha("vencimiento", vencimiento), carga);
    }

    /**
     * Crea una cuota con el monto como texto (N5). {@code "100.000"} es cien; un texto con coma o separador de miles
     * es un valor no admitido.
     *
     * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
     * admitido (DA9).</p>
     *
     * @param monto el monto de la cuota ({@code dMonCuota}), con punto decimal; {@code null} es «no cargado».
     * @param vencimiento el vencimiento ({@code dVencCuo}). Una fecha con año fuera de 1 a 9999 no se carga: queda
     *        como valor no admitido (DA16). El crédito lo informa como
     *        {@code cuotas[i].vencimiento}.
     * @return la cuota.
     */
    public static Cuota create(String monto, LocalDate vencimiento) {
        Carga carga = new Carga();
        return new Cuota(carga.importe("monto", monto), carga.fecha("vencimiento", vencimiento), carga);
    }

    /**
     * Crea una cuota con el monto entero (N5).
     *
     * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
     * admitido (DA9).</p>
     *
     * @param monto el monto de la cuota ({@code dMonCuota}), sin decimales.
     * @param vencimiento el vencimiento ({@code dVencCuo}). Una fecha con año fuera de 1 a 9999 no se carga: queda
     *        como valor no admitido (DA16). El crédito lo informa como
     *        {@code cuotas[i].vencimiento}.
     * @return la cuota.
     */
    public static Cuota create(long monto, LocalDate vencimiento) {
        Carga carga = new Carga();
        return new Cuota(carga.importe("monto", monto), carga.fecha("vencimiento", vencimiento), carga);
    }

    /**
     * Devuelve el monto de la cuota ({@code dMonCuota}), con la escala con que se cargó.
     *
     * @return el monto, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getMonto() {
        return monto;
    }

    /**
     * Devuelve el vencimiento ({@code dVencCuo}).
     *
     * @return el vencimiento, o {@code null} si no se cargó.
     */
    public LocalDate getVencimiento() {
        return vencimiento;
    }

    /**
     * Los valores no admitidos de la cuota ({@code monto}); los publica el {@link Credito} que la contiene.
     *
     * @return el mapa inmodificable.
     */
    Map<String, String> noAdmitidos() {
        return noAdmitidos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Cuota)) {
            return false;
        }
        Cuota c = (Cuota) o;
        return Objects.equals(monto, c.monto) && Objects.equals(vencimiento, c.vencimiento)
                && noAdmitidos.equals(c.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(monto, vencimiento, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Cuota[monto=" + monto + ", vencimiento=" + vencimiento + Valores.claves(noAdmitidos) + "]";
    }
}
