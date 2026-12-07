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
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Vendedor;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class AutofacturaEntradaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // El receptor de la autofactura es el propio emisor: lo carga la aplicación, no se copia.
            Receptor receptor = Receptor.contribuyente("80123456", TiTipCont.PERSONA_JURIDICA, "EMPRESA FICTICIA S.A.")
                    .tipoOperacion(TiTiOpe.B2C)
                    .build();

            Comprobante autofactura = Comprobante.autofactura()
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero("001", "001", "0000003")
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .emisor(FacturaEntradaEjemplo.emisor())
                    .receptor(receptor)
                    .tipoTransaccion(TTipTra.COMPRA_PRODUCTOS)
                    .moneda(CMondT.PYG)
                    .vendedor(Vendedor.extranjero(TiTipDoc.PASAPORTE, "XK998877", "VENDEDOR EXTRANJERO FICTICIO")
                            .direccion("MERCADO FICTICIO DE ABASTO")
                            .numeroCasa(0)
                            .ubicacion(FacturaEntradaEjemplo.asuncion())
                            .lugarTransaccion("CAMINO FICTICIO", FacturaEntradaEjemplo.asuncion())
                            .build())
                    .item(Item.create("ITEM-1", FacturaEntradaEjemplo.LEYENDA_ITEM)
                            .cantidad(new BigDecimal("10"))
                            .precioUnitario(new BigDecimal("15000"))   // en la autofactura, sin IVA
                            .build())
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("150000")).build())
                    .documentoAsociado(DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE))
                    .build();

            ComprobanteValidado v = sifen.validate(autofactura);
            System.out.println("Válida: " + v.isValida());
            SendResult r = sifen.send(sifen.sign(v.getDocumento()));
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }
}
