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
package org.javabeanstack.sifen.internal.facade;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.extended.CasoDeLista;
import org.javabeanstack.sifen.test.extended.TablaCampoPorCampo;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Reglas de estructura del conversor que no tenían un caso propio que las cubriera enteras (diseño, «Conversor»;
 * S2, S5, S6 y S14; CA5-07). Las demás reglas tienen su caso en {@code ComprobanteConverterTest} y
 * {@code ComprobanteConverterRemisionTest}, marcado con {@link CasoDeLista}.
 */
public class EstructuraConversorTest {

    private static DocumentoElectronico convertir(Comprobante comprobante) throws Exception {
        return ComprobanteFacade.toDocument(comprobante);
    }

    /** S2: cada fábrica crea el grupo propio de su tipo, aunque no tenga datos, y ninguno de los otros. */
    @Test
    @CasoDeLista("S2")
    public void elGrupoPropioSeCreaEnLosCincoTiposSinDatos() throws Exception {
        Map<TTiDE, Comprobante> vacias = Map.of(TTiDE.FACTURA_ELECTRONICA, Comprobante.factura().build(),
                TTiDE.AUTOFACTURA_ELECTRONICA, Comprobante.autofactura().build(),
                TTiDE.NOTA_DE_CREDITO_ELECTRONICA, Comprobante.notaCredito().build(),
                TTiDE.NOTA_DE_DEBITO_ELECTRONICA, Comprobante.notaDebito().build(),
                TTiDE.NOTA_DE_REMISION_ELECTRONICA, Comprobante.notaRemision().build());
        for (Map.Entry<TTiDE, Comprobante> e : vacias.entrySet()) {
            DocumentoElectronico de = convertir(e.getValue());
            TgDtipDE d = de.getgDtipDE();
            TTiDE t = e.getKey();
            Assertions.assertEquals(t, de.getgTimb().getiTiDE());
            Assertions.assertEquals(t == TTiDE.FACTURA_ELECTRONICA, d.getgCamFE() != null, t + ": gCamFE");
            Assertions.assertEquals(t == TTiDE.AUTOFACTURA_ELECTRONICA, d.getgCamAE() != null, t + ": gCamAE");
            Assertions.assertEquals(t == TTiDE.NOTA_DE_CREDITO_ELECTRONICA || t == TTiDE.NOTA_DE_DEBITO_ELECTRONICA,
                    d.getgCamNCDE() != null, t + ": gCamNCDE");
            Assertions.assertEquals(t == TTiDE.NOTA_DE_REMISION_ELECTRONICA, d.getgCamNRE() != null, t + ": gCamNRE");
        }
    }

    /**
     * S5: {@code gCamCond} solo si se llamó a {@code contado(...)}, {@code contadoEfectivo()} o {@code credito(...)}, en
     * cualquier tipo de documento (en una nota también; lo informa E600a).
     */
    @Test
    @CasoDeLista("S5")
    public void laCondicionSoloSiSeLlamoASuMetodoEnCualquierTipo() throws Exception {
        Assertions.assertNull(convertir(CasosEntrada.de01SinCondicion().build()).getgDtipDE().getgCamCond(), "sin llamar, sin gCamCond");
        Assertions.assertEquals(TiCondOpe.CONTADO,
                convertir(CasosEntrada.de01SinCondicion().contado((Pago[]) null).build()).getgDtipDE().getgCamCond().getiCondOpe());
        Assertions.assertEquals(TiCondOpe.CONTADO,
                convertir(CasosEntrada.de01SinCondicion().contadoEfectivo().build()).getgDtipDE().getgCamCond().getiCondOpe());
        Assertions.assertEquals(TiCondOpe.CREDITO,
                convertir(CasosEntrada.de01SinCondicion().credito(null).build()).getgDtipDE().getgCamCond().getiCondOpe());
        // en una nota de crédito, igual: el grupo se crea y lo informa la validación
        DocumentoElectronico nota = convertir(CasosEntrada.de22().contado(Pago.create(TiTiPago.EFECTIVO).monto(22000).build()).build());
        Assertions.assertNotNull(nota.getgDtipDE().getgCamCond());
        Assertions.assertNull(convertir(CasosEntrada.de22().build()).getgDtipDE().getgCamCond());
    }

    /** S6: {@code gPagCred} solo con {@code credito(...)}; {@code gPaConEIni[]}, los pagos o la lista vacía. */
    @Test
    @CasoDeLista("S6")
    public void elCreditoSoloConCreditoYLosPagosComoLista() throws Exception {
        TgCamCond contado = convertir(CasosEntrada.de01().build()).getgDtipDE().getgCamCond();
        Assertions.assertNull(contado.getgPagCred(), "al contado, sin gPagCred");
        Assertions.assertEquals(1, contado.getgPaConEIniList().size());
        TgCamCond credito = convertir(CasosEntrada.de01SinCondicion().credito(Credito.aPlazo("30 dias").build()).build())
                .getgDtipDE().getgCamCond();
        Assertions.assertNotNull(credito.getgPagCred());
        Assertions.assertEquals(List.of(), credito.getgPaConEIniList(), "sin entrega inicial, lista vacía");
        TgCamCond conEntrega = convertir(CasosEntrada.de01SinCondicion().moneda(CMondT.PYG)
                .credito(Credito.aPlazo("30 dias").entregaInicial(1000).build(), Pago.create(TiTiPago.EFECTIVO).monto(1000).build())
                .build()).getgDtipDE().getgCamCond();
        Assertions.assertEquals(1, conEntrega.getgPaConEIniList().size(), "los pagos de la entrega inicial");
        Assertions.assertEquals(List.of(), convertir(CasosEntrada.de01SinCondicion().contado((Pago[]) null).build())
                .getgDtipDE().getgCamCond().getgPaConEIniList(), "contado sin pagos, lista vacía");
    }

    /**
     * S14 (supuesto A2): el orden de las llamadas al <i>builder</i> no cambia el documento; el de las listas es el de
     * carga.
     */
    @Test
    @CasoDeLista("S14")
    public void elOrdenDeLasLlamadasNoImportaYElDeLasListasEsElDeCarga() throws Exception {
        Item a = CasosEntrada.gravado10("A-1", "PRIMERO", 1, 1000);
        Item b = CasosEntrada.gravado10("B-2", "SEGUNDO", 2, 2000);
        Comprobante uno = Comprobante.factura().codigoSeguridad("000000001").moneda(CMondT.PYG).emisor(CasosEntrada.emisor())
                .receptor(CasosEntrada.receptorContribuyente()).item(a).item(b).fechaEmision(CasosDePrueba.FECHA_EMISION).build();
        Comprobante dos = Comprobante.factura().fechaEmision(CasosDePrueba.FECHA_EMISION).item(a).receptor(CasosEntrada.receptorContribuyente())
                .item(b).emisor(CasosEntrada.emisor()).moneda(CMondT.PYG).codigoSeguridad("000000001").build();
        Assertions.assertEquals(uno, dos);
        Set<String> todos = TablaCampoPorCampo.setters(TablaCampoPorCampo.CLASES).keySet();
        Map<String, Object> grafoUno = TablaCampoPorCampo.aplanar(convertir(uno), todos);
        Map<String, Object> grafoDos = TablaCampoPorCampo.aplanar(convertir(dos), todos);
        Assertions.assertEquals(grafoUno, grafoDos);
        // las listas, en el orden de carga
        Comprobante alReves = Comprobante.factura().item(b).item(a).build();
        Assertions.assertEquals("B-2", convertir(alReves).getgDtipDE().getgCamItemList().get(0).getdCodInt());
        Assertions.assertEquals("A-1", convertir(alReves).getgDtipDE().getgCamItemList().get(1).getdCodInt());
    }
}
