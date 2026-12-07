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
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

/**
 * CA4-01 del plan JBSENT: DE-20 (autofactura) y DE-23 (nota de remisión) armados por la entrada neutra y convertidos
 * con {@code ISifenClient.toDocument} dan, byte a byte, el XML de su golden ({@link GoldenXmlTest#afirmarGolden}, C14N
 * exclusiva, firma incluida). Ningún golden se regenera.
 *
 * <p><b>Diferencia admitida de DE-23 (D42):</b> el ítem de la remisión no trae la relevancia de la mercadería, así que
 * {@code build()} pone «sin tolerancia» (1, 0 y 0); el golden no la lleva (es una remisión que no valida, E715,
 * conocido). El test la vacía por {@code Tg*} sobre lo que devuelve {@code toDocument} ({@code setcRelMerc(null)},
 * {@code setdCanQuiMer(null)}, {@code setdPorQuiMer(null)}), como dice el diseño, «El golden DE-23».</p>
 *
 * <p>Además, DE-57 armada solo por la entrada, sin ningún setter {@code Tg*}, da el XML de su candidato: el valor por
 * omisión de D42 es el de los candidatos (CA4-06; adelanta una parte de CA5-02).</p>
 */
public class EntradaNeutraRemisionGoldenTest {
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

    /** DE-23 convertida, con la relevancia de la mercadería vaciada por {@code Tg*} (diferencia admitida, D42). */
    private static DocumentoElectronico de23SinRelevancia() throws Exception {
        DocumentoElectronico de = cliente.toDocument(CasosEntrada.de23().build());
        for (TgCamItem i : de.getgDtipDE().getgCamItemList()) {
            i.setcRelMerc(null);
            i.setdCanQuiMer(null);
            i.setdPorQuiMer(null);
        }
        return de;
    }

    @Test
    public void de20PorLaEntradaEsIgualAlGolden() throws Exception {
        DocumentoElectronico de = cliente.toDocument(CasosEntrada.de20().build());
        GoldenXmlTest.afirmarGolden("DE-20.xml", de.generarXml(ctx, cfg));
    }

    @Test
    public void de23PorLaEntradaEsIgualAlGolden() throws Exception {
        GoldenXmlTest.afirmarGolden("DE-23.xml", de23SinRelevancia().generarXml(ctx, cfg));
    }

    /** Negativo: sin vaciar la relevancia, el valor por omisión de D42 cambia el XML (por eso es diferencia admitida). */
    @Test
    public void de23ConElValorPorOmisionNoEsIgualAlGolden() throws Exception {
        String xml = cliente.toDocument(CasosEntrada.de23().build()).generarXml(ctx, cfg);
        Assertions.assertTrue(xml.contains("<cRelMerc>1</cRelMerc>"), "el valor por omisión llega al XML");
        Assertions.assertThrows(AssertionFailedError.class, () -> GoldenXmlTest.afirmarGolden("DE-23.xml", xml));
    }

    /** Negativo: el comparador ve un kilómetro de diferencia en la remisión armada por la entrada. */
    @Test
    public void unKilometroDeDiferenciaNoEsIgualAlGolden() throws Exception {
        DocumentoElectronico de = de23SinRelevancia();
        de.getgDtipDE().getgCamNRE().setdKmR(26);
        Assertions.assertThrows(AssertionFailedError.class, () -> GoldenXmlTest.afirmarGolden("DE-23.xml", de.generarXml(ctx, cfg)));
    }

    /** DE-57, solo por la entrada: el XML del candidato, con la relevancia del valor por omisión (D42). */
    @Test
    public void de57SoloPorLaEntradaEsIgualAlCandidato() throws Exception {
        EntradaDE entrada = CasosEntrada.de57().build();
        GoldenXmlTest.afirmarGolden("candidatos/DE-57.xml", cliente.toDocument(entrada).generarXml(ctx, cfg));
    }
}
