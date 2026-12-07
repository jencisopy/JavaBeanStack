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

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class ContadoEfectivoEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Comprobante factura = FacturaEntradaEjemplo.factura("0000006")
                    .contadoEfectivo()                         // un pago en efectivo por el total, que calcula la librería
                    .build();
            System.out.println("Contado en efectivo: " + factura.isContadoEfectivo()
                    + ", pagos cargados: " + factura.getPagos().size());

            DocumentoElectronico de = sifen.toDocument(factura);
            BigDecimal monto = de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).getdMonTiPag();
            System.out.println("Monto del pago: " + monto);

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
            SignedDocument doc = sifen.sign(v.getDocumento());
            System.out.println("Igual al total firmado: "
                    + (monto.compareTo(doc.getDocument().getgTotSub().getdTotGralOpe()) == 0));
        }
    }
}
