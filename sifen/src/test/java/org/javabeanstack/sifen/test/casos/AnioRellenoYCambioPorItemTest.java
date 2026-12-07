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
import java.time.LocalDate;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tres datos de entrada que la validación dejaba pasar o que la librería cambiaba (plan JBSSIF, ciclo 2 de E7-10/E7-11;
 * tercer aviso de {@code JBSENT}, M5-03, I5-01 y M5-04 de ese plan):
 *
 * <ul>
 * <li><b>E7-18</b>: un año fuera de 1–9999 ({@code LocalDate.of(20262, 1, 15)}, un error de tipeo) pasaba la validación y
 * {@code LocalDate.toString()} lo escribía con signo ({@code +20262-01-15}), que no cumple {@code xs:date}. Las tres fechas
 * con una regla de formato propia ({@code JBS-E-56}, {@code JBS-E-03}, {@code JBS-E-95}) estaban declaradas como no
 * evaluadas («el tipo garantiza el formato»); ahora miran el año. Las demás fechas no tienen regla de formato: queda
 * para decidir (corrección parcial).</li>
 * <li><b>I7-280</b>: los setters que completan con ceros un número de documento lo hacían también con un valor que no son
 * dígitos: {@code setdEst("-1")} dejaba {@code 0-1}. Ahora lo dejan tal cual y lo informa la regla de formato.</li>
 * <li><b>I7-281</b>: {@code dTiCamIt} cargado sin cambio por ítem (una factura en guaraníes) se descartaba sin aviso: E725b
 * es de error y la apaga el {@code notWrittenIf}; ahora avisa E725a, que antes miraba solo el cambio global.</li>
 * </ul>
 */
public class AnioRellenoYCambioPorItemTest {

    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();
    private static final LocalDate[] FUERA = {LocalDate.of(20262, 1, 15), LocalDate.of(10000, 1, 1), LocalDate.of(0, 6, 1),
        LocalDate.of(-1, 6, 1), LocalDate.MIN, LocalDate.MAX};
    private static final LocalDate[] DENTRO = {LocalDate.of(1, 1, 1), LocalDate.of(9999, 12, 31)};

    private static DocumentoElectronico conLeyenda(DocumentoElectronico de) {
        de.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        return de;
    }

    private static ValidationResult validar(DocumentoElectronico de) {
        return DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION));
    }

    private static Set<String> codigos(ValidationResult r, boolean errores) {
        Set<String> s = new TreeSet<>();
        for (ValidationError e : errores ? r.getErrors() : r.getWarnings()) {
            s.add(e.getCode());
        }
        return s;
    }

    private static void fechaFueraDeRango(String codigo, Supplier<DocumentoElectronico> fabrica, BiConsumer<DocumentoElectronico, LocalDate> carga) {
        Assertions.assertEquals(Set.of(), codigos(validar(fabrica.get()), true), codigo + ": premisa");
        for (LocalDate v : FUERA) {
            DocumentoElectronico de = fabrica.get();
            carga.accept(de, v);
            Assertions.assertTrue(codigos(validar(de), true).contains(codigo), codigo + " con el año " + v.getYear());
        }
        for (LocalDate v : DENTRO) {
            DocumentoElectronico de = fabrica.get();
            carga.accept(de, v);
            Assertions.assertFalse(codigos(validar(de), true).contains(codigo), codigo + " con el año " + v.getYear() + " (válido)");
        }
    }

    /** E7-18: {@code dVencCuo} (el caso del aviso) con un año fuera de 1–9999 da {@code JBS-E-56}; 1 y 9999 pasan. */
    @Test
    public void elVencimientoDeLaCuotaConUnAnioFueraDeRangoDaJbsE56() {
        fechaFueraDeRango("JBS-E-56", () -> conLeyenda(CasosDePrueba.facturaCreditoCuotas()),
                (de, v) -> de.getgDtipDE().getgCamCond().getgPagCred().getgCuotasList().get(0).setdVencCuo(v));
    }

    /** E7-18: {@code dVencMerc} da {@code JBS-E-95}. */
    @Test
    public void elVencimientoDeLaMercaderiaConUnAnioFueraDeRangoDaJbsE95() {
        fechaFueraDeRango("JBS-E-95", () -> conLeyenda(CasosFase12.rastreo()),
                (de, v) -> de.getgDtipDE().getgCamItemList().get(0).getgRasMerc().setdVencMerc(v));
    }

    /** E7-18: {@code dFecEmNR} da {@code JBS-E-03}. */
    @Test
    public void laFechaFuturaDelTrasladoConUnAnioFueraDeRangoDaJbsE03() {
        fechaFueraDeRango("JBS-E-03", () -> conLeyenda(CasosDePrueba.facturaPygB2cSinRedondeo()),
                (de, v) -> de.getgDtipDE().getgCamFE().setdFecEmNR(v));
    }

    /** I7-280: un valor que no son dígitos queda tal cual; uno de dígitos se completa como antes. */
    @Test
    public void soloSeCompletanConCerosLosValoresDeDigitos() {
        TgTimb t = new TgTimb();
        t.setdEst("-1");
        t.setdPunExp("1a");
        t.setdNumDoc("-12");
        Assertions.assertEquals("-1", t.getdEst());
        Assertions.assertEquals("1a", t.getdPunExp());
        Assertions.assertEquals("-12", t.getdNumDoc());
        t.setdEst("1");
        t.setdPunExp("");
        t.setdNumDoc("123");
        Assertions.assertEquals("001", t.getdEst(), "dígitos: se completan, como antes");
        Assertions.assertEquals("000", t.getdPunExp(), "el vacío se completa, como antes");
        Assertions.assertEquals("0000123", t.getdNumDoc());
        TrGeVeInu inu = new TrGeVeInu();
        inu.setdEst("-1");
        inu.setdNumIn("12");
        Assertions.assertEquals("-1", inu.getdEst());
        Assertions.assertEquals("0000012", inu.getdNumIn());
        TgCamDEAsoc asoc = new TgCamDEAsoc();
        asoc.setdNumDocAso("-1");
        asoc.setdEstDocAso("2");
        Assertions.assertEquals("-1", asoc.getdNumDocAso());
        Assertions.assertEquals("002", asoc.getdEstDocAso());
        TgCamItem it = new TgCamItem();
        it.setdDncpG("-5");
        Assertions.assertEquals("-5", it.getdDncpG());
        // los alfanuméricos (cheque, código de cliente) siguen completándose como antes
        TgPagCheq cheq = new TgPagCheq();
        cheq.setdNumCheq("A1");
        Assertions.assertEquals("000000A1", cheq.getdNumCheq());
    }

    /** I7-280: con {@code dEst} = {@code "-1"} la validación lo informa con el valor cargado, no con {@code 0-1}. */
    @Test
    public void elNumeroNegativoLoInformaLaRegla() {
        DocumentoElectronico de = conLeyenda(CasosDePrueba.facturaPygB2cSinRedondeo());
        de.getgTimb().setdEst("-1");
        ValidationResult r = validar(de);
        Assertions.assertFalse(codigos(r, true).isEmpty(), "la regla de formato de dEst lo informa");
        Assertions.assertTrue(r.getErrors().stream().noneMatch(e -> e.getValue().orElse("").contains("0-1")), r.toString());
    }

    /** I7-281: {@code dTiCamIt} en una factura en guaraníes sin cambio por ítem avisa E725a, sin errores nuevos. */
    @Test
    public void elCambioPorItemFueraDeContextoAvisa() {
        DocumentoElectronico de = conLeyenda(CasosDePrueba.facturaPygB2cSinRedondeo());
        de.getgDtipDE().getgCamItemList().get(0).getgValorItem().setdTiCamIt(new BigDecimal("7000"));
        ValidationResult r = validar(de);
        Assertions.assertEquals(Set.of(), codigos(r, true), "sin errores: el dato no llega al XML");
        Assertions.assertTrue(codigos(r, false).contains("E725a"), "avisos: " + codigos(r, false));
    }

    /** I7-281, lo que no cambia: en dólares con cambio global, E725a sigue; con cambio por ítem, no avisa. */
    @Test
    public void conCambioPorItemNoAvisa() {
        DocumentoElectronico global = conLeyenda(CasosDePrueba.facturaUsdCreditoPlazo());
        global.getgDtipDE().getgCamItemList().get(0).getgValorItem().setdTiCamIt(new BigDecimal("7000"));
        Assertions.assertTrue(codigos(validar(global), false).contains("E725a"));
        DocumentoElectronico porItem = conLeyenda(CasosDePrueba.facturaUsdCambioPorItem());
        Assertions.assertFalse(codigos(validar(porItem), false).contains("E725a"));
    }
}
