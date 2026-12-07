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
package org.javabeanstack.sifen.test.casos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.exceptions.ErrorCategory;
import org.javabeanstack.sifen.core.exceptions.Operation;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.validation.SifenValidationException;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.internal.facade.Operations;
import org.javabeanstack.sifen.internal.request.MensajesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Armado de documentos inválidos con la validación previa apagada (plan JBSSIF, §7.8, tanda de defectos: E2-03, E3-02,
 * E3-03, E3-06, E7-01, E7-02 e I7-73; ADR {@code Jbs_sifen_arquitectura.md}, pasos §7.3.5 y §7.3.6).
 *
 * <p>Antes de la tanda, un dato obligatorio que faltaba salía como el texto {@code null} en el XML (E3-03), como una
 * {@code NullPointerException} (E2-03, E3-02) o como una {@code ArithmeticException} (E7-01, E7-02), las dos con el
 * código {@code JBS-INT-00}. Desde la tanda el armado da el código de la regla que habría dado la validación previa
 * para esa misma entrada, con la ruta del campo al principio del mensaje ({@code <ruta>: <mensaje>}, la ruta con el
 * formato del catálogo de reglas y sin índices). Donde la validación previa reporta ese mismo código, la prueba lo
 * comprueba también con la validación activa (el oráculo de la regla).</p>
 *
 * <p>E2-03 es distinto: el MT admite el descuento ausente, así que con la validación apagada el descuento nulo vale 0
 * en el total, como con «indique 0» (las guardas {@code JBS-E-83} y {@code JBS-E-85} no cambian). E3-06 e I7-73 son
 * los setters que rellenan con ceros: con {@code null} dejan {@code null}, y la validación previa informa «falta» en
 * lugar de un formato inválido.</p>
 */
public class ArmadoSinValidacionPreviaTest {

    private static final SifenConfig SIN_VALIDACION = FixturesSifen.configuracion();
    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    private static String generar(DocumentoElectronico de) throws SifenException {
        return de.generarXml(FixturesSifen.contexto(SIN_VALIDACION), SIN_VALIDACION);
    }

    /** El armado sin validar lanza el código de la regla con la ruta al principio del mensaje. */
    private static SifenException fallaSinValidar(DocumentoElectronico de, String codigo, String ruta) {
        SifenException e = Assertions.assertThrows(SifenException.class, () -> generar(de));
        Assertions.assertEquals(codigo, e.getCode(), "código; mensaje: " + e.getUserMessage());
        Assertions.assertTrue(e.getUserMessage().startsWith(ruta + ": "), "ruta al principio: " + e.getUserMessage());
        Assertions.assertFalse(e.getUserMessage().contains("null"), e.getUserMessage());
        // lo que ve la aplicación: un error del contenido del documento, no uno interno
        Assertions.assertEquals(ErrorCategory.DE_CONTENT, e.getCategory(), e.getCode());
        return e;
    }

    /** Con la validación activa, la misma entrada da (entre otros) ese código: el armado usa el de la regla. */
    private static void laValidacionPreviaDaElMismoCodigo(DocumentoElectronico de, String codigo) {
        SifenValidationException e = Assertions.assertThrows(SifenValidationException.class,
                () -> de.generarXml(FixturesSifen.contexto(CON_VALIDACION), CON_VALIDACION));
        Set<String> codigos = new TreeSet<>();
        for (ValidationError err : e.getErrors()) {
            if (err.isError()) {
                codigos.add(err.getCode());
            }
        }
        Assertions.assertTrue(codigos.contains(codigo), "la validación previa da " + codigos);
    }

    private static Set<String> erroresDeLaValidacion(DocumentoElectronico de) {
        Set<String> codigos = new TreeSet<>();
        try {
            de.generarXml(FixturesSifen.contexto(CON_VALIDACION), CON_VALIDACION);
        } catch (SifenValidationException e) {
            for (ValidationError err : e.getErrors()) {
                if (err.isError()) {
                    codigos.add(err.getCode());
                }
            }
        } catch (SifenException e) {
            Assertions.fail("la validación previa terminó con " + e.getCode() + ": " + e.getUserMessage());
        }
        return codigos;
    }

    private static TgValorRestaItem resta(DocumentoElectronico de, int i) {
        return de.getgDtipDE().getgCamItemList().get(i).getgValorItem().getgValorRestaItem();
    }

    // ================================================================== E2-03

    /**
     * E2-03: un ítem sin {@code dDescItem} o sin {@code dDescGloItem} da el mismo total que con 0. Antes: la
     * {@code NullPointerException} de {@code TotalsCalculator} ({@code JBS-INT-00}).
     */
    @Test
    public void e2_03_elDescuentoNuloValeCeroEnElTotal() throws Exception {
        DocumentoElectronico conCero = CasosDePrueba.facturaDescuentos();
        resta(conCero, 1).setdDescItem(BigDecimal.ZERO);
        resta(conCero, 0).setdDescGloItem(BigDecimal.ZERO);
        String xmlCero = generar(conCero);

        DocumentoElectronico conNulo = CasosDePrueba.facturaDescuentos();
        resta(conNulo, 1).setdDescItem(null);
        resta(conNulo, 0).setdDescGloItem(null);
        String xmlNulo = generar(conNulo);
        for (String total : List.of("dTotDesc", "dTotDescGlotem", "dDescTotal", "dPorcDescTotal", "dTotOpe", "dTotGralOpe")) {
            Assertions.assertEquals(XmlCanonico.texto(xmlCero, total), XmlCanonico.texto(xmlNulo, total), total);
        }
        // la guarda de la validación previa no cambia: «indique 0»
        Set<String> codigos = erroresDeLaValidacion(conNulo);
        Assertions.assertTrue(codigos.containsAll(Set.of("JBS-E-83", "JBS-E-85")), codigos.toString());
    }

    // ================================================================== E7-01 y E7-02

    /** Un detalle de IVA cargado a mano, que el armado no recalcula, con la base exenta de 3 decimales. */
    private static TgCamIVA ivaConBaseExentaDeTresDecimales() {
        TgCamIVA iva = new TgCamIVA();
        iva.setiAfecIVA(TiAfecIVA.GRAVADO);
        iva.setdPropIVA(bd("100"));
        iva.setdTasaIVA(bd("10"));
        iva.setdBasGravIVA(BigDecimal.ZERO);
        iva.setdLiqIVAItem(BigDecimal.ZERO);
        iva.setdBasExe(bd("0.125"));
        return iva;
    }

    /**
     * E7-01, autofactura: el detalle de IVA que el armado no recalcula (E730a: la autofactura no lo lleva) con una base
     * exenta de 3 decimales. Antes: {@code ArithmeticException} en el {@code setScale(2)} sin redondeo
     * ({@code JBS-INT-00}). La otra rama de E7-01, con ISC ({@code JBS-D-03}), no se alcanza por el armado: con ISC el
     * ítem termina antes en la NPE de I7-31 ({@code dTotOpeItem} sin rama que lo calcule); la cubre
     * {@code TotalsCalculatorTest}.
     */
    @Test
    public void e7_01_autofacturaConDetalleDeIvaDeTresDecimalesDaE730a() {
        DocumentoElectronico de = CasosDePrueba.autofactura();
        de.getgDtipDE().getgCamItemList().get(0).setgCamIVA(ivaConBaseExentaDeTresDecimales());
        fallaSinValidar(de, "E730a", "gDtipDE.gCamItem[].gCamIVA");
        laValidacionPreviaDaElMismoCodigo(de, "E730a");
    }

    /**
     * E7-02: todos los precios en 0 con descuento global: {@code dPorcDescTotal} no se puede calcular
     * ({@code JBS-F-05}). Antes: {@code ArithmeticException} por la división por cero ({@code JBS-INT-00}).
     */
    @Test
    public void e7_02_preciosEnCeroConDescuentoGlobalDaJbsF05() {
        DocumentoElectronico de = CasosDePrueba.facturaDescuentos();
        for (TgCamItem it : de.getgDtipDE().getgCamItemList()) {
            it.getgValorItem().setdPUniProSer(BigDecimal.ZERO);
            it.getgValorItem().getgValorRestaItem().setdDescItem(BigDecimal.ZERO);
            it.getgValorItem().getgValorRestaItem().setdDescGloItem(BigDecimal.TEN);
        }
        fallaSinValidar(de, "JBS-F-05", "gTotSub.dPorcDescTotal");
    }

    // ================================================================== E3-03

    /** E3-03, D018: moneda extranjera, tipo de cambio global y sin {@code dTiCam}. Antes: {@code <dTiCam>null</dTiCam>}. */
    @Test
    public void e3_03_sinTipoDeCambioGlobalDaD018() {
        DocumentoElectronico de = CasosDePrueba.facturaUsdCreditoPlazo();
        de.getgDatGralOpe().getgOpeCom().setdTiCam(null);
        fallaSinValidar(de, "D018", "gDatGralOpe.gOpeCom.dTiCam");
        laValidacionPreviaDaElMismoCodigo(de, "D018");
    }

    /** E3-03, JBS-E-32: pago sin monto. Antes: {@code <dMonTiPag>null</dMonTiPag>}. */
    @Test
    public void e3_03_pagoSinMontoDaJbsE32() {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cCedula();
        de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).setdMonTiPag(null);
        fallaSinValidar(de, "JBS-E-32", "gDtipDE.gCamCond.gPaConEIni[].dMonTiPag");
        laValidacionPreviaDaElMismoCodigo(de, "JBS-E-32");
    }

    /** E3-03, E611: pago en moneda extranjera sin tipo de cambio. Antes: {@code <dTiCamTiPag>null</dTiCamTiPag>}. */
    @Test
    public void e3_03_pagoEnDolaresSinTipoDeCambioDaE611() {
        DocumentoElectronico de = CasosDePrueba.facturaUsdCambioPorItem();
        de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).setdTiCamTiPag(null);
        fallaSinValidar(de, "E611", "gDtipDE.gCamCond.gPaConEIni[].dTiCamTiPag");
        laValidacionPreviaDaElMismoCodigo(de, "E611");
    }

    /** E3-03, JBS-E-54: cuota sin monto. Antes: {@code <dMonCuota>null</dMonCuota>}. */
    @Test
    public void e3_03_cuotaSinMontoDaJbsE54() {
        DocumentoElectronico de = CasosDePrueba.facturaCreditoCuotas();
        de.getgDtipDE().getgCamCond().getgPagCred().getgCuotasList().get(1).setdMonCuota(null);
        fallaSinValidar(de, "JBS-E-54", "gDtipDE.gCamCond.gPagCred.gCuotas[].dMonCuota");
        laValidacionPreviaDaElMismoCodigo(de, "JBS-E-54");
    }

    /** E3-03, JBS-E-72: ítem sin cantidad. Antes: {@code <dCantProSer>null</dCantProSer>} y una NPE después. */
    @Test
    public void e3_03_itemSinCantidadDaJbsE72() {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cCedula();
        de.getgDtipDE().getgCamItemList().get(0).setdCantProSer(null);
        fallaSinValidar(de, "JBS-E-72", "gDtipDE.gCamItem[].dCantProSer");
        laValidacionPreviaDaElMismoCodigo(de, "JBS-E-72");
    }

    /** E3-03, JBS-E-80: ítem sin precio unitario. Antes: {@code <dPUniProSer>null</dPUniProSer>} y una NPE después. */
    @Test
    public void e3_03_itemSinPrecioDaJbsE80() {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cCedula();
        de.getgDtipDE().getgCamItemList().get(0).getgValorItem().setdPUniProSer(null);
        fallaSinValidar(de, "JBS-E-80", "gDtipDE.gCamItem[].gValorItem.dPUniProSer");
        laValidacionPreviaDaElMismoCodigo(de, "JBS-E-80");
    }

    /** E3-03, E725: tipo de cambio por ítem y un ítem sin {@code dTiCamIt}. Antes: {@code <dTiCamIt>null</dTiCamIt>}. */
    @Test
    public void e3_03_itemSinTipoDeCambioDaE725() {
        DocumentoElectronico de = CasosDePrueba.facturaUsdCambioPorItem();
        de.getgDtipDE().getgCamItemList().get(1).getgValorItem().setdTiCamIt(null);
        fallaSinValidar(de, "E725", "gDtipDE.gCamItem[].gValorItem.dTiCamIt");
        laValidacionPreviaDaElMismoCodigo(de, "E725");
    }

    /**
     * E3-03, E717: en la remisión con relevancia de mercadería basta la cantidad o el porcentaje de quiebra; sin
     * ninguno, E717. Antes: los dos elementos con el texto {@code null}.
     */
    @Test
    public void e3_03_remisionConRelevanciaSinCantidadNiPorcentajeDaE717() throws Exception {
        DocumentoElectronico de = CasosDePrueba.notaRemision();
        TgCamItem it = de.getgDtipDE().getgCamItemList().get(0);
        it.setcRelMerc(TcRelMerc.TOLERANCIA_DE_QUIEBRA);
        it.setdCanQuiMer(null);
        it.setdPorQuiMer(null);
        fallaSinValidar(de, "E717", "gDtipDE.gCamItem[].dCanQuiMer");
        laValidacionPreviaDaElMismoCodigo(de, "E717");

        // con solo el porcentaje se escribe el porcentaje y no la cantidad; la marca del vehículo, como en la base
        // corregida de DE-23 (SoporteValidacion.CORRECCIONES), para que el rDE valide contra el XSD (A 1-10)
        de.getgDtipDE().getgTransp().getgVehTrasList().get(0).setdMarVeh("MARCA");
        it.setdPorQuiMer(bd("1.5"));
        String xml = generar(de);
        Assertions.assertEquals("1.5", XmlCanonico.texto(xml, "dPorQuiMer"));
        Assertions.assertNull(XmlCanonico.texto(xml, "dCanQuiMer"), "sin la cantidad no se escribe dCanQuiMer");
        XsdLocal.validarRde(xml);
        // y con solo la cantidad, la cantidad
        it.setdPorQuiMer(null);
        it.setdCanQuiMer(bd("2"));
        xml = generar(de);
        Assertions.assertEquals("2", XmlCanonico.texto(xml, "dCanQuiMer"));
        Assertions.assertNull(XmlCanonico.texto(xml, "dPorQuiMer"), "sin el porcentaje no se escribe dPorQuiMer");
        // es la forma de la base corregida de DE-23 en la foto de mutaciones, que antes salía con <dPorQuiMer>null</dPorQuiMer>
        XsdLocal.validarRde(xml);
    }

    /** E3-03, JBS-E-131: póliza sin vigencia. Antes: {@code <dVigencia>null</dVigencia>}. */
    @Test
    public void e3_03_polizaSinVigenciaDaJbsE131() {
        DocumentoElectronico de = CasosFase12.seguros();
        de.getgDtipDE().getgCamEsp().getgGrupSeg().getgGrupPolSegList().get(0).setdVigencia(null);
        fallaSinValidar(de, "JBS-E-131", "gDtipDE.gCamEsp.gGrupSeg.gGrupPolSeg[].dVigencia");
        laValidacionPreviaDaElMismoCodigo(de, "JBS-E-131");
    }

    /** E3-03, H016: constancia de microproductor sin número. Antes: {@code <dNumCons>null</dNumCons>}. */
    @Test
    public void e3_03_constanciaDeMicroproductorSinNumeroDaH016() {
        DocumentoElectronico de = CasosDePrueba.autofactura();
        TgCamDEAsoc asoc = de.getgCamDEAsocList().get(0);
        asoc.setiTipCons(TdTipCons.CONSTANCIA_MICROPRODUCTORES);
        asoc.setdNumCons(null);
        asoc.setdNumControl("12345678");
        fallaSinValidar(de, "H016", "gCamDEAsoc[].dNumCons");
        laValidacionPreviaDaElMismoCodigo(de, "H016");
    }

    /**
     * E3-03, JBS-EVENTO-19: notificación de recepción sin el total en guaraníes. Antes:
     * {@code <dTotalGs>null</dTotalGs>}. El mensaje se arma por dentro de la fachada; la traducción es la de
     * {@code Operations.translate}, la misma que aplica la fachada.
     */
    @Test
    public void e3_03_notificacionSinTotalDaJbsEvento19() {
        EventosDE ev = CasosFase12.notificacionRecepcion();
        ev.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeNotRec().setdTotalGs(null);
        RuntimeException e = Assertions.assertThrows(RuntimeException.class, () -> MensajesSifen.mensajeEvento(ev, SIN_VALIDACION));
        SifenException t = Operations.translate(e, Operation.SEND_EVENTS);
        Assertions.assertEquals("JBS-EVENTO-19", t.getCode(), t.getUserMessage());
        Assertions.assertTrue(t.getUserMessage().startsWith("rEve.gGroupTiEvt.rGeVeNotRec.dTotalGs: "), t.getUserMessage());
    }

    // ================================================================== E3-02

    /** E3-02, E640: crédito sin {@code gPagCred}. Antes: NPE al preguntar por {@code dMonEnt} ({@code JBS-INT-00}). */
    @Test
    public void e3_02_creditoSinCondicionesDaE640() {
        DocumentoElectronico de = CasosDePrueba.facturaUsdCreditoPlazo();
        de.getgDtipDE().getgCamCond().setgPagCred(null);
        fallaSinValidar(de, "E640", "gDtipDE.gCamCond.gPagCred");
        laValidacionPreviaDaElMismoCodigo(de, "E640");
    }

    /** E3-02, E605: contado sin la lista de pagos. Antes: NPE de {@code Objects.requireNonNull} ({@code JBS-INT-00}). */
    @Test
    public void e3_02_contadoSinPagosDaE605() {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cCedula();
        de.getgDtipDE().getgCamCond().setgPaConEIniList(null);
        fallaSinValidar(de, "E605", "gDtipDE.gCamCond.gPaConEIni[]");
        laValidacionPreviaDaElMismoCodigo(de, "E605");
    }

    /** E3-02, E605a: crédito con entrega inicial y sin la lista de pagos. Antes: NPE de {@code Objects.requireNonNull}. */
    @Test
    public void e3_02_creditoConEntregaSinPagosDaE605a() {
        DocumentoElectronico de = CasosDePrueba.facturaUsdCreditoPlazo();
        de.getgDtipDE().getgCamCond().getgPagCred().setdMonEnt(bd("100"));
        fallaSinValidar(de, "E605a", "gDtipDE.gCamCond.gPaConEIni[]");
        laValidacionPreviaDaElMismoCodigo(de, "E605a");
    }

    /** E3-02, E605b: crédito sin entrega inicial y con la lista de pagos. Antes: se escribía {@code gPaConEIni} (1552). */
    @Test
    public void e3_02_creditoSinEntregaConPagosDaE605b() {
        DocumentoElectronico de = CasosDePrueba.facturaUsdCreditoPlazo();
        TgPaConEIni pago = new TgPaConEIni();
        pago.setiTiPago(TiTiPago.EFECTIVO);
        pago.setdMonTiPag(bd("100"));
        pago.setcMoneTiPag(CMondT.USD);
        pago.setdTiCamTiPag(bd("7300.25"));
        List<TgPaConEIni> pagos = new ArrayList<>();
        pagos.add(pago);
        de.getgDtipDE().getgCamCond().setgPaConEIniList(pagos);
        fallaSinValidar(de, "E605b", "gDtipDE.gCamCond.gPaConEIni[]");
        laValidacionPreviaDaElMismoCodigo(de, "E605b");
    }

    // ================================================================== E3-04

    /** Un DE armado sin validar con un primitivo en 0 (sin cargar): el código de la regla y la ruta; y el mismo código validando. */
    private static void primitivoEnCero(DocumentoElectronico de, String codigo, String ruta) {
        fallaSinValidar(de, codigo, ruta);
        laValidacionPreviaDaElMismoCodigo(de, codigo);
    }

    /**
     * E3-04: un primitivo sin cargar vale 0 y el armado lo escribía; en esos campos el XSD vigente no admite el 0, y la
     * validación previa ya lo tomaba como «no informado». Desde §7.8 el armado da el código de la regla de presencia. Los
     * dígitos verificadores (0 es válido) no cambian. Antes: el XML salía con {@code <campo>0</campo>}.
     */
    @Test
    public void e3_04_unPrimitivoSinCargarDaLaReglaDePresencia() {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cCedula();
        de.getgDatGralOpe().getgEmis().setcCiuEmi(0);
        primitivoEnCero(de, "JBS-D-23", "gDatGralOpe.gEmis.cCiuEmi");

        de = CasosDePrueba.facturaPygB2cCedula();
        de.getgTimb().setdNumTim(0);
        primitivoEnCero(de, "JBS-C-04", "gTimb.dNumTim");

        de = CasosDePrueba.facturaCreditoCuotas();
        de.getgDtipDE().getgCamCond().getgPagCred().setdCuotas((short) 0);
        primitivoEnCero(de, "E644", "gDtipDE.gCamCond.gPagCred.dCuotas");

        de = CasosDePrueba.facturaB2g();
        de.getgDtipDE().getgCamFE().getgCompPub().setdEntCont(0);
        primitivoEnCero(de, "JBS-E-06", "gDtipDE.gCamFE.gCompPub.dEntCont");

        de = CasosDePrueba.facturaB2g();
        de.getgDtipDE().getgCamFE().getgCompPub().setdAnoCont((short) 0);
        primitivoEnCero(de, "JBS-E-07", "gDtipDE.gCamFE.gCompPub.dAnoCont");

        de = CasosDePrueba.autofactura();
        de.getgDtipDE().getgCamAE().setcCiuVen(0);
        primitivoEnCero(de, "JBS-E-20", "gDtipDE.gCamAE.cCiuVen");

        de = CasosDePrueba.autofactura();
        de.getgDtipDE().getgCamAE().setcCiuProv(0);
        primitivoEnCero(de, "JBS-E-24", "gDtipDE.gCamAE.cCiuProv");

        de = CasosDePrueba.notaRemision();
        de.getgDtipDE().getgTransp().getgCamSal().setcCiuSal(0);
        primitivoEnCero(de, "JBS-E-159", "gDtipDE.gTransp.gCamSal.cCiuSal");

        de = CasosDePrueba.notaRemision();
        de.getgDtipDE().getgTransp().getgCamEntList().get(0).setcCiuEnt(0);
        primitivoEnCero(de, "JBS-E-169", "gDtipDE.gTransp.gCamEnt[].cCiuEnt");

        de = CasosDePrueba.notaRemision();
        de.getgDtipDE().getgTransp().getgVehTrasList().get(0).setdTipIdenVeh((short) 0);
        primitivoEnCero(de, "JBS-E-175", "gDtipDE.gTransp.gVehTras[].dTipIdenVeh");
    }

    /** El evento armado sin validar, traducido como lo hace la fachada. */
    private static SifenException fallaEventoSinValidar(EventosDE ev, String codigo, String ruta) {
        RuntimeException e = Assertions.assertThrows(RuntimeException.class, () -> MensajesSifen.mensajeEvento(ev, SIN_VALIDACION));
        SifenException t = Operations.translate(e, Operation.SEND_EVENTS);
        Assertions.assertEquals(codigo, t.getCode(), t.getUserMessage());
        Assertions.assertTrue(t.getUserMessage().startsWith(ruta + ": "), t.getUserMessage());
        Assertions.assertEquals(ErrorCategory.DE_CONTENT, t.getCategory(), t.getCode());
        return t;
    }

    /** E3-04 en los eventos: el timbrado de la inutilización y los datos de la nominación sin cargar. */
    @Test
    public void e3_04_unPrimitivoSinCargarEnUnEventoDaLaReglaDePresencia() {
        EventosDE inu = CasosDePrueba.eventoInutilizacion();
        inu.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeInu().setdNumTim(0);
        fallaEventoSinValidar(inu, "JBS-EVENTO-05", "rEve.gGroupTiEvt.rGeVeInu.dNumTim");

        EventosDE nom = CasosDePrueba.eventoNominacionConDireccion((short) 1);
        nom.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeNom().setiNatRec((short) 0);
        fallaEventoSinValidar(nom, "JBS-EVENTO-31", "rEve.gGroupTiEvt.rGeVeNom.iNatRec");

        nom = CasosDePrueba.eventoNominacionConDireccion((short) 1);
        nom.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeNom().setiTiOpe((short) 0);
        fallaEventoSinValidar(nom, "JBS-EVENTO-32", "rEve.gGroupTiEvt.rGeVeNom.iTiOpe");

        nom = CasosDePrueba.eventoNominacionConDireccion((short) 1);
        nom.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeNom().setiTipIDRec((short) 0);
        fallaEventoSinValidar(nom, "GENFE010", "rEve.gGroupTiEvt.rGeVeNom.iTipIDRec");
    }

    // ================================================================== I7-08

    /**
     * I7-08: la NT 003 borró «obligatorio si se informa D213» de {@code cDepRec} (D219) y de {@code cCiuRec} (D223), y el
     * XSD vigente los tiene con {@code minOccurs="0"}. Un receptor con dirección y sin departamento ni ciudad pasa la
     * validación previa y el XML sale sin esos elementos (sin {@code <cCiuRec>0</cCiuRec>}). Antes: {@code JBS-D-49} y
     * {@code JBS-D-53} lo frenaban y, sin validar, el armado daba NPE con el departamento nulo. Con
     * {@code -Djbs.sifen.xsd.dir} el {@code rDE} se valida contra el XSD vigente.
     */
    @Test
    public void i7_08_receptorConDireccionSinDepartamentoNiCiudad() throws Exception {
        DocumentoElectronico de = CasosDePrueba.facturaDescuentos();
        TgDatRec r = de.getgDatGralOpe().getgDatRec();
        Assertions.assertNotNull(r.getdDirRec(), "el caso trae la dirección");
        r.setcDepRec(null);
        r.setcCiuRec(0);
        r.setdDesCiuRec(null);
        // D105: en el ambiente de pruebas el nombre del emisor es el texto fijo del MT
        de.getgDatGralOpe().getgEmis().setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");
        Set<String> codigos = erroresDeLaValidacion(de);
        Assertions.assertEquals(Set.of(), codigos, "la validación previa no frena");
        String xml = de.generarXml(FixturesSifen.contexto(CON_VALIDACION), CON_VALIDACION);
        for (String e : List.of("cDepRec", "dDesDepRec", "cCiuRec", "dDesCiuRec")) {
            Assertions.assertNull(XmlCanonico.texto(xml, e), e + " no se escribe");
        }
        Assertions.assertEquals(r.getdDirRec(), XmlCanonico.texto(xml, "dDirRec"));
        Assertions.assertNull(XmlCanonico.texto(generar(de), "cDepRec"), "sin validar tampoco se escribe");
        XsdLocal.validarRde(xml);
        // la ciudad con más de 5 dígitos sigue frenando (el control de formato de JBS-D-53)
        r.setcCiuRec(123456);
        r.setdDesCiuRec("CIUDAD FICTICIA");
        Assertions.assertTrue(erroresDeLaValidacion(de).contains("JBS-D-53"));
    }

    // ================================================================== E3-06 e I7-73

    /**
     * E3-06 e I7-73: los setters que rellenan con ceros dejan {@code null} con {@code null}. Antes: {@code "null"},
     * {@code "000null"} o {@code "0000null"}.
     */
    @Test
    public void e3_06_i7_73_losSettersQueRellenanDejanElNulo() {
        TgTimb t = new TgTimb();
        t.setdEst(null);
        t.setdPunExp(null);
        t.setdNumDoc(null);
        Assertions.assertNull(t.getdEst());
        Assertions.assertNull(t.getdPunExp());
        Assertions.assertNull(t.getdNumDoc());
        TrGeVeInu u = new TrGeVeInu();
        u.setdEst(null);
        u.setdPunExp(null);
        u.setdNumIn(null);
        u.setdNumFin(null);
        Assertions.assertNull(u.getdEst());
        Assertions.assertNull(u.getdPunExp());
        Assertions.assertNull(u.getdNumIn());
        Assertions.assertNull(u.getdNumFin());
        TgDatRec r = new TgDatRec();
        r.setdCodCliente(null);
        Assertions.assertNull(r.getdCodCliente());
        TgCamDEAsoc a = new TgCamDEAsoc();
        a.setdEstDocAso(null);
        a.setdPExpDocAso(null);
        a.setdNumDocAso(null);
        Assertions.assertNull(a.getdEstDocAso());
        Assertions.assertNull(a.getdPExpDocAso());
        Assertions.assertNull(a.getdNumDocAso());
        TgPagCheq c = new TgPagCheq();
        c.setdNumCheq(null);
        Assertions.assertNull(c.getdNumCheq());
        // el relleno de un valor no cambia
        t.setdEst("1");
        c.setdNumCheq("123");
        Assertions.assertEquals("001", t.getdEst());
        Assertions.assertEquals("00000123", c.getdNumCheq());
    }

    /**
     * E3-06: sin el establecimiento la validación previa informa que falta ({@code JBS-C-06}), no un formato inválido
     * ({@code JBS-C-07}). Sin validar, el CDC no se puede calcular ({@code JBS-ENT-07}).
     */
    @Test
    public void e3_06_sinEstablecimientoLaValidacionDiceQueFalta() {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cCedula();
        de.getgTimb().setdEst(null);
        Set<String> codigos = erroresDeLaValidacion(de);
        Assertions.assertTrue(codigos.contains("JBS-C-06"), codigos.toString());
        Assertions.assertFalse(codigos.contains("JBS-C-07"), codigos.toString());
        SifenException e = Assertions.assertThrows(SifenException.class, () -> generar(de));
        Assertions.assertEquals("JBS-ENT-07", e.getCode(), e.getUserMessage());
    }
}
