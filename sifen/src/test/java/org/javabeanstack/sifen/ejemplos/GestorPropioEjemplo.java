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
import org.javabeanstack.sifen.api.entrada.Ajuste;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.EntradaValidada;
import org.javabeanstack.sifen.api.entrada.IGestorEntrada;
import org.javabeanstack.sifen.api.entrada.Pago;
import org.javabeanstack.sifen.api.entrada.Receptor;
import org.javabeanstack.sifen.api.entrada.VistaEntrada;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class GestorPropioEjemplo {

    /** Sin estado: todo lo que necesita lo lee de la vista. Una instancia sirve para todos los documentos e hilos. */
    static final class GestorDeLaEmpresa implements IGestorEntrada {
        @Override
        public void beforeBuild(VistaEntrada vista) {
            IGestorEntrada.flexible().beforeBuild(vista);       // primero, la limpieza de la librería
            Receptor r = vista.getEntrada().getReceptor();     // la entrada completa, solo para leer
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
            EntradaDE factura = FacturaEntradaEjemplo.factura("0000010")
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

            EntradaValidada v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
        }
    }
}
