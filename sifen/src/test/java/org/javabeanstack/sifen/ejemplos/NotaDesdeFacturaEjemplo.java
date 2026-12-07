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
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class NotaDesdeFacturaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Comprobante factura = FacturaEntradaEjemplo.factura("0000004")
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .build();
            SignedDocument firmada = sifen.sign(sifen.toDocument(factura));
            // GRABAR firmada.getXml() y su CDC; la aplicación los guarda junto con la venta
            sifen.send(firmada);

            // La nota copia de la factura el emisor, el receptor, el tipo de impuesto, la moneda y el tipo de cambio,
            // y agrega el documento asociado con el CDC. Lo demás se carga.
            Comprobante nota = Comprobante.notaCredito(factura, firmada.getCdc())
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero("001", "001", "0000005")
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .motivo(TiMotEmi.DEVOLUCION)
                    .item(Item.create(factura.getItems().get(0))   // nota parcial: un ítem de la factura, otra cantidad
                            .cantidad(new BigDecimal("1"))
                            .build())
                    .build();
            // Nota total: Comprobante.notaCredito(factura, cdc).items(factura.getItems())
            System.out.println("Asociada al CDC de la factura: "
                    + nota.getDocumentosAsociados().get(0).getCdc().equals(firmada.getCdc()));
            System.out.println("Mismo emisor y receptor: " + (nota.getEmisor() == factura.getEmisor()
                    && nota.getReceptor() == factura.getReceptor()));

            ComprobanteValidado v = sifen.validate(nota);
            System.out.println("Válida: " + v.isValida());
            SendResult r = sifen.send(sifen.sign(v.getDocumento()));
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }
}
