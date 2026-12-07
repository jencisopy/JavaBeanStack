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

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.ResultadoAjuste;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTipCont;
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
 * CA8-06: sin gestor, los 35 casos de CA5-01 y CA5-02 dan el mismo XML; con {@code IGestorComprobante.flexible()}, los que
 * cambian son los que dicen F1 y F2 sobre los datos de cada caso, y los demás dan el XML byte a byte con
 * {@code getAjustes()} vacía.
 *
 * <p><b>Casos con ajustes, deducidos de los datos de {@code CasosEntrada} antes de correr</b> (lista
 * {@link #CON_AJUSTES}, vacía):</p>
 * <ul>
 *   <li>F1: ningún receptor de los 35 casos carga teléfono ni celular (los teléfonos de {@code CasosEntrada} son del
 *       emisor), así que F1 no actúa en ninguno.</li>
 *   <li>F2: los receptores con dirección son {@code receptorContribuyente()}, el que comparten las facturas comunes y
 *       las remisiones, y el de DE-57 (los dos con ciudad), y el de DE-24 y {@code receptorExterior()} de DE-34 (los dos
 *       sin ubicación, pero B2F, donde F2 no actúa). Los demás no cargan dirección (cédula, innominado, extranjero B2C,
 *       el emisor como receptor de las autofacturas). Además, las remisiones no admiten F2.</li>
 * </ul>
 * <p>Para que el test vea que {@code flexible()} actúa sobre un caso, {@link #de01ConTelefonoConLetras()} carga en DE-01
 * un teléfono con letras: F1 lo vacía y el XML vuelve a ser el del golden.</p>
 */
public class GestorEntradaGoldenTest {
    /** Los casos que cambian con {@code flexible()}, con las rutas de sus ajustes: ninguno (ver el javadoc de la clase). */
    static final Map<String, List<String>> CON_AJUSTES = Map.of();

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

    static Stream<CasosDeEntradaNeutra.Caso> todos() {
        return CasosDeEntradaNeutra.todos().stream();
    }

    private static String xml(CasosDeEntradaNeutra.Caso caso, Comprobante comprobante) throws Exception {
        return caso.ajustar(cliente.toDocument(comprobante)).generarXml(ctx, cfg);
    }

    /** Son los 35 casos de CA5-01 y CA5-02. */
    @Test
    public void sonLosTreintaYCincoCasos() {
        Assertions.assertEquals(35, CasosDeEntradaNeutra.todos().size());
        Assertions.assertTrue(CasosDeEntradaNeutra.todos().stream().map(CasosDeEntradaNeutra.Caso::id)
                .collect(Collectors.toSet()).containsAll(CON_AJUSTES.keySet()));
    }

    /** Sin gestor: el XML de su referencia y ningún ajuste. */
    @ParameterizedTest(name = "{0} sin gestor es igual a su referencia")
    @MethodSource("todos")
    public void sinGestor(CasosDeEntradaNeutra.Caso caso) throws Exception {
        Comprobante comprobante = caso.comprobante().get().build();
        Assertions.assertTrue(comprobante.getAjustes().isEmpty());
        GoldenXmlTest.afirmarGolden(caso.referencia(), xml(caso, comprobante));
    }

    /** Con {@code flexible()}: los casos de {@link #CON_AJUSTES} con sus rutas; los demás, el XML byte a byte y sin ajustes. */
    @ParameterizedTest(name = "{0} con flexible()")
    @MethodSource("todos")
    public void conFlexible(CasosDeEntradaNeutra.Caso caso) throws Exception {
        Comprobante comprobante = caso.comprobante().get().gestor(IGestorComprobante.flexible()).build();
        List<String> rutas = comprobante.getAjustes().stream().map(Ajuste::getRuta).toList();
        Assertions.assertEquals(CON_AJUSTES.getOrDefault(caso.id(), List.of()), rutas, caso.id());
        if (!CON_AJUSTES.containsKey(caso.id())) {
            Assertions.assertEquals(caso.comprobante().get().build(), comprobante, caso.id());
            Assertions.assertEquals(xml(caso, caso.comprobante().get().build()), xml(caso, comprobante), caso.id() + " byte a byte");
            GoldenXmlTest.afirmarGolden(caso.referencia(), xml(caso, comprobante));
        }
    }

    /** El receptor de DE-01 ({@code CasosEntrada.receptorContribuyente()}) con un teléfono. */
    private static Receptor receptorDe01(String telefono) {
        return Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                .tipoOperacion(TiTiOpe.B2B)
                .dv(3)
                .direccion("RUTA FICTICIA KM 1")
                .numeroCasa(0)
                .ubicacion(Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)"))
                .email("recepcion@example.com")
                .telefono(telefono)
                .build();
    }

    /** Sensibilidad: DE-01 con un teléfono con letras; F1 lo vacía y el XML vuelve a ser el del golden. */
    @Test
    public void de01ConTelefonoConLetras() throws Exception {
        Assertions.assertEquals(CasosEntrada.receptorContribuyente(), receptorDe01(null), "el mismo receptor de DE-01");
        Comprobante sinGestor = CasosEntrada.de01().receptor(receptorDe01("SIN TELEFONO")).build();
        String xmlSin = cliente.toDocument(sinGestor).generarXml(ctx, cfg);
        Assertions.assertThrows(AssertionFailedError.class, () -> GoldenXmlTest.afirmarGolden("DE-01.xml", xmlSin));
        Comprobante conGestor = CasosEntrada.de01().receptor(receptorDe01("SIN TELEFONO")).gestor(IGestorComprobante.flexible())
                .build();
        Assertions.assertEquals(List.of("receptor.telefono"), conGestor.getAjustes().stream().map(Ajuste::getRuta).toList());
        Assertions.assertEquals(ResultadoAjuste.VACIADO, conGestor.getAjustes().get(0).getResultado());
        GoldenXmlTest.afirmarGolden("DE-01.xml", cliente.toDocument(conGestor).generarXml(ctx, cfg));
    }
}
