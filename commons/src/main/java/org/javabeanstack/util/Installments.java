/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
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
package org.javabeanstack.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Reparte un total en cuotas y calcula sus vencimientos.
 *
 * <pre>{@code
 * // 34.50, 33 y 33; el 02/03, el 01/04 y el 01/05
 * Installments.plan(new BigDecimal("100.50"), 3, 0, LocalDate.of(2027, 3, 2), 30, false);
 * }</pre>
 *
 * @author Jorge Enciso
 */
public final class Installments {

    /** Días que se toman como un mes cuando el día del mes es fijo. */
    private static final int MONTH_DAYS = 30;

    private Installments() {
    }

    /**
     * Una cuota.
     *
     * @param number número de la cuota, desde 1.
     * @param dueDate vencimiento.
     * @param amount monto.
     */
    public record Installment(int number, LocalDate dueDate, BigDecimal amount) {
    }

    /**
     * Reparte un total en partes iguales, truncadas a la escala pedida. El
     * resto va a la primera, que conserva los decimales del total: la suma
     * siempre es exacta. Si el total no alcanza, las demás quedan en cero; no es
     * un error, lo juzga quien llama.
     *
     * @param total el total a repartir.
     * @param count cantidad de partes, 1 o más.
     * @param scale decimales de cada parte, 0 o más.
     * @return los montos, en orden.
     * @throws IllegalArgumentException si {@code count} es menor que 1 o
     * {@code scale} es negativo.
     */
    public static List<BigDecimal> split(BigDecimal total, int count, int scale) {
        checkCount(count);
        if (scale < 0) {
            throw new IllegalArgumentException("scale: " + scale);
        }
        BigDecimal part = total.divide(BigDecimal.valueOf(count), scale, RoundingMode.DOWN);
        List<BigDecimal> amounts = new ArrayList<>(count);
        amounts.add(total.subtract(part.multiply(BigDecimal.valueOf(count - 1L))));
        for (int i = 1; i < count; i++) {
            amounts.add(part);
        }
        return List.copyOf(amounts);
    }

    /**
     * Calcula los vencimientos, siempre contados desde el primero: con día fijo,
     * un 31 pasa a 28 o a 30 en el mes corto y vuelve a 31.
     *
     * @param first primer vencimiento.
     * @param count cantidad de vencimientos, 1 o más.
     * @param periodDays días entre uno y otro; se aplican tal cual, también en
     * cero o negativos.
     * @param fixedDay si se conserva el día del mes. Vale solo cuando
     * {@code periodDays} es múltiplo de 30 (30 es un mes, 60 son dos); si no lo
     * es, se cuenta por días.
     * @return los vencimientos, en orden.
     * @throws IllegalArgumentException si {@code count} es menor que 1.
     * @throws NullPointerException si {@code first} es nulo.
     */
    public static List<LocalDate> dueDates(LocalDate first, int count, int periodDays, boolean fixedDay) {
        checkCount(count);
        boolean byMonth = fixedDay && periodDays % MONTH_DAYS == 0;
        return IntStream.range(0, count)
                .mapToObj(i -> byMonth
                        ? first.plusMonths((long) periodDays / MONTH_DAYS * i)
                        : first.plusDays((long) periodDays * i))
                .toList();
    }

    /**
     * Arma las cuotas: los montos de {@link #split} con los vencimientos de
     * {@link #dueDates}.
     *
     * @param total el total a repartir.
     * @param count cantidad de cuotas, 1 o más.
     * @param scale decimales de cada cuota, 0 o más.
     * @param first primer vencimiento.
     * @param periodDays días entre cuotas.
     * @param fixedDay si se conserva el día del mes.
     * @return las cuotas, en orden.
     * @throws IllegalArgumentException si {@code count} es menor que 1 o
     * {@code scale} es negativo.
     */
    public static List<Installment> plan(BigDecimal total, int count, int scale,
            LocalDate first, int periodDays, boolean fixedDay) {
        List<BigDecimal> amounts = split(total, count, scale);
        List<LocalDate> dates = dueDates(first, count, periodDays, fixedDay);
        return IntStream.range(0, count)
                .mapToObj(i -> new Installment(i + 1, dates.get(i), amounts.get(i)))
                .toList();
    }

    private static void checkCount(int count) {
        if (count < 1) {
            throw new IllegalArgumentException("count: " + count);
        }
    }
}
