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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgCamSal;
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.javabeanstack.sifen.test.casos.XmlCanonico;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * La factura con transporte terrestre completo (plan JBSENT, §5.3, CA5-04, D24, RF5, O2): sin golden ni candidato, se
 * cubre comparando en la misma corrida la factura armada por la entrada con su gemela armada a mano por {@code Tg*} en
 * este test: XML contra XML (C14N, firma incluida), grafo contra grafo y {@code validateDE} sin errores. La gemela se
 * escribe a mano, no se deriva de {@code toDocument}, para que la comparación no sea tautológica. La otra mitad de
 * CA5-04, DE-34 con {@code gCamGen}/{@code gCamCarg} por {@code Tg*}, es un caso de {@link CasosDeEntradaNeutra}.
 * Ningún archivo nuevo en {@code golden/}.
 */
public class FacturaTransporteTerrestreTest {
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

    /** La factura DE-01 con la leyenda del emisor y el transporte terrestre de las remisiones, por la entrada. */
    static EntradaDE porEntrada() {
        return CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda()).transporte(CasosEntrada.transporteTerrestre("TOYOTA")).build();
    }

    private static TgCamItem gravado10(String codigo, String descripcion, String cantidad, String precio) {
        TgCamItem it = new TgCamItem();
        it.setdCodInt(codigo);
        it.setdDesProSer(descripcion);
        it.setcUniMed(TcUniMed.UNI);
        it.setdCantProSer(new BigDecimal(cantidad));
        TgValorItem valor = new TgValorItem();
        valor.setdPUniProSer(new BigDecimal(precio));
        TgValorRestaItem resta = new TgValorRestaItem();
        resta.setdDescItem(BigDecimal.ZERO);
        resta.setdDescGloItem(BigDecimal.ZERO);
        valor.setgValorRestaItem(resta);
        it.setgValorItem(valor);
        TgCamIVA iva = new TgCamIVA();
        iva.setiAfecIVA(TiAfecIVA.GRAVADO);
        iva.setdPropIVA(new BigDecimal("100"));
        iva.setdTasaIVA(new BigDecimal("10"));
        it.setgCamIVA(iva);
        return it;
    }

    /** La misma factura, armada a mano por {@code Tg*}. */
    static DocumentoElectronico porTg() {
        DocumentoElectronico de = new DocumentoElectronico();
        de.setdFecFirma(CasosDePrueba.FECHA_FIRMA);
        de.setdSisFact((short) 1);
        TgOpeDE ope = new TgOpeDE();
        ope.setiTipEmi(TTipEmi.NORMAL);
        ope.setdCodSeg("000000001");
        de.setgOpeDE(ope);
        TgTimb timb = new TgTimb();
        timb.setiTiDE(TTiDE.FACTURA_ELECTRONICA);
        timb.setdNumTim(CasosDePrueba.TIMBRADO);
        timb.setdEst("001");
        timb.setdPunExp("001");
        timb.setdNumDoc("0000001");
        timb.setdFeIniT(CasosDePrueba.INICIO_TIMBRADO);
        de.setgTimb(timb);

        TdDatGralOpe gral = new TdDatGralOpe();
        gral.setdFeEmiDE(CasosDePrueba.FECHA_EMISION);
        TgOpeCom com = new TgOpeCom();
        com.setiTipTra(TTipTra.VENTA_MERCADERIA);
        com.setiTImp(TTImp.IVA);
        com.setcMoneOpe(CMondT.PYG);
        gral.setgOpeCom(com);
        TgEmis emisor = CasosDePrueba.emisor();
        emisor.setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        gral.setgEmis(emisor);
        TgDatRec r = new TgDatRec();
        r.setiNatRec(TiNatRec.CONTRIBUYENTE);
        r.setiTiOpe(TiTiOpe.B2B);
        r.setcPaisRec(PaisType.PRY);
        r.setiTiContRec(TiTipCont.PERSONA_JURIDICA);
        r.setdRucRec("80654321");
        r.setdDVRec((short) 3);
        r.setdNomRec("CLIENTE FICTICIO S.A.");
        r.setdDirRec("RUTA FICTICIA KM 1");
        r.setdNumCasRec(0);
        r.setcDepRec(TDepartamento.CAPITAL);
        r.setcCiuRec(1);
        r.setdDesCiuRec("ASUNCION (DISTRITO)");
        r.setdEmailRec("recepcion@example.com");
        gral.setgDatRec(r);
        de.setgDatGralOpe(gral);

        TgDtipDE dtip = new TgDtipDE();
        TgCamFE fe = new TgCamFE();
        fe.setiIndPres(TiIndPres.OPERACION_PRESENCIAL);
        dtip.setgCamFE(fe);
        List<TgCamItem> items = new ArrayList<>();
        items.add(gravado10("ITEM-0001", "PRODUCTO DE PRUEBA 1", "2", "55000"));
        items.add(gravado10("ITEM-0002", "PRODUCTO DE PRUEBA 2", "1", "33000"));
        dtip.setgCamItemList(items);
        TgCamCond cond = new TgCamCond();
        cond.setiCondOpe(TiCondOpe.CONTADO);
        TgPaConEIni pago = new TgPaConEIni();
        pago.setiTiPago(TiTiPago.EFECTIVO);
        pago.setdMonTiPag(new BigDecimal("143000"));
        pago.setcMoneTiPag(CMondT.PYG);
        cond.setgPaConEIniList(new ArrayList<>(List.of(pago)));
        dtip.setgCamCond(cond);

        TgTransp tr = new TgTransp();
        tr.setiTipTrans(TiTTrans.PROPIO);
        tr.setiModTrans(TiModTrans.TERRESTRE);
        tr.setiRespFlete(TiRespFlete.EMISOR_FACTURA_ELECTRONICA);
        tr.setdIniTras(LocalDate.of(2026, 11, 24));
        tr.setdFinTras(LocalDate.of(2026, 11, 25));
        TgCamSal sal = new TgCamSal();
        sal.setdDirLocSal("CALLE FICTICIA");
        sal.setdNumCasSal((short) 123);
        sal.setcDepSal(TDepartamento.CAPITAL);
        sal.setcCiuSal(1);
        sal.setdDesCiuSal("ASUNCION (DISTRITO)");
        tr.setgCamSal(sal);
        TgCamEnt ent = new TgCamEnt();
        ent.setdDirLocEnt("RUTA FICTICIA KM 1");
        ent.setdNumCasEnt((short) 0);
        ent.setcDepEnt(TDepartamento.CAPITAL);
        ent.setcCiuEnt(1);
        ent.setdDesCiuEnt("ASUNCION (DISTRITO)");
        tr.setgCamEntList(new ArrayList<>(List.of(ent)));
        TgVehTras veh = new TgVehTras();
        veh.setdTiVehTras("CAMION");
        veh.setdMarVeh("TOYOTA");
        veh.setdTipIdenVeh((short) 2);
        veh.setdNroMatVeh("AAA000");
        tr.setgVehTrasList(new ArrayList<>(List.of(veh)));
        TgCamTrans trans = new TgCamTrans();
        trans.setiNatTrans(TiNatRec.CONTRIBUYENTE);
        trans.setdNomTrans("EMPRESA FICTICIA DE PRUEBA S.A.");
        trans.setdRucTrans(CasosDePrueba.RUC_EMISOR);
        trans.setdDVTrans(Short.parseShort(CasosDePrueba.DV_EMISOR));
        trans.setdNumIDChof("3456789");
        trans.setdNomChof("CHOFER FICTICIO");
        trans.setdDomFisc("CALLE FICTICIA");
        trans.setdDirChof("CALLE FICTICIA");
        tr.setgCamTrans(trans);
        dtip.setgTransp(tr);
        de.setgDtipDE(dtip);
        de.setgTotSub(new TgTotSub());
        return de;
    }

    /** CA5-04: XML contra XML en la misma corrida, firma incluida. */
    @Test
    public void elXmlDeLaEntradaEsElDeLaGemelaTg() throws Exception {
        byte[] entrada = XmlCanonico.canonico(cliente.toDocument(porEntrada()).generarXml(ctx, cfg));
        byte[] tg = XmlCanonico.canonico(porTg().generarXml(ctx, cfg));
        Assertions.assertTrue(new String(entrada, java.nio.charset.StandardCharsets.UTF_8).contains("<gTransp>"), "lleva gTransp");
        Assertions.assertArrayEquals(tg, entrada);
    }

    /** CA5-04: grafo contra grafo, sin ninguna diferencia (ni siquiera de las admitidas). */
    @Test
    public void elGrafoDeLaEntradaEsElDeLaGemelaTg() throws Exception {
        Assertions.assertEquals(List.of(), GrafoContraGrafoTest.diferencias(cliente.toDocument(porEntrada()), porTg()));
    }

    /** CA5-04: las dos pasan {@code validateDE} sin errores. */
    @Test
    public void lasDosValidanSinErrores() throws Exception {
        ValidationResult entrada = cliente.validateDE(cliente.toDocument(porEntrada()));
        ValidationResult tg = cliente.validateDE(porTg());
        Assertions.assertTrue(entrada.isValid(), entrada.getErrors().toString());
        Assertions.assertTrue(tg.isValid(), tg.getErrors().toString());
        Assertions.assertTrue(cliente.validate(porEntrada()).isValida());
    }

    /** Negativo: con otra marca en la gemela, el XML ya no es igual (la comparación ve el transporte). */
    @Test
    public void otraMarcaEnLaGemelaCambiaElXml() throws Exception {
        DocumentoElectronico tg = porTg();
        tg.getgDtipDE().getgTransp().getgVehTrasList().get(0).setdMarVeh("MARCA FICTICIA");
        byte[] entrada = XmlCanonico.canonico(cliente.toDocument(porEntrada()).generarXml(ctx, cfg));
        Assertions.assertFalse(Arrays.equals(XmlCanonico.canonico(tg.generarXml(ctx, cfg)), entrada));
        Assertions.assertEquals(List.of("gDtipDE.gTransp.gVehTras[0].dMarVeh: entrada=TOYOTA tg=MARCA FICTICIA"),
                GrafoContraGrafoTest.diferencias(cliente.toDocument(porEntrada()), tg));
    }
}
