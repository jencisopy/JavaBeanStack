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
package org.javabeanstack.sifen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.javabeanstack.sifen.api.DEQueryResult;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Valores de referencia de la consulta de un DE (plan JBSSIF, Fase 7, §7.2.8; sección 65.3 y 65.6, paso 0.4, del informe de
 * aprobaciones): el md5 y el largo de {@code getXml()} y de {@code getDigestValue()} de {@code queryDE}, con el {@code rDE} en
 * línea ({@code deFound}) y escapado ({@code deFoundEscaped}), y también el md5 y la cantidad de {@code getEvents()} y el
 * {@code getDigestValue()} de {@code resolve} con los mismos escenarios.
 *
 * <p>Desde §7.2.8 el {@code rDE} sale de una lectura aparte del {@code xContenDE}, y ninguna otra prueba fija esos bytes (solo
 * hay {@code contains} y {@code != null}). Los valores se tomaron con una sola corrida, sobre {@code e7522872} sin tocar, antes
 * de editar {@code src/main}; la prueba los afirma desde entonces. Que uno cambie es una diferencia observable que no está en
 * «Lo que cambia a la vista».</p>
 */
public class QueryDeReferenciaTest {

    /** Lo que registró la corrida de referencia (2026-12-01, 07:44, {@code e7522872} con {@code src/main} sin tocar). */
    static final List<String> ESPERADO = List.of(
            "deFound queryDE getXml cc58544c14bf751384864455080aceed 7424",
            "deFound queryDE getDigestValue 0a29b5d858afed0bbc50e3e04e428e05 44",
            "deFound queryDE getEvents 1 f6d6d48283eb331477d3ca093ae7498b 3368",
            "deFound resolve getDigestValue 0a29b5d858afed0bbc50e3e04e428e05 44",
            "deFoundEscaped queryDE getXml cc58544c14bf751384864455080aceed 7424",
            "deFoundEscaped queryDE getDigestValue 0a29b5d858afed0bbc50e3e04e428e05 44",
            "deFoundEscaped queryDE getEvents 1 f6d6d48283eb331477d3ca093ae7498b 3368",
            "deFoundEscaped resolve getDigestValue 0a29b5d858afed0bbc50e3e04e428e05 44");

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

    /** md5 y largo de {@code getXml()} y {@code getDigestValue()}, con {@code deFound} y con {@code deFoundEscaped}. */
    @Test
    public void valoresDeReferenciaDeQueryDe() throws Exception {
        List<String> lineas = new ArrayList<>();
        valores("deFound", Scenario.deFound(), lineas);
        valores("deFoundEscaped", Scenario.deFoundEscaped(), lineas);
        Assertions.assertEquals(ESPERADO, lineas);
    }

    private static void valores(String nombre, Scenario escenario, List<String> lineas) throws Exception {
        sim.reset();
        sim.on(SimulatedService.QUERY_DE, escenario);
        ISifenClient c = SifenClient.create(sim.config());
        DEQueryResult r = c.queryDE(CasosDePrueba.CDC_FACTURA_SIMPLE);
        lineas.add(nombre + " queryDE getXml " + huella(r.getXml()));
        lineas.add(nombre + " queryDE getDigestValue " + huella(r.getDigestValue()));
        lineas.add(nombre + " queryDE getEvents " + r.getEvents().size() + " " + huella(String.join("\n", r.getEvents())));
        SendResult s = c.resolve(c.sign(documento()));
        lineas.add(nombre + " resolve getDigestValue " + huella(s.getDigestValue()));
    }

    /** md5 en hexadecimal y largo en caracteres; {@code null} si el valor es nulo. */
    private static String huella(String valor) throws Exception {
        if (valor == null) {
            return "null";
        }
        byte[] md5 = MessageDigest.getInstance("MD5").digest(valor.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(md5) + " " + valor.length();
    }

    /** El DE del caso 4 del catálogo, como en {@code SifenClientHallazgosBetaTest}. */
    private static DocumentoElectronico documento() {
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");
        de.getgDtipDE().getgCamItemList().get(0).setdDesProSer(
                "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA");
        de.getgTimb().setdNumDoc("0000801");
        return de;
    }
}
