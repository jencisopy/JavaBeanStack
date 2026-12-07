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
import java.util.Locale;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.VistaComprobante;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class GestorPropioEjemplo {

    /** Sin estado: todo lo que necesita lo lee de la vista. Una instancia sirve para todos los documentos e hilos. */
    static final class GestorDeLaEmpresa implements IGestorComprobante {
        @Override
        public void beforeBuild(VistaComprobante vista) {
            IGestorComprobante.flexible().beforeBuild(vista);   // primero, la limpieza de la librería
            Receptor r = vista.getComprobante().getReceptor();     // el comprobante completo, solo para leer
            if (r != null && vista.get("receptor.codigoCliente") == null) {
                vista.set("receptor.codigoCliente", "RUC-" + r.getRuc());                // asigna
            }
            Object email = vista.get("receptor.email");        // el valor actual, con lo ya escrito
            if (email != null) {
                vista.set("receptor.email", email.toString().toLowerCase(Locale.ROOT));   // modifica
            }
            vista.set("receptor.razonSocial", "OTRO NOMBRE");  // fuera del techo: se ignora y se anota
        }
    }

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Receptor receptor = Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                    .tipoOperacion(TiTiOpe.B2B)
                    .email("Recepcion@Example.COM")
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000010")
                    .receptor(receptor)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .gestor(new GestorDeLaEmpresa())
                    .build();

            for (Ajuste a : factura.getAjustes()) {
                System.out.println(a.getRuta() + ": " + a.getResultado()
                        + (a.getMotivo() == null ? "" : " (" + a.getMotivo() + ")"));
            }
            System.out.println("Código de cliente: " + factura.getReceptor().getCodigoCliente());
            System.out.println("Correo: " + factura.getReceptor().getEmail());
            System.out.println("Razón social: " + factura.getReceptor().getRazonSocial());

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
        }
    }
}
