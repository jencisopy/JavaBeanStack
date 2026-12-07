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
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class ValidacionEntradaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Comprobante.Builder b = FacturaEntradaEjemplo.factura("0000009")
                    .indicadorPresencia(99)                    // no es un código de la tabla: valor no admitido
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto("100.000").build());   // "100.000" es cien

            // 1) Validar antes de numerar en firme: no firma, no contacta a SIFEN y no lanza por el contenido.
            ComprobanteValidado v = sifen.validate(b.build());
            System.out.println("Válida: " + v.isValida());
            for (ErrorComprobante e : v.getErrores()) {       // la ruta es la de la entrada
                String causa = e.isValorNoAdmitido() ? "no admitido: " + e.getValor() : e.getError().getCode();
                System.out.println("Error en " + e.getRuta() + " (" + causa + "): " + e.getMensaje());
            }
            for (ErrorComprobante a : v.getAvisos()) {        // los avisos no impiden firmar: hay que revisarlos
                System.out.println("Aviso en " + a.getRuta() + " (" + a.getError().getCode() + "): " + a.getMensaje());
            }

            // 2) Corregir y volver a validar; recién entonces se numera en firme y se firma.
            b.indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build());   // reemplaza
            v = sifen.validate(b.build());
            System.out.println("Válida: " + v.isValida() + ", avisos: " + v.getAvisos().size());
            SignedDocument doc = sifen.sign(v.getDocumento());
            System.out.println("Firmada: CDC de " + doc.getCdc().length() + " dígitos");
        }
    }
}
