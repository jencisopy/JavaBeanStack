/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.opentest4j.AssertionFailedError;

/**
 * Los 28 golden y los 7 candidatos armados por la entrada neutra son iguales a su XML de referencia (plan JBSENT, §5.1,
 * CA5-01, CA5-02; antes CA3-06 y CA4-01): {@code toDocument}, el ajuste {@code Tg*} del caso si tiene, y
 * {@code GoldenXmlTest.afirmarGolden} (C14N exclusiva, firma incluida). Los casos no tienen que validar (DE-20 no valida,
 * por D202a; DE-23 tampoco, por E715): se comparan por su XML.
 *
 * <p>Reúne los positivos que antes estaban en {@code EntradaNeutraGoldenTest} (DE-01, DE-21, DE-22) y
 * {@code EntradaNeutraRemisionGoldenTest} (DE-20, DE-23, DE-57), y conserva sus negativos de sensibilidad.</p>
 */
public class CasosDeEntradaNeutraTest {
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

    static Stream<CasosDeEntradaNeutra.Caso> golden() {
        return CasosDeEntradaNeutra.golden().stream();
    }

    static Stream<CasosDeEntradaNeutra.Caso> candidatos() {
        return CasosDeEntradaNeutra.candidatos().stream();
    }

    private static String xml(CasosDeEntradaNeutra.Caso caso) throws Exception {
        return caso.ajustar(cliente.toDocument(caso.entrada().get().build())).generarXml(ctx, cfg);
    }

    /** CA5-01: cada golden, por la entrada neutra, es igual a su golden. */
    @ParameterizedTest(name = "{0} por la entrada es igual al golden")
    @MethodSource("golden")
    public void goldenPorLaEntrada(CasosDeEntradaNeutra.Caso caso) throws Exception {
        GoldenXmlTest.afirmarGolden(caso.referencia(), xml(caso));
    }

    /** CA5-02: cada candidato obligatorio, por la entrada neutra, es igual a su candidato. */
    @ParameterizedTest(name = "{0} por la entrada es igual al candidato")
    @MethodSource("candidatos")
    public void candidatoPorLaEntrada(CasosDeEntradaNeutra.Caso caso) throws Exception {
        GoldenXmlTest.afirmarGolden(caso.referencia(), xml(caso));
    }

    /**
     * El catálogo es el del diseño: 28 golden y 7 candidatos con los ids de «Verificación»; el ajuste {@code Tg*} solo
     * en DE-23 y DE-34, con su motivo; DE-57 a DE-60 sin ninguno; la referencia de cada golden es la del armado por
     * objeto ({@code .obj.xml} si existe), como en {@code GoldenXmlTest.documentoPorObjeto}.
     */
    @Test
    public void elCatalogoEsElDelDiseno() {
        Assertions.assertEquals(28, CasosDeEntradaNeutra.golden().size());
        Assertions.assertEquals(7, CasosDeEntradaNeutra.candidatos().size());
        Assertions.assertEquals(CasosDeEntradaNeutra.GOLDEN,
                CasosDeEntradaNeutra.golden().stream().map(CasosDeEntradaNeutra.Caso::id).collect(Collectors.toList()));
        Assertions.assertEquals(CasosDeEntradaNeutra.CANDIDATOS,
                CasosDeEntradaNeutra.candidatos().stream().map(CasosDeEntradaNeutra.Caso::id).collect(Collectors.toList()));
        Assertions.assertEquals(List.of("DE-23", "DE-34"), CasosDeEntradaNeutra.todos().stream()
                .filter(CasosDeEntradaNeutra.Caso::tieneAjusteTg).map(CasosDeEntradaNeutra.Caso::id).collect(Collectors.toList()));
        for (CasosDeEntradaNeutra.Caso c : CasosDeEntradaNeutra.todos()) {
            Assertions.assertEquals(c.tieneAjusteTg(), !c.motivoAjuste().isEmpty(), c.id() + ": el ajuste Tg* lleva su motivo");
        }
        for (CasosDeEntradaNeutra.Caso c : CasosDeEntradaNeutra.golden()) {
            String esperado = FixturesSifen.existe("golden/" + c.id() + ".obj.xml") ? c.id() + ".obj.xml" : c.id() + ".xml";
            Assertions.assertEquals(esperado, c.referencia(), c.id());
            Assertions.assertFalse(c.esCandidato());
        }
        for (CasosDeEntradaNeutra.Caso c : CasosDeEntradaNeutra.candidatos()) {
            Assertions.assertEquals("candidatos/" + c.id() + ".xml", c.referencia());
        }
    }

    // ------------------------------------------------------------------ variantes y negativos (sensibilidad)

    /** DE-01 con {@code contadoEfectivo()}: el monto que calcula la librería es el del golden (CA3-04 y CA3-06). */
    @Test
    public void de01ConContadoEfectivoEsIgualAlGolden() throws Exception {
        DocumentoElectronico de = cliente.toDocument(CasosEntrada.de01SinCondicion().contadoEfectivo().build());
        GoldenXmlTest.afirmarGolden("DE-01.xml", de.generarXml(ctx, cfg));
    }

    /** Negativo: el comparador ve un guaraní de diferencia en un ítem armado por la entrada. */
    @Test
    public void unCambioDeUnGuaraniNoEsIgualAlGolden() throws Exception {
        EntradaDE entrada = CasosEntrada.de01SinCondicion().contado(Pago.create(TiTiPago.EFECTIVO).monto(143001).build()).build();
        String xml = cliente.toDocument(entrada).generarXml(ctx, cfg);
        Assertions.assertThrows(AssertionFailedError.class, () -> GoldenXmlTest.afirmarGolden("DE-01.xml", xml));
    }

    /** Convertir dos veces la misma entrada da el mismo XML (el mismo {@code dCodSeg}, CA3-02). */
    @Test
    public void dosConversionesDanElMismoXml() throws Exception {
        EntradaDE entrada = CasosEntrada.de22().codigoSeguridad(null).build();
        String uno = cliente.toDocument(entrada).generarXml(ctx, cfg);
        String dos = cliente.toDocument(entrada).generarXml(ctx, cfg);
        Assertions.assertEquals(uno, dos);
    }

    /** Negativo: sin vaciar la relevancia, el valor por omisión de D42 cambia el XML de DE-23 (por eso es diferencia admitida). */
    @Test
    public void de23ConElValorPorOmisionNoEsIgualAlGolden() throws Exception {
        String xml = cliente.toDocument(CasosEntrada.de23().build()).generarXml(ctx, cfg);
        Assertions.assertTrue(xml.contains("<cRelMerc>1</cRelMerc>"), "el valor por omisión llega al XML");
        Assertions.assertThrows(AssertionFailedError.class, () -> GoldenXmlTest.afirmarGolden("DE-23.xml", xml));
    }

    /** Negativo: el comparador ve un kilómetro de diferencia en la remisión armada por la entrada. */
    @Test
    public void unKilometroDeDiferenciaNoEsIgualAlGolden() throws Exception {
        DocumentoElectronico de = cliente.toDocument(CasosEntrada.de23().build());
        CasosDeEntradaNeutra.vaciarRelevancia(de);
        de.getgDtipDE().getgCamNRE().setdKmR(26);
        Assertions.assertThrows(AssertionFailedError.class, () -> GoldenXmlTest.afirmarGolden("DE-23.xml", de.generarXml(ctx, cfg)));
    }

    /** Negativo: sin el ajuste de la carga, DE-34 no es igual a su candidato (la mezcla con Tg* es necesaria). */
    @Test
    public void de34SinLaCargaNoEsIgualAlCandidato() throws Exception {
        String xml = cliente.toDocument(CasosEntrada.de34().build()).generarXml(ctx, cfg);
        Assertions.assertThrows(AssertionFailedError.class, () -> GoldenXmlTest.afirmarGolden("candidatos/DE-34.xml", xml));
    }
}
