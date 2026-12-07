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
import java.util.ArrayList;
import java.util.List;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Las advertencias de la guía de uso sobre la entrada neutra que no son un ejemplo completo: cada una se comprueba
 * acá, contra el simulador y sin red, con las piezas de {@link FacturaEntradaEjemplo}.
 */
public class AdvertenciasEntradaNeutraTest {
    private static SifenSimulator sim;

    @BeforeAll
    public static void levantar() throws Exception {
        sim = SifenSimulator.start();
    }

    @AfterAll
    public static void bajar() {
        if (sim != null) {
            sim.close();
        }
    }

    private static Comprobante.Builder facturaContado(String numero) {
        return FacturaEntradaEjemplo.factura(numero)
                .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build());
    }

    private static List<String> codigosDeError(ComprobanteValidado v) {
        List<String> codigos = new ArrayList<>();
        for (ErrorComprobante e : v.getErrores()) {
            if (e.getError() != null) {
                codigos.add(e.getError().getCode());
            }
        }
        return codigos;
    }

    /**
     * Lo completado por {@code Tg*} sobre lo que devolvió {@code toDocument} no lo ve {@code validate(comprobante)}, que
     * vuelve a convertir el comprobante: ese documento se valida con {@code validateDE} y se firma ese mismo documento.
     */
    @Test
    public void laMezclaConTgSeValidaConValidateDE() throws Exception {
        try (ISifenClient sifen = SifenClient.create(sim.config())) {
            Comprobante factura = facturaContado("0000101").build();
            DocumentoElectronico de = sifen.toDocument(factura);
            de.getgDatGralOpe().getgOpeCom().setcMoneOpe(null);       // un cambio por Tg* que deja el documento inválido
            Assertions.assertTrue(sifen.validate(factura).isValida(), "validate(comprobante) no ve lo hecho por Tg*");
            Assertions.assertFalse(sifen.validateDE(de).isValid(), "validateDE(documento) sí lo ve");
        }
    }

    /**
     * Un dato de la remisión cargado en una factura: la validación trae solo E500a, sin pedir los campos de la remisión
     * (responsable de la emisión, kilómetros) ni el despacho de importación (jbs-sifen, JBSSIF·I7-279; antes los traía).
     */
    @Test
    public void unDatoDeLaRemisionEnUnaFacturaTraeSoloE500a() throws Exception {
        try (ISifenClient sifen = SifenClient.create(sim.config())) {
            ComprobanteValidado v = sifen.validate(facturaContado("0000102").motivoTraslado(TiMotivTras.IMPORTACION).build());
            List<String> codigos = codigosDeError(v);
            Assertions.assertTrue(codigos.contains("E500a"), codigos.toString());
            Assertions.assertFalse(codigos.contains("JBS-E-27") || codigos.contains("JBS-E-28") || codigos.contains("JBS-E-150"),
                    codigos.toString());
        }
    }

    /**
     * Con transporte y el motivo 5 (importación) tampoco pide el número de despacho de importación (JBS-E-150): queda solo
     * E500a (jbs-sifen, JBSSIF·I7-279).
     */
    @Test
    public void conTransporteYMotivoImportacionTraeSoloE500a() throws Exception {
        try (ISifenClient sifen = SifenClient.create(sim.config())) {
            LocalDate hoy = LocalDate.now(FacturaEntradaEjemplo.ASUNCION);
            Transporte transporte = Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.EMISOR_FACTURA_ELECTRONICA)
                    .traslado(hoy, hoy.plusDays(1))
                    .salida(Local.create("CALLE FICTICIA", FacturaEntradaEjemplo.asuncion()).numeroCasa(123).build())
                    .build();
            ComprobanteValidado v = sifen.validate(facturaContado("0000103").motivoTraslado(TiMotivTras.IMPORTACION)
                    .transporte(transporte).build());
            List<String> codigos = codigosDeError(v);
            Assertions.assertTrue(codigos.contains("E500a"), codigos.toString());
            Assertions.assertFalse(codigos.contains("JBS-E-27") || codigos.contains("JBS-E-28") || codigos.contains("JBS-E-150"),
                    codigos.toString());
        }
    }
}
