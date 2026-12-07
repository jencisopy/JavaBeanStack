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
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class FacturaEntradaEjemplo {

    /** Toda fecha del DE va en hora de Asunción. */
    static final ZoneId ASUNCION = ZoneId.of("America/Asuncion");
    /** En DEV la razón social del emisor lleva la leyenda del ambiente de pruebas. */
    static final String LEYENDA_EMISOR = "DE generado en ambiente de prueba - sin valor comercial ni fiscal";
    /** En DEV la descripción del primer ítem lleva la leyenda del ambiente de pruebas. */
    static final String LEYENDA_ITEM =
            "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA";

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {   // sim.config(): DEV contra el simulador
            Comprobante factura = factura("0000001")
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .build();                                  // normaliza y pone los valores por omisión; no valida
            System.out.println("DV calculado del emisor: " + factura.getEmisor().getDv());
            System.out.println("Moneda del pago (por omisión): " + factura.getPagos().get(0).getMoneda().name());

            ComprobanteValidado v = sifen.validate(factura);   // convierte y valida; no firma ni contacta a SIFEN
            System.out.println("Válida: " + v.isValida() + ", avisos: " + v.getAvisos().size());

            SignedDocument doc = sifen.sign(v.getDocumento()); // el mismo pipeline que con Tg*
            // GRABAR doc.getXml() y los demás datos ANTES de enviar (ver «Emisión en dos pasos»)
            System.out.println("CDC de " + doc.getCdc().length() + " dígitos");
            TgTotSub tot = doc.getDocument().getgTotSub();             // los totales los calcula la librería
            System.out.println("Total: " + tot.getdTotGralOpe() + ", IVA 10 %: " + tot.getdIVA10());

            SendResult r = sifen.send(doc);
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }

    /**
     * Factura contado en guaraníes con un ítem gravado al 10 %, sin la condición de la operación.
     * El código de seguridad no se carga: lo genera build().
     */
    static Comprobante.Builder factura(String numero) {
        return Comprobante.factura()
                .timbrado(12345678, LocalDate.of(2026, 1, 2))
                .numero("001", "001", numero)                  // también numero(1, 1, 1): completa los ceros
                .fechaEmision(ZonedDateTime.now(ASUNCION))     // cualquier zona: build() la lleva a hora de Asunción
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA)
                .moneda(CMondT.PYG)
                .emisor(emisor())
                .receptor(receptor())
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                .item(Item.create("ITEM-1", LEYENDA_ITEM)
                        .cantidad(new BigDecimal("2"))
                        .precioUnitario(new BigDecimal("50000"))
                        .iva10()                               // afectación gravada, tasa 10, proporción 100
                        .build());
    }

    /** El emisor: se arma una vez por empresa y se comparte entre documentos e hilos. */
    static Emisor emisor() {
        return Emisor.create()
                .ruc("80123456")                               // el RUC del certificado, sin DV
                .tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .razonSocial(LEYENDA_EMISOR)
                .direccion("CALLE FICTICIA")
                .numeroCasa(123)
                .ubicacion(asuncion())
                .telefono("0210000000")
                .email("facturacion@example.com")
                .actividad("46900", "VENTA AL POR MAYOR NO ESPECIALIZADA")
                .build();                                      // sin dv(...): lo calcula build()
    }

    static Receptor receptor() {
        return Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                .tipoOperacion(TiTiOpe.B2B)
                .direccion("RUTA FICTICIA KM 1")
                .numeroCasa(0)
                .ubicacion(asuncion())
                .email("recepcion@example.com")
                .build();
    }

    static Ubicacion asuncion() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)");
    }
}
