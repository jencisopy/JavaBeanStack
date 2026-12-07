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
package org.javabeanstack.sifen.internal.facade;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.regex.Pattern;
import org.javabeanstack.sifen.api.entrada.Credito;
import org.javabeanstack.sifen.api.entrada.Cuota;
import org.javabeanstack.sifen.api.entrada.DocumentoAsociado;
import org.javabeanstack.sifen.api.entrada.Emisor;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.Item;
import org.javabeanstack.sifen.api.entrada.Pago;
import org.javabeanstack.sifen.api.entrada.PagoCheque;
import org.javabeanstack.sifen.api.entrada.PagoTarjeta;
import org.javabeanstack.sifen.api.entrada.Receptor;
import org.javabeanstack.sifen.api.entrada.Ubicacion;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCred;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiCondCred;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiForProPa;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDocAso;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.javabeanstack.sifen.test.entrada.CasoDeLista;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * El conversor de la entrada neutra (plan JBSENT, §3.1; diseño, «Conversor», S1 a S15; CA3-05; I2-10; M2-08).
 *
 * <p>Cada test arma la entrada por su API pública y mira el grafo {@code Tg*} que devuelve la conversión: qué grupo se
 * crea según la regla de estructura, que se copia cada getter que no es {@code null} y nada más, y que un valor no
 * admitido no se carga.</p>
 */
public class EntradaDEConverterTest {

    private static DocumentoElectronico convertir(EntradaDE entrada) throws Exception {
        return EntradaDEFacade.toDocument(entrada);
    }

    /** Una factura vacía: solo lo que dice S1, S2, S3, S4, S8 y S11, y ningún dato inventado. */
    @Test
    @CasoDeLista("S1")
    public void facturaVaciaCreaSoloLosGruposDeEstructura() throws Exception {
        EntradaDE entrada = EntradaDE.factura().codigoSeguridad("000000007").build();
        DocumentoElectronico de = convertir(entrada);
        // S1
        Assertions.assertNotNull(de.getgOpeDE());
        Assertions.assertNotNull(de.getgTimb());
        Assertions.assertNotNull(de.getgDatGralOpe());
        Assertions.assertNotNull(de.getgDtipDE());
        Assertions.assertEquals(List.of(), de.getgDtipDE().getgCamItemList());
        // S2: el grupo propio, aunque no tenga datos
        Assertions.assertNotNull(de.getgDtipDE().getgCamFE());
        Assertions.assertNull(de.getgDtipDE().getgCamFE().getiIndPres());
        Assertions.assertNull(de.getgDtipDE().getgCamNCDE());
        // S3: gOpeCom fuera de la remisión, con los valores por omisión que dan los getters (iTImp IVA, D40)
        Assertions.assertNotNull(de.getgDatGralOpe().getgOpeCom());
        Assertions.assertEquals(TTImp.IVA, de.getgDatGralOpe().getgOpeCom().getiTImp());
        Assertions.assertNull(de.getgDatGralOpe().getgOpeCom().getcMoneOpe());
        Assertions.assertNull(de.getgDatGralOpe().getgOpeCom().getdCondTiCam(), "S12: sin cambio, sin cargar");
        // S4: gTotSub con el redondeo por omisión y sin comisión
        Assertions.assertNotNull(de.getgTotSub());
        Assertions.assertEquals(Boolean.TRUE, de.getgTotSub().getRedondeo());
        Assertions.assertEquals(0, BigDecimal.ZERO.compareTo(de.getgTotSub().getdComi()));
        // S5: sin condición, sin gCamCond
        Assertions.assertNull(de.getgDtipDE().getgCamCond());
        // S8: sin emisor ni receptor, sin sus grupos
        Assertions.assertNull(de.getgDatGralOpe().getgEmis());
        Assertions.assertNull(de.getgDatGralOpe().getgDatRec());
        // S11
        Assertions.assertEquals(List.of(), de.getgCamDEAsocList());
        // los de la entrada, con sus valores por omisión (D40)
        Assertions.assertEquals(TTiDE.FACTURA_ELECTRONICA, de.getgTimb().getiTiDE());
        Assertions.assertEquals(TTipEmi.NORMAL, de.getgOpeDE().getiTipEmi());
        Assertions.assertEquals("000000007", de.getgOpeDE().getdCodSeg());
        Assertions.assertEquals((short) 1, de.getdSisFact());
        Assertions.assertNull(de.getdFecFirma(), "la fecha de firma la pone sign");
        Assertions.assertNull(de.getgDatGralOpe().getdFeEmiDE());
    }

    /** S2: las notas crean gCamNCDE y no gCamFE; sin condición de pago (S5). */
    @Test
    public void notasCreanGCamNCDE() throws Exception {
        for (EntradaDE.Builder b : List.of(EntradaDE.notaCredito(), EntradaDE.notaDebito())) {
            DocumentoElectronico de = convertir(b.motivo(TiMotEmi.DEVOLUCION).build());
            Assertions.assertNull(de.getgDtipDE().getgCamFE());
            Assertions.assertEquals(TiMotEmi.DEVOLUCION, de.getgDtipDE().getgCamNCDE().getiMotEmi());
            Assertions.assertNull(de.getgDtipDE().getgCamCond());
            Assertions.assertNotNull(de.getgTotSub());
        }
        DocumentoElectronico sinMotivo = convertir(EntradaDE.notaCredito().build());
        Assertions.assertNotNull(sinMotivo.getgDtipDE().getgCamNCDE(), "S2: aunque no tenga datos");
        Assertions.assertNull(sinMotivo.getgDtipDE().getgCamNCDE().getiMotEmi());
    }

    /** S13: un dato que no corresponde al tipo de documento se carga igual (la condición en una nota: E600a). */
    @Test
    public void unDatoQueNoCorrespondeSeCargaIgual() throws Exception {
        DocumentoElectronico de = convertir(EntradaDE.notaCredito().contado(Pago.create(1).monto(10).build()).build());
        Assertions.assertEquals(TiCondOpe.CONTADO, de.getgDtipDE().getgCamCond().getiCondOpe());
    }

    /** S4: el redondeo y la comisión cargados llegan a gTotSub. */
    @Test
    public void redondeoYComision() throws Exception {
        DocumentoElectronico de = convertir(EntradaDE.factura().redondeoSedeco(false).comision("110000").build());
        Assertions.assertEquals(Boolean.FALSE, de.getgTotSub().getRedondeo());
        Assertions.assertEquals(new BigDecimal("110000"), de.getgTotSub().getdComi());
    }

    /** S5 y S6: contado con pagos; contado sin pagos fija la condición con la lista vacía (DA2). */
    @Test
    public void contadoConYSinPagos() throws Exception {
        Pago tarjeta = Pago.create(TiTiPago.TARJETA_DE_CREDITO).monto("100.50").moneda("USD").tipoCambio(7300)
                .descripcion("VISA").tarjeta(PagoTarjeta.create(TiDenTarj.VISA, TiForProPa.POS).procesadora("PROC SA", CasosDePrueba.RUC_EMISOR)
                        .codigoAutorizacion(1234567890L).titular("TITULAR").ultimosDigitos(1234).build()).build();
        Pago cheque = Pago.create(TiTiPago.CHEQUE).monto(5).cheque(PagoCheque.create("12", "BANCO")).build();
        DocumentoElectronico de = convertir(EntradaDE.factura().moneda(CMondT.PYG).contado(tarjeta, cheque).build());
        TgCamCond cond = de.getgDtipDE().getgCamCond();
        Assertions.assertEquals(TiCondOpe.CONTADO, cond.getiCondOpe());
        Assertions.assertNull(cond.getgPagCred());
        Assertions.assertEquals(2, cond.getgPaConEIniList().size());
        TgPaConEIni t = cond.getgPaConEIniList().get(0);
        Assertions.assertEquals(TiTiPago.TARJETA_DE_CREDITO, t.getiTiPago());
        Assertions.assertEquals(new BigDecimal("100.50"), t.getdMonTiPag());
        Assertions.assertEquals(CMondT.USD, t.getcMoneTiPag());
        Assertions.assertEquals(new BigDecimal("7300"), t.getdTiCamTiPag());
        Assertions.assertEquals("VISA", t.getdDesTiPag());
        Assertions.assertEquals(TiDenTarj.VISA, t.getgPagTarCD().getiDenTarj());
        Assertions.assertEquals(TiForProPa.POS, t.getgPagTarCD().getiForProPa());
        Assertions.assertEquals("PROC SA", t.getgPagTarCD().getdRSProTar());
        Assertions.assertEquals(CasosDePrueba.RUC_EMISOR, t.getgPagTarCD().getdRUCProTar());
        Assertions.assertEquals(1234567890L, t.getgPagTarCD().getdCodAuOpe());
        Assertions.assertEquals("TITULAR", t.getgPagTarCD().getdNomTit());
        Assertions.assertEquals((short) 1234, t.getgPagTarCD().getdNumTarj());
        Assertions.assertEquals(tarjeta.getTarjeta().getDvProcesadora().shortValue(), t.getgPagTarCD().getdDVProTar());
        TgPaConEIni c = cond.getgPaConEIniList().get(1);
        Assertions.assertEquals("00000012", c.getgPagCheq().getdNumCheq());
        Assertions.assertEquals("BANCO", c.getgPagCheq().getdBcoEmi());
        Assertions.assertEquals(CMondT.PYG, c.getcMoneTiPag(), "la moneda por omisión del pago (D40)");

        DocumentoElectronico sinPagos = convertir(EntradaDE.factura().contado((Pago[]) null).build());
        Assertions.assertEquals(TiCondOpe.CONTADO, sinPagos.getgDtipDE().getgCamCond().getiCondOpe());
        Assertions.assertEquals(List.of(), sinPagos.getgDtipDE().getgCamCond().getgPaConEIniList());
    }

    /** S6 e I2-10 (DA2): credito(null) crea gCamCond con iCondOpe 2, sin gPagCred y sin lanzar. */
    @Test
    public void creditoNuloSinGPagCred() throws Exception {
        EntradaDE entrada = EntradaDE.factura().credito(null).build();
        Assertions.assertTrue(entrada.isCredito());
        Assertions.assertNull(entrada.getCredito());
        TgCamCond cond = convertir(entrada).getgDtipDE().getgCamCond();
        Assertions.assertEquals(TiCondOpe.CREDITO, cond.getiCondOpe());
        Assertions.assertNull(cond.getgPagCred());
        Assertions.assertEquals(List.of(), cond.getgPaConEIniList());
    }

    /** S6: a plazo, con entrega inicial y sus pagos. */
    @Test
    public void creditoAPlazoConEntregaInicial() throws Exception {
        EntradaDE entrada = EntradaDE.factura().moneda("PYG")
                .credito(Credito.aPlazo("30 dias").entregaInicial(1000).build(), Pago.create(1).monto(1000).build()).build();
        TgCamCond cond = convertir(entrada).getgDtipDE().getgCamCond();
        TgPagCred cred = cond.getgPagCred();
        Assertions.assertEquals(TiCondCred.PLAZO, cred.getiCondCred());
        Assertions.assertEquals("30 dias", cred.getdPlazoCre());
        Assertions.assertEquals(new BigDecimal("1000"), cred.getdMonEnt());
        Assertions.assertNull(cred.getgCuotasList(), "a plazo, sin lista de cuotas");
        Assertions.assertEquals((short) 0, cred.getdCuotas(), "sin cuotas, dCuotas sin cargar (D34)");
        Assertions.assertEquals(1, cond.getgPaConEIniList().size());
    }

    /** S6 y D34: las cuotas generadas y la cargada a mano, con la moneda de las cuotas y dCuotas resueltos por build(). */
    @Test
    public void creditoEnCuotas() throws Exception {
        Credito credito = Credito.enCuotas(3, 100000, LocalDate.of(2026, 1, 31), Period.ofMonths(1))
                .cuota(Cuota.create(5, LocalDate.of(2026, 5, 1))).build();
        TgPagCred cred = convertir(EntradaDE.factura().moneda("PYG").credito(credito).build()).getgDtipDE().getgCamCond().getgPagCred();
        Assertions.assertEquals(TiCondCred.CUOTA, cred.getiCondCred());
        Assertions.assertEquals((short) 4, cred.getdCuotas());
        Assertions.assertEquals(4, cred.getgCuotasList().size());
        Assertions.assertEquals(new BigDecimal("33333"), cred.getgCuotasList().get(0).getdMonCuota());
        Assertions.assertEquals(new BigDecimal("33334"), cred.getgCuotasList().get(2).getdMonCuota());
        Assertions.assertEquals(LocalDate.of(2026, 2, 28), cred.getgCuotasList().get(1).getdVencCuo());
        Assertions.assertEquals(new BigDecimal("5"), cred.getgCuotasList().get(3).getdMonCuota());
        for (int i = 0; i < 4; i++) {
            Assertions.assertEquals(CMondT.PYG, cred.getgCuotasList().get(i).getcMoneCuo());
        }
    }

    /** S7: gValorItem solo con precio; gCamIVA solo con afectación, tasa o proporción; los datos del ítem, copiados. */
    @Test
    @CasoDeLista("S7")
    public void gruposDelItem() throws Exception {
        Item conTodo = Item.create("A", "ITEM A").unidadMedida(TcUniMed.kg).cantidad("1.5").precioUnitario("10.25").tipoCambio(7300)
                .afectacionIva(4).tasaIva(5).proporcionIva(30).descuento(1).descuentoGlobal(2).anticipo(3).anticipoGlobal(4)
                .cdcAnticipo("CDC").partidaArancelaria(1234).ncm(87654321).gtin(7891234567890L).gtinPaquete("17891234567897")
                .paisOrigen("BRA").info("INFO").build();
        Item sinPrecio = Item.create("B", "ITEM B").cantidad(1).build();
        Item soloTasa = Item.create("C", "ITEM C").cantidad(1).tasaIva(10).build();
        DocumentoElectronico de = convertir(EntradaDE.factura().item(conTodo).item(sinPrecio).item(soloTasa).build());
        List<TgCamItem> items = de.getgDtipDE().getgCamItemList();
        TgCamItem a = items.get(0);
        Assertions.assertEquals("A", a.getdCodInt());
        Assertions.assertEquals("ITEM A", a.getdDesProSer());
        Assertions.assertEquals(TcUniMed.kg, a.getcUniMed());
        Assertions.assertEquals(new BigDecimal("1.5"), a.getdCantProSer());
        Assertions.assertEquals((short) 1234, a.getdParAranc());
        Assertions.assertEquals(87654321, a.getdNCM());
        Assertions.assertEquals(7891234567890L, a.getdGtin());
        Assertions.assertEquals(17891234567897L, a.getdGtinPq());
        Assertions.assertEquals("BRA", a.getcPaisOrig().name());
        Assertions.assertEquals("INFO", a.getdInfItem());
        Assertions.assertEquals("CDC", a.getdCDCAnticipo());
        Assertions.assertEquals(new BigDecimal("10.25"), a.getgValorItem().getdPUniProSer());
        Assertions.assertEquals(new BigDecimal("7300"), a.getgValorItem().getdTiCamIt());
        Assertions.assertEquals(new BigDecimal("1"), a.getgValorItem().getgValorRestaItem().getdDescItem());
        Assertions.assertEquals(new BigDecimal("2"), a.getgValorItem().getgValorRestaItem().getdDescGloItem());
        Assertions.assertEquals(new BigDecimal("3"), a.getgValorItem().getgValorRestaItem().getdAntPreUniIt());
        Assertions.assertEquals(new BigDecimal("4"), a.getgValorItem().getgValorRestaItem().getdAntGloPreUniIt());
        Assertions.assertEquals(4, a.getgCamIVA().getiAfecIVA().getVal());
        Assertions.assertEquals(new BigDecimal("5"), a.getgCamIVA().getdTasaIVA());
        Assertions.assertEquals(new BigDecimal("30"), a.getgCamIVA().getdPropIVA());
        Assertions.assertNull(a.getcRelMerc(), "fuera de la remisión no hay relevancia (D42)");
        TgCamItem b = items.get(1);
        Assertions.assertNull(b.getgValorItem(), "S7: sin precio no hay gValorItem (ni descuentos en cero)");
        Assertions.assertNull(b.getgCamIVA());
        Assertions.assertEquals(TcUniMed.UNI, b.getcUniMed(), "el valor por omisión del getter (D40)");
        TgCamItem c = items.get(2);
        Assertions.assertNotNull(c.getgCamIVA());
        Assertions.assertNull(c.getgCamIVA().getiAfecIVA());
        Assertions.assertNull(c.getgCamIVA().getdPropIVA(), "sin afectación 1 no hay proporción por omisión");
    }

    /** S8 y el emisor y receptor completos, con la ubicación y el DV. */
    @Test
    @CasoDeLista("S8")
    public void emisorYReceptor() throws Exception {
        Emisor emisor = Emisor.create().ruc("80123456").tipoContribuyente(TiTipCont.PERSONA_JURIDICA).tipoRegimen(1)
                .razonSocial("EMPRESA").nombreFantasia("FANTASIA").direccion("CALLE").numeroCasa(10)
                .complementoDireccion("UNO", "DOS").ubicacion(Ubicacion.create(TDepartamento.CAPITAL, 2, "DISTRITO", 1, "CIUDAD"))
                .telefono("021").email("a@example.com").sucursal("CENTRAL").actividad("1", "ACT").build();
        Receptor receptor = Receptor.noContribuyente(TiTipDocRec.OTRO, "123", "PERSONA").descripcionTipoDocumento("OTRO DOC")
                .tipoOperacion(2).pais("PRY").nombreFantasia("F").direccion("D").numeroCasa(5)
                .ubicacion(Ubicacion.create(1, 3, "DIS", 4, "CIU")).telefono("T").celular("C").email("e@example.com")
                .codigoCliente("CLI").build();
        DocumentoElectronico de = convertir(EntradaDE.factura().emisor(emisor).receptor(receptor).build());
        TgEmis g = de.getgDatGralOpe().getgEmis();
        Assertions.assertEquals("80123456", g.getdRucEm());
        Assertions.assertEquals(String.valueOf(emisor.getDv()), g.getdDVEmi(), "el DV calculado por build() (D40)");
        Assertions.assertEquals("10", g.getdNumCas());
        Assertions.assertEquals("UNO", g.getdCompDir1());
        Assertions.assertEquals("DOS", g.getdCompDir2());
        Assertions.assertEquals((short) 2, g.getcDisEmi());
        Assertions.assertEquals("DISTRITO", g.getdDesDisEmi());
        Assertions.assertEquals(1, g.getcCiuEmi());
        Assertions.assertEquals("CIUDAD", g.getdDesCiuEmi());
        Assertions.assertEquals("CENTRAL", g.getdDenSuc());
        Assertions.assertEquals("FANTASIA", g.getdNomFanEmi());
        Assertions.assertEquals(1, g.getgActEcoList().size());
        Assertions.assertEquals("ACT", g.getgActEcoList().get(0).getdDesActEco());
        TgDatRec r = de.getgDatGralOpe().getgDatRec();
        Assertions.assertEquals(TiNatRec.NO_CONTRIBUYENTE, r.getiNatRec());
        Assertions.assertEquals(TiTipDocRec.OTRO, r.getiTipIDRec());
        Assertions.assertEquals("OTRO DOC", r.getdDTipIDRec());
        Assertions.assertEquals("123", r.getdNumIDRec());
        Assertions.assertEquals("PERSONA", r.getdNomRec());
        Assertions.assertEquals(5, r.getdNumCasRec());
        Assertions.assertEquals((short) 3, r.getcDisRec());
        Assertions.assertEquals("DIS", r.getdDesDisRec());
        Assertions.assertEquals(4, r.getcCiuRec());
        Assertions.assertEquals("T", r.getdTelRec());
        Assertions.assertEquals("C", r.getdCelRec());
        Assertions.assertEquals("e@example.com", r.getdEmailRec());
        Assertions.assertEquals("CLI", r.getdCodCliente());
        Assertions.assertNull(r.getdRucRec());
        // un emisor sin actividades: S8, lista vacía
        DocumentoElectronico sinAct = convertir(EntradaDE.factura().emisor(Emisor.create().ruc("80123456").build()).build());
        Assertions.assertEquals(List.of(), sinAct.getgDatGralOpe().getgEmis().getgActEcoList());
    }

    /** S12: 1 con tipoCambio, 2 con tipoCambioPorItem. */
    @Test
    @CasoDeLista("S12")
    public void condicionDelTipoDeCambio() throws Exception {
        TgOpeCom global = convertir(EntradaDE.factura().moneda("USD").tipoCambio("7300.25").build()).getgDatGralOpe().getgOpeCom();
        Assertions.assertEquals(TdCondTiCam.GLOBAL, global.getdCondTiCam());
        Assertions.assertEquals(new BigDecimal("7300.25"), global.getdTiCam());
        TgOpeCom porItem = convertir(EntradaDE.factura().moneda("USD").tipoCambioPorItem().build()).getgDatGralOpe().getgOpeCom();
        Assertions.assertEquals(TdCondTiCam.POR_ITEM, porItem.getdCondTiCam());
        Assertions.assertNull(porItem.getdTiCam());
    }

    /** S11 y el documento asociado electrónico e impreso. */
    @Test
    @CasoDeLista("S11")
    public void documentosAsociados() throws Exception {
        DocumentoElectronico de = convertir(EntradaDE.notaCredito().documentoAsociado(DocumentoAsociado.electronico("CDC1"))
                .documentoAsociado(DocumentoAsociado.impreso("12345678", 1, 2, 3, TiTIpoDoc.FACTURA, LocalDate.of(2026, 1, 1))).build());
        Assertions.assertEquals(2, de.getgCamDEAsocList().size());
        Assertions.assertEquals(TiTipDocAso.ELECTRONICO, de.getgCamDEAsocList().get(0).getiTipDocAso());
        Assertions.assertEquals("CDC1", de.getgCamDEAsocList().get(0).getdCdCDERef());
        TgCamDEAsoc imp = de.getgCamDEAsocList().get(1);
        Assertions.assertEquals(TiTipDocAso.IMPRESO, imp.getiTipDocAso());
        Assertions.assertEquals("12345678", imp.getdNTimDI());
        Assertions.assertEquals("001", imp.getdEstDocAso());
        Assertions.assertEquals("002", imp.getdPExpDocAso());
        Assertions.assertEquals("0000003", imp.getdNumDocAso());
        Assertions.assertEquals(TiTIpoDoc.FACTURA, imp.getiTipoDocAso());
        Assertions.assertEquals(LocalDate.of(2026, 1, 1), imp.getdFecEmiDI());
    }

    /** D26: un valor no admitido no se carga; el dato queda como si no se hubiera llamado al método. */
    @Test
    public void losValoresNoAdmitidosNoSeCargan() throws Exception {
        EntradaDE entrada = EntradaDE.factura().moneda("XYZ").tipoImpuesto(9).tipoEmision(77).sistemaFacturacion(40000)
                .comision("1.000,50")
                .item(Item.create("A", "A").unidadMedida(9999).cantidad("x").precioUnitario(10).build())
                .receptor(Receptor.contribuyente("80654321", 2, "R").ubicacion(Ubicacion.create(1, 40000, "D", 1, "C")).build())
                .build();
        Assertions.assertEquals(8, entrada.getValoresNoAdmitidos().size(), entrada.getValoresNoAdmitidos().toString());
        DocumentoElectronico de = convertir(entrada);
        Assertions.assertNull(de.getgDatGralOpe().getgOpeCom().getcMoneOpe());
        Assertions.assertNull(de.getgDatGralOpe().getgOpeCom().getiTImp(), "sin IVA por omisión (E1-23)");
        Assertions.assertNull(de.getgOpeDE().getiTipEmi());
        Assertions.assertEquals((short) 0, de.getdSisFact(), "sin cargar: el primitivo de Tg*");
        Assertions.assertEquals(0, BigDecimal.ZERO.compareTo(de.getgTotSub().getdComi()), "sin cargar: el valor de new TgTotSub()");
        Assertions.assertNull(de.getgDtipDE().getgCamItemList().get(0).getcUniMed());
        Assertions.assertNull(de.getgDtipDE().getgCamItemList().get(0).getdCantProSer());
        Assertions.assertEquals((short) 0, de.getgDatGralOpe().getgDatRec().getcDisRec());
    }

    /** El código de seguridad es el de la entrada, no el que trae new TgOpeDE() (I8-37 de JBSSIF). */
    @Test
    public void elCodigoDeSeguridadEsElDeLaEntrada() throws Exception {
        EntradaDE entrada = EntradaDE.factura().build();
        Assertions.assertEquals(entrada.getCodigoSeguridad(), convertir(entrada).getgOpeDE().getdCodSeg());
    }

    /**
     * M2-08 (S15): el conversor copia el importe tal cual, también en notación científica, sin normalizarlo. Lo que
     * hace después el armado con ese valor es otro test ({@link #defectoConocidoM3_02_notacionCientificaEnElXml()}).
     */
    @Test
    public void notacionCientificaSeCopiaTalCual() throws Exception {
        Item item = Item.create("A", "A").cantidad("1e3").precioUnitario("4.7789E+4").iva10().build();
        Assertions.assertEquals(-3, item.getCantidad().scale());
        DocumentoElectronico de = convertir(CasosEntrada.de01().item(item).build());
        TgCamItem g = de.getgDtipDE().getgCamItemList().get(2);
        Assertions.assertSame(item.getCantidad(), g.getdCantProSer(), "copia literal, sin normalizar");
        Assertions.assertSame(item.getPrecioUnitario(), g.getgValorItem().getdPUniProSer(), "copia literal, sin normalizar");
    }

    /**
     * <b>Defecto conocido M3-02</b> (plan JBSENT, {@code check_0031}, DA10; avisado a {@code JBSSIF}): el armado escribe
     * los decimales con {@code BigDecimal.toString()} ({@code XmlOut}), así que un importe de escala negativa
     * ({@code "1e3"}, o el resultado de {@code stripTrailingZeros()}) sale como {@code 1E+3} y uno menor que 0,000001
     * ({@code 0.00000001}) como {@code 1E-8}. El XSD no lo admite, SIFEN lo rechaza y la validación no lo detecta. Pasa
     * igual por el camino {@code Tg*}: no es de la entrada neutra.
     *
     * <p>Este test fija lo que pasa <b>hoy</b>; no es el comportamiento deseado. <b>Se invierte cuando {@code JBSSIF}
     * corrija {@code XmlOut}</b> (escribir con {@code toPlainString()}): entonces el XML tiene que llevar {@code 1000} y
     * {@code 0.00000001}.</p>
     */
    @Test
    public void defectoConocidoM3_02_notacionCientificaEnElXml() throws Exception {
        Item exponente = Item.create("A", "A").cantidad("1e3").precioUnitario(10).iva10().build();
        Item chico = Item.create("B", "B").cantidad("0.00000001").precioUnitario(10).iva10().build();
        DocumentoElectronico de = convertir(CasosEntrada.de01().item(exponente).item(chico).build());
        SifenConfig cfg = FixturesSifen.configuracion();
        String xml = de.generarXml(FixturesSifen.contexto(cfg), cfg);
        Assertions.assertTrue(xml.contains("<dCantProSer>1E+3</dCantProSer>"), "defecto conocido M3-02 (escala negativa)");
        Assertions.assertTrue(xml.contains("<dCantProSer>1E-8</dCantProSer>"), "defecto conocido M3-02 (menor que 0,000001)");
    }

    /** CA3-05: el conversor no calcula ni valida (el grep del criterio, vacío). */
    @Test
    public void elConversorNoCalculaNiValida() throws Exception {
        Path fuente = Paths.get("src/main/java/org/javabeanstack/sifen/internal/facade/EntradaDEConverter.java");
        String texto = new String(Files.readAllBytes(fuente), StandardCharsets.UTF_8);
        Assertions.assertFalse(Pattern.compile("internal\\.calc|core\\.validation").matcher(texto).find(),
                "EntradaDEConverter.java nombra internal.calc o core.validation");
        // y el cálculo de contadoEfectivo() está aparte
        String pago = new String(Files.readAllBytes(fuente.resolveSibling("EntradaDECashPayment.java")), StandardCharsets.UTF_8);
        Assertions.assertTrue(pago.contains("DECalculator.compute"));
    }
}
