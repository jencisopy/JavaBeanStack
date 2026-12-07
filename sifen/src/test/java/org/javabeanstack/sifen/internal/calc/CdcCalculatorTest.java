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
package org.javabeanstack.sifen.internal.calc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.calc.PreviousCode.Outcome;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link CdcCalculator} (plan JBSSIF, §7.2.2, encargo 3).
 *
 * <ul>
 * <li>{@code dv} ≡ {@code SifenUtil.generateDv} de antes (copiado en {@link PreviousCode}, porque el de hoy delega) y
 * ≡ la delegación pública.</li>
 * <li>{@code compute} en las 136 fuentes de {@code sign}: da el CDC fijado en {@code caracterizacion/sign.tsv} (la
 * línea base, anterior al paso), y el {@code getId()} y el {@code getdDVId()} del documento firmado. No modifica el
 * documento.</li>
 * <li>Sin un dato, {@code JBS-ENT-07} con la misma lista de faltantes que el código anterior, igual que por la
 * fachada ({@code obtenerCDC()}).</li>
 * </ul>
 */
public class CdcCalculatorTest {

    @Test
    public void dvMatchesPreviousCodeOnKnownAndSeededInputs() {
        Assertions.assertEquals("5", CdcCalculator.dv("88888801"));
        Assertions.assertEquals("5", CdcCalculator.dv("80123456"));
        // la cadena vacía no lanza: el total es 0 y el DV, 0
        Assertions.assertEquals("0", CdcCalculator.dv(""));
        Assertions.assertEquals(PreviousCode.generateDv(""), CdcCalculator.dv(""));
        // el CDC de la factura simple del catálogo: los 43 dígitos dan su último dígito
        String cdc = CasosDePrueba.CDC_FACTURA_SIMPLE;
        Assertions.assertEquals(cdc.substring(43), CdcCalculator.dv(cdc.substring(0, 43)));

        Random r = new Random(20261126L);
        int compared = 0;
        for (int largo = 1; largo <= 43; largo++) {
            for (int i = 0; i < 60; i++) {
                StringBuilder b = new StringBuilder();
                for (int j = 0; j < largo; j++) {
                    b.append((char) ('0' + r.nextInt(10)));
                }
                String s = b.toString();
                String previous = PreviousCode.generateDv(s);
                Assertions.assertEquals(previous, CdcCalculator.dv(s), s);
                Assertions.assertEquals(previous, SifenUtil.generateDv(s), s);
                compared++;
            }
        }
        Assertions.assertEquals(43 * 60, compared);
    }

    @Test
    public void dvWithNonDigitThrowsNumberFormatExceptionAsBefore() {
        for (String s : List.of("8012345a", "A", "80-12345", "8012345 ", " 1", "1.5", "+1", "x0000000000000000000000000000000000000000000")) {
            Assertions.assertThrows(NumberFormatException.class, () -> CdcCalculator.dv(s), s);
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.generateDv(s)), Outcome.of(() -> CdcCalculator.dv(s)), s);
            Assertions.assertEquals(Outcome.of(() -> PreviousCode.generateDv(s)), Outcome.of(() -> SifenUtil.generateDv(s)), s);
        }
        Assertions.assertThrows(NullPointerException.class, () -> CdcCalculator.dv(null));
        Assertions.assertEquals(Outcome.of(() -> PreviousCode.generateDv(null)), Outcome.of(() -> CdcCalculator.dv(null)));
    }

    @Test
    public void computeGivesTheBaselineCdcAndTheSignedIdInEverySignSource() throws Exception {
        Map<String, String> baseline = CalcFixtures.cdcDeLaLineaBase();
        List<CalcFixtures.Source> sources = CalcFixtures.sources();
        Assertions.assertEquals(136, sources.size());
        Assertions.assertEquals(baseline.keySet(), new java.util.LinkedHashSet<>(sources.stream().map(CalcFixtures.Source::key).toList()),
                "las fuentes son las de sign.tsv");

        SifenConfig cfg = FixturesSifen.configuracion();
        ISifenClient cliente = SifenClient.create(cfg);
        int compared = 0;
        for (CalcFixtures.Source s : sources) {
            DocumentoElectronico fresh = s.create().get();
            List<String> before = Caracterizacion.volcar(fresh);
            CdcCalculator.Cdc cdc = CdcCalculator.compute(fresh);
            Assertions.assertEquals(before, Caracterizacion.volcar(fresh), s.key() + ": compute modificó el DE");

            String expected = baseline.get(s.key());
            Assertions.assertNotNull(expected, s.key() + ": la línea base no tiene CDC");
            Assertions.assertEquals(expected, cdc.id(), s.key() + ": CDC distinto del de la línea base");
            Assertions.assertEquals(expected.substring(expected.length() - 1), cdc.dv(), s.key());
            Assertions.assertEquals(44, cdc.id().length(), s.key());
            // la fórmula anterior, aparte
            Assertions.assertEquals(PreviousCode.cdcSinDv(fresh) + PreviousCode.generateDv(PreviousCode.cdcSinDv(fresh)), cdc.id(), s.key());

            DocumentoElectronico signed = s.create().get();
            cliente.sign(signed);
            Assertions.assertEquals(signed.getId(), cdc.id(), s.key());
            Assertions.assertEquals(signed.getdDVId(), cdc.dv(), s.key());
            compared++;
        }
        Assertions.assertEquals(136, compared);
    }

    /** El primer caso del catálogo que se arma por objeto. */
    private static CasosDePrueba.Caso conConstructor() {
        return CasosDePrueba.documentos().stream().filter(CasosDePrueba.Caso::tieneConstructor).findFirst().orElseThrow();
    }

    /**
     * Un mutador por dato del CDC: el dato o su grupo a {@code null}. {@code dEst}, {@code dPunExp} y {@code dNumDoc}
     * se anulan por reflexión: sus setters guardan {@code "null"} rellenado (ver
     * {@link #nonNumericDataThrowsNumberFormatExceptionAsBefore}).
     */
    static Map<String, Consumer<DocumentoElectronico>> faltantes() {
        Map<String, Consumer<DocumentoElectronico>> m = new LinkedHashMap<>();
        m.put("iTiDE", de -> de.getgTimb().setiTiDE(null));
        m.put("dRucEm", de -> de.getgDatGralOpe().getgEmis().setdRucEm(null));
        m.put("dDVEmi", de -> de.getgDatGralOpe().getgEmis().setdDVEmi(null));
        m.put("dEst", de -> CalcFixtures.set(de.getgTimb(), "dEst", null));
        m.put("dPunExp", de -> CalcFixtures.set(de.getgTimb(), "dPunExp", null));
        m.put("dNumDoc", de -> CalcFixtures.set(de.getgTimb(), "dNumDoc", null));
        m.put("iTipCont", de -> de.getgDatGralOpe().getgEmis().setiTipCont(null));
        m.put("dFeEmiDE", de -> de.getgDatGralOpe().setdFeEmiDE(null));
        m.put("iTipEmi", de -> de.getgOpeDE().setiTipEmi(null));
        m.put("dCodSeg", de -> de.getgOpeDE().setdCodSeg(null));
        m.put("gTimb", de -> de.setgTimb(null));
        m.put("gEmis", de -> de.getgDatGralOpe().setgEmis(null));
        m.put("gDatGralOpe", de -> de.setgDatGralOpe(null));
        m.put("gOpeDE", de -> de.setgOpeDE(null));
        m.put("dEst+dCodSeg", de -> {
            CalcFixtures.set(de.getgTimb(), "dEst", null);
            de.getgOpeDE().setdCodSeg(null);
        });
        return m;
    }

    @Test
    public void missingDataGivesJbsEnt07WithThePreviousListOfMissingFields() throws Exception {
        int compared = 0;
        for (Map.Entry<String, Consumer<DocumentoElectronico>> e : faltantes().entrySet()) {
            DocumentoElectronico de = conConstructor().construir();
            e.getValue().accept(de);
            List<String> expected = PreviousCode.faltantesDelCDC(de);
            Assertions.assertFalse(expected.isEmpty(), e.getKey());

            SifenException calc = Assertions.assertThrows(SifenException.class, () -> CdcCalculator.compute(de), e.getKey());
            Assertions.assertEquals("JBS-ENT-07", calc.getCode(), e.getKey());
            Assertions.assertEquals("faltan para el CDC: " + expected, calc.getTechnicalDetail(), e.getKey());
            Assertions.assertTrue(calc.getUserMessage().contains(String.join(", ", expected)), e.getKey() + ": " + calc.getUserMessage());

            // y por la fachada pública, el mismo error
            DocumentoElectronico de2 = conConstructor().construir();
            e.getValue().accept(de2);
            SifenException facade = Assertions.assertThrows(SifenException.class, de2::obtenerCDC, e.getKey());
            Assertions.assertEquals(calc.getCode(), facade.getCode(), e.getKey());
            Assertions.assertEquals(calc.getTechnicalDetail(), facade.getTechnicalDetail(), e.getKey());
            Assertions.assertEquals(calc.getUserMessage(), facade.getUserMessage(), e.getKey());
            compared++;
        }
        Assertions.assertEquals(faltantes().size(), compared);
    }

    /** Un dato no numérico no es un faltante: el DV lanza {@code NumberFormatException}, como hoy. */
    @Test
    public void nonNumericDataThrowsNumberFormatExceptionAsBefore() {
        DocumentoElectronico de = conConstructor().construir();
        de.getgOpeDE().setdCodSeg("12345678X");
        Assertions.assertTrue(PreviousCode.faltantesDelCDC(de).isEmpty());
        Assertions.assertThrows(NumberFormatException.class, () -> PreviousCode.generateDv(PreviousCode.cdcSinDv(de)));
        Assertions.assertThrows(NumberFormatException.class, () -> CdcCalculator.compute(de));
        // un dEst con el texto «null» no es un faltante, y el DV lanza igual que antes; hasta §7.8 era lo que dejaba
        // setdEst(null) (E3-06), que ahora deja null: un faltante, que da JBS-ENT-07 (lo cubre faltantes())
        DocumentoElectronico de2 = conConstructor().construir();
        de2.getgTimb().setdEst("null");
        Assertions.assertEquals("null", de2.getgTimb().getdEst());
        Assertions.assertTrue(PreviousCode.faltantesDelCDC(de2).isEmpty());
        Assertions.assertThrows(NumberFormatException.class, () -> PreviousCode.generateDv(PreviousCode.cdcSinDv(de2)));
        Assertions.assertThrows(NumberFormatException.class, () -> CdcCalculator.compute(de2));
        DocumentoElectronico de3 = conConstructor().construir();
        de3.getgTimb().setdEst(null);
        Assertions.assertNull(de3.getgTimb().getdEst());
        Assertions.assertFalse(PreviousCode.faltantesDelCDC(de3).isEmpty());
    }
}
