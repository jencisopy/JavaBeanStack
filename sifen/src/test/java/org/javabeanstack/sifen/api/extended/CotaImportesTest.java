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
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * La cota de los importes y las cantidades (DA9; I3-01, M3-04): un importe con más de 18 dígitos
 * enteros o más de 18 decimales no se carga y queda como valor no admitido con la clave de su dato, en las tres firmas.
 * Así un exponente enorme no deja sin terminar a {@code validate}, a {@code sign} ni al cálculo de
 * {@code contadoEfectivo()}.
 */
public class CotaImportesTest {
    private static final String ENORME = "1E+100000000";
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        cliente.close();
    }

    /** El precio enorme, por texto y por BigDecimal: getter nulo, su clave, y validate termina con el error (I3-01). */
    @Test
    public void unPrecioEnormeEsValorNoAdmitidoYValidateTermina() {
        for (Item item : List.of(Item.create("A", "A").cantidad(1).precioUnitario(ENORME).iva10().build(),
                Item.create("A", "A").cantidad(1).precioUnitario(new BigDecimal(ENORME)).iva10().build())) {
            Assertions.assertNull(item.getPrecioUnitario());
            Assertions.assertEquals(ENORME, item.getValoresNoAdmitidos().get("precioUnitario"), "el original, con toString()");
            Comprobante comprobante = Comprobante.factura().moneda("PYG").item(item).contado(Pago.create(1).monto(10).build()).build();
            Assertions.assertEquals(ENORME, comprobante.getValoresNoAdmitidos().get("items[0].precioUnitario"));
            ComprobanteValidado v = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(2), () -> cliente.validate(comprobante));
            ErrorComprobante e = v.getErrores().stream().filter(x -> x.getRuta().equals("items[0].precioUnitario") && x.isValorNoAdmitido())
                    .findFirst().orElseThrow(() -> new AssertionError(v.getErrores().toString()));
            Assertions.assertNull(e.getError());
            Assertions.assertEquals(ENORME, e.getValor());
            Assertions.assertFalse(v.isValida());
        }
    }

    /** contadoEfectivo() con ese precio también termina: el pago queda sin monto, el ítem no tiene precio (I3-01). */
    @Test
    public void contadoEfectivoConUnPrecioEnormeTermina() {
        Comprobante comprobante = Comprobante.factura().moneda("PYG")
                .item(Item.create("A", "A").cantidad(1).precioUnitario(ENORME).iva10().build()).contadoEfectivo().build();
        DocumentoElectronico de = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(2), () -> cliente.toDocument(comprobante));
        Assertions.assertNull(de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).getdMonTiPag());
        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(2), () -> cliente.validate(comprobante));
    }

    /** Bordes de la cota (Carga.fueraDeCota): 18 enteros pasa y 19 no; 18 decimales pasa y 19 no; ceros finales no cuentan. */
    @Test
    public void bordesDeLaCota() {
        for (String dentro : List.of("0", "0.00", "143000", "999999999999999999", "-999999999999999999",
                "0.000000000000000001", "0.0000000000000000010", "1.0000000000000000000000000", "1." + "0".repeat(40),
                "1E+17", "0E-18", "7300.25", "999999999999999999.999999999999999999")) {
            Assertions.assertFalse(Carga.fueraDeCota(new BigDecimal(dentro)), dentro);
        }
        for (String fuera : List.of("1000000000000000000", "-1000000000000000000", "0.0000000000000000001", "1E+18",
                ENORME, "1E-100000000", "-1E+2147483647", "0E-2000000000", "0E-19", "0E+2000000000",
                "1.0000000000000000001")) {
            Assertions.assertTrue(Carga.fueraDeCota(new BigDecimal(fuera)), fuera);
        }
        Assertions.assertFalse(Carga.fueraDeCota(null));
    }

    /** Bordes por firma: BigDecimal, String y long, con la escala conservada en lo admitido. */
    @Test
    public void bordesPorFirma() {
        Assertions.assertEquals(new BigDecimal("999999999999999999"), Item.create("A", "A").cantidad(999_999_999_999_999_999L).build().getCantidad());
        Item largo = Item.create("A", "A").cantidad(1_000_000_000_000_000_000L).build();
        Assertions.assertNull(largo.getCantidad());
        Assertions.assertEquals("1000000000000000000", largo.getValoresNoAdmitidos().get("cantidad"));
        Assertions.assertEquals(new BigDecimal("0.000000000000000001"), Item.create("A", "A").cantidad("0.000000000000000001").build().getCantidad());
        Item decimales = Item.create("A", "A").cantidad("0.0000000000000000001").build();
        Assertions.assertNull(decimales.getCantidad());
        Assertions.assertEquals("0.0000000000000000001", decimales.getValoresNoAdmitidos().get("cantidad"));
        BigDecimal conCeros = new BigDecimal("2.50000000000000000000");
        Assertions.assertEquals(20, conCeros.scale());
        Assertions.assertSame(conCeros, Item.create("A", "A").precioUnitario(conCeros).build().getPrecioUnitario(),
                "los ceros finales no cuentan y la escala se conserva");
        Item cero = Item.create("A", "A").cantidad(new BigDecimal("0E-2000000000")).build();
        Assertions.assertNull(cero.getCantidad());
        Assertions.assertEquals("0E-2000000000", cero.getValoresNoAdmitidos().get("cantidad"));
        // una carga válida posterior borra el no admitido (la última llamada gana, DA2)
        Assertions.assertTrue(Item.create("A", "A").cantidad(ENORME).cantidad(1).build().getValoresNoAdmitidos().isEmpty());
    }

    /** Todo importe de la entrada, con la clave de su dato. */
    @Test
    public void todoImporteLlevaSuClave() {
        Item item = Item.create("A", "A").cantidad(ENORME).precioUnitario(ENORME).tipoCambio(ENORME).tasaIva(ENORME)
                .proporcionIva(ENORME).descuento(ENORME).descuentoGlobal(ENORME).anticipo(ENORME).anticipoGlobal(ENORME)
                .cantidadQuiebraMerma(ENORME).porcentajeQuiebraMerma(ENORME).build();
        Pago pago = Pago.create(1).monto(ENORME).tipoCambio(ENORME).build();
        Credito credito = Credito.enCuotas().entregaInicial(ENORME).cuota(Cuota.create(ENORME, LocalDate.of(2026, 1, 1))).build();
        Comprobante comprobante = Comprobante.factura().tipoCambio(ENORME).comision(ENORME).item(item).credito(credito, pago).build();
        Map<String, String> na = comprobante.getValoresNoAdmitidos();
        for (String clave : List.of("tipoCambio", "comision", "items[0].cantidad", "items[0].precioUnitario", "items[0].tipoCambio",
                "items[0].tasaIva", "items[0].proporcionIva", "items[0].descuento", "items[0].descuentoGlobal", "items[0].anticipo",
                "items[0].anticipoGlobal", "items[0].cantidadQuiebraMerma", "items[0].porcentajeQuiebraMerma", "pagos[0].monto",
                "pagos[0].tipoCambio", "credito.entregaInicial", "credito.cuotas[0].monto")) {
            Assertions.assertEquals(ENORME, na.get(clave), clave + " en " + na.keySet());
        }
        Assertions.assertNull(comprobante.getItems().get(0).getDescuento(), "un no admitido no recibe el 0 por omisión (E1-23)");
        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(2), () -> cliente.validate(comprobante));
    }

    /** El total de enCuotas(...) sigue en la clave credito.cuotas, por las tres firmas. */
    @Test
    public void elTotalDeEnCuotasSigueEnCuotas() {
        LocalDate d = LocalDate.of(2026, 1, 31);
        for (Credito c : List.of(Credito.enCuotas(3, ENORME, d, Period.ofMonths(1)).build(),
                Credito.enCuotas(3, new BigDecimal(ENORME), d, Period.ofMonths(1)).build())) {
            Comprobante e = Comprobante.factura().moneda("PYG").credito(c).build();
            Assertions.assertEquals(ENORME, e.getValoresNoAdmitidos().get("credito.cuotas"));
            Assertions.assertTrue(e.getCredito().getCuotas().isEmpty());
        }
        Comprobante largo = Comprobante.factura().moneda("PYG")
                .credito(Credito.enCuotas(3, 1_000_000_000_000_000_000L, d, Period.ofMonths(1)).build()).build();
        Assertions.assertEquals("1000000000000000000", largo.getValoresNoAdmitidos().get("credito.cuotas"));
    }
}
