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
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.SifenValidationException;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.core.validation.support.ValueChecks;
import org.javabeanstack.sifen.internal.calc.Scales;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Importes con un exponente enorme (plan JBSSIF, E7-11; aviso de {@code JBSENT}, I3-01 de ese plan): con
 * {@code 1E+100000000} en {@code setdPUniProSer} la validación previa no terminaba, y bloqueaba el hilo de quien valida o
 * firma ({@code sign} valida por el mismo {@code DEPipeline.validate}).
 *
 * <p>Había dos causas, y la segunda es la que colgaba: {@code ValueChecks.decimal} contaba las cifras enteras con
 * {@code setScale(0)} y {@code toPlainString()}, y la validación calcula totales ({@code DEData.itemTotal},
 * {@code operationTotal}, {@code totalInGuaranies}, la suma de pagos de {@code JBS-E-30} y la de cuotas de
 * {@code JBS-E-51}) con sumas y restas que alinean escalas con {@code 10^100000000}. Desde E7-11 las cifras salen de
 * {@code precision() - scale()} y un importe con escala o cifras enteras por encima de {@code Scales.MAX_CALC_DIGITS} no
 * entra en un cálculo: el total «no se puede juzgar», como cuando falta un dato, y el formato lo informa su regla, que
 * también lo rechaza (el cero {@code 0E+100000000}, que cumplía el formato, colgaba el armado).</p>
 *
 * <p>Los tiempos se cortan en otro hilo ({@code SEPARATE_THREAD}): {@code BigInteger} no atiende interrupciones, y con
 * el modo por omisión la prueba de antes de E7-11 colgaría la suite.</p>
 */
public class ImportesConExponenteEnormeTest {

    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();
    private static final String ENORME = "1E+100000000";

    /** La implementación de antes de E7-11, como oráculo: el resultado nuevo tiene que ser el mismo. */
    private static boolean decimalAntes(BigDecimal valor, int enteros, int decimales) {
        if (valor == null) {
            return true;
        }
        int escala = Math.max(valor.scale(), 0);
        int cifrasEnteras = valor.abs().setScale(0, RoundingMode.DOWN).toPlainString().length();
        return escala <= decimales && cifrasEnteras <= enteros;
    }

    /**
     * {@code ValueChecks.decimal} da lo mismo que antes en los bordes: el cero (también con escala negativa o
     * positiva), los valores menores que 1, la escala negativa, el largo exacto y uno más, y los negativos.
     */
    @Test
    public void decimalDaLoMismoQueAntesEnLosBordes() {
        String[] valores = {"0", "0E+5", "0.000", "0.00000000", "0.5", "-0.5", "0.99999999", "0.00000001", "1E-8",
            "1", "9", "10", "1E+3", "1000", "999.99", "-1E+3", "1E+14", "1E+15", "1E+16", "999999999999999",
            "999999999999999.99999999", "1000000000000000", "123.456789012", "-123.45678901", "1E+1", "2.5E+2",
            "1.23E-4", "47789", "7300.25", "99999999999999.5"};
        int[][] formatos = {{15, 8}, {10, 8}, {11, 4}, {4, 4}, {1, 0}, {3, 2}, {15, 0}};
        for (String v : valores) {
            BigDecimal n = new BigDecimal(v);
            for (int[] f : formatos) {
                Assertions.assertEquals(decimalAntes(n, f[0], f[1]), ValueChecks.decimal(n, f[0], f[1]),
                        "con " + v + " y N " + f[0] + " p(0-" + f[1] + ")");
            }
        }
        Assertions.assertTrue(ValueChecks.decimal(null, 15, 8), "el nulo cumple");
        // con escala Integer.MIN_VALUE, precision - scale desborda un int: se calcula en long
        Assertions.assertFalse(ValueChecks.decimal(new BigDecimal(BigInteger.ONE, Integer.MIN_VALUE), 15, 8));
    }

    /** Con un exponente enorme, en las dos direcciones, {@code ValueChecks.decimal} responde al instante. */
    @Test
    @Timeout(value = 2, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    public void decimalRespondeAlInstanteConUnExponenteEnorme() {
        Assertions.assertFalse(ValueChecks.decimal(new BigDecimal(ENORME), 15, 8), "1E+100000000: 100000001 cifras enteras");
        Assertions.assertFalse(ValueChecks.decimal(new BigDecimal("1E-100000000"), 15, 8), "1E-100000000: escala 100000000");
        Assertions.assertFalse(ValueChecks.decimal(new BigDecimal("0E-100000000"), 15, 8), "0E-100000000: escala 100000000");
        Assertions.assertFalse(ValueChecks.decimal(new BigDecimal("0E+100000000"), 15, 8),
                "0E+100000000 es 0, pero su escala no termina en los cálculos del armado: fuera del tope");
        Assertions.assertTrue(ValueChecks.decimal(new BigDecimal("0E+999"), 15, 8), "dentro del tope, el cero cumple como antes");
    }

    /** {@code Scales.calculable}: el tope de 1000 en la escala y en las cifras enteras, también en el cero; el nulo pasa. */
    @Test
    public void calculableMiraElTopeSinMaterializarElNumero() {
        Assertions.assertEquals(1000, Scales.MAX_CALC_DIGITS);
        Assertions.assertTrue(Scales.calculable());
        Assertions.assertTrue(Scales.calculable((BigDecimal) null));
        Assertions.assertTrue(Scales.calculable(new BigDecimal("47789"), new BigDecimal("0.00000001"), null));
        Assertions.assertTrue(Scales.calculable(new BigDecimal("99999999999999.99999999")));
        Assertions.assertTrue(Scales.calculable(new BigDecimal("1E+999")), "1000 cifras enteras");
        Assertions.assertFalse(Scales.calculable(new BigDecimal("1E+1000")), "1001 cifras enteras");
        Assertions.assertTrue(Scales.calculable(new BigDecimal("1E-1000")), "escala 1000");
        Assertions.assertFalse(Scales.calculable(new BigDecimal("1E-1001")), "escala 1001");
        Assertions.assertTrue(Scales.calculable(new BigDecimal("0E+999")), "escala -999: precision - scale = 1000");
        Assertions.assertFalse(Scales.calculable(new BigDecimal("0E+1000")), "el cero lleva su escala a la suma");
        Assertions.assertFalse(Scales.calculable(new BigDecimal("0E-1001")));
        Assertions.assertFalse(Scales.calculable(BigDecimal.ONE, new BigDecimal(ENORME)), "basta uno fuera del tope");
        Assertions.assertFalse(Scales.calculable(new BigDecimal(BigInteger.ONE, Integer.MIN_VALUE)), "sin desborde");
    }

    private static TgCamItem item(DocumentoElectronico de) {
        return de.getgDtipDE().getgCamItemList().get(0);
    }

    /**
     * Importes que entran en un total de la validación, con su DE de la batería y el error de formato que tiene que dar:
     * el precio (el caso del hallazgo), la cantidad, los dos descuentos y los dos anticipos del ítem, la comisión, el pago,
     * la entrega, la cuota y los tipos de cambio (global, por ítem y del pago, este con la operación en guaraníes y el
     * pago en dólares, el único camino que lo usa: I7-275). Las lecturas de energía (E7-12), el {@code dTiCam} sobrante y
     * {@code dPropIVA} (E7-13, E7-14) están en {@code ImportesFueraDeTopeEnTodoElModeloTest}.
     */
    static Stream<Arguments> importes() {
        return Stream.of(
                caso("dPUniProSer", "JBS-E-81", CasosDePrueba::facturaPygB2cSinRedondeo,
                        (de, v) -> item(de).getgValorItem().setdPUniProSer(v)),
                caso("dCantProSer", "JBS-E-73", CasosDePrueba::facturaPygB2cSinRedondeo, (de, v) -> item(de).setdCantProSer(v)),
                caso("dDescItem", "JBS-E-84", CasosDePrueba::facturaPygB2cSinRedondeo,
                        (de, v) -> item(de).getgValorItem().getgValorRestaItem().setdDescItem(v)),
                caso("dDescGloItem", "JBS-E-86", CasosDePrueba::facturaPygB2cSinRedondeo,
                        (de, v) -> item(de).getgValorItem().getgValorRestaItem().setdDescGloItem(v)),
                caso("dAntPreUniIt", "JBS-E-87", CasosDePrueba::facturaPygB2cSinRedondeo,
                        (de, v) -> item(de).getgValorItem().getgValorRestaItem().setdAntPreUniIt(v)),
                caso("dAntGloPreUniIt", "JBS-E-88", CasosDePrueba::facturaPygB2cSinRedondeo,
                        (de, v) -> item(de).getgValorItem().getgValorRestaItem().setdAntGloPreUniIt(v)),
                caso("dComi", "JBS-F-08", CasosDePrueba::facturaPygB2cSinRedondeo, (de, v) -> de.getgTotSub().setdComi(v)),
                caso("dMonTiPag", "JBS-E-33", CasosDePrueba::facturaPygB2cSinRedondeo,
                        (de, v) -> de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).setdMonTiPag(v)),
                caso("dMonEnt", "JBS-E-50", CasosDePrueba::facturaUsdCreditoPlazo,
                        (de, v) -> de.getgDtipDE().getgCamCond().getgPagCred().setdMonEnt(v)),
                caso("dMonCuota", "JBS-E-55", CasosDePrueba::facturaCreditoCuotas,
                        (de, v) -> de.getgDtipDE().getgCamCond().getgPagCred().getgCuotasList().get(0).setdMonCuota(v)),
                caso("dTiCam", "JBS-D-05", CasosDePrueba::facturaUsdCreditoPlazo, (de, v) -> de.getgDatGralOpe().getgOpeCom().setdTiCam(v)),
                caso("dTiCamIt", "JBS-E-82", CasosDePrueba::facturaUsdCambioPorItem,
                        (de, v) -> item(de).getgValorItem().setdTiCamIt(v)),
                caso("dTiCamTiPag", "JBS-E-35", ImportesConExponenteEnormeTest::pygPagadaEnDolares,
                        (de, v) -> de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).setdTiCamTiPag(v)));
    }

    /**
     * DE-6 en guaraníes pagado en dólares (I7-275): la suma de pagos de JBS-E-30 convierte con {@code dTiCamTiPag}. Con la
     * operación y el pago en la misma moneda (DE-8) la suma va por {@code sumaPagosCoincideEnMoneda}, que no lo usa, y la
     * prueba no protegía su guarda.
     */
    private static DocumentoElectronico pygPagadaEnDolares() {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cSinRedondeo();
        org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni pago = de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0);
        pago.setcMoneTiPag(org.javabeanstack.sifen.core.types.CMondT.USD);
        pago.setdMonTiPag(new BigDecimal("6.55"));
        pago.setdTiCamTiPag(new BigDecimal("7300"));
        return de;
    }

    private static Arguments caso(String campo, String codigo, Supplier<DocumentoElectronico> de,
            BiConsumer<DocumentoElectronico, BigDecimal> carga) {
        return Arguments.of(campo, codigo, de, carga);
    }

    /**
     * Con {@code 1E+100000000}, {@code 1E-100000000}, {@code 0E-100000000} o {@code 0E+100000000} en el importe, la
     * validación previa termina en milisegundos (el tope de la prueba es holgado, para una máquina cargada) y da el error
     * de formato del campo. {@code 0E+100000000} cumplía el formato (es 0) y colgaba después el armado ({@code porcDesIt},
     * {@code TotalsCalculator}); ahora lo frena la validación, que el armado y la firma corren antes. Esta prueba mira el
     * código de cada campo; que todos los importes del modelo terminen también por la firma lo prueba
     * {@code ImportesFueraDeTopeEnTodoElModeloTest}.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("importes")
    @Timeout(value = 10, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    public void laValidacionTerminaYDaElErrorDeFormato(String campo, String codigo, Supplier<DocumentoElectronico> fabrica,
            BiConsumer<DocumentoElectronico, BigDecimal> carga) {
        for (String v : new String[]{ENORME, "1E-100000000", "0E-100000000", "0E+100000000"}) {
            DocumentoElectronico de = fabrica.get();
            de.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
            carga.accept(de, new BigDecimal(v));
            long inicio = System.nanoTime();
            Set<String> codigos = errores(de);
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            Assertions.assertTrue(codigos.contains(codigo), campo + " = " + v + ": la validación previa da " + codigos);
            Assertions.assertTrue(ms < 5000, campo + " = " + v + ": " + ms + " ms");
        }
    }

    /**
     * Política {@code SHOW} (E7-16): un número fuera del tope se muestra con exponente ({@code toString()}), corto; con
     * {@code 1E±2000000000} el texto plano agotaba la memoria ({@code OutOfMemoryError} en
     * {@code ValidationError.aplicarPolitica}). Dentro del tope, el texto plano de siempre.
     */
    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    public void unNumeroFueraDelTopeSeMuestraConExponente() {
        for (String v : new String[]{"1E+2000000000", "1E-2000000000", ENORME}) {
            DocumentoElectronico de = CasosDePrueba.facturaPygB2cSinRedondeo();
            item(de).getgValorItem().setdPUniProSer(new BigDecimal(v));
            ValidationResult r = DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION));
            ValidationError e81 = r.getErrors().stream().filter(x -> "JBS-E-81".equals(x.getCode())).findFirst().orElseThrow();
            Assertions.assertEquals(new BigDecimal(v).toString(), e81.getValue().orElse(null), "con " + v);
        }
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cSinRedondeo();
        item(de).setdCantProSer(new BigDecimal("1E+11"));
        ValidationResult r = DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION));
        ValidationError e73 = r.getErrors().stream().filter(x -> "JBS-E-73".equals(x.getCode())).findFirst().orElseThrow();
        Assertions.assertEquals("100000000000", e73.getValue().orElse(null), "dentro del tope: sin exponente, como antes");
    }

    /** Los códigos de error (no los avisos) de la validación previa; vacío si el DE se arma. */
    private static Set<String> errores(DocumentoElectronico de) {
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
}
