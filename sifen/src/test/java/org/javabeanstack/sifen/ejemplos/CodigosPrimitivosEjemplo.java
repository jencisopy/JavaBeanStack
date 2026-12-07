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
import java.time.ZonedDateTime;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class CodigosPrimitivosEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // Los códigos del MT tal como vienen de las tablas de la aplicación: Integer o String.
            Integer tipoTransaccion = 1;                       // venta de mercadería
            String moneda = "pyg";                             // por el nombre, sin distinguir mayúsculas
            Integer condicionAnticipo = null;                  // una variable nula es «no cargado»
            Integer unidadMedida = 77;                         // unidad
            Integer afectacionIva = 1;                         // gravado

            Comprobante.Builder b = Comprobante.factura()
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero(1, 1, 8)                           // "001", "001", "0000008"
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .tipoTransaccion(tipoTransaccion)
                    .moneda(moneda)
                    .condicionAnticipo(condicionAnticipo)      // condicionAnticipo(null) no compila: es ambiguo
                    .emisor(FacturaEntradaEjemplo.emisor())
                    .receptor(Receptor.contribuyente("80654321", 2, "CLIENTE FICTICIO S.A.")   // 2: persona jurídica
                            .tipoOperacion(1)                  // B2B
                            .direccion("RUTA FICTICIA KM 1")
                            .numeroCasa(0)
                            .ubicacion(Ubicacion.create(1, 1, "ASUNCION (DISTRITO)"))   // departamento 1: capital
                            .build())
                    .indicadorPresencia(1)                     // operación presencial
                    .item(Item.create("ITEM-1", FacturaEntradaEjemplo.LEYENDA_ITEM)
                            .unidadMedida(unidadMedida)
                            .cantidad(new BigDecimal("2"))
                            .precioUnitario(new BigDecimal("50000"))
                            .afectacionIva(afectacionIva)
                            .tasaIva(new BigDecimal("10"))     // la proporción 100 la pone build() con la afectación 1
                            .build())
                    .contado(Pago.create(1).monto(new BigDecimal("100000")).build());   // 1: efectivo

            Comprobante factura = b.build();
            System.out.println("Tipo de transacción: " + factura.getTipoTransaccion().name()
                    + ", moneda: " + factura.getMoneda().name());
            System.out.println("Válida: " + sifen.validate(factura).isValida());

            // Un código que no existe no lanza: el getter devuelve null y el valor queda como no admitido.
            Comprobante conError = b.tipoTransaccion(99).build();  // en un builder la última llamada gana
            System.out.println("Tipo de transacción: " + conError.getTipoTransaccion()
                    + ", no admitidos: " + conError.getValoresNoAdmitidos());
            ComprobanteValidado v = sifen.validate(conError);
            for (ErrorComprobante e : v.getErrores()) {
                System.out.println(e.getRuta() + (e.isValorNoAdmitido() ? " (no admitido: " + e.getValor() + ")"
                        : " (" + e.getError().getCode() + ")") + ": " + e.getMensaje());
            }
        }
    }
}
