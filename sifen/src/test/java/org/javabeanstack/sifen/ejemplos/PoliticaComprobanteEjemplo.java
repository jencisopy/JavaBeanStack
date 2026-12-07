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
import org.javabeanstack.sifen.api.extended.PoliticaComprobante;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class PoliticaComprobanteEjemplo {

    /** Solo limpieza: el gestor puede vaciar el contacto y la dirección del receptor, y nada más. Se arma una vez. */
    static final PoliticaComprobante SOLO_LIMPIEZA = PoliticaComprobante.create()
            .campoSoloVaciado("receptor.telefono")
            .campoSoloVaciado("receptor.celular")
            .campoSoloVaciado("receptor.direccion")
            .campo("receptor.numeroCasa")              // en el techo solo se vacía: campo(...) permite eso
            .campo("receptor.ubicacion")
            .build();

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            IGestorComprobante gestor = vista -> {
                IGestorComprobante.flexible().beforeBuild(vista);
                vista.set("receptor.email", "otro@example.com");   // la política no lo incluye
                vista.set("receptor.telefono", "021 000000");      // la política solo deja vaciarlo
            };
            Receptor receptor = Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                    .tipoOperacion(TiTiOpe.B2B)
                    .direccion("RUTA FICTICIA KM 1")                // sin ubicación: no hay ciudad
                    .telefono("S/N")
                    .email("recepcion@example.com")
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000011")
                    .receptor(receptor)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .gestor(gestor)
                    .politica(SOLO_LIMPIEZA)                   // sin política rige todo el techo
                    .build();

            for (Ajuste a : factura.getAjustes()) {
                System.out.println(a.getRuta() + ": " + a.getResultado()
                        + (a.getMotivo() == null ? "" : " (" + a.getMotivo() + ")"));
            }
            System.out.println("Correo: " + factura.getReceptor().getEmail());

            try {
                PoliticaComprobante.create().campo("receptor.ruc");  // fuera del techo: error de uso, al armarla
            } catch (IllegalArgumentException x) {
                System.out.println("receptor.ruc en la política: " + x.getClass().getSimpleName());
            }

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
        }
    }
}
