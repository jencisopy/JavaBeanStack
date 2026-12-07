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
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class GestorFlexibleEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // Datos como llegan de una tabla: un teléfono que no es un teléfono y una dirección sin ciudad.
            Receptor receptor = Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                    .tipoOperacion(TiTiOpe.B2B)
                    .direccion("RUTA FICTICIA KM 1")
                    .numeroCasa(15)
                    .ubicacion(Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)", null, null))
                    .telefono("NO TIENE")
                    .celular("+595 (981) 123-456")
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000009")
                    .receptor(receptor)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .gestor(IGestorComprobante.flexible())     // sin gestor, build() no cambia nada
                    .build();

            for (Ajuste a : factura.getAjustes()) {           // lo que cambió el gestor: conviene registrarlo
                System.out.println(a.getRuta() + ": " + a.getResultado());
            }
            System.out.println("Celular: " + factura.getReceptor().getCelular());
            System.out.println("Dirección del receptor cargado: " + receptor.getDireccion());   // no cambia

            ComprobanteValidado v = sifen.validate(factura);   // valida lo que quedó
            System.out.println("Válida: " + v.isValida() + ", ajustes: " + v.getAjustes().size());
        }
    }
}
