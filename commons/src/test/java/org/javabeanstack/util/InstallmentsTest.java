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
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.javabeanstack.util.Installments.Installment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Reparto en cuotas y vencimientos. Los valores esperados están escritos a mano;
 * los montos se comparan con su escala.
 *
 * @author Jorge Enciso
 */
@DisplayName("Installments: reparto de un total en cuotas")
public class InstallmentsTest {

    private static List<BigDecimal> amounts(String values) {
        return Stream.of(values.split(" ")).map(BigDecimal::new).toList();
    }

    private static List<LocalDate> dates(String values) {
        return Stream.of(values.split(" ")).map(LocalDate::parse).toList();
    }

    @ParameterizedTest(name = "{0} en {1}, escala {2}")
    @DisplayName("split: partes truncadas, el resto a la primera y suma exacta")
    @CsvSource({
        "1000000, 3, 0, 333334 333333 333333",
        "1000000, 1, 0, 1000000",
        "900000, 3, 0, 300000 300000 300000",
        "100.50, 3, 0, 34.50 33 33",
        "100.50, 3, 2, 33.50 33.50 33.50",
        "100.00, 3, 2, 33.34 33.33 33.33",
        "100, 3, 2, 33.34 33.33 33.33",
        "10.1234, 4, 2, 2.5334 2.53 2.53 2.53",
        "10, 3, 4, 3.3334 3.3333 3.3333",
        "10.1234, 3, 4, 3.3746 3.3744 3.3744",
        "100.50, 1, 0, 100.50",
        "5, 3, 0, 3 1 1",
        "2, 3, 0, 2 0 0",
        "0, 2, 0, 0 0",
        "-100, 3, 0, -34 -33 -33"
    })
    void split(String total, int count, int scale, String expected) {
        List<BigDecimal> parts = Installments.split(new BigDecimal(total), count, scale);
        assertEquals(amounts(expected), parts);
        assertEquals(0, new BigDecimal(total).compareTo(parts.stream().reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    @ParameterizedTest(name = "{0} cada {2}, día fijo {3}")
    @DisplayName("dueDates: por días o por meses, siempre desde el primero")
    @CsvSource({
        // por días
        "2027-03-02, 3, 30, false, 2027-03-02 2027-04-01 2027-05-01",
        "2027-01-31, 3, 30, false, 2027-01-31 2027-03-02 2027-04-01",
        "2027-03-02, 1, 30, false, 2027-03-02",
        // día fijo, de a un mes: 29, 30 y 31 en año común y bisiesto
        "2027-01-29, 3, 30, true, 2027-01-29 2027-02-28 2027-03-29",
        "2027-01-30, 3, 30, true, 2027-01-30 2027-02-28 2027-03-30",
        "2027-01-31, 4, 30, true, 2027-01-31 2027-02-28 2027-03-31 2027-04-30",
        "2028-01-29, 3, 30, true, 2028-01-29 2028-02-29 2028-03-29",
        "2028-01-30, 3, 30, true, 2028-01-30 2028-02-29 2028-03-30",
        "2028-01-31, 3, 30, true, 2028-01-31 2028-02-29 2028-03-31",
        // día fijo, de a dos meses, con cambio de año
        "2026-12-31, 4, 60, true, 2026-12-31 2027-02-28 2027-04-30 2027-06-30",
        // 45 no es múltiplo de 30: por días
        "2027-01-31, 3, 45, true, 2027-01-31 2027-03-17 2027-05-01",
        // cero y negativos, tal cual
        "2027-03-31, 2, 0, true, 2027-03-31 2027-03-31",
        "2027-03-31, 2, 0, false, 2027-03-31 2027-03-31",
        "2027-03-31, 3, -30, true, 2027-03-31 2027-02-28 2027-01-31",
        "2027-03-31, 2, -10, false, 2027-03-31 2027-03-21"
    })
    void dueDates(String first, int count, int periodDays, boolean fixedDay, String expected) {
        assertEquals(dates(expected), Installments.dueDates(LocalDate.parse(first), count, periodDays, fixedDay));
    }

    @Test
    @DisplayName("plan: número, vencimiento y monto de cada cuota")
    void plan() {
        assertEquals(List.of(
                new Installment(1, LocalDate.parse("2027-01-31"), new BigDecimal("34.50")),
                new Installment(2, LocalDate.parse("2027-02-28"), new BigDecimal("33")),
                new Installment(3, LocalDate.parse("2027-03-31"), new BigDecimal("33"))),
                Installments.plan(new BigDecimal("100.50"), 3, 0, LocalDate.parse("2027-01-31"), 30, true));
    }

    @Test
    @DisplayName("Argumentos inválidos: cantidad menor que 1, escala negativa y primer vencimiento nulo")
    void invalidArguments() {
        LocalDate first = LocalDate.parse("2027-01-31");
        for (int count : new int[]{0, -1}) {
            assertThrows(IllegalArgumentException.class, () -> Installments.split(BigDecimal.TEN, count, 0));
            assertThrows(IllegalArgumentException.class, () -> Installments.dueDates(first, count, 30, false));
            assertThrows(IllegalArgumentException.class, () -> Installments.plan(BigDecimal.TEN, count, 0, first, 30, false));
        }
        assertThrows(IllegalArgumentException.class, () -> Installments.split(BigDecimal.TEN, 2, -1));
        assertThrows(NullPointerException.class, () -> Installments.dueDates(null, 2, 30, false));
    }
}
