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

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEsp;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgOblAfe;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TcOblAfe;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.EventValidator;
import org.javabeanstack.sifen.core.validation.SifenValidationException;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.internal.request.MensajesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Todo importe {@code BigDecimal} del modelo con un exponente enorme (plan JBSSIF, E7-11, ciclo 2: E7-12 a E7-16 e I7-275):
 * con {@code 1E+100000000}, {@code 1E-100000000}, {@code 0E+100000000} y {@code 0E-100000000}, la validación previa
 * ({@code DEValidator}, la de {@code validateDE}) y la firma ({@code generateSignedXml}, que valida y después arma)
 * terminan, sin {@code Error}, y el valor no llega al XML.
 *
 * <p>Los casos son <b>todos los setters {@code BigDecimal} del modelo de entrada</b> (los de {@code core.fields.request.de}
 * y {@code core.fields.request.event}): {@link #cubreTodosLosSettersDelModelo()} los cuenta por reflexión, así que un campo
 * nuevo sin caso hace fallar la prueba. Cada uno se carga en un DE (o evento) de la batería que, sin el cambio, valida sin
 * errores y se firma; así un error de la validación es del valor cargado. Si la validación no da errores (un campo que no
 * se escribe ni entra en un cálculo, como el {@code dTiCam} deprecado de {@code TgOblAfe}), la firma tiene que terminar y
 * el XML no puede traer el número.</p>
 *
 * <p>Los tiempos se cortan en otro hilo ({@code SEPARATE_THREAD}): {@code BigInteger} no atiende interrupciones.</p>
 */
public class ImportesFueraDeTopeEnTodoElModeloTest {

    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();
    private static final String[] VALORES = {"1E+100000000", "1E-100000000", "0E+100000000", "0E-100000000"};
    /** Un XML más largo que esto trae el número materializado (el más grande de la batería no llega a 100 KB). */
    private static final int XML_MAXIMO = 1_000_000;

    private static TgCamItem item(DocumentoElectronico de, int i) {
        return de.getgDtipDE().getgCamItemList().get(i);
    }

    private static TgPaConEIni pago(DocumentoElectronico de) {
        return de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0);
    }

    private static TgCamEsp esp(DocumentoElectronico de) {
        return de.getgDtipDE().getgCamEsp();
    }

    private static DocumentoElectronico conLeyenda(DocumentoElectronico de) {
        de.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        return de;
    }

    private static DocumentoElectronico pyg() {
        return conLeyenda(CasosDePrueba.facturaPygB2cSinRedondeo());
    }

    /** DE-6 en guaraníes pagado en dólares: la suma de pagos de JBS-E-30 convierte con {@code dTiCamTiPag} (I7-275). */
    private static DocumentoElectronico pygPagadaEnDolares() {
        DocumentoElectronico de = pyg();
        pago(de).setcMoneTiPag(CMondT.USD);
        pago(de).setdMonTiPag(new BigDecimal("6.55"));
        pago(de).setdTiCamTiPag(new BigDecimal("7300"));
        return de;
    }

    /**
     * DE-8 (cambio por ítem) pagado en guaraníes y con un {@code dTiCam} global sobrante (D018a solo avisa): la tolerancia de
     * JBS-E-30 usaba ese {@code dTiCam} (E7-13).
     */
    private static DocumentoElectronico porItemPagadaEnGuaranies() {
        DocumentoElectronico de = conLeyenda(CasosDePrueba.facturaUsdCambioPorItem());
        pago(de).setcMoneTiPag(CMondT.PYG);
        pago(de).setdTiCamTiPag(null);
        pago(de).setdMonTiPag(new BigDecimal("2782476"));
        return de;
    }

    /** DE-5 de la batería con una obligación afectada (su {@code dTiCam} es un resto deprecado del fork, sin efecto). */
    private static DocumentoElectronico conObligacion() {
        DocumentoElectronico de = null;
        for (CasosDePrueba.Caso c : CasosDePrueba.documentos()) {
            if ("DE-05".equals(c.getId())) {
                de = conLeyenda(c.construir());
            }
        }
        List<TgOblAfe> l = new ArrayList<>();
        l.add(new TgOblAfe(TcOblAfe.IRE_SIMPLE));
        de.getgDatGralOpe().getgOpeCom().setgOblAfeList(l);
        return de;
    }

    private static Arguments de(String caso, Supplier<DocumentoElectronico> fabrica, BiConsumer<DocumentoElectronico, BigDecimal> carga) {
        return Arguments.of(caso, fabrica, carga);
    }

    /**
     * Un caso por setter (y uno más por cada camino distinto que el ciclo 2 encontró), con el DE que lo escribe o lo usa.
     * {@code TgOblAfe.setdTiCam} está deprecado (resto del fork, sin efecto en el XML), pero es un setter del modelo.
     */
    @SuppressWarnings("deprecation")
    static Stream<Arguments> documentos() {
        return Stream.of(
                de("TgCamIVA.dPropIVA (gravado parcial)", () -> conLeyenda(CasosDePrueba.facturaGravadoParcialPyg()),
                        (d, v) -> item(d, 0).getgCamIVA().setdPropIVA(v)),
                de("TgCamIVA.dPropIVA (exento)", () -> conLeyenda(CasosDePrueba.facturaIvaMixto()),
                        (d, v) -> item(d, 2).getgCamIVA().setdPropIVA(v)),
                de("TgCamIVA.dTasaIVA", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> item(d, 0).getgCamIVA().setdTasaIVA(v)),
                de("TgCamIVA.dTasaIVA (exento)", () -> conLeyenda(CasosDePrueba.facturaIvaMixto()),
                        (d, v) -> item(d, 2).getgCamIVA().setdTasaIVA(v)),
                de("TgCamIVA.dBasGravIVA", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> item(d, 0).getgCamIVA().setdBasGravIVA(v)),
                de("TgCamIVA.dLiqIVAItem", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> item(d, 0).getgCamIVA().setdLiqIVAItem(v)),
                de("TgCamIVA.dBasExe", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> item(d, 0).getgCamIVA().setdBasExe(v)),
                de("TgCuotas.dMonCuota", () -> conLeyenda(CasosDePrueba.facturaCreditoCuotas()),
                        (d, v) -> d.getgDtipDE().getgCamCond().getgPagCred().getgCuotasList().get(0).setdMonCuota(v)),
                de("TgOpeCom.dTiCam (global)", () -> conLeyenda(CasosDePrueba.facturaUsdCreditoPlazo()),
                        (d, v) -> d.getgDatGralOpe().getgOpeCom().setdTiCam(v)),
                de("TgOpeCom.dTiCam (sobrante, cambio por ítem)", ImportesFueraDeTopeEnTodoElModeloTest::porItemPagadaEnGuaranies,
                        (d, v) -> d.getgDatGralOpe().getgOpeCom().setdTiCam(v)),
                de("TgGrupPolSeg.dVigencia", () -> conLeyenda(CasosFase12.seguros()),
                        (d, v) -> esp(d).getgGrupSeg().getgGrupPolSegList().get(0).setdVigencia(v)),
                de("TgTotSub.dComi", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> d.getgTotSub().setdComi(v)),
                de("TgPaConEIni.dMonTiPag", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> pago(d).setdMonTiPag(v)),
                de("TgPaConEIni.dTiCamTiPag (pago en otra moneda)", ImportesFueraDeTopeEnTodoElModeloTest::pygPagadaEnDolares,
                        (d, v) -> pago(d).setdTiCamTiPag(v)),
                de("TgValorRestaItem.dDescItem", ImportesFueraDeTopeEnTodoElModeloTest::pyg,
                        (d, v) -> item(d, 0).getgValorItem().getgValorRestaItem().setdDescItem(v)),
                de("TgValorRestaItem.dDescGloItem", ImportesFueraDeTopeEnTodoElModeloTest::pyg,
                        (d, v) -> item(d, 0).getgValorItem().getgValorRestaItem().setdDescGloItem(v)),
                de("TgValorRestaItem.dAntPreUniIt", ImportesFueraDeTopeEnTodoElModeloTest::pyg,
                        (d, v) -> item(d, 0).getgValorItem().getgValorRestaItem().setdAntPreUniIt(v)),
                de("TgValorRestaItem.dAntGloPreUniIt", ImportesFueraDeTopeEnTodoElModeloTest::pyg,
                        (d, v) -> item(d, 0).getgValorItem().getgValorRestaItem().setdAntGloPreUniIt(v)),
                de("TgVehNuevo.dPNet", () -> conLeyenda(CasosFase12.vehiculoNuevo()), (d, v) -> item(d, 0).getgVehNuevo().setdPNet(v)),
                de("TgVehNuevo.dPBruto", () -> conLeyenda(CasosFase12.vehiculoNuevo()), (d, v) -> item(d, 0).getgVehNuevo().setdPBruto(v)),
                de("TgVehNuevo.dCapTracc", () -> conLeyenda(CasosFase12.vehiculoNuevo()), (d, v) -> item(d, 0).getgVehNuevo().setdCapTracc(v)),
                de("TgGrupAdi.dSalAnt", () -> conLeyenda(CasosFase12.cicloContrato()), (d, v) -> esp(d).getgGrupAdi().setdSalAnt(v)),
                de("TgGrupSup.dEfectivo", () -> conLeyenda(CasosFase12.supermercado()), (d, v) -> esp(d).getgGrupSup().setdEfectivo(v)),
                de("TgGrupSup.dVuelto", () -> conLeyenda(CasosFase12.supermercado()), (d, v) -> esp(d).getgGrupSup().setdVuelto(v)),
                de("TgGrupSup.dDonac", () -> conLeyenda(CasosFase12.supermercado()), (d, v) -> esp(d).getgGrupSup().setdDonac(v)),
                de("TgOblAfe.dTiCam (deprecado)", ImportesFueraDeTopeEnTodoElModeloTest::conObligacion,
                        (d, v) -> d.getgDatGralOpe().getgOpeCom().getgOblAfeList().get(0).setdTiCam(v)),
                de("TgGrupEner.dLecAnt", () -> conLeyenda(CasosFase12.energia()), (d, v) -> esp(d).getgGrupEner().setdLecAnt(v)),
                de("TgGrupEner.dLecAct", () -> conLeyenda(CasosFase12.energia()), (d, v) -> esp(d).getgGrupEner().setdLecAct(v)),
                de("TgGrupEner.dConKwh", () -> conLeyenda(CasosFase12.energia()), (d, v) -> esp(d).getgGrupEner().setdConKwh(v)),
                de("TgCamItem.dCantProSer", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> item(d, 0).setdCantProSer(v)),
                de("TgCamItem.dCanQuiMer", () -> conLeyenda(CasosFase12.nrEntreLocales()), (d, v) -> item(d, 0).setdCanQuiMer(v)),
                de("TgCamItem.dPorQuiMer", () -> conLeyenda(CasosFase12.nrEntreLocales()), (d, v) -> item(d, 0).setdPorQuiMer(v)),
                de("TgValorItem.dPUniProSer", ImportesFueraDeTopeEnTodoElModeloTest::pyg, (d, v) -> item(d, 0).getgValorItem().setdPUniProSer(v)),
                de("TgValorItem.dTiCamIt", () -> conLeyenda(CasosDePrueba.facturaUsdCambioPorItem()),
                        (d, v) -> item(d, 0).getgValorItem().setdTiCamIt(v)),
                de("TgPagCred.dMonEnt", () -> conLeyenda(CasosDePrueba.facturaUsdCreditoPlazo()),
                        (d, v) -> d.getgDtipDE().getgCamCond().getgPagCred().setdMonEnt(v)));
    }

    private static List<String> errores(ValidationResult r) {
        List<String> l = new ArrayList<>();
        for (ValidationError e : r.getErrors()) {
            if (e.isError()) {
                l.add(e.getCode());
            }
        }
        return l;
    }

    /**
     * Con cada valor, la validación previa y la firma terminan sin {@code Error}. Si la validación da errores, la firma
     * los da también (valida antes de armar); si no da ninguno, la firma arma un XML sin el número.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("documentos")
    @Timeout(value = 60, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    public void laValidacionYLaFirmaTerminan(String caso, Supplier<DocumentoElectronico> fabrica,
            BiConsumer<DocumentoElectronico, BigDecimal> carga) throws Exception {
        DocumentoElectronico base = fabrica.get();
        Assertions.assertEquals(List.of(), errores(DEValidator.standard().validate(base, FixturesSifen.contexto(CON_VALIDACION))),
                caso + ": premisa, el DE sin el cambio valida sin errores");
        for (String v : VALORES) {
            DocumentoElectronico de = fabrica.get();
            long inicio = System.nanoTime();
            carga.accept(de, new BigDecimal(v));
            List<String> codigos = errores(DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION)));
            String xml = null;
            try {
                xml = de.generateSignedXml(CON_VALIDACION);
                Assertions.assertTrue(codigos.isEmpty(), caso + " = " + v + ": la validación dio " + codigos + " y la firma armó el XML");
            } catch (SifenValidationException e) {
                Assertions.assertFalse(codigos.isEmpty(), caso + " = " + v + ": la firma frena y validateDE no da errores");
            }
            if (xml != null) {
                Assertions.assertTrue(xml.length() < XML_MAXIMO, caso + " = " + v + ": el XML trae el número (" + xml.length() + ")");
            }
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            // una línea por caso y valor, para la evidencia (solo códigos y largos: sin datos del documento)
            System.out.println("SONDA\t" + caso + "\t" + v + "\t" + ms + " ms\t"
                    + (xml == null ? "validación: " + codigos : "firmado sin errores, XML de " + xml.length() + " caracteres"));
            Assertions.assertTrue(ms < 10_000, caso + " = " + v + ": " + ms + " ms");
        }
    }

    /**
     * El evento de notificación de recepción con {@code dTotalGs} enorme: la validación termina y lo rechaza
     * ({@code JBS-EVENTO-19}). El armado de un evento no valida (lo hace la fachada antes, {@code EventPipeline}), así que
     * se arma solo si la validación no da errores.
     */
    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    public void elEventoConUnTotalEnormeTermina() throws Exception {
        for (String v : VALORES) {
            EventosDE ev = CasosFase12.notificacionRecepcion();
            ev.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeNotRec().setdTotalGs(new BigDecimal(v));
            List<String> codigos = errores(EventValidator.standard().validate(ev, FixturesSifen.contexto(CON_VALIDACION)));
            System.out.println("SONDA\tTrGeVeNotRec.dTotalGs\t" + v + "\tvalidación del evento: " + codigos);
            if (codigos.isEmpty()) {
                String xml = MensajesSifen.mensajeEvento(ev, CON_VALIDACION);
                Assertions.assertTrue(xml.length() < XML_MAXIMO, "dTotalGs = " + v + ": el XML trae el número");
            } else {
                Assertions.assertTrue(codigos.contains("JBS-EVENTO-19"), "dTotalGs = " + v + ": " + codigos);
            }
        }
    }

    /**
     * Los enteros {@code BigInteger} del modelo con un valor enorme y barato de construir ({@code 2^400000000}, 400 millones
     * de bits): su {@code toString()} no terminaba en la regla de cifras ({@code ValueChecks.maxDigits}, {@code JBS-H-10})
     * ni al mostrar el valor (ciclo 2 de E7-11). La validación termina y lo rechaza con el error de formato del campo.
     */
    static Stream<Arguments> enteros() {
        return Stream.of(
                Arguments.of("TgCamCarg.dTotPesMerc", "JBS-G-07", (BiConsumer<DocumentoElectronico, BigInteger>) (d, v) -> d.getgCamGen().getgCamCarg().setdTotPesMerc(v)),
                Arguments.of("TgCamCarg.dTotVolMerc", "JBS-G-05", (BiConsumer<DocumentoElectronico, BigInteger>) (d, v) -> d.getgCamGen().getgCamCarg().setdTotVolMerc(v)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("enteros")
    @Timeout(value = 30, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    public void unEnteroEnormeTermina(String caso, String codigo, BiConsumer<DocumentoElectronico, BigInteger> carga) throws Exception {
        Assertions.assertEquals(List.of(), errores(DEValidator.standard().validate(conLeyenda(CasosFase12.exportacionBienes()),
                FixturesSifen.contexto(CON_VALIDACION))), caso + ": premisa");
        DocumentoElectronico de = conLeyenda(CasosFase12.exportacionBienes());
        carga.accept(de, BigInteger.ONE.shiftLeft(400_000_000));
        List<String> codigos = errores(DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION)));
        System.out.println("SONDA\t" + caso + "\t2^400000000\tvalidación: " + codigos);
        Assertions.assertTrue(codigos.contains(codigo), caso + ": " + codigos);
        Assertions.assertThrows(SifenValidationException.class, () -> de.generateSignedXml(CON_VALIDACION));
    }

    /** {@code dNumCons} (constancia de microproductor de la autofactura) con {@code 2^400000000}: {@code JBS-H-10}. */
    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    public void unNumeroDeConstanciaEnormeTermina() throws Exception {
        DocumentoElectronico de = conLeyenda(CasosDePrueba.autofactura());
        de.getgCamDEAsocList().get(0).setiTipCons(org.javabeanstack.sifen.core.types.TdTipCons.CONSTANCIA_MICROPRODUCTORES);
        de.getgCamDEAsocList().get(0).setdNumControl("12345678");
        de.getgCamDEAsocList().get(0).setdNumCons(BigInteger.valueOf(12345678901L));
        Assertions.assertFalse(errores(DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION))).contains("JBS-H-10"),
                "premisa: 11 cifras cumplen");
        de.getgCamDEAsocList().get(0).setdNumCons(BigInteger.ONE.shiftLeft(400_000_000));
        List<String> codigos = errores(DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION)));
        System.out.println("SONDA\tTgCamDEAsoc.dNumCons\t2^400000000\tvalidación: " + codigos);
        Assertions.assertTrue(codigos.contains("JBS-H-10"), codigos.toString());
    }

    /** Los casos cubren todos los setters {@code BigDecimal} y {@code BigInteger} públicos del modelo de entrada (DE y eventos). */
    @Test
    public void cubreTodosLosSettersDelModelo() throws Exception {
        Set<String> cubiertos = new TreeSet<>();
        documentos().forEach(a -> cubiertos.add(((String) a.get()[0]).replaceAll(" \\(.*\\)$", "")));
        cubiertos.add("TrGeVeNotRec.dTotalGs");
        enteros().forEach(a -> cubiertos.add((String) a.get()[0]));
        cubiertos.add("TgCamDEAsoc.dNumCons");
        Set<String> enElModelo = new TreeSet<>();
        for (Class<?> ancla : new Class<?>[]{TgCamItem.class, org.javabeanstack.sifen.core.fields.request.event.TrGeVeNotRec.class}) {
            java.io.File carpeta = new java.io.File(ancla.getResource(ancla.getSimpleName() + ".class").toURI()).getParentFile();
            for (java.io.File f : carpeta.listFiles()) {
                String n = f.getName();
                if (!n.endsWith(".class") || n.contains("$") || n.equals("package-info.class")) {
                    continue;
                }
                Class<?> c = Class.forName(ancla.getPackageName() + "." + n.substring(0, n.length() - 6));
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getName().startsWith("set") && Modifier.isPublic(m.getModifiers())
                            && m.getParameterCount() == 1 && (m.getParameterTypes()[0] == BigDecimal.class
                            || m.getParameterTypes()[0] == BigInteger.class)) {
                        enElModelo.add(c.getSimpleName() + "." + m.getName().substring(3));
                    }
                }
            }
        }
        Assertions.assertEquals(enElModelo, cubiertos);
    }
}
