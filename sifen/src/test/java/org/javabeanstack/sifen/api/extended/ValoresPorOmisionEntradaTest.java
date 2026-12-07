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
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.test.extended.CasoDeLista;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA2-10 (RF9; D40, E1-23): los getters devuelven los valores por omisión de la factura y las notas.
 * Un test por fila de la tabla (diseño, «Valores por omisión»): sin cargar el dato, el getter devuelve el valor;
 * cargándolo, devuelve lo cargado; los objetos que armó el integrador no cambian; y un dato cargado con un valor no
 * admitido no recibe valor por omisión.
 */
public class ValoresPorOmisionEntradaTest {
    private static final LocalDate FECHA = LocalDate.of(2026, 1, 31);

    /**
     * DV conocidos de los RUC ficticios, calculados a mano con el módulo 11 del MT (pesos 2 a 11 desde la derecha):
     * {@code 1234567} da 7·2 + 6·3 + 5·4 + 4·5 + 3·6 + 2·7 + 1·8 = 112, resto 2, DV 9 (M2-09).
     */
    private static Integer dvDe(String ruc) {
        switch (ruc) {
            case DatosEntrada.RUC_EMISOR:
                return 1;
            case DatosEntrada.RUC_RECEPTOR:
                return 9;
            case "2345678":
                return 7;
            default:
                throw new IllegalArgumentException("RUC sin DV conocido en el test: " + ruc);
        }
    }

    @Test
    public void losDvConocidosCoincidenConElDeLaLibreria() {
        for (String ruc : new String[] {DatosEntrada.RUC_EMISOR, DatosEntrada.RUC_RECEPTOR, "2345678"}) {
            Assertions.assertEquals(dvDe(ruc), Integer.valueOf(SifenUtil.generateDv(ruc)), ruc);
        }
    }

    // ------------------------------------------------------------------ DV (dDVEmi, dDVRec, dDVProTar)

    /**
     * V01: la fila de los DV entera, los cinco datos (dDVEmi, dDVRec, dDVTrans, dDVProTar y dDVAg): sin cargar,
     * {@code build()} calcula el DV sobre el RUC y el getter lo devuelve; cargado, pasa tal cual.
     */
    @Test
    @CasoDeLista("V01")
    public void losCincoDvSeCalculanSiNoSeCargan() {
        String ruc = DatosEntrada.RUC_EMISOR;
        Integer dv = dvDe(ruc);
        Assertions.assertEquals(dv, Emisor.create().ruc(ruc).build().getDv(), "dDVEmi");
        Assertions.assertEquals(dv, Receptor.contribuyente(ruc, 1, "X").build().getDv(), "dDVRec");
        Transportista t = Transportista.contribuyente(ruc, "X").agente("AGENTE", "2345678", "CALLE").build();
        Assertions.assertEquals(dv, t.getDv(), "dDVTrans");
        Assertions.assertEquals(dvDe("2345678"), t.getDvAgente(), "dDVAg");
        Assertions.assertEquals(dvDe("2345678"), PagoTarjeta.create(1, 1).procesadora("P", "2345678").build().getDvProcesadora(),
                "dDVProTar");
        // cargados, pasan tal cual (aunque estén mal: lo informa la validación)
        Assertions.assertEquals(Integer.valueOf(8), Emisor.create().ruc(ruc).dv(8).build().getDv());
        Assertions.assertEquals(Integer.valueOf(8), Receptor.contribuyente(ruc, 1, "X").dv(8).build().getDv());
        Transportista cargado = Transportista.contribuyente(ruc, "X").dv(8).agente("AGENTE", "2345678", "CALLE").dvAgente(8).build();
        Assertions.assertEquals(Integer.valueOf(8), cargado.getDv());
        Assertions.assertEquals(Integer.valueOf(8), cargado.getDvAgente());
        Assertions.assertEquals(Integer.valueOf(8), PagoTarjeta.create(1, 1).procesadora("P", "2345678").dvProcesadora(8).build()
                .getDvProcesadora());
    }

    @Test
    public void dvDelEmisor() {
        Assertions.assertEquals(dvDe(DatosEntrada.RUC_EMISOR), Emisor.create().ruc(DatosEntrada.RUC_EMISOR).build().getDv());
        Assertions.assertEquals(Integer.valueOf(7), Emisor.create().ruc(DatosEntrada.RUC_EMISOR).dv(7).build().getDv());
        Assertions.assertNull(Emisor.create().build().getDv());
        Assertions.assertNull(Emisor.create().ruc("4567890-1").build().getDv());
    }

    @Test
    public void dvDelReceptorContribuyente() {
        Assertions.assertEquals(dvDe(DatosEntrada.RUC_RECEPTOR), DatosEntrada.receptor().getDv());
        Assertions.assertEquals(Integer.valueOf(3), Receptor.contribuyente(DatosEntrada.RUC_RECEPTOR, 1, "X").dv(3).build().getDv());
        // el no contribuyente no tiene DV calculado
        Assertions.assertNull(Receptor.noContribuyente(1, "1234567", "X").build().getDv());
    }

    @Test
    public void dvDeLaProcesadoraDeLaTarjeta() {
        PagoTarjeta t = PagoTarjeta.create(1, 1).procesadora("PROCESADORA", "2345678").build();
        Assertions.assertEquals(dvDe("2345678"), t.getDvProcesadora());
        Assertions.assertEquals(Integer.valueOf(1), PagoTarjeta.create(1, 1).procesadora("P", "2345678").dvProcesadora(1).build().getDvProcesadora());
        Assertions.assertNull(PagoTarjeta.create(1, 1).build().getDvProcesadora());
    }

    @Test
    public void unDvFueraDeRangoNoRecibeElCalculado() {
        Emisor e = Emisor.create().ruc(DatosEntrada.RUC_EMISOR).dv(40000).build();
        Assertions.assertNull(e.getDv());
        Assertions.assertEquals("40000", e.getValoresNoAdmitidos().get("dv"));
        Assertions.assertNull(Receptor.contribuyente(DatosEntrada.RUC_RECEPTOR, 1, "X").dv(40000).build().getDv());
        Assertions.assertNull(PagoTarjeta.create(1, 1).procesadora("P", "2345678").dvProcesadora(40000).build().getDvProcesadora());
    }

    // ------------------------------------------------------------------ cPaisRec

    @Test
    @CasoDeLista("V02")
    public void paisDelReceptorContribuyente() {
        Assertions.assertEquals(PaisType.PRY, DatosEntrada.receptor().getPais());
        Assertions.assertEquals(PaisType.ARG, Receptor.contribuyente("1", 1, "X").pais(PaisType.ARG).build().getPais());
        Assertions.assertNull(Receptor.noContribuyente(1, "1", "X").build().getPais());
        Receptor noAdmitido = Receptor.contribuyente("1", 1, "X").pais("ZZZ").build();
        Assertions.assertNull(noAdmitido.getPais());
        Assertions.assertEquals("ZZZ", noAdmitido.getValoresNoAdmitidos().get("pais"));
    }

    // ------------------------------------------------------------------ cUniMed

    @Test
    @CasoDeLista("V03")
    public void unidadDeMedida() {
        Assertions.assertEquals(TcUniMed.UNI, Item.create("A", "B").build().getUnidadMedida());
        Assertions.assertEquals(TcUniMed.kg, Item.create("A", "B").unidadMedida(TcUniMed.kg).build().getUnidadMedida());
        Item noAdmitida = Item.create("A", "B").unidadMedida(9999).build();
        Assertions.assertNull(noAdmitida.getUnidadMedida());
        Assertions.assertEquals("9999", noAdmitida.getValoresNoAdmitidos().get("unidadMedida"));
    }

    // ------------------------------------------------------------------ dDescItem, dDescGloItem

    @Test
    @CasoDeLista("V04")
    public void descuentosEnCeroSoloConPrecioUnitario() {
        Item conPrecio = Item.create("A", "B").precioUnitario(100).build();
        Assertions.assertEquals(BigDecimal.ZERO, conPrecio.getDescuento());
        Assertions.assertEquals(BigDecimal.ZERO, conPrecio.getDescuentoGlobal());
        Item sinPrecio = Item.create("A", "B").build();
        Assertions.assertNull(sinPrecio.getDescuento());
        Assertions.assertNull(sinPrecio.getDescuentoGlobal());
        Item cargados = Item.create("A", "B").precioUnitario(100).descuento("5.5").descuentoGlobal(2).build();
        Assertions.assertEquals(new BigDecimal("5.5"), cargados.getDescuento());
        Assertions.assertEquals(BigDecimal.valueOf(2), cargados.getDescuentoGlobal());
        Item noAdmitido = Item.create("A", "B").precioUnitario(100).descuento("5,5").build();
        Assertions.assertNull(noAdmitido.getDescuento());
        Assertions.assertEquals(BigDecimal.ZERO, noAdmitido.getDescuentoGlobal());
    }

    // ------------------------------------------------------------------ dPropIVA

    @Test
    @CasoDeLista("V05")
    public void proporcionDelIvaCienConAfectacionGravada() {
        Assertions.assertEquals(BigDecimal.valueOf(100), Item.create("A", "B").afectacionIva(TiAfecIVA.GRAVADO).tasaIva(10).build().getProporcionIva());
        Assertions.assertEquals(BigDecimal.valueOf(30), Item.create("A", "B").afectacionIva(4).tasaIva(5).proporcionIva(30).build().getProporcionIva());
        Assertions.assertNull(Item.create("A", "B").afectacionIva(TiAfecIVA.GRAVADO_PARCIAL).build().getProporcionIva());
        Assertions.assertNull(Item.create("A", "B").build().getProporcionIva());
        Item noAdmitida = Item.create("A", "B").afectacionIva(1).proporcionIva("cien").build();
        Assertions.assertNull(noAdmitida.getProporcionIva());
    }

    @Test
    public void losAtajosDelIvaEscribenLosTresDatos() {
        Item iva10 = Item.create("A", "B").iva10().build();
        Assertions.assertEquals(TiAfecIVA.GRAVADO, iva10.getAfectacionIva());
        Assertions.assertEquals(BigDecimal.TEN, iva10.getTasaIva());
        Assertions.assertEquals(BigDecimal.valueOf(100), iva10.getProporcionIva());
        Item iva5 = Item.create("A", "B").iva5().build();
        Assertions.assertEquals(BigDecimal.valueOf(5), iva5.getTasaIva());
        Item exento = Item.create("A", "B").exento().build();
        Assertions.assertEquals(TiAfecIVA.EXENTO, exento.getAfectacionIva());
        Assertions.assertEquals(BigDecimal.ZERO, exento.getTasaIva());
        Assertions.assertEquals(BigDecimal.ZERO, exento.getProporcionIva());
        Item exonerado = Item.create("A", "B").exonerado().build();
        Assertions.assertEquals(TiAfecIVA.EXONERADO, exonerado.getAfectacionIva());
        Assertions.assertEquals(BigDecimal.ZERO, exonerado.getProporcionIva());
        // una llamada posterior cambia solo ese dato
        Item cambiado = Item.create("A", "B").iva10().tasaIva(5).build();
        Assertions.assertEquals(TiAfecIVA.GRAVADO, cambiado.getAfectacionIva());
        Assertions.assertEquals(BigDecimal.valueOf(5), cambiado.getTasaIva());
        Assertions.assertEquals(BigDecimal.valueOf(100), cambiado.getProporcionIva());
    }

    // ------------------------------------------------------------------ dSisFact, iTipEmi, iTImp, redondeo

    @Test
    @CasoDeLista("V07")
    public void sistemaDeFacturacion() {
        Assertions.assertEquals(Integer.valueOf(1), Comprobante.factura().build().getSistemaFacturacion());
        Assertions.assertEquals(Integer.valueOf(2), Comprobante.factura().sistemaFacturacion(2).build().getSistemaFacturacion());
        Assertions.assertNull(Comprobante.factura().sistemaFacturacion(70000).build().getSistemaFacturacion());
    }

    @Test
    @CasoDeLista("V08")
    public void tipoDeEmision() {
        Assertions.assertEquals(TTipEmi.NORMAL, Comprobante.notaCredito().build().getTipoEmision());
        Assertions.assertEquals(TTipEmi.CONTINGENCIA, Comprobante.factura().tipoEmision(TTipEmi.CONTINGENCIA).build().getTipoEmision());
        Assertions.assertNull(Comprobante.factura().tipoEmision(9).build().getTipoEmision());
    }

    @Test
    @CasoDeLista("V09")
    public void tipoDeImpuesto() {
        Assertions.assertEquals(TTImp.IVA, Comprobante.notaDebito().build().getTipoImpuesto());
        Assertions.assertEquals(TTImp.RENTA, Comprobante.factura().tipoImpuesto(3).build().getTipoImpuesto());
        Comprobante noAdmitido = Comprobante.factura().tipoImpuesto(9).build();
        Assertions.assertNull(noAdmitido.getTipoImpuesto());
        Assertions.assertEquals("9", noAdmitido.getValoresNoAdmitidos().get("tipoImpuesto"));
        // la otra mitad de la fila (M5-08): en la remisión no se aplica, queda null; cargado, se conserva (DA1)
        Assertions.assertNull(Comprobante.notaRemision().build().getTipoImpuesto());
        Assertions.assertEquals(TTImp.IVA, Comprobante.notaRemision().tipoImpuesto(TTImp.IVA).build().getTipoImpuesto());
    }

    @Test
    @CasoDeLista("V10")
    public void redondeo() {
        Assertions.assertEquals(Boolean.TRUE, Comprobante.factura().build().getRedondeoSedeco());
        Assertions.assertEquals(Boolean.FALSE, Comprobante.factura().redondeoSedeco(false).build().getRedondeoSedeco());
        // la otra mitad de la fila (M5-08): en la remisión no se aplica, queda null; cargado, se conserva (DA1)
        Assertions.assertNull(Comprobante.notaRemision().build().getRedondeoSedeco());
        Assertions.assertEquals(Boolean.TRUE, Comprobante.notaRemision().redondeoSedeco(true).build().getRedondeoSedeco());
    }

    // ------------------------------------------------------------------ dCodSeg

    @Test
    @CasoDeLista("V11")
    public void codigoDeSeguridad() {
        // Given: un builder sin codigoSeguridad
        Comprobante.Builder b = Comprobante.factura();
        // When
        Comprobante uno = b.build();
        Comprobante dos = b.build();
        // Then: nueve dígitos, el mismo en dos lecturas y otro en otro build
        Assertions.assertTrue(uno.getCodigoSeguridad().matches("\\d{9}"), uno.getCodigoSeguridad());
        Assertions.assertNotEquals("000000000", uno.getCodigoSeguridad());
        Assertions.assertSame(uno.getCodigoSeguridad(), uno.getCodigoSeguridad());
        Assertions.assertNotEquals(uno.getCodigoSeguridad(), dos.getCodigoSeguridad());
        Assertions.assertNotEquals(uno, dos);
        // cargado, va lo cargado y dos build dan comprobantes iguales
        Comprobante.Builder fijo = Comprobante.factura().codigoSeguridad("123456789");
        Assertions.assertEquals("123456789", fijo.build().getCodigoSeguridad());
        Assertions.assertEquals(fijo.build(), fijo.build());
    }

    @Test
    public void laFechaDeFirmaSinCargarEsNula() {
        Assertions.assertNull(DatosEntrada.factura().build().getFechaFirma());
    }

    // ------------------------------------------------------------------ cMoneTiPag

    @Test
    @CasoDeLista("V12")
    public void monedaDelPago() {
        // Given: el pago que arma el integrador, sin moneda
        Pago pago = Pago.create(TiTiPago.EFECTIVO).monto(22000).build();
        // When
        Comprobante e = DatosEntrada.factura().moneda(CMondT.PYG).contado(pago).build();
        // Then: el comprobante tiene una instancia nueva con la moneda de la operación; el original no cambia
        Assertions.assertEquals(CMondT.PYG, e.getPagos().get(0).getMoneda());
        Assertions.assertNull(pago.getMoneda());
        Assertions.assertNotSame(pago, e.getPagos().get(0));
        Assertions.assertEquals(pago.getMonto(), e.getPagos().get(0).getMonto());
        // cargada, va la cargada
        Assertions.assertEquals(CMondT.USD, DatosEntrada.factura().contado(Pago.create(1).moneda("USD").build()).build()
                .getPagos().get(0).getMoneda());
        // sin moneda de la operación, nula
        Assertions.assertNull(DatosEntrada.factura().moneda((CMondT) null).contado(pago).build().getPagos().get(0).getMoneda());
    }

    @Test
    public void unaMonedaNoAdmitidaEnUnPagoNoRecibeLaDeLaOperacion() {
        Comprobante e = DatosEntrada.factura().moneda(CMondT.PYG).contado(Pago.create(1).moneda("XYZ").build()).build();
        Assertions.assertNull(e.getPagos().get(0).getMoneda());
        Assertions.assertEquals("XYZ", e.getValoresNoAdmitidos().get("pagos[0].moneda"));
    }

    @Test
    public void monedaDeLosPagosDeLaEntregaInicial() {
        Pago pago = Pago.create(1).monto(5).build();
        Comprobante e = DatosEntrada.factura().moneda(CMondT.USD).credito(Credito.aPlazo("30").entregaInicial(5).build(), pago).build();
        Assertions.assertEquals(CMondT.USD, e.getPagos().get(0).getMoneda());
    }

    // ------------------------------------------------------------------ cMoneCuo y dCuotas

    @Test
    @CasoDeLista("V13")
    public void monedaDeLasCuotas() {
        Credito credito = Credito.enCuotas().cuota(Cuota.create(100, FECHA)).build();
        Comprobante e = DatosEntrada.factura().moneda(CMondT.USD).credito(credito).build();
        Assertions.assertEquals(CMondT.USD, e.getCredito().getMonedaCuotas());
        Assertions.assertNull(credito.getMonedaCuotas());
        Assertions.assertNotSame(credito, e.getCredito());
        Assertions.assertEquals(CMondT.EUR, DatosEntrada.factura().moneda(CMondT.USD)
                .credito(Credito.enCuotas().monedaCuotas(CMondT.EUR).build()).build().getCredito().getMonedaCuotas());
        Assertions.assertNull(DatosEntrada.factura().moneda((CMondT) null).credito(credito).build().getCredito().getMonedaCuotas());
        Comprobante noAdmitida = DatosEntrada.factura().moneda(CMondT.USD).credito(Credito.enCuotas().monedaCuotas("QQQ").build()).build();
        Assertions.assertNull(noAdmitida.getCredito().getMonedaCuotas());
    }

    @Test
    @CasoDeLista("V14")
    public void cantidadDeCuotas() {
        Credito credito = Credito.enCuotas().cuota(Cuota.create(100, FECHA)).cuota(Cuota.create(100, FECHA.plusMonths(1))).build();
        Assertions.assertNull(credito.getCantidadCuotas());
        Assertions.assertEquals(Integer.valueOf(2), DatosEntrada.factura().credito(credito).build().getCredito().getCantidadCuotas());
        Assertions.assertEquals(Integer.valueOf(7), DatosEntrada.factura()
                .credito(Credito.enCuotas().cuota(Cuota.create(1, FECHA)).cantidadCuotas(7).build()).build().getCredito().getCantidadCuotas());
        // sin cuotas, queda sin cargar (lo informa E644)
        Assertions.assertNull(DatosEntrada.factura().credito(Credito.enCuotas().build()).build().getCredito().getCantidadCuotas());
        Assertions.assertNull(DatosEntrada.factura().credito(Credito.aPlazo("30").build()).build().getCredito().getCantidadCuotas());
        Credito generado = Credito.enCuotas(4, 400, FECHA, Period.ofMonths(1)).build();
        Assertions.assertEquals(Integer.valueOf(4), DatosEntrada.factura().credito(generado).build().getCredito().getCantidadCuotas());
    }

    // ------------------------------------------------------------------ objetos del integrador

    @Test
    public void losObjetosQueArmoElIntegradorNoCambian() {
        Item item = Item.create("A", "B").precioUnitario(1).build();
        Pago pago = Pago.create(1).build();
        Credito credito = Credito.enCuotas(2, 100, FECHA, Period.ofMonths(1)).build();
        // el esperado se arma aparte, con los mismos datos, no se copia del ítem (M2-09)
        Item esperado = Item.create("A", "B").precioUnitario(1).build();
        Assertions.assertNotSame(esperado, item);
        DatosEntrada.factura().item(item).contado(pago).build();
        DatosEntrada.factura().credito(credito, pago).build();
        Assertions.assertEquals(esperado, item);
        Assertions.assertEquals(BigDecimal.ZERO, item.getDescuento());
        Assertions.assertNull(item.getRelevanciaMercaderia());
        Assertions.assertNull(pago.getMoneda());
        Assertions.assertTrue(credito.getCuotas().isEmpty());
        Assertions.assertNull(credito.getMonedaCuotas());
        Assertions.assertNull(credito.getCantidadCuotas());
    }

    @Test
    public void laRelevanciaDeLaMercaderiaCargadaLlegaALaFactura() {
        // Given: un ítem con los tres datos de la relevancia cargados (I2-03; M1-24)
        Item conRelevancia = Item.create("A", "B").cantidad(1).relevanciaMercaderia(TcRelMerc.TOLERANCIO_DE_MERMA)
                .cantidadQuiebraMerma("2.5").porcentajeQuiebraMerma(3).build();
        // When: pasa a una factura con items(...)
        Comprobante factura = Comprobante.factura().items(java.util.List.of(conRelevancia)).build();
        // Then: los getters de la factura los devuelven tal cual (JBS-E-75 lo informa validate, DA8)
        Item i = factura.getItems().get(0);
        Assertions.assertEquals(TcRelMerc.TOLERANCIO_DE_MERMA, i.getRelevanciaMercaderia());
        Assertions.assertEquals(new BigDecimal("2.5"), i.getCantidadQuiebraMerma());
        Assertions.assertEquals(BigDecimal.valueOf(3), i.getPorcentajeQuiebraMerma());
        Assertions.assertTrue(factura.getValoresNoAdmitidos().isEmpty());
    }

    @Test
    public void lasNotasTambienRecibenLosValoresPorOmision() {
        for (Comprobante e : new Comprobante[] {Comprobante.notaCredito().build(), Comprobante.notaDebito().build()}) {
            Assertions.assertEquals(TTImp.IVA, e.getTipoImpuesto());
            Assertions.assertEquals(TTipEmi.NORMAL, e.getTipoEmision());
            Assertions.assertEquals(Integer.valueOf(1), e.getSistemaFacturacion());
            Assertions.assertEquals(Boolean.TRUE, e.getRedondeoSedeco());
            Assertions.assertNotNull(e.getCodigoSeguridad());
        }
    }
}
