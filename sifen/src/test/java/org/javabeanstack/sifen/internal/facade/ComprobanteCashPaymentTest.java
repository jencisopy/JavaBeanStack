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
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@code contadoEfectivo()} (CA3-04, D36; M2-08): el pago es el total general del XML, también con
 * comisión, y {@code toDocument} no lanza ni se cuelga cuando el total no se puede calcular.
 */
public class ComprobanteCashPaymentTest {
    private static final Pattern TOTAL = Pattern.compile("<dTotGralOpe>([^<]+)</dTotGralOpe>");
    private static final Pattern PAGO = Pattern.compile("<dMonTiPag>([^<]+)</dMonTiPag>");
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
        cliente.close();
    }

    private static BigDecimal leer(Pattern p, String xml) {
        Matcher m = p.matcher(xml);
        Assertions.assertTrue(m.find(), "falta " + p + " en el XML");
        return new BigDecimal(m.group(1));
    }

    private static TgPaConEIni pago(DocumentoElectronico de) {
        TgCamCond cond = de.getgDtipDE().getgCamCond();
        Assertions.assertEquals(TiCondOpe.CONTADO, cond.getiCondOpe());
        Assertions.assertEquals(1, cond.getgPaConEIniList().size());
        TgPaConEIni p = cond.getgPaConEIniList().get(0);
        Assertions.assertEquals(TiTiPago.EFECTIVO, p.getiTiPago());
        return p;
    }

    private static List<String> codigos(ComprobanteValidado v) {
        List<String> l = new ArrayList<>();
        for (ErrorComprobante e : v.getErrores()) {
            l.add(e.isValorNoAdmitido() ? e.getRuta() + " no admitido" : e.getRuta() + " " + e.getError().getCode());
        }
        return l;
    }

    /** CA3-04: DE-01 con contadoEfectivo(): dMonTiPag igual a dTotGralOpe del XML. */
    @Test
    public void de01ElPagoEsElTotalGeneralDelXml() throws Exception {
        Comprobante comprobante = CasosEntrada.de01SinCondicion().contadoEfectivo().build();
        Assertions.assertTrue(comprobante.getPagos().isEmpty());
        DocumentoElectronico de = cliente.toDocument(comprobante);
        Assertions.assertEquals(CMondT.PYG, pago(de).getcMoneTiPag());
        String xml = de.generarXml(ctx, cfg);
        Assertions.assertEquals(0, leer(TOTAL, xml).compareTo(leer(PAGO, xml)));
        Assertions.assertEquals(0, new BigDecimal("143000").compareTo(leer(PAGO, xml)));
    }

    /** CA3-04: DE-62 (con comisión de 110.000) con contadoEfectivo(): el pago incluye la comisión. */
    @Test
    public void de62ElPagoIncluyeLaComision() throws Exception {
        DocumentoElectronico de = cliente.toDocument(CasosEntrada.de62SinCondicion().contadoEfectivo().build());
        String xml = de.generarXml(ctx, cfg);
        Assertions.assertEquals(0, leer(TOTAL, xml).compareTo(leer(PAGO, xml)));
        Assertions.assertEquals(0, new BigDecimal("1210000").compareTo(leer(PAGO, xml)), "1.100.000 + 110.000 (F014)");
    }

    /** En otra moneda con cambio global, el pago lleva ese cambio y el total en la moneda de la operación. */
    @Test
    public void enDolaresConCambioGlobal() throws Exception {
        Comprobante conItem = Comprobante.factura().moneda("USD").tipoCambio("7300.25")
                .item(Item.create("A", "A").cantidad(3).precioUnitario("1234.56").iva10().build()).contadoEfectivo().build();
        DocumentoElectronico de = cliente.toDocument(conItem);
        TgPaConEIni p = pago(de);
        Assertions.assertEquals(CMondT.USD, p.getcMoneTiPag());
        Assertions.assertEquals(new BigDecimal("7300.25"), p.getdTiCamTiPag());
        Assertions.assertNotNull(p.getdMonTiPag());
        // con cambio por ítem no hay un cambio único: queda sin cargar (lo informa E611)
        DocumentoElectronico porItem = cliente.toDocument(Comprobante.factura().moneda("USD").tipoCambioPorItem()
                .item(Item.create("A", "A").cantidad(1).precioUnitario(10).tipoCambio(7300).iva10().build()).contadoEfectivo().build());
        Assertions.assertNull(pago(porItem).getdTiCamTiPag());
    }

    /** CA3-04: un comprobante sin ítems no lanza; el pago queda sin monto y validate informa JBS-E-32. */
    @Test
    public void sinItemsElPagoQuedaSinMonto() throws Exception {
        Comprobante vacia = Comprobante.factura().moneda("PYG").contadoEfectivo().build();
        DocumentoElectronico de = cliente.toDocument(vacia);
        Assertions.assertNull(pago(de).getdMonTiPag());
        ComprobanteValidado v = cliente.validate(vacia);
        Assertions.assertTrue(codigos(v).contains("pagos[0].monto JBS-E-32"), codigos(v).toString());
        Assertions.assertTrue(codigos(v).contains("items JBS-E-57"), codigos(v).toString());
        Assertions.assertFalse(codigos(v).stream().anyMatch(c -> c.endsWith("JBS-E-33")), "no un pago por cero");
    }

    /** CA3-04: descuento global y base cero (FieldRuleException del calculador): no lanza, pago sin monto, JBS-E-32. */
    @Test
    public void descuentoGlobalConBaseCeroNoLanza() throws Exception {
        Comprobante comprobante = Comprobante.factura().moneda("PYG")
                .item(Item.create("A", "A").cantidad(1).precioUnitario(0).descuentoGlobal(10).iva10().build())
                .contadoEfectivo().build();
        DocumentoElectronico de = cliente.toDocument(comprobante);
        Assertions.assertNull(pago(de).getdMonTiPag());
        Assertions.assertTrue(codigos(cliente.validate(comprobante)).contains("pagos[0].monto JBS-E-32"));
    }

    /**
     * CA3-04 (parte de la remisión, por {@code Tg*}): sin totales, el pago queda sin monto y la validación informa E600a
     * (aviso). Acá se prueba el paso sobre la remisión DE-23 armada por {@code Tg*}; la remisión armada por la entrada
     * ({@code notaRemision()...contadoEfectivo()}, DA12) está en {@code RemisionEntradaTest}.
     */
    @Test
    public void remisionSinTotalesDejaElPagoSinMonto() throws Exception {
        DocumentoElectronico remision = CasosDePrueba.documentos().stream().filter(c -> c.getId().equals("DE-23"))
                .findFirst().orElseThrow().construir();
        TgCamCond cond = new TgCamCond();
        cond.setiCondOpe(TiCondOpe.CONTADO);
        TgPaConEIni p = new TgPaConEIni();
        p.setiTiPago(TiTiPago.EFECTIVO);
        List<TgPaConEIni> pagos = new ArrayList<>();
        pagos.add(p);
        cond.setgPaConEIniList(pagos);
        remision.getgDtipDE().setgCamCond(cond);
        ComprobanteCashPayment.complete(remision);
        Assertions.assertNull(p.getdMonTiPag());
        List<String> codigos = new ArrayList<>();
        for (ValidationError e : cliente.validateDE(remision).getWarnings()) {
            codigos.add(e.getCode() + " " + e.getPath());
        }
        // E600a es un aviso del catálogo: el dato cargado no se envía a SIFEN
        Assertions.assertTrue(codigos.contains("E600a gDtipDE.gCamCond"), codigos.toString());
        Assertions.assertEquals("condicion", Comprobante.pathOf("gDtipDE.gCamCond"));
    }

    /**
     * Un exponente enorme en un importe con contadoEfectivo() no cuelga nada (M2-08, I3-01). Por DA9 el comprobante no lo
     * carga (valor no admitido), así que no llega al calculador; la cota se prueba en {@code CotaImportesTest}.
     */
    @Test
    public void unExponenteEnormeNoCuelgaElCalculo() {
        for (String precio : List.of("1E+100000000", "1E-100000000", "-1E+2147483647", "0E-2000000000")) {
            Comprobante comprobante = Comprobante.factura().moneda("PYG")
                    .item(Item.create("A", "A").cantidad(1).precioUnitario(precio).iva10().build()).contadoEfectivo().build();
            Assertions.assertEquals(precio, comprobante.getValoresNoAdmitidos().get("items[0].precioUnitario"));
            DocumentoElectronico de = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(5),
                    () -> cliente.toDocument(comprobante), precio);
            Assertions.assertNull(pago(de).getdMonTiPag(), precio + ": el ítem queda sin precio");
        }
        for (String otro : List.of("cantidad", "descuento", "tipoCambio", "comision")) {
            Item.Builder item = Item.create("A", "A").cantidad(1).precioUnitario(10).iva10();
            Comprobante.Builder b = Comprobante.factura().moneda("PYG").contadoEfectivo();
            switch (otro) {
                case "cantidad" -> item.cantidad("1E+100000000");
                case "descuento" -> item.descuento("1E+100000000");
                case "tipoCambio" -> b.moneda("USD").tipoCambio("1E+100000000");
                default -> b.comision("1E+100000000");
            }
            Comprobante comprobante = b.item(item.build()).build();
            Assertions.assertTrue(comprobante.getValoresNoAdmitidos().containsValue("1E+100000000"), otro);
            Assertions.assertTimeoutPreemptively(Duration.ofSeconds(5), () -> cliente.toDocument(comprobante), otro);
            Assertions.assertTimeoutPreemptively(Duration.ofSeconds(5), () -> cliente.validate(comprobante), otro);
        }
    }

    /** DA11: la condición es solo la lista de ítems vacía; con ítems que suman cero, el pago va en cero (JBS-E-33). */
    @Test
    public void conItemsQueSumanCeroElPagoVaEnCero() throws Exception {
        Comprobante comprobante = Comprobante.factura().moneda("PYG")
                .item(Item.create("A", "A").cantidad(1).precioUnitario(0).iva10().build()).contadoEfectivo().build();
        DocumentoElectronico de = cliente.toDocument(comprobante);
        Assertions.assertEquals(0, BigDecimal.ZERO.compareTo(pago(de).getdMonTiPag()), "D36: el total, aunque sea cero");
        List<String> c = codigos(cliente.validate(comprobante));
        Assertions.assertTrue(c.contains("pagos[0].monto JBS-E-33"), c.toString());
        Assertions.assertFalse(c.contains("pagos[0].monto JBS-E-32"), c.toString());
    }
}
