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

import java.time.LocalDate;
import java.time.Period;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA2-09 (RF2; D30): las fábricas de factura y notas fijan los valores de la tabla (diseño, «Valores que fija cada
 * fábrica»), un test por fila, y los dos caminos al innominado dan objetos iguales.
 */
public class FabricasEntradaTest {

    @Test
    public void lasFabricasDeComprobanteFijanElTipoDeDocumento() {
        Assertions.assertEquals(TTiDE.FACTURA_ELECTRONICA, Comprobante.factura().build().getTipoDocumento());
        Assertions.assertEquals(TTiDE.NOTA_DE_CREDITO_ELECTRONICA, Comprobante.notaCredito().build().getTipoDocumento());
        Assertions.assertEquals(TTiDE.NOTA_DE_DEBITO_ELECTRONICA, Comprobante.notaDebito().build().getTipoDocumento());
    }

    @Test
    public void receptorContribuyente() {
        Receptor r = Receptor.contribuyente(DatosEntrada.RUC_RECEPTOR, TiTipCont.PERSONA_FISICA, "X").build();
        Assertions.assertTrue(r.isContribuyente());
        Assertions.assertEquals(DatosEntrada.RUC_RECEPTOR, r.getRuc());
        Assertions.assertEquals(TiTipCont.PERSONA_FISICA, r.getTipoContribuyente());
        Assertions.assertEquals("X", r.getRazonSocial());
        Assertions.assertEquals(r, Receptor.contribuyente(DatosEntrada.RUC_RECEPTOR, 1, "X").build());
    }

    @Test
    public void receptorNoContribuyente() {
        Receptor r = Receptor.noContribuyente(TiTipDocRec.CEDULA_PARAGUAYA, "7654321", "ANA").build();
        Assertions.assertFalse(r.isContribuyente());
        Assertions.assertEquals(TiTipDocRec.CEDULA_PARAGUAYA, r.getTipoDocumento());
        Assertions.assertEquals("7654321", r.getNumeroDocumento());
        Assertions.assertEquals("ANA", r.getRazonSocial());
        Assertions.assertNull(r.getTipoOperacion());
        Assertions.assertNull(r.getPais());
        Assertions.assertEquals(r, Receptor.noContribuyente(1, "7654321", "ANA").build());
        // en B2F el número puede faltar
        Assertions.assertNull(Receptor.noContribuyente(1, null, "ANA").build().getNumeroDocumento());
    }

    @Test
    public void receptorInnominado() {
        Receptor r = Receptor.innominado().build();
        Assertions.assertFalse(r.isContribuyente());
        Assertions.assertEquals(TiTipDocRec.INNOMINADO, r.getTipoDocumento());
        Assertions.assertEquals("0", r.getNumeroDocumento());
        Assertions.assertEquals("Sin Nombre", r.getRazonSocial());
        Assertions.assertEquals(TiTiOpe.B2C, r.getTipoOperacion());
        Assertions.assertEquals(PaisType.PRY, r.getPais());
    }

    @Test
    public void losDosCaminosAlInnominadoDanObjetosIguales() {
        Receptor porFabrica = Receptor.innominado().build();
        Assertions.assertEquals(porFabrica, Receptor.noContribuyente(TiTipDocRec.INNOMINADO, null, null).build());
        Assertions.assertEquals(porFabrica, Receptor.noContribuyente(5, null, null).build());
        Assertions.assertEquals(porFabrica.hashCode(), Receptor.noContribuyente(5, " ", "").build().hashCode());
    }

    @Test
    public void elInnominadoConservaUnNumeroOUnNombreDistintoYSePuedeCambiar() {
        Receptor r = Receptor.noContribuyente(5, "123", "PEDRO").tipoOperacion(TiTiOpe.B2B).pais("ARG").build();
        Assertions.assertEquals("123", r.getNumeroDocumento());
        Assertions.assertEquals("PEDRO", r.getRazonSocial());
        Assertions.assertEquals(TiTiOpe.B2B, r.getTipoOperacion());
        Assertions.assertEquals(PaisType.ARG, r.getPais());
    }

    @Test
    public void documentoAsociadoElectronicoEImpreso() {
        DocumentoAsociado e = DocumentoAsociado.electronico("CDC");
        Assertions.assertTrue(e.isElectronico());
        Assertions.assertFalse(e.isImpreso());
        Assertions.assertEquals("CDC", e.getCdc());
        DocumentoAsociado i = DocumentoAsociado.impreso("12345678", 1, 2, 3, TiTIpoDoc.FACTURA, LocalDate.of(2026, 1, 1));
        Assertions.assertTrue(i.isImpreso());
        Assertions.assertFalse(i.isElectronico());
        Assertions.assertEquals("12345678", i.getTimbrado());
        Assertions.assertEquals(TiTIpoDoc.FACTURA, i.getTipoDocumentoImpreso());
        Assertions.assertEquals(LocalDate.of(2026, 1, 1), i.getFecha());
        Assertions.assertNull(i.getCdc());
    }

    @Test
    public void creditoAPlazoYEnCuotas() {
        Credito plazo = Credito.aPlazo(" 30 dias ").build();
        Assertions.assertFalse(plazo.isEnCuotas());
        Assertions.assertEquals("30 dias", plazo.getPlazo());
        Assertions.assertFalse(plazo.isCuotasGeneradas());
        Assertions.assertTrue(Credito.enCuotas().build().isEnCuotas());
        Assertions.assertFalse(Credito.enCuotas().build().isCuotasGeneradas());
        Credito generado = Credito.enCuotas(3, 100, LocalDate.of(2026, 1, 1), Period.ofMonths(1)).build();
        Assertions.assertTrue(generado.isEnCuotas());
        Assertions.assertTrue(generado.isCuotasGeneradas());
    }

    @Test
    public void laCondicionDePagoReemplazaLaAnterior() {
        Comprobante contadoEfectivo = DatosEntrada.factura().contadoEfectivo().build();
        Assertions.assertTrue(contadoEfectivo.isContado());
        Assertions.assertTrue(contadoEfectivo.isContadoEfectivo());
        Assertions.assertFalse(contadoEfectivo.isCredito());
        Assertions.assertTrue(contadoEfectivo.getPagos().isEmpty());
        Comprobante credito = DatosEntrada.factura().credito(Credito.aPlazo("30").build()).build();
        Assertions.assertTrue(credito.isCredito());
        Assertions.assertFalse(credito.isContado());
        Assertions.assertTrue(credito.getPagos().isEmpty());
        Comprobante contado = DatosEntrada.factura().contadoEfectivo().contado(Pago.create(1).build(), null).build();
        Assertions.assertTrue(contado.isContado());
        Assertions.assertFalse(contado.isContadoEfectivo());
        Assertions.assertEquals(1, contado.getPagos().size());
        Assertions.assertNull(contado.getCredito());
        Comprobante sinCondicion = Comprobante.factura().build();
        Assertions.assertFalse(sinCondicion.isContado());
        Assertions.assertFalse(sinCondicion.isCredito());
        Assertions.assertFalse(sinCondicion.isContadoEfectivo());
        Pago[] nulos = null;
        Assertions.assertTrue(Comprobante.factura().contado(nulos).build().getPagos().isEmpty());
    }

    @Test
    public void losMetodosDeListaAcumulanEIgnoranElNulo() {
        Comprobante e = Comprobante.factura().item(DatosEntrada.item()).item(null).items(null)
                .items(java.util.Arrays.asList(DatosEntrada.item(), null)).documentoAsociado(null)
                .documentoAsociado(DocumentoAsociado.electronico("A")).documentoAsociado(DocumentoAsociado.electronico("B"))
                .build();
        Assertions.assertEquals(2, e.getItems().size());
        Assertions.assertEquals(2, e.getDocumentosAsociados().size());
        Assertions.assertEquals("B", e.getDocumentosAsociados().get(1).getCdc());
        Emisor em = Emisor.create().actividad(null).actividad("1", "A").actividad(ActividadEconomica.create("2", "B")).build();
        Assertions.assertEquals(2, em.getActividades().size());
    }

    @Test
    public void itemCreateDesdeOtroCopiaTodosLosDatos() {
        // Given: un ítem con todos sus datos, uno de ellos no admitido
        Item base = Item.create("A", "B").unidadMedida(TcUniMed.kg).cantidad("1.5").precioUnitario(100)
                .tipoCambio("7000").afectacionIva(4).tasaIva(5).proporcionIva(30).descuento(1).descuentoGlobal(2)
                .anticipo(3).anticipoGlobal(4).cdcAnticipo("CDC").partidaArancelaria(12).ncm(1234).gtin(789L)
                .gtinPaquete("7890").paisOrigen("BRA").info("INFO").relevanciaMercaderia(1).cantidadQuiebraMerma(0)
                .porcentajeQuiebraMerma("0.5").build();
        Item conNoAdmitido = Item.create(base).gtin("78A").build();
        // When
        Item copia = Item.create(base).build();
        // Then: igual en todo; y un cambio en el builder derivado no toca el original
        Assertions.assertEquals(base, copia);
        Assertions.assertEquals(conNoAdmitido, Item.create(conNoAdmitido).build());
        Assertions.assertEquals("78A", Item.create(conNoAdmitido).build().getValoresNoAdmitidos().get("gtin"));
        Assertions.assertEquals(java.math.BigDecimal.ONE, Item.create(base).cantidad(1).build().getCantidad());
        Assertions.assertEquals(new java.math.BigDecimal("1.5"), base.getCantidad());
    }

    @Test
    public void elTipoDeCambioGlobalYElPorItemSeReemplazan() {
        Comprobante porItem = Comprobante.factura().tipoCambio(7000).tipoCambioPorItem().build();
        Assertions.assertTrue(porItem.isTipoCambioPorItem());
        Assertions.assertNull(porItem.getTipoCambio());
        Comprobante global = Comprobante.factura().tipoCambioPorItem().tipoCambio("7000.5").build();
        Assertions.assertFalse(global.isTipoCambioPorItem());
        Assertions.assertEquals(new java.math.BigDecimal("7000.5"), global.getTipoCambio());
        // null o vacío no tocan la marca de cambio por ítem, en ninguna firma (I2-02, DA2)
        java.math.BigDecimal nulo = null;
        String textoNulo = null;
        Assertions.assertTrue(Comprobante.factura().tipoCambioPorItem().tipoCambio(nulo).build().isTipoCambioPorItem());
        Assertions.assertTrue(Comprobante.factura().tipoCambioPorItem().tipoCambio(textoNulo).build().isTipoCambioPorItem());
        Assertions.assertTrue(Comprobante.factura().tipoCambioPorItem().tipoCambio("").build().isTipoCambioPorItem());
        Assertions.assertTrue(Comprobante.factura().tipoCambioPorItem().tipoCambio("   ").build().isTipoCambioPorItem());
        // un valor no admitido sí la quita, igual que uno cargado; la firma long siempre carga un valor
        Comprobante noAdmitido = Comprobante.factura().tipoCambioPorItem().tipoCambio("7.000,5").build();
        Assertions.assertFalse(noAdmitido.isTipoCambioPorItem());
        Assertions.assertEquals("7.000,5", noAdmitido.getValoresNoAdmitidos().get("tipoCambio"));
        Assertions.assertFalse(Comprobante.factura().tipoCambioPorItem().tipoCambio(7000).build().isTipoCambioPorItem());
        // null después de un global lo deja sin cargar, sin marcar el cambio por ítem
        Comprobante vaciado = Comprobante.factura().tipoCambio(7000).tipoCambio(nulo).build();
        Assertions.assertNull(vaciado.getTipoCambio());
        Assertions.assertFalse(vaciado.isTipoCambioPorItem());
    }
}
