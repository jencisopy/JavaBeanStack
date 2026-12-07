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
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Transportista;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class RemisionEntradaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            LocalDate hoy = LocalDate.now(FacturaEntradaEjemplo.ASUNCION);

            Transporte transporte = Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.EMISOR_FACTURA_ELECTRONICA)
                    .tipo(TiTTrans.PROPIO)
                    .traslado(hoy, hoy.plusDays(1))            // inicio y fin estimados del traslado
                    .salida(Local.create("CALLE FICTICIA", FacturaEntradaEjemplo.asuncion()).numeroCasa(123).build())
                    .entrega(Local.create("RUTA FICTICIA KM 1", FacturaEntradaEjemplo.asuncion()).numeroCasa(0).build())
                    .vehiculo(Vehiculo.create("CAMION", "TOYOTA").matricula("AAA000").build())
                    .transportista(Transportista.contribuyente("80123456", "EMPRESA FICTICIA S.A.")
                            .chofer("3456789", "CHOFER FICTICIO", "CALLE FICTICIA")   // documento, nombre y dirección
                            .domicilioFiscal("CALLE FICTICIA")
                            .build())
                    .build();

            Comprobante remision = Comprobante.notaRemision()  // sin moneda, sin condición y sin totales
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero("001", "001", "0000002")
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .infoFisco("Traslado de mercaderias de prueba")
                    .emisor(FacturaEntradaEjemplo.emisor())
                    .receptor(FacturaEntradaEjemplo.receptor())
                    .motivoTraslado(TiMotivTras.TRASLADO_POR_VENTAS)
                    .responsableEmision(TiRespEmiNR.EMISOR_FACTURA)
                    .kilometros(25)
                    .fechaFactura(hoy)                         // por ventas y sin documento asociado: la fecha de la factura
                    .transporte(transporte)
                    .item(Item.create("ITEM-1", FacturaEntradaEjemplo.LEYENDA_ITEM)
                            .cantidad(new BigDecimal("12"))    // en la remisión, sin precio ni IVA
                            .build())
                    .build();

            // Sin la relevancia de la mercadería, build() pone la de «sin tolerancia» en cada ítem de la remisión.
            Item item = remision.getItems().get(0);
            System.out.println("Relevancia: " + item.getRelevanciaMercaderia().name() + ", quiebra o merma: "
                    + item.getCantidadQuiebraMerma() + " / " + item.getPorcentajeQuiebraMerma());

            ComprobanteValidado v = sifen.validate(remision);
            System.out.println("Válida: " + v.isValida());
            SignedDocument doc = sifen.sign(v.getDocumento());
            SendResult r = sifen.send(doc);
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }
}
