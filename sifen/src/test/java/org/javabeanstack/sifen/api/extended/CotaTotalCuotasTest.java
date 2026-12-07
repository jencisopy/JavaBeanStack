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

import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * El residuo de la cota del total de las cuotas generadas (DA3; M2-11). Un
 * cero con más de 18 decimales no genera cuotas y queda como valor no admitido en {@code credito.cuotas}, igual
 * que los demás totales fuera de la cota.
 */
public class CotaTotalCuotasTest {

    private static Comprobante conTotal(String total) {
        return Comprobante.factura().moneda("PYG")
                .credito(Credito.enCuotas(3, total, LocalDate.of(2026, 1, 31), Period.ofMonths(1)).build()).build();
    }

    @Test
    public void ceroConExponenteNegativoEnormeEsValorNoAdmitido() {
        for (String total : List.of("0E-2000000000", "0E-19", "-0E-100")) {
            Comprobante comprobante = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(5), () -> conTotal(total), total);
            Assertions.assertEquals(List.of(), comprobante.getCredito().getCuotas(), total);
            Assertions.assertEquals(total, comprobante.getValoresNoAdmitidos().get("credito.cuotas"), total);
        }
    }

    /** Negativo: un cero con pocos decimales sigue en la cota (genera cuotas en cero, que informa la validación). */
    @Test
    public void ceroConPocosDecimalesSigueEnLaCota() {
        for (String total : List.of("0", "0.00", "0E-18")) {
            Comprobante comprobante = conTotal(total);
            Assertions.assertNull(comprobante.getValoresNoAdmitidos().get("credito.cuotas"), total);
            Assertions.assertEquals(3, comprobante.getCredito().getCuotas().size(), total);
        }
    }
}
