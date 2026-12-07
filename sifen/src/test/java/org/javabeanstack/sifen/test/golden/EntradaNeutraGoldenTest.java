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
package org.javabeanstack.sifen.test.golden;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.Pago;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

/**
 * CA3-06 del plan JBSENT: DE-01, DE-21 y DE-22 armados por la entrada neutra y convertidos con
 * {@code ISifenClient.toDocument} dan, byte a byte, el XML de su golden ({@link GoldenXmlTest#afirmarGolden}, C14N
 * exclusiva, firma incluida). Ningún golden se regenera: si difiere, se corrige el conversor o el caso de la entrada.
 *
 * <p>Está en este paquete porque el comparador es de paquete (plan, «Entorno de pruebas»).</p>
 */
public class EntradaNeutraGoldenTest {
    private static SifenConfig cfg;
    private static GenerationCtx ctx;
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cfg = FixturesSifen.configuracion();
        ctx = FixturesSifen.contexto(cfg);
        cliente = SifenClient.create(cfg);
    }

    @AfterAll
    public static void cerrar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    private static void afirmar(String golden, EntradaDE entrada) throws Exception {
        DocumentoElectronico de = cliente.toDocument(entrada);
        GoldenXmlTest.afirmarGolden(golden, de.generarXml(ctx, cfg));
    }

    /** DE-01 con el pago en efectivo cargado a mano ({@code contado(Pago)}). */
    @Test
    public void de01PorLaEntradaEsIgualAlGolden() throws Exception {
        afirmar("DE-01.xml", CasosEntrada.de01().build());
    }

    /** DE-01 con {@code contadoEfectivo()}: el monto que calcula la librería es el del golden (CA3-04 y CA3-06). */
    @Test
    public void de01ConContadoEfectivoEsIgualAlGolden() throws Exception {
        afirmar("DE-01.xml", CasosEntrada.de01SinCondicion().contadoEfectivo().build());
    }

    /** DE-21, armada con la nota desde la factura DE-01 (D33). */
    @Test
    public void de21PorLaEntradaEsIgualAlGolden() throws Exception {
        afirmar("DE-21.xml", CasosEntrada.de21().build());
    }

    @Test
    public void de22PorLaEntradaEsIgualAlGolden() throws Exception {
        afirmar("DE-22.xml", CasosEntrada.de22().build());
    }

    /** Negativo: el comparador ve un guaraní de diferencia en un ítem armado por la entrada (sensibilidad de CA3-06). */
    @Test
    public void unCambioDeUnGuaraniNoEsIgualAlGolden() throws Exception {
        EntradaDE entrada = CasosEntrada.de01SinCondicion().contado(Pago.create(TiTiPago.EFECTIVO).monto(143001).build()).build();
        Assertions.assertThrows(AssertionFailedError.class, () -> afirmar("DE-01.xml", entrada));
    }

    /** Convertir dos veces la misma entrada da el mismo XML (el mismo {@code dCodSeg}, CA3-02). */
    @Test
    public void dosConversionesDanElMismoXml() throws Exception {
        EntradaDE entrada = CasosEntrada.de22().codigoSeguridad(null).build();
        String uno = cliente.toDocument(entrada).generarXml(ctx, cfg);
        String dos = cliente.toDocument(entrada).generarXml(ctx, cfg);
        Assertions.assertEquals(uno, dos);
    }
}
