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
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.test.extended.CasoDeLista;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA2-03 (RF11, RF13; D12, D14, D37): cada normalización de la lista cerrada (N1 a N6) y cada atajo de
 * importe hace lo que dice y nada más. Un test por elemento.
 */
public class NormalizacionesEntradaTest {

    // ------------------------------------------------------------------ N1: ceros a la izquierda

    @Test
    public void n1NumeroDesdeEnteroCompletaConCeros() {
        Comprobante e = Comprobante.factura().numero(1, 1, 1).build();
        Assertions.assertEquals("001", e.getEstablecimiento());
        Assertions.assertEquals("001", e.getPunto());
        Assertions.assertEquals("0000001", e.getNumero());
    }

    @Test
    @CasoDeLista("N1")
    public void n1NumeroDesdeTextoCompletaConCeros() {
        Comprobante e = Comprobante.factura().numero("1", " 2 ", "1").build();
        Assertions.assertEquals("001", e.getEstablecimiento());
        Assertions.assertEquals("002", e.getPunto());
        Assertions.assertEquals("0000001", e.getNumero());
    }

    @Test
    public void n1UnTextoConOtroCaracterPasaTalCual() {
        Comprobante e = Comprobante.factura().numero("001A", "1-", "12A").build();
        Assertions.assertEquals("001A", e.getEstablecimiento());
        Assertions.assertEquals("1-", e.getPunto());
        Assertions.assertEquals("12A", e.getNumero());
    }

    @Test
    public void n1NoRecortaUnNumeroMasLargo() {
        Comprobante e = Comprobante.factura().numero("0001", "12345", "123456789").build();
        Assertions.assertEquals("0001", e.getEstablecimiento());
        Assertions.assertEquals("12345", e.getPunto());
        Assertions.assertEquals("123456789", e.getNumero());
    }

    @Test
    public void n1UnEnteroNegativoPasaComoTextoConSuSigno() {
        Assertions.assertEquals("-1", Comprobante.factura().numero(-1, 1, 1).build().getEstablecimiento());
    }

    @Test
    public void n1DocumentoAsociadoImpreso() {
        LocalDate f = LocalDate.of(2026, 1, 1);
        DocumentoAsociado t = DocumentoAsociado.impreso("12345678", "1", "2", "3", TiTIpoDoc.FACTURA, f);
        DocumentoAsociado n = DocumentoAsociado.impreso("12345678", 1, 2, 3, 1, f);
        Assertions.assertEquals("001", t.getEstablecimiento());
        Assertions.assertEquals("002", t.getPunto());
        Assertions.assertEquals("0000003", t.getNumero());
        Assertions.assertEquals(t, n);
        Assertions.assertEquals("12A", DocumentoAsociado.impreso("1", "12A", "1", "1", 1, f).getEstablecimiento());
    }

    @Test
    public void n1NumeroDeCheque() {
        Assertions.assertEquals("00000123", PagoCheque.create("123", "B").getNumero());
        Assertions.assertEquals("12A", PagoCheque.create("12A", "B").getNumero());
        Assertions.assertEquals("123456789", PagoCheque.create("123456789", "B").getNumero());
    }

    // ------------------------------------------------------------------ N2: códigos primitivos

    @Test
    @CasoDeLista("N2")
    public void n2ElCodigoAlfabeticoSeBuscaConTrimYSinDistinguirMayusculas() {
        Assertions.assertEquals(CMondT.PYG, Comprobante.factura().moneda(" pyg ").build().getMoneda());
        Assertions.assertEquals(CMondT.USD, Pago.create(1).moneda("Usd").build().getMoneda());
    }

    @Test
    public void n2ElCodigoNumericoSeBuscaPorSuValor() {
        Assertions.assertEquals(TiTiPago.CHEQUE, Pago.create(2).build().getTipo());
    }

    @Test
    public void n2ElCodigoQueNoExisteNoSeAdivina() {
        Comprobante e = Comprobante.factura().moneda("GUARANI").build();
        Assertions.assertNull(e.getMoneda());
        Assertions.assertEquals("GUARANI", e.getValoresNoAdmitidos().get("moneda"));
    }

    // ------------------------------------------------------------------ N3: fechas

    @Test
    @CasoDeLista("N3")
    public void n3UnaFechaConOtraZonaSaleEnHoraDeAsuncion() {
        // 12:00 UTC del 15 de enero son las 09:00 en Asunción (UTC-3, con las reglas vieja y nueva)
        ZonedDateTime utc = ZonedDateTime.of(2026, 1, 15, 12, 0, 0, 0, ZoneId.of("UTC"));
        ZonedDateTime tokio = utc.withZoneSameInstant(ZoneId.of("Asia/Tokyo"));
        LocalDateTime esperada = LocalDateTime.of(2026, 1, 15, 9, 0);
        Assertions.assertEquals(esperada, Comprobante.factura().fechaEmision(utc).build().getFechaEmision());
        Assertions.assertEquals(esperada, Comprobante.factura().fechaEmision(tokio).build().getFechaEmision());
        Assertions.assertEquals(esperada, Comprobante.factura().fechaFirma(tokio).build().getFechaFirma());
    }

    @Test
    public void n3UnInstanteSaleEnHoraDeAsuncion() {
        Instant i = Instant.parse("2026-01-15T12:00:00Z");
        Assertions.assertEquals(LocalDateTime.of(2026, 1, 15, 9, 0), Comprobante.factura().fechaEmision(i).build().getFechaEmision());
        Assertions.assertEquals(LocalDateTime.of(2026, 1, 15, 9, 0), Comprobante.factura().fechaFirma(i).build().getFechaFirma());
    }

    @Test
    public void n3UnaFechaLocalSeTomaComoHoraDeAsuncionSinFraccionesDeSegundo() {
        LocalDateTime conNanos = LocalDateTime.of(2026, 1, 15, 9, 0, 5, 123_456_789);
        Assertions.assertEquals(LocalDateTime.of(2026, 1, 15, 9, 0, 5), Comprobante.factura().fechaEmision(conNanos).build().getFechaEmision());
        Assertions.assertEquals(LocalDateTime.of(2026, 1, 15, 9, 0, 5), Comprobante.factura().fechaFirma(conNanos).build().getFechaFirma());
        Instant conMilis = Instant.parse("2026-01-15T12:00:05.999Z");
        Assertions.assertEquals(LocalDateTime.of(2026, 1, 15, 9, 0, 5), Comprobante.factura().fechaEmision(conMilis).build().getFechaEmision());
    }

    @Test
    public void n3UnaFechaQueNoSePuedeConvertirEsUnValorNoAdmitido() {
        // Instant.MAX no cabe en un LocalDateTime: no lanza
        Comprobante e = Comprobante.factura().fechaEmision(Instant.MAX).build();
        Assertions.assertNull(e.getFechaEmision());
        Assertions.assertTrue(e.getValoresNoAdmitidos().containsKey("fechaEmision"));
    }

    // ------------------------------------------------------------------ N4: textos

    @Test
    @CasoDeLista("N4")
    public void n4LosTextosSeRecortanYVacioEsNoCargado() {
        Emisor e = Emisor.create().razonSocial("  EMPRESA  ").nombreFantasia("   ").telefono("").build();
        Assertions.assertEquals("EMPRESA", e.getRazonSocial());
        Assertions.assertNull(e.getNombreFantasia());
        Assertions.assertNull(e.getTelefono());
    }

    @Test
    public void n4NoTruncaNiCambiaMayusculasNiQuitaPuntosNiGuiones() {
        String largo = "a".repeat(500) + ".-B";
        Assertions.assertEquals(largo, Item.create("X", largo).build().getDescripcion());
        Assertions.assertEquals("80654321-3", Receptor.contribuyente(" 80654321-3 ", 1, "X").build().getRuc());
    }

    // ------------------------------------------------------------------ N5: importes

    @Test
    @CasoDeLista("N5")
    public void n5LosAtajosStringYLongDanLoMismoQueBigDecimal() {
        Item bd = Item.create("A", "B").cantidad(new BigDecimal("2")).precioUnitario(new BigDecimal("2.5")).build();
        Item tx = Item.create("A", "B").cantidad("2").precioUnitario(" 2.5 ").build();
        Item lg = Item.create("A", "B").cantidad(2).precioUnitario("2.5").build();
        Assertions.assertEquals(bd, tx);
        Assertions.assertEquals(bd, lg);
        Assertions.assertEquals(new BigDecimal("2.5"), tx.getPrecioUnitario());
    }

    @Test
    public void n5LaEscalaSeConservaTalComoSeCargo() {
        Assertions.assertEquals(new BigDecimal("10.00"), Item.create("A", "B").precioUnitario("10.00").build().getPrecioUnitario());
        Assertions.assertEquals(0, BigDecimal.valueOf(2).scale());
        Assertions.assertEquals(0, Pago.create(1).monto(2).build().getMonto().scale());
    }

    @Test
    public void n5CienMilConPuntoEsCien() {
        Assertions.assertEquals(new BigDecimal("100.000"), Pago.create(1).monto("100.000").build().getMonto());
    }

    @Test
    public void n5UnTextoConSeparadorDeMilesNoLanzaYQuedaComoValorNoAdmitido() {
        // Given / When: dos textos que no son números
        Item millon = Item.create("A", "B").cantidad("1.000.000").build();
        Item coma = Item.create("A", "B").precioUnitario("1.000,50").build();
        // Then: getter nulo y el texto original entre los valores no admitidos
        Assertions.assertNull(millon.getCantidad());
        Assertions.assertEquals(Map.of("cantidad", "1.000.000"), millon.getValoresNoAdmitidos());
        Assertions.assertNull(coma.getPrecioUnitario());
        Assertions.assertEquals("1.000,50", coma.getValoresNoAdmitidos().get("precioUnitario"));
        Assertions.assertEquals("abc", Pago.create(1).monto("abc").build().getValoresNoAdmitidos().get("monto"));
    }

    @Test
    public void n5LaUltimaLlamadaGanaYLimpiaElValorNoAdmitido() {
        Item i = Item.create("A", "B").cantidad("1,5").cantidad("1.5").build();
        Assertions.assertEquals(new BigDecimal("1.5"), i.getCantidad());
        Assertions.assertTrue(i.getValoresNoAdmitidos().isEmpty());
        Item n = Item.create("A", "B").cantidad("1,5").cantidad((BigDecimal) null).build();
        Assertions.assertNull(n.getCantidad());
        Assertions.assertTrue(n.getValoresNoAdmitidos().isEmpty());
    }

    // ------------------------------------------------------------------ N6: GTIN como texto

    @Test
    @CasoDeLista("N6")
    public void n6UnGtinConSoloDigitosPasaANumero() {
        Item i = Item.create("A", "B").gtin(" 7891234567890 ").gtinPaquete("17891234567897").build();
        Assertions.assertEquals(7891234567890L, i.getGtin());
        Assertions.assertEquals(17891234567897L, i.getGtinPaquete());
        Assertions.assertEquals(i.getGtin(), Item.create("A", "B").gtin(7891234567890L).build().getGtin());
    }

    @Test
    public void n6UnGtinConOtroCaracterEsUnValorNoAdmitido() {
        Item i = Item.create("A", "B").gtin("78912A").gtinPaquete("12345678901234567890").build();
        Assertions.assertNull(i.getGtin());
        Assertions.assertNull(i.getGtinPaquete());
        Assertions.assertEquals("78912A", i.getValoresNoAdmitidos().get("gtin"));
        Assertions.assertEquals("12345678901234567890", i.getValoresNoAdmitidos().get("gtinPaquete"));
    }

    // ------------------------------------------------------------------ lo que no se normaliza

    @Test
    public void unDvEquivocadoNoSeCorrige() {
        Integer calculado = Emisor.create().ruc(DatosEntrada.RUC_EMISOR).build().getDv();
        int equivocado = (calculado + 1) % 10;
        Assertions.assertEquals(equivocado, Emisor.create().ruc(DatosEntrada.RUC_EMISOR).dv(equivocado).build().getDv());
        Assertions.assertEquals(Integer.valueOf(equivocado),
                Receptor.contribuyente(DatosEntrada.RUC_RECEPTOR, 1, "X").dv(equivocado).build().getDv());
        Assertions.assertEquals(Integer.valueOf(equivocado), PagoTarjeta.create(1, 1).procesadora("P", DatosEntrada.RUC_EMISOR)
                .dvProcesadora(equivocado).build().getDvProcesadora());
    }

    @Test
    public void unRucConGuionNoSeParteYNoTieneDvCalculado() {
        Receptor r = Receptor.contribuyente("80654321-3", 1, "X").build();
        Assertions.assertEquals("80654321-3", r.getRuc());
        Assertions.assertNull(r.getDv());
        Assertions.assertTrue(r.getValoresNoAdmitidos().isEmpty());
    }
}
