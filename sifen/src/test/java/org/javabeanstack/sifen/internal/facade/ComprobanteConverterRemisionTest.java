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
import java.math.BigInteger;
import java.time.LocalDate;
import java.util.List;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Transportista;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.api.extended.Vendedor;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamSal;
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TcCondNeg;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiCondAnt;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiNatVen;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.core.types.TiTipDocAso;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.extended.CasoDeLista;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * El conversor de la entrada neutra en la remisión, el transporte y la autofactura (diseño, «Conversor»;
 * S2, S3, S4, S9, S10, S11 y S15; CA4-03 y CA4-05).
 *
 * <p>Cada test arma el comprobante por su API pública y mira el grafo {@code Tg*}: qué grupo se crea según la regla de
 * estructura, que cada getter que no es {@code null} llega a su setter y que lo que fija cada fábrica («Valores que fija
 * cada fábrica») llega al documento.</p>
 */
public class ComprobanteConverterRemisionTest {
    /**
     * RUC del agente: el del receptor ficticio de {@code CasosDePrueba} y {@code CasosEntrada}, nunca un número con
     * forma de RUC asignado (M4-02, RNF7).
     */
    private static final String RUC_AGENTE = "80654321";

    private static final Ubicacion ASUNCION = Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)");

    private static DocumentoElectronico convertir(Comprobante comprobante) throws Exception {
        return ComprobanteFacade.toDocument(comprobante);
    }

    // ------------------------------------------------------------------ S2, S3, S4 en la remisión

    /** Una remisión vacía: S2 crea gCamNRE; sin gOpeCom (S3), sin gTotSub (S4) ni gTransp (S9). */
    @Test
    public void remisionVaciaCreaGCamNRESinOperacionNiTotales() throws Exception {
        DocumentoElectronico de = convertir(Comprobante.notaRemision().build());
        Assertions.assertEquals(TTiDE.NOTA_DE_REMISION_ELECTRONICA, de.getgTimb().getiTiDE());
        Assertions.assertNotNull(de.getgDtipDE().getgCamNRE(), "S2: aunque no tenga datos");
        Assertions.assertNull(de.getgDtipDE().getgCamNRE().getiMotEmiNR());
        Assertions.assertNull(de.getgDtipDE().getgCamFE());
        Assertions.assertNull(de.getgDtipDE().getgCamAE());
        Assertions.assertNull(de.getgDtipDE().getgCamNCDE());
        Assertions.assertNull(de.getgDatGralOpe().getgOpeCom(), "S3: sin datos de la operación, sin gOpeCom");
        Assertions.assertNull(de.getgTotSub(), "S4: sin comisión ni redondeo, sin gTotSub");
        Assertions.assertNull(de.getgDtipDE().getgTransp(), "S9: sin transporte, sin gTransp");
        Assertions.assertNull(de.getgDtipDE().getgCamCond(), "S5");
    }

    /** gCamNRE con sus cinco datos. */
    @Test
    public void camposDeLaRemision() throws Exception {
        TgCamNRE nr = convertir(Comprobante.notaRemision().motivoTraslado(TiMotivTras.OTRO).descripcionMotivoTraslado("PRUEBA")
                .responsableEmision(TiRespEmiNR.EMPRESA_TRANSPORTISTA).kilometros(250).fechaFactura(LocalDate.of(2026, 1, 2))
                .build()).getgDtipDE().getgCamNRE();
        Assertions.assertEquals(TiMotivTras.OTRO, nr.getiMotEmiNR());
        Assertions.assertEquals("PRUEBA", nr.getdDesMotEmiNR());
        Assertions.assertEquals(TiRespEmiNR.EMPRESA_TRANSPORTISTA, nr.getiRespEmiNR());
        Assertions.assertEquals(250, nr.getdKmR());
        Assertions.assertEquals(LocalDate.of(2026, 1, 2), nr.getdFecEm());
    }

    /** S3 en la remisión: cualquier dato de gOpeCom lo crea (lo informa D010a), incluida la marca de cambio por ítem. */
    @Test
    @CasoDeLista("S3")
    public void enLaRemisionGOpeComSoloSiSeCargoAlgunoDeSusDatos() throws Exception {
        Assertions.assertEquals(TTipTra.VENTA_MERCADERIA, convertir(Comprobante.notaRemision()
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA).build()).getgDatGralOpe().getgOpeCom().getiTipTra());
        Assertions.assertEquals(TTImp.IVA, convertir(Comprobante.notaRemision().tipoImpuesto(TTImp.IVA).build())
                .getgDatGralOpe().getgOpeCom().getiTImp());
        Assertions.assertEquals(CMondT.PYG, convertir(Comprobante.notaRemision().moneda("PYG").build())
                .getgDatGralOpe().getgOpeCom().getcMoneOpe());
        Assertions.assertEquals(TdCondTiCam.GLOBAL, convertir(Comprobante.notaRemision().tipoCambio(7300).build())
                .getgDatGralOpe().getgOpeCom().getdCondTiCam());
        Assertions.assertEquals(TdCondTiCam.POR_ITEM, convertir(Comprobante.notaRemision().tipoCambioPorItem().build())
                .getgDatGralOpe().getgOpeCom().getdCondTiCam());
        Assertions.assertNotNull(convertir(Comprobante.notaRemision().condicionAnticipo(TiCondAnt.ANTICIPO_GLOBAL).build())
                .getgDatGralOpe().getgOpeCom());
        // el valor por omisión de iTImp no se aplica en la remisión (DA1): sin datos, sin gOpeCom
        Assertions.assertNull(convertir(Comprobante.notaRemision().build()).getgDatGralOpe().getgOpeCom());
        // un código no admitido tiene el getter nulo: no crea gOpeCom (lo informa validate como valor no admitido)
        Assertions.assertNull(convertir(Comprobante.notaRemision().tipoImpuesto(9).build()).getgDatGralOpe().getgOpeCom());
    }

    /** S4 en la remisión: gTotSub solo con la comisión o el redondeo cargados (F001a). */
    @Test
    @CasoDeLista("S4")
    public void enLaRemisionGTotSubSoloConComisionORedondeo() throws Exception {
        DocumentoElectronico conRedondeo = convertir(Comprobante.notaRemision().redondeoSedeco(false).build());
        Assertions.assertEquals(Boolean.FALSE, conRedondeo.getgTotSub().getRedondeo());
        DocumentoElectronico conComision = convertir(Comprobante.notaRemision().comision("1000").build());
        Assertions.assertEquals(new BigDecimal("1000"), conComision.getgTotSub().getdComi());
        // fuera de la remisión, gTotSub siempre (con el redondeo por omisión)
        Assertions.assertEquals(Boolean.TRUE, convertir(Comprobante.factura().build()).getgTotSub().getRedondeo());
        Assertions.assertNotNull(convertir(Comprobante.autofactura().build()).getgTotSub());
    }

    /** S15 y D42: la relevancia de la mercadería que pone {@code build()} en la remisión llega al ítem tal cual. */
    @Test
    @CasoDeLista("S15")
    public void laRelevanciaPorOmisionLlegaAlItem() throws Exception {
        DocumentoElectronico de = convertir(Comprobante.notaRemision().item(Item.create("A", "B").cantidad(1).build())
                .item(Item.create("C", "D").cantidad(1).porcentajeQuiebraMerma(5).build()).build());
        Assertions.assertEquals(TcRelMerc.TOLERANCIA_DE_QUIEBRA, de.getgDtipDE().getgCamItemList().get(0).getcRelMerc());
        Assertions.assertEquals(BigDecimal.ZERO, de.getgDtipDE().getgCamItemList().get(0).getdCanQuiMer());
        Assertions.assertEquals(BigDecimal.ZERO, de.getgDtipDE().getgCamItemList().get(0).getdPorQuiMer());
        // el que trae uno de los tres no se completa
        Assertions.assertNull(de.getgDtipDE().getgCamItemList().get(1).getcRelMerc());
        Assertions.assertNull(de.getgDtipDE().getgCamItemList().get(1).getdCanQuiMer());
        Assertions.assertEquals(BigDecimal.valueOf(5), de.getgDtipDE().getgCamItemList().get(1).getdPorQuiMer());
        // en la remisión, sin precio no hay gValorItem (S7)
        Assertions.assertNull(de.getgDtipDE().getgCamItemList().get(0).getgValorItem());
    }

    // ------------------------------------------------------------------ S9: transporte

    /** S9: el transporte completo, con todos sus subgrupos, campo por campo. */
    @Test
    public void transporteCompletoCampoPorCampo() throws Exception {
        Ubicacion conDistrito = Ubicacion.create(TDepartamento.ALTO_PARANA, 3, "DISTRITO", 4, "CIUDAD");
        Transporte t = Transporte.create(TiModTrans.AEREO, TiRespFlete.TERCERO).tipo(TiTTrans.TERCERO)
                .condicionNegociacion(TcCondNeg.CIF).numeroManifiesto("M-1").numeroDespacho("D-1")
                .traslado(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 3)).paisDestino(PaisType.BRA)
                .salida(Local.create("SALIDA", conDistrito).numeroCasa(10).complementoDireccion("C1", "C2").telefono("021").build())
                .entrega(Local.create("ENTREGA 1", ASUNCION).build())
                .entrega(Local.create("ENTREGA 2", conDistrito).numeroCasa(20).complementoDireccion("E1", "E2").telefono("022").build())
                .vehiculo(Vehiculo.create("AVION", "MARCA").identificacion("CH-1").datosAdicionales("ADIC").numeroVuelo("V1").build())
                .vehiculo(Vehiculo.create("CAMION", "MARCA 2").matricula("AAA111").tipoIdentificacion(1).build())
                .transportista(Transportista.noContribuyente(TiTipDoc.PASAPORTE, "P-1", "TRANSPORTISTA").nacionalidad("BRA")
                        .domicilioFiscal("FISCAL").chofer("123", "CHOFER", "DIR CHOFER").agente("AGENTE", CasosDePrueba.RUC_EMISOR, "DIR AGENTE")
                        .build())
                .build();
        TgTransp g = convertir(Comprobante.notaRemision().transporte(t).build()).getgDtipDE().getgTransp();
        Assertions.assertEquals(TiTTrans.TERCERO, g.getiTipTrans());
        Assertions.assertEquals(TiModTrans.AEREO, g.getiModTrans());
        Assertions.assertEquals(TiRespFlete.TERCERO, g.getiRespFlete());
        Assertions.assertEquals(TcCondNeg.CIF, g.getcCondNeg());
        Assertions.assertEquals("M-1", g.getdNuManif());
        Assertions.assertEquals("D-1", g.getdNuDespImp());
        Assertions.assertEquals(LocalDate.of(2026, 2, 1), g.getdIniTras());
        Assertions.assertEquals(LocalDate.of(2026, 2, 3), g.getdFinTras());
        Assertions.assertEquals(PaisType.BRA, g.getcPaisDest());
        TgCamSal sal = g.getgCamSal();
        Assertions.assertEquals("SALIDA", sal.getdDirLocSal());
        Assertions.assertEquals(10, sal.getdNumCasSal());
        Assertions.assertEquals("C1", sal.getdComp1Sal());
        Assertions.assertEquals("C2", sal.getdComp2Sal());
        Assertions.assertEquals(TDepartamento.ALTO_PARANA, sal.getcDepSal());
        Assertions.assertEquals(3, sal.getcDisSal());
        Assertions.assertEquals("DISTRITO", sal.getdDesDisSal());
        Assertions.assertEquals(4, sal.getcCiuSal());
        Assertions.assertEquals("CIUDAD", sal.getdDesCiuSal());
        Assertions.assertEquals("021", sal.getdTelSal());
        List<TgCamEnt> ents = g.getgCamEntList();
        Assertions.assertEquals(2, ents.size(), "S9: las entregas en el orden de carga");
        Assertions.assertEquals("ENTREGA 1", ents.get(0).getdDirLocEnt());
        Assertions.assertEquals(0, ents.get(0).getdNumCasEnt(), "sin número, la librería escribe 0 (D28)");
        TgCamEnt e2 = ents.get(1);
        Assertions.assertEquals("ENTREGA 2", e2.getdDirLocEnt());
        Assertions.assertEquals(20, e2.getdNumCasEnt());
        Assertions.assertEquals("E1", e2.getdComp1Ent());
        Assertions.assertEquals("E2", e2.getdComp2Ent());
        Assertions.assertEquals(TDepartamento.ALTO_PARANA, e2.getcDepEnt());
        Assertions.assertEquals(3, e2.getcDisEnt());
        Assertions.assertEquals("DISTRITO", e2.getdDesDisEnt());
        Assertions.assertEquals(4, e2.getcCiuEnt());
        Assertions.assertEquals("CIUDAD", e2.getdDesCiuEnt());
        Assertions.assertEquals("022", e2.getdTelEnt());
        List<TgVehTras> vs = g.getgVehTrasList();
        Assertions.assertEquals(2, vs.size());
        Assertions.assertEquals("AVION", vs.get(0).getdTiVehTras());
        Assertions.assertEquals("MARCA", vs.get(0).getdMarVeh());
        Assertions.assertEquals(1, vs.get(0).getdTipIdenVeh(), "deducido: con identificación y sin matrícula, 1");
        Assertions.assertEquals("CH-1", vs.get(0).getdNroIDVeh());
        Assertions.assertEquals("ADIC", vs.get(0).getdAdicVeh());
        Assertions.assertEquals("V1", vs.get(0).getdNroVuelo());
        Assertions.assertNull(vs.get(0).getdNroMatVeh());
        Assertions.assertEquals("AAA111", vs.get(1).getdNroMatVeh());
        Assertions.assertEquals(1, vs.get(1).getdTipIdenVeh(), "el cargado gana al deducido");
        TgCamTrans tr = g.getgCamTrans();
        Assertions.assertEquals(TiNatRec.NO_CONTRIBUYENTE, tr.getiNatTrans());
        Assertions.assertEquals("TRANSPORTISTA", tr.getdNomTrans());
        Assertions.assertNull(tr.getdRucTrans());
        Assertions.assertEquals(0, tr.getdDVTrans(), "el no contribuyente no recibe DV");
        Assertions.assertEquals(TiTipDoc.PASAPORTE, tr.getiTipIDTrans());
        Assertions.assertEquals("P-1", tr.getdNumIDTrans());
        Assertions.assertEquals(PaisType.BRA, tr.getcNacTrans());
        Assertions.assertEquals("FISCAL", tr.getdDomFisc());
        Assertions.assertEquals("123", tr.getdNumIDChof());
        Assertions.assertEquals("CHOFER", tr.getdNomChof());
        Assertions.assertEquals("DIR CHOFER", tr.getdDirChof());
        Assertions.assertEquals("AGENTE", tr.getdNombAg());
        Assertions.assertEquals(CasosDePrueba.RUC_EMISOR, tr.getdRucAg());
        Assertions.assertEquals(Short.parseShort(SifenUtil.generateDv(CasosDePrueba.RUC_EMISOR)), tr.getdDVAg(), "DV del agente calculado");
        Assertions.assertEquals("DIR AGENTE", tr.getdDirAge());
    }

    /** S9: el transporte va en cualquier tipo de documento con el mismo código (la factura, O2 y D24). */
    @Test
    public void elTransporteVaEnLaFacturaConElMismoCodigo() throws Exception {
        Transporte t = CasosEntrada.transporteTerrestre("TOYOTA");
        TgTransp enFactura = convertir(Comprobante.factura().transporte(t).build()).getgDtipDE().getgTransp();
        TgTransp enRemision = convertir(Comprobante.notaRemision().transporte(t).build()).getgDtipDE().getgTransp();
        Assertions.assertNotNull(enFactura);
        Assertions.assertEquals(enRemision.getiModTrans(), enFactura.getiModTrans());
        Assertions.assertEquals(enRemision.getgCamSal().getdDirLocSal(), enFactura.getgCamSal().getdDirLocSal());
        Assertions.assertEquals(enRemision.getgVehTrasList().get(0).getdNroMatVeh(), enFactura.getgVehTrasList().get(0).getdNroMatVeh());
        Assertions.assertEquals(enRemision.getgCamTrans().getdDVTrans(), enFactura.getgCamTrans().getdDVTrans());
        // el transporte no cambia el resto de la factura: sigue con gCamFE, gOpeCom y gTotSub
        DocumentoElectronico factura = convertir(Comprobante.factura().transporte(t).build());
        Assertions.assertNotNull(factura.getgDtipDE().getgCamFE());
        Assertions.assertNotNull(factura.getgDatGralOpe().getgOpeCom());
        Assertions.assertNotNull(factura.getgTotSub());
    }

    /** S9: un transporte sin salida ni transportista no los crea; las listas vacías van vacías. */
    @Test
    @CasoDeLista("S9")
    public void transporteSinSubgrupos() throws Exception {
        TgTransp g = convertir(Comprobante.notaRemision().transporte(Transporte.create(1, 1).build()).build())
                .getgDtipDE().getgTransp();
        Assertions.assertNull(g.getgCamSal());
        Assertions.assertNull(g.getgCamTrans());
        Assertions.assertEquals(List.of(), g.getgCamEntList());
        Assertions.assertEquals(List.of(), g.getgVehTrasList());
        Assertions.assertEquals(TiModTrans.TERRESTRE, g.getiModTrans());
    }

    // ------------------------------------------------------------------ S2 y S10: autofactura

    /** S2 y S10: la autofactura crea gCamAE; sin vendedor queda vacío. */
    @Test
    @CasoDeLista("S10")
    public void autofacturaSinVendedorCreaGCamAEVacio() throws Exception {
        DocumentoElectronico de = convertir(Comprobante.autofactura().build());
        Assertions.assertEquals(TTiDE.AUTOFACTURA_ELECTRONICA, de.getgTimb().getiTiDE());
        TgCamAE ae = de.getgDtipDE().getgCamAE();
        Assertions.assertNotNull(ae);
        Assertions.assertNull(ae.getiNatVen());
        Assertions.assertNull(ae.getdNomVen());
        Assertions.assertNull(de.getgDtipDE().getgCamFE());
        Assertions.assertNotNull(de.getgDatGralOpe().getgOpeCom(), "S3: la autofactura lleva gOpeCom");
        Assertions.assertEquals(List.of(), de.getgCamDEAsocList(), "S11");
    }

    /** S10: el vendedor y el lugar de la transacción, campo por campo. */
    @Test
    public void vendedorCampoPorCampo() throws Exception {
        Ubicacion conDistrito = Ubicacion.create(TDepartamento.ITAPUA, 5, "DIST", 6, "CIU");
        Vendedor v = Vendedor.extranjero(TiTipDoc.PASAPORTE, "P-9", "VENDEDOR").direccion("DIR").numeroCasa(15)
                .ubicacion(conDistrito).lugarTransaccion("LUGAR", ASUNCION).build();
        TgCamAE ae = convertir(Comprobante.autofactura().vendedor(v).build()).getgDtipDE().getgCamAE();
        Assertions.assertEquals(TiNatVen.EXTRANJERO, ae.getiNatVen());
        Assertions.assertEquals(TiTipDoc.PASAPORTE, ae.getiTipIDVen());
        Assertions.assertEquals("P-9", ae.getdNumIDVen());
        Assertions.assertEquals("VENDEDOR", ae.getdNomVen());
        Assertions.assertEquals("DIR", ae.getdDirVen());
        Assertions.assertEquals(15, ae.getdNumCasVen());
        Assertions.assertEquals(TDepartamento.ITAPUA, ae.getcDepVen());
        Assertions.assertEquals(5, ae.getcDisVen());
        Assertions.assertEquals("DIST", ae.getdDesDisVen());
        Assertions.assertEquals(6, ae.getcCiuVen());
        Assertions.assertEquals("CIU", ae.getdDesCiuVen());
        Assertions.assertEquals("LUGAR", ae.getdDirProv());
        Assertions.assertEquals(TDepartamento.CAPITAL, ae.getcDepProv());
        Assertions.assertEquals(1, ae.getcCiuProv());
        Assertions.assertEquals("ASUNCION (DISTRITO)", ae.getdDesCiuProv());
        Assertions.assertEquals(0, ae.getcDisProv());
        Assertions.assertNull(ae.getdDesDisProv());
    }

    /**
     * S13 y DA14 (E4-01): un dato de otro tipo de documento crea su grupo, que lo lleva, en cualquier tipo: el vendedor en
     * una factura o una remisión crea gCamAE; los datos de la remisión en una factura crean gCamNRE; el motivo de la nota
     * en una factura crea gCamNCDE y los datos de gCamFE en una nota crean gCamFE. El grupo propio sigue
     * ahí (S2).
     */
    @Test
    @CasoDeLista("S13")
    public void elGrupoDeOtroTipoSeCreaSiSeCargoAlgunoDeSusDatos() throws Exception {
        Vendedor v = Vendedor.noContribuyente(1, "1", "V").build();
        DocumentoElectronico factura = convertir(Comprobante.factura().vendedor(v).motivoTraslado(1).kilometros(5)
                .motivo(TiMotEmi.DEVOLUCION).build());
        Assertions.assertNotNull(factura.getgDtipDE().getgCamFE(), "S2: el propio");
        Assertions.assertEquals(TiNatVen.NO_CONTRIBUYENTE, factura.getgDtipDE().getgCamAE().getiNatVen());
        Assertions.assertEquals(TiMotivTras.TRASLADO_POR_VENTAS, factura.getgDtipDE().getgCamNRE().getiMotEmiNR());
        Assertions.assertEquals(5, factura.getgDtipDE().getgCamNRE().getdKmR());
        Assertions.assertEquals(TiMotEmi.DEVOLUCION, factura.getgDtipDE().getgCamNCDE().getiMotEmi());
        Assertions.assertNotNull(convertir(Comprobante.notaRemision().vendedor(v).build()).getgDtipDE().getgCamAE());
        // cada dato de gCamNRE crea el grupo por sí solo
        for (Comprobante.Builder b : List.of(Comprobante.factura().motivoTraslado(TiMotivTras.OTRO),
                Comprobante.factura().descripcionMotivoTraslado("X"), Comprobante.factura().responsableEmision(1),
                Comprobante.factura().kilometros(0), Comprobante.factura().fechaFactura(LocalDate.of(2026, 1, 1)))) {
            Assertions.assertNotNull(convertir(b.build()).getgDtipDE().getgCamNRE());
        }
        // cada dato de gCamFE, en una nota, crea gCamFE junto al gCamNCDE propio
        for (Comprobante.Builder b : List.of(Comprobante.notaCredito().indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL),
                Comprobante.notaDebito().descripcionPresencia("X"), Comprobante.notaCredito().fechaEmisionRemision(LocalDate.of(2026, 1, 1)))) {
            DocumentoElectronico nota = convertir(b.build());
            Assertions.assertNotNull(nota.getgDtipDE().getgCamFE());
            Assertions.assertNotNull(nota.getgDtipDE().getgCamNCDE());
        }
        Assertions.assertEquals(TiIndPres.OPERACION_PRESENCIAL, convertir(Comprobante.notaCredito()
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL).build()).getgDtipDE().getgCamFE().getiIndPres());
    }

    /** DA14, negativo: sin datos de otro tipo no se crea ningún grupo ajeno (ningún valor por omisión los crea). */
    @Test
    public void sinDatosDeOtroTipoNoHayGruposAjenos() throws Exception {
        DocumentoElectronico factura = convertir(Comprobante.factura().build());
        Assertions.assertNull(factura.getgDtipDE().getgCamAE());
        Assertions.assertNull(factura.getgDtipDE().getgCamNRE());
        Assertions.assertNull(factura.getgDtipDE().getgCamNCDE());
        DocumentoElectronico remision = convertir(Comprobante.notaRemision().item(Item.create("A", "B").cantidad(1).build()).build());
        Assertions.assertNull(remision.getgDtipDE().getgCamFE());
        Assertions.assertNull(remision.getgDtipDE().getgCamAE());
        Assertions.assertNull(remision.getgDtipDE().getgCamNCDE());
        DocumentoElectronico autofactura = convertir(Comprobante.autofactura().build());
        Assertions.assertNull(autofactura.getgDtipDE().getgCamFE());
        Assertions.assertNull(autofactura.getgDtipDE().getgCamNRE());
        Assertions.assertNull(autofactura.getgDtipDE().getgCamNCDE());
    }

    /**
     * DA14 (precisión del arquitecto): un valor no admitido solo deja el getter en null y no crea el grupo ajeno; lo
     * informa validate como valor no admitido (D26).
     */
    @Test
    public void unValorNoAdmitidoSoloNoCreaElGrupoAjeno() throws Exception {
        DocumentoElectronico factura = convertir(Comprobante.factura().motivo(999).motivoTraslado(999).responsableEmision(99).build());
        Assertions.assertNull(factura.getgDtipDE().getgCamNCDE());
        Assertions.assertNull(factura.getgDtipDE().getgCamNRE());
        DocumentoElectronico nota = convertir(Comprobante.notaCredito().indicadorPresencia(99).build());
        Assertions.assertNull(nota.getgDtipDE().getgCamFE());
    }

    // ------------------------------------------------------------------ S11: constancia; CA4-05

    /** S11 y CA4-05: la constancia lleva iTipDocAso 3, el tipo, el número y el control, con sus cuatro firmas. */
    @Test
    public void constanciaConSusCuatroFirmas() throws Exception {
        List<DocumentoAsociado> constancias = List.of(DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE),
                DocumentoAsociado.constancia(1),
                DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_MICROPRODUCTORES, 9_876_543_210L, "CTRL-1"),
                DocumentoAsociado.constancia(2, 9_876_543_210L, "CTRL-1"));
        Comprobante.Builder b = Comprobante.autofactura();
        for (DocumentoAsociado d : constancias) {
            b.documentoAsociado(d);
        }
        List<TgCamDEAsoc> g = convertir(b.build()).getgCamDEAsocList();
        Assertions.assertEquals(4, g.size());
        for (TgCamDEAsoc a : g) {
            Assertions.assertEquals(TiTipDocAso.CONSTANCIA_ELECTRONICA, a.getiTipDocAso());
            Assertions.assertNull(a.getdCdCDERef());
            Assertions.assertNull(a.getdNTimDI());
        }
        Assertions.assertEquals(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE, g.get(0).getiTipCons());
        Assertions.assertEquals(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE, g.get(1).getiTipCons());
        Assertions.assertNull(g.get(0).getdNumCons());
        Assertions.assertNull(g.get(0).getdNumControl());
        Assertions.assertEquals(TdTipCons.CONSTANCIA_MICROPRODUCTORES, g.get(2).getiTipCons());
        Assertions.assertEquals(BigInteger.valueOf(9_876_543_210L), g.get(2).getdNumCons());
        Assertions.assertEquals("CTRL-1", g.get(2).getdNumControl());
        Assertions.assertEquals(g.get(2).getdNumCons(), g.get(3).getdNumCons());
        Assertions.assertEquals(TdTipCons.CONSTANCIA_MICROPRODUCTORES, g.get(3).getiTipCons());
    }

    /** CA4-05: las fábricas del transportista fijan {@code iNatTrans} 1 o 2, con sus dos firmas. */
    @Test
    public void fabricasDelTransportista() throws Exception {
        Assertions.assertEquals(TiNatRec.CONTRIBUYENTE, naturalezaTransportista(Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "T").build()));
        Assertions.assertEquals(TiNatRec.NO_CONTRIBUYENTE,
                naturalezaTransportista(Transportista.noContribuyente(TiTipDoc.CEDULA_PARAGUAYA, "1", "T").build()));
        Assertions.assertEquals(TiNatRec.NO_CONTRIBUYENTE, naturalezaTransportista(Transportista.noContribuyente(1, "1", "T").build()));
    }

    private static TiNatRec naturalezaTransportista(Transportista t) throws Exception {
        return convertir(Comprobante.notaRemision().transporte(Transporte.create(1, 1).transportista(t).build()).build())
                .getgDtipDE().getgTransp().getgCamTrans().getiNatTrans();
    }

    /** CA4-05: las fábricas del vendedor fijan {@code iNatVen} 1 o 2, con sus dos firmas. */
    @Test
    public void fabricasDelVendedor() throws Exception {
        Assertions.assertEquals(TiNatVen.NO_CONTRIBUYENTE, naturalezaVendedor(Vendedor.noContribuyente(TiTipDoc.CEDULA_PARAGUAYA, "1", "V").build()));
        Assertions.assertEquals(TiNatVen.NO_CONTRIBUYENTE, naturalezaVendedor(Vendedor.noContribuyente(1, "1", "V").build()));
        Assertions.assertEquals(TiNatVen.EXTRANJERO, naturalezaVendedor(Vendedor.extranjero(TiTipDoc.PASAPORTE, "1", "V").build()));
        Assertions.assertEquals(TiNatVen.EXTRANJERO, naturalezaVendedor(Vendedor.extranjero(2, "1", "V").build()));
    }

    private static TiNatVen naturalezaVendedor(Vendedor v) throws Exception {
        return convertir(Comprobante.autofactura().vendedor(v).build()).getgDtipDE().getgCamAE().getiNatVen();
    }

    /** CA4-05: el vehículo deduce {@code dTipIdenVeh} (2 con matrícula; si no, 1 con identificación; si no, sin cargar). */
    @Test
    @CasoDeLista("V06")
    public void vehiculoDeduceElTipoDeIdentificacion() throws Exception {
        Assertions.assertEquals(2, tipoIdentificacion(Vehiculo.create("A", "B").matricula("M").identificacion("I").build()));
        Assertions.assertEquals(1, tipoIdentificacion(Vehiculo.create("A", "B").identificacion("I").build()));
        Assertions.assertEquals(0, tipoIdentificacion(Vehiculo.create("A", "B").build()), "sin ninguno, sin cargar");
        Assertions.assertEquals(1, tipoIdentificacion(Vehiculo.create("A", "B").matricula("M").tipoIdentificacion(1).build()));
    }

    private static short tipoIdentificacion(Vehiculo v) throws Exception {
        return convertir(Comprobante.notaRemision().transporte(Transporte.create(1, 1).vehiculo(v).build()).build())
                .getgDtipDE().getgTransp().getgVehTrasList().get(0).getdTipIdenVeh();
    }

    /** D26: un valor no admitido de los tipos nuevos no se carga (el getter es nulo). */
    @Test
    public void losValoresNoAdmitidosNoSeCargan() throws Exception {
        Transporte t = Transporte.create(9, 9).tipo(9).condicionNegociacion("XXX").paisDestino("ZZZ")
                .salida(Local.create("S", ASUNCION).numeroCasa(40000).build())
                .vehiculo(Vehiculo.create("A", "B").matricula("M").tipoIdentificacion(40000).build())
                .transportista(Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "T").dv(40000).agente("A", RUC_AGENTE, "D").dvAgente(-40000)
                        .nacionalidad("ZZZ").build())
                .build();
        DocumentoElectronico de = convertir(Comprobante.notaRemision().motivoTraslado(999).responsableEmision(9)
                .transporte(t).documentoAsociado(DocumentoAsociado.constancia(9)).build());
        TgTransp g = de.getgDtipDE().getgTransp();
        Assertions.assertNull(g.getiModTrans());
        Assertions.assertNull(g.getiRespFlete());
        Assertions.assertNull(g.getiTipTrans());
        Assertions.assertNull(g.getcCondNeg());
        Assertions.assertNull(g.getcPaisDest());
        Assertions.assertEquals(0, g.getgCamSal().getdNumCasSal(), "no se carga: queda el 0 del modelo");
        Assertions.assertEquals(0, g.getgVehTrasList().get(0).getdTipIdenVeh(), "no admitido: sin el valor por omisión");
        Assertions.assertEquals(0, g.getgCamTrans().getdDVTrans(), "no admitido: sin el DV calculado");
        Assertions.assertEquals(0, g.getgCamTrans().getdDVAg());
        Assertions.assertNull(g.getgCamTrans().getcNacTrans());
        Assertions.assertNull(de.getgDtipDE().getgCamNRE().getiMotEmiNR());
        Assertions.assertNull(de.getgDtipDE().getgCamNRE().getiRespEmiNR());
        Assertions.assertNull(de.getgCamDEAsocList().get(0).getiTipCons());
        Assertions.assertEquals(TiTipDocAso.CONSTANCIA_ELECTRONICA, de.getgCamDEAsocList().get(0).getiTipDocAso());
    }
}
