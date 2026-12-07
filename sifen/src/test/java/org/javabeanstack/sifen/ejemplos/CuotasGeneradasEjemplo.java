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
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Cuota;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class CuotasGeneradasEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // 3 cuotas por 100.000, la primera el 31/01 y después una por mes. build() las reparte con los
            // decimales de la moneda (0 en guaraníes) y deja el resto en la última.
            Credito credito = Credito.enCuotas(3, new BigDecimal("100000"), LocalDate.of(2027, 1, 31), Period.ofMonths(1))
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000007")
                    .credito(credito)                          // sin entrega inicial
                    .build();

            Credito resuelto = factura.getCredito();          // el del comprobante, ya con las cuotas
            System.out.println("Cuotas: " + resuelto.getCantidadCuotas());
            for (Cuota c : resuelto.getCuotas()) {
                System.out.println(c.getMonto() + " vence el " + c.getVencimiento());
            }

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
        }
    }
}
