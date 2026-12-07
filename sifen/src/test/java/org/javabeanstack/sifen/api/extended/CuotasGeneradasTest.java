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
package org.javabeanstack.sifen.api.extended;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.core.types.CMondT;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA2-05 (RF17; D22, D34; E1-05, E1-21): las cuotas generadas con el resto en la última, truncadas a
 * los decimales de la moneda de las cuotas, con vencimientos contados desde el primero, una sola regla para
 * {@code dCuotas} y el tope de 999 cuotas.
 */
public class CuotasGeneradasTest {
    private static final LocalDate ENERO_31 = LocalDate.of(2026, 1, 31);
    private static final Period MENSUAL = Period.ofMonths(1);

    private static Comprobante factura(CMondT moneda, Credito credito) {
        return DatosEntrada.factura().moneda(moneda).credito(credito).build();
    }

    private static List<BigDecimal> montos(Credito c) {
        List<BigDecimal> l = new ArrayList<>();
        for (Cuota q : c.getCuotas()) {
            l.add(q.getMonto());
        }
        return l;
    }

    @Test
    public void cienMilGuaraniesEnTresCuotas() {
        // Given: 100.000 PYG en 3 cuotas mensuales
        Credito credito = Credito.enCuotas(3, 100_000, ENERO_31, MENSUAL).build();
        // When
        Credito resuelto = factura(CMondT.PYG, credito).getCredito();
        // Then: 33.333, 33.333 y 33.334, sin decimales
        Assertions.assertEquals(List.of(new BigDecimal("33333"), new BigDecimal("33333"), new BigDecimal("33334")),
                montos(resuelto));
        Assertions.assertEquals(CMondT.PYG, resuelto.getMonedaCuotas());
        Assertions.assertEquals(Integer.valueOf(3), resuelto.getCantidadCuotas());
        Assertions.assertTrue(resuelto.isCuotasGeneradas());
    }

    @Test
    public void cienDolaresEnTresCuotas() {
        Credito resuelto = factura(CMondT.USD, Credito.enCuotas(3, "100", ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertEquals(List.of(new BigDecimal("33.33"), new BigDecimal("33.33"), new BigDecimal("33.34")),
                montos(resuelto));
    }

    @Test
    public void mensualDesdeElTreintaYUnoDeEneroNoSeCorreElFinDeMes() {
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, new BigDecimal("300"), ENERO_31, MENSUAL).build())
                .getCredito();
        List<LocalDate> vencimientos = new ArrayList<>();
        for (Cuota q : resuelto.getCuotas()) {
            vencimientos.add(q.getVencimiento());
        }
        Assertions.assertEquals(List.of(ENERO_31, LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31)), vencimientos);
        // en un año bisiesto, el 29/02
        Credito bisiesto = factura(CMondT.PYG, Credito.enCuotas(2, 2, LocalDate.of(2028, 1, 31), MENSUAL).build()).getCredito();
        Assertions.assertEquals(LocalDate.of(2028, 2, 29), bisiesto.getCuotas().get(1).getVencimiento());
    }

    @Test
    public void sinTotalNoSeGeneraNinguna() {
        BigDecimal sinTotal = null;
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, sinTotal, ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertTrue(resuelto.getCuotas().isEmpty());
        Assertions.assertNull(resuelto.getCantidadCuotas());
        Assertions.assertTrue(resuelto.getValoresNoAdmitidos().isEmpty());
    }

    @Test
    public void sinPrimerVencimientoSinPeriodicidadOConCantidadMenorQueUnoNoSeGeneraNinguna() {
        Assertions.assertTrue(factura(CMondT.PYG, Credito.enCuotas(3, 100, null, MENSUAL).build()).getCredito().getCuotas().isEmpty());
        Assertions.assertTrue(factura(CMondT.PYG, Credito.enCuotas(3, 100, ENERO_31, null).build()).getCredito().getCuotas().isEmpty());
        Assertions.assertTrue(factura(CMondT.PYG, Credito.enCuotas(0, 100, ENERO_31, MENSUAL).build()).getCredito().getCuotas().isEmpty());
        Assertions.assertTrue(factura(CMondT.PYG, Credito.enCuotas(-2, 100, ENERO_31, MENSUAL).build()).getCredito().getCuotas().isEmpty());
        Integer nula = null;
        Credito sinCantidad = factura(CMondT.PYG, Credito.enCuotas(nula, 100, ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertTrue(sinCantidad.getCuotas().isEmpty());
        Assertions.assertTrue(sinCantidad.getValoresNoAdmitidos().isEmpty());
    }

    @Test
    public void unaFechaFueraDeRangoNoGeneraNingunaYNoLanza() {
        Credito c = Credito.enCuotas(3, 100, LocalDate.MAX.minusDays(10), MENSUAL).build();
        Assertions.assertTrue(factura(CMondT.PYG, c).getCredito().getCuotas().isEmpty());
    }

    @Test
    public void unTotalEnTextoQueNoEsUnNumeroEsUnValorNoAdmitido() {
        Comprobante e = factura(CMondT.PYG, Credito.enCuotas(3, "100.000,00", ENERO_31, MENSUAL).build());
        Assertions.assertTrue(e.getCredito().getCuotas().isEmpty());
        Assertions.assertEquals("100.000,00", e.getValoresNoAdmitidos().get("credito.cuotas"));
    }

    @Test
    public void operacionEnGuaraniesConCuotasEnDolaresRepartenConDosDecimales() {
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, 100, ENERO_31, MENSUAL).monedaCuotas("USD").build())
                .getCredito();
        Assertions.assertEquals(CMondT.USD, resuelto.getMonedaCuotas());
        Assertions.assertEquals(List.of(new BigDecimal("33.33"), new BigDecimal("33.33"), new BigDecimal("33.34")),
                montos(resuelto));
    }

    @Test
    public void sinNingunaMonedaRepartenConDosDecimales() {
        Credito resuelto = factura(null, Credito.enCuotas(3, 100, ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertNull(resuelto.getMonedaCuotas());
        Assertions.assertEquals(new BigDecimal("33.33"), resuelto.getCuotas().get(0).getMonto());
    }

    @Test
    public void lasCuotasCargadasAManoVanDespuesDeLasGeneradasYCuentanEnDCuotas() {
        // Given: enCuotas(3, …) más una cuota a mano
        Cuota aMano = Cuota.create(5, LocalDate.of(2026, 6, 1));
        Credito credito = Credito.enCuotas(3, 300, ENERO_31, MENSUAL).cuota(aMano).build();
        // When
        Credito resuelto = factura(CMondT.PYG, credito).getCredito();
        // Then: dCuotas 4, la manual al final
        Assertions.assertEquals(Integer.valueOf(4), resuelto.getCantidadCuotas());
        Assertions.assertEquals(4, resuelto.getCuotas().size());
        Assertions.assertEquals(aMano, resuelto.getCuotas().get(3));
    }

    @Test
    public void cantidadCuotasSobreUnCreditoGeneradoSoloDeclaraDCuotas() {
        // Given: cantidadCuotas(5) sobre enCuotas(3, …)
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, 300, ENERO_31, MENSUAL).cantidadCuotas(5).build())
                .getCredito();
        // Then: 3 cuotas y dCuotas 5 (JBS-E-49 lo informa validate)
        Assertions.assertEquals(3, resuelto.getCuotas().size());
        Assertions.assertEquals(Integer.valueOf(5), resuelto.getCantidadCuotas());
    }

    @Test
    public void milCuotasNoGeneranNingunaYQuedanComoValorNoAdmitido() {
        // Given / When: enCuotas(1000, …) y enCuotas(Integer.MAX_VALUE, …): no lanzan
        Comprobante mil = factura(CMondT.PYG, Credito.enCuotas(1000, 100_000, ENERO_31, MENSUAL).build());
        Comprobante maximo = factura(CMondT.PYG, Credito.enCuotas(Integer.MAX_VALUE, 100_000, ENERO_31, MENSUAL).build());
        // Then: ninguna cuota y el valor original en credito.cantidadCuotas
        Assertions.assertTrue(mil.getCredito().getCuotas().isEmpty());
        Assertions.assertNull(mil.getCredito().getCantidadCuotas());
        Assertions.assertEquals("1000", mil.getValoresNoAdmitidos().get("credito.cantidadCuotas"));
        Assertions.assertTrue(maximo.getCredito().getCuotas().isEmpty());
        Assertions.assertEquals(String.valueOf(Integer.MAX_VALUE), maximo.getValoresNoAdmitidos().get("credito.cantidadCuotas"));
        // 999 sí se generan
        Assertions.assertEquals(999, factura(CMondT.PYG, Credito.enCuotas(999, 100_000, ENERO_31, MENSUAL).build())
                .getCredito().getCuotas().size());
    }

    @Test
    public void elTopeSigueInformadoAunqueDespuesSeCargueCantidadCuotas() {
        Comprobante e = factura(CMondT.PYG, Credito.enCuotas(1000, 100, ENERO_31, MENSUAL).cantidadCuotas(5).build());
        Assertions.assertTrue(e.getCredito().getCuotas().isEmpty());
        Assertions.assertEquals("1000", e.getValoresNoAdmitidos().get("credito.cantidadCuotas"));
        Assertions.assertEquals(Integer.valueOf(5), e.getCredito().getCantidadCuotas());
    }

    @Test
    public void elCreditoSueltoNoTieneLasGeneradasYNoCambiaAlResolverse() {
        // Given: el crédito que arma el integrador
        Credito credito = Credito.enCuotas(3, 300, ENERO_31, MENSUAL).build();
        // When: dos comprobantes lo usan
        Comprobante uno = factura(CMondT.PYG, credito);
        Comprobante dos = factura(CMondT.USD, credito);
        // Then: el suelto no cambia; cada comprobante tiene el suyo
        Assertions.assertTrue(credito.isCuotasGeneradas());
        Assertions.assertTrue(credito.getCuotas().isEmpty());
        Assertions.assertNull(credito.getCantidadCuotas());
        Assertions.assertNull(credito.getMonedaCuotas());
        Assertions.assertEquals(new BigDecimal("100"), uno.getCredito().getCuotas().get(0).getMonto());
        Assertions.assertEquals(new BigDecimal("100.00"), dos.getCredito().getCuotas().get(0).getMonto());
    }

    // ------------------------------------------------------------------ cota del total (E2-01, DA3)

    /** El total fuera de la cota no genera cuotas, queda en credito.cuotas con su valor original y no tarda. */
    private static void fueraDeCota(java.util.function.Supplier<Credito> credito, String original) {
        Comprobante e = Assertions.assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
                () -> factura(CMondT.PYG, credito.get()));
        Assertions.assertTrue(e.getCredito().getCuotas().isEmpty());
        Assertions.assertEquals(original, e.getValoresNoAdmitidos().get("credito.cuotas"));
        Assertions.assertNull(e.getCredito().getCantidadCuotas());
    }

    @Test
    public void unExponenteEnormeEnTextoNoGeneraCuotasYQuedaNoAdmitido() {
        fueraDeCota(() -> Credito.enCuotas(3, "1E+100000000", ENERO_31, MENSUAL).build(), "1E+100000000");
    }

    @Test
    public void unExponenteQueHariaFallarLaDivisionQuedaNoAdmitido() {
        fueraDeCota(() -> Credito.enCuotas(3, "1E+2000000000", ENERO_31, MENSUAL).build(), "1E+2000000000");
    }

    @Test
    public void demasiadosDecimalesQuedanNoAdmitidos() {
        fueraDeCota(() -> Credito.enCuotas(3, "1E-100000000", ENERO_31, MENSUAL).build(), "1E-100000000");
    }

    @Test
    public void laCotaValeTambienPorLaFirmaBigDecimal() {
        fueraDeCota(() -> Credito.enCuotas(3, new BigDecimal("1E+100000000"), ENERO_31, MENSUAL).build(), "1E+100000000");
        fueraDeCota(() -> Credito.enCuotas(3, new BigDecimal("1E+2000000000"), ENERO_31, MENSUAL).build(), "1E+2000000000");
        fueraDeCota(() -> Credito.enCuotas(3, new BigDecimal("1E-100000000"), ENERO_31, MENSUAL).build(), "1E-100000000");
    }

    @Test
    public void elOriginalSeGuardaTalComoSeCargo() {
        fueraDeCota(() -> Credito.enCuotas(3, " 1e+100000000 ", ENERO_31, MENSUAL).build(), " 1e+100000000 ");
        fueraDeCota(() -> Credito.enCuotas(3, Long.MAX_VALUE, ENERO_31, MENSUAL).build(), String.valueOf(Long.MAX_VALUE));
    }

    @Test
    public void losBordesDeLaCota() {
        // 18 dígitos enteros y 18 decimales significativos: generan (JBS-E-55 informa lo que no cabe en dMonCuota)
        Assertions.assertEquals(3, factura(CMondT.PYG, Credito.enCuotas(3, "999999999999999999", ENERO_31, MENSUAL)
                .build()).getCredito().getCuotas().size());
        Assertions.assertEquals(3, factura(CMondT.USD, Credito.enCuotas(3, "0.123456789012345678", ENERO_31, MENSUAL)
                .build()).getCredito().getCuotas().size());
        // los ceros finales no cuentan como decimales significativos
        Assertions.assertEquals(3, factura(CMondT.USD, Credito.enCuotas(3, "100.00000000000000000000000", ENERO_31, MENSUAL)
                .build()).getCredito().getCuotas().size());
        // 19 dígitos enteros o 19 decimales significativos: fuera
        fueraDeCota(() -> Credito.enCuotas(3, "1000000000000000000", ENERO_31, MENSUAL).build(), "1000000000000000000");
        fueraDeCota(() -> Credito.enCuotas(3, "0.1234567890123456789", ENERO_31, MENSUAL).build(), "0.1234567890123456789");
    }

    // ------------------------------------------------------------------ la clave cantidadCuotas (I2-04, DA4)

    @Test
    public void elTopeConUnaCuotaAManoNoRecibeValorPorOmision() {
        Comprobante e = factura(CMondT.PYG, Credito.enCuotas(1000, 100, ENERO_31, MENSUAL)
                .cuota(Cuota.create(5, ENERO_31)).build());
        Assertions.assertEquals(1, e.getCredito().getCuotas().size());
        Assertions.assertNull(e.getCredito().getCantidadCuotas());
        Assertions.assertEquals("1000", e.getValoresNoAdmitidos().get("credito.cantidadCuotas"));
    }

    @Test
    public void elTopeYUnNNoAdmitidoSeConservanLosDos() {
        Comprobante e = factura(CMondT.PYG, Credito.enCuotas(1000, 100, ENERO_31, MENSUAL).cantidadCuotas(40000).build());
        Assertions.assertNull(e.getCredito().getCantidadCuotas());
        Assertions.assertEquals("1000; 40000", e.getValoresNoAdmitidos().get("credito.cantidadCuotas"));
    }

    @Test
    public void unNValidoNoBorraLaMarcaDelTopeYEsLoQueDevuelveElGetter() {
        Comprobante e = factura(CMondT.PYG, Credito.enCuotas(1000, 100, ENERO_31, MENSUAL).cantidadCuotas(5).build());
        Assertions.assertEquals(Integer.valueOf(5), e.getCredito().getCantidadCuotas());
        Assertions.assertEquals("1000", e.getValoresNoAdmitidos().get("credito.cantidadCuotas"));
    }

    // ------------------------------------------------------------------ bordes del reparto (M2-07)

    @Test
    public void unaSolaCuotaConservaLaEscalaDelTotal() {
        Credito resuelto = factura(CMondT.USD, Credito.enCuotas(1, 100, ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertEquals(List.of(new BigDecimal("100")), montos(resuelto));
    }

    @Test
    public void unTotalConMasDecimalesQueLaMonedaLosDejaEnLaUltimaCuota() {
        Credito resuelto = factura(CMondT.USD, Credito.enCuotas(3, "100.005", ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertEquals(List.of(new BigDecimal("33.33"), new BigDecimal("33.33"), new BigDecimal("33.345")),
                montos(resuelto));
    }

    @Test
    public void unGuaraniEnTresCuotasDejaCuotasEnCero() {
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, 1, ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertEquals(List.of(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE), montos(resuelto));
    }

    @Test
    public void unTotalNegativoRepartaHaciaCero() {
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, -100, ENERO_31, MENSUAL).build()).getCredito();
        Assertions.assertEquals(List.of(new BigDecimal("-33"), new BigDecimal("-33"), new BigDecimal("-34")),
                montos(resuelto));
    }

    @Test
    public void unPeriodoCeroRepiteElPrimerVencimiento() {
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, 300, ENERO_31, Period.ZERO).build()).getCredito();
        for (Cuota q : resuelto.getCuotas()) {
            Assertions.assertEquals(ENERO_31, q.getVencimiento());
        }
        Assertions.assertEquals(3, resuelto.getCuotas().size());
    }

    // ------------------------------------------------------------------ igualdad del crédito resuelto (I2-05)

    @Test
    public void elCreditoResueltoEsIgualAUnoSueltoConLosMismosDatos() {
        // Given: un crédito a 30 días en PYG, armado suelto
        Credito suelto = Credito.aPlazo("30").monedaCuotas(CMondT.PYG).build();
        // When: el mismo crédito sin moneda pasa por un comprobante en PYG
        Credito resuelto = factura(CMondT.PYG, Credito.aPlazo("30").build()).getCredito();
        // Then: la marca interna de resuelto no cuenta
        Assertions.assertEquals(suelto, resuelto);
        Assertions.assertEquals(suelto.hashCode(), resuelto.hashCode());
        Assertions.assertEquals(suelto.toString(), resuelto.toString());
    }

    @Test
    public void unCreditoResueltoSinMonedaConservaLosDosDecimalesAlReusarloEnGuaranies() {
        // DA5: el límite documentado del reuso
        Credito sinMoneda = factura(null, Credito.enCuotas(3, 100, ENERO_31, MENSUAL).build()).getCredito();
        Credito reusado = factura(CMondT.PYG, sinMoneda).getCredito();
        Assertions.assertEquals(new BigDecimal("33.33"), reusado.getCuotas().get(0).getMonto());
        Assertions.assertEquals(CMondT.PYG, reusado.getMonedaCuotas());
    }

    @Test
    public void unCreditoYaResueltoNoVuelveAGenerarSusCuotas() {
        Credito resuelto = factura(CMondT.PYG, Credito.enCuotas(3, 300, ENERO_31, MENSUAL).build()).getCredito();
        Credito otraVez = factura(CMondT.PYG, resuelto).getCredito();
        Assertions.assertEquals(3, otraVez.getCuotas().size());
        Assertions.assertEquals(resuelto, otraVez);
    }
}
