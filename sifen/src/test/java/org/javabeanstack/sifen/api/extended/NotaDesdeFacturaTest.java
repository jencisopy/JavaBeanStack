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
import java.time.LocalDateTime;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA2-06 (RF15; D20, D32, D33, D43): la nota de crédito o de débito desde la factura copia solo lo que dice la tabla
 * (diseño, «Nota desde la factura»), fila por fila, y una factura nula es un error de uso
 * con el mensaje de la tabla «Excepciones».
 */
public class NotaDesdeFacturaTest {
    private static final String CDC = "01045678901001001000000122026031010000001239";

    /** Una factura con todo lo que la nota no debe copiar. */
    private static Comprobante facturaCompleta() {
        return DatosEntrada.factura()
                .serie("AB")
                .tipoImpuesto(TTImp.IVA_RENTA)
                .moneda(CMondT.USD)
                .tipoCambio("7300.5")
                .infoEmisor("INFO EMISOR")
                .infoFisco("INFO FISCO")
                .fechaFirma(LocalDateTime.of(2026, 3, 10, 10, 0))
                .motivo(TiMotEmi.DEVOLUCION)
                .comision(10)
                .redondeoSedeco(false)
                .fechaEmisionRemision(LocalDate.of(2026, 3, 12))
                .documentoAsociado(DocumentoAsociado.electronico("OTRO"))
                .build();
    }

    @Test
    public void seCopianElEmisorYElReceptorComoLosMismosObjetos() {
        Comprobante f = facturaCompleta();
        Comprobante nota = Comprobante.notaCredito(f, CDC).build();
        Assertions.assertSame(f.getEmisor(), nota.getEmisor());
        Assertions.assertSame(f.getReceptor(), nota.getReceptor());
    }

    @Test
    public void seCopianElTipoDeImpuestoLaMonedaYElTipoDeCambio() {
        Comprobante f = facturaCompleta();
        Comprobante nota = Comprobante.notaCredito(f, CDC).build();
        Assertions.assertEquals(TTImp.IVA_RENTA, nota.getTipoImpuesto());
        Assertions.assertEquals(CMondT.USD, nota.getMoneda());
        Assertions.assertEquals(new BigDecimal("7300.5"), nota.getTipoCambio());
        Assertions.assertFalse(nota.isTipoCambioPorItem());
    }

    @Test
    public void seCopiaLaMarcaDeCambioPorItem() {
        Comprobante f = DatosEntrada.factura().moneda(CMondT.USD).tipoCambioPorItem().build();
        Comprobante nota = Comprobante.notaDebito(f, CDC).build();
        Assertions.assertTrue(nota.isTipoCambioPorItem());
        Assertions.assertNull(nota.getTipoCambio());
    }

    @Test
    public void seAgregaElDocumentoAsociadoElectronicoConElCdc() {
        Comprobante nota = Comprobante.notaCredito(facturaCompleta(), CDC).build();
        Assertions.assertEquals(1, nota.getDocumentosAsociados().size());
        Assertions.assertTrue(nota.getDocumentosAsociados().get(0).isElectronico());
        Assertions.assertEquals(CDC, nota.getDocumentosAsociados().get(0).getCdc());
        // CDC nulo: el documento asociado queda sin CDC (lo informa H004)
        Comprobante sinCdc = Comprobante.notaCredito(facturaCompleta(), null).build();
        Assertions.assertNull(sinCdc.getDocumentosAsociados().get(0).getCdc());
    }

    @Test
    public void elTipoDeDocumentoEsElDeLaNota() {
        Assertions.assertEquals(TTiDE.NOTA_DE_CREDITO_ELECTRONICA, Comprobante.notaCredito(facturaCompleta(), CDC).build().getTipoDocumento());
        Assertions.assertEquals(TTiDE.NOTA_DE_DEBITO_ELECTRONICA, Comprobante.notaDebito(facturaCompleta(), CDC).build().getTipoDocumento());
    }

    @Test
    public void noSeCopianTimbradoNumeracionSerieNiFechaDeEmision() {
        Comprobante nota = Comprobante.notaCredito(facturaCompleta(), CDC).build();
        Assertions.assertNull(nota.getNumeroTimbrado());
        Assertions.assertNull(nota.getInicioTimbrado());
        Assertions.assertNull(nota.getEstablecimiento());
        Assertions.assertNull(nota.getPunto());
        Assertions.assertNull(nota.getNumero());
        Assertions.assertNull(nota.getSerie());
        Assertions.assertNull(nota.getFechaEmision());
    }

    @Test
    public void noSeCopianElTipoDeTransaccionNiElIndicadorDePresencia() {
        Comprobante nota = Comprobante.notaCredito(facturaCompleta(), CDC).build();
        Assertions.assertNull(nota.getTipoTransaccion());
        Assertions.assertNull(nota.getIndicadorPresencia());
        Assertions.assertNull(nota.getDescripcionPresencia());
    }

    @Test
    public void noSeCopianLaCondicionLosPagosNiElCredito() {
        Comprobante nota = Comprobante.notaCredito(facturaCompleta(), CDC).build();
        Assertions.assertFalse(nota.isContado());
        Assertions.assertFalse(nota.isCredito());
        Assertions.assertTrue(nota.getPagos().isEmpty());
        Assertions.assertNull(nota.getCredito());
    }

    @Test
    public void noSeCopianLosItems() {
        Assertions.assertTrue(Comprobante.notaCredito(facturaCompleta(), CDC).build().getItems().isEmpty());
    }

    @Test
    public void noSeCopianElMotivoLosTextosElCodigoDeSeguridadNiLaFechaDeFirma() {
        Comprobante f = facturaCompleta();
        Comprobante nota = Comprobante.notaCredito(f, CDC).build();
        Assertions.assertNull(nota.getMotivo());
        Assertions.assertNull(nota.getInfoEmisor());
        Assertions.assertNull(nota.getInfoFisco());
        Assertions.assertNull(nota.getFechaFirma());
        Assertions.assertNotEquals(f.getCodigoSeguridad(), nota.getCodigoSeguridad());
    }

    @Test
    public void noSeCopianLaComisionElRedondeoNiLosDocumentosAsociadosDeLaFactura() {
        Comprobante nota = Comprobante.notaCredito(facturaCompleta(), CDC).build();
        Assertions.assertNull(nota.getComision());
        // el redondeo de la factura era false: la nota tiene el valor por omisión
        Assertions.assertEquals(Boolean.TRUE, nota.getRedondeoSedeco());
        Assertions.assertNull(nota.getFechaEmisionRemision());
        Assertions.assertEquals(CDC, nota.getDocumentosAsociados().get(0).getCdc());
        Assertions.assertEquals(1, nota.getDocumentosAsociados().size());
    }

    /**
     * Fila «Comisión, redondeo, transporte y documentos asociados de la factura» de CA2-06 (M4-04): una factura con
     * transporte, vendedor y los datos de la remisión da una nota sin ninguno de ellos (D33).
     */
    @Test
    public void noSeCopianElTransporteElVendedorNiLosDatosDeLaRemision() {
        Comprobante f = DatosEntrada.factura()
                .transporte(Transporte.create(1, 1).salida(Local.create("CALLE FICTICIA", DatosEntrada.ubicacion()).build())
                        .build())
                .vendedor(Vendedor.noContribuyente(1, "2345678", "VENDEDOR FICTICIO").build())
                .motivoTraslado(1).descripcionMotivoTraslado("TEXTO").responsableEmision(1).kilometros(25)
                .fechaFactura(LocalDate.of(2026, 3, 11))
                .build();
        Assertions.assertNotNull(f.getTransporte());
        Assertions.assertNotNull(f.getVendedor());
        for (Comprobante nota : new Comprobante[] {Comprobante.notaCredito(f, CDC).build(), Comprobante.notaDebito(f, CDC).build()}) {
            Assertions.assertNull(nota.getTransporte());
            Assertions.assertNull(nota.getVendedor());
            Assertions.assertNull(nota.getMotivoTraslado());
            Assertions.assertNull(nota.getDescripcionMotivoTraslado());
            Assertions.assertNull(nota.getResponsableEmision());
            Assertions.assertNull(nota.getKilometros());
            Assertions.assertNull(nota.getFechaFactura());
        }
    }

    @Test
    public void notaTotalConLosItemsDeLaFactura() {
        Comprobante f = DatosEntrada.factura().item(Item.create("P002", "OTRO").cantidad(1).precioUnitario(5000).iva5().build()).build();
        Comprobante nota = Comprobante.notaCredito(f, CDC).motivo(TiMotEmi.DEVOLUCION).items(f.getItems()).build();
        Assertions.assertEquals(f.getItems(), nota.getItems());
    }

    @Test
    public void notaParcialDerivandoUnItemDeLaFactura() {
        Comprobante f = facturaCompleta();
        Item original = f.getItems().get(0);
        Comprobante nota = Comprobante.notaCredito(f, CDC).item(Item.create(original).cantidad(1).build()).build();
        Item parcial = nota.getItems().get(0);
        Assertions.assertEquals(BigDecimal.ONE, parcial.getCantidad());
        Assertions.assertEquals(original.getPrecioUnitario(), parcial.getPrecioUnitario());
        Assertions.assertEquals(original.getCodigo(), parcial.getCodigo());
        Assertions.assertEquals(original.getAfectacionIva(), parcial.getAfectacionIva());
        Assertions.assertEquals(BigDecimal.valueOf(2), original.getCantidad());
    }

    @Test
    public void todoSePuedeCambiarDespuesEnElBuilder() {
        Comprobante nota = Comprobante.notaCredito(facturaCompleta(), CDC).moneda(CMondT.PYG).emisor(null).build();
        Assertions.assertEquals(CMondT.PYG, nota.getMoneda());
        Assertions.assertNull(nota.getEmisor());
    }

    @Test
    public void unaMonedaNoAdmitidaDeLaFacturaSeCopiaComoNoAdmitida() {
        Comprobante f = DatosEntrada.factura().moneda("XYZ").build();
        Comprobante nota = Comprobante.notaCredito(f, CDC).build();
        Assertions.assertNull(nota.getMoneda());
        Assertions.assertEquals("XYZ", nota.getValoresNoAdmitidos().get("moneda"));
    }

    @Test
    public void unTipoDeImpuestoNoAdmitidoDeLaFacturaSeCopiaComoNoAdmitidoYNoRecibeIva() {
        Comprobante f = DatosEntrada.factura().tipoImpuesto(9).build();
        Comprobante nota = Comprobante.notaDebito(f, CDC).build();
        Assertions.assertNull(nota.getTipoImpuesto());
        Assertions.assertEquals("9", nota.getValoresNoAdmitidos().get("tipoImpuesto"));
    }

    @Test
    public void unTipoDeCambioNoAdmitidoDeLaFacturaSeCopiaComoNoAdmitido() {
        Comprobante f = DatosEntrada.factura().moneda(CMondT.USD).tipoCambio("7.300,5").build();
        Comprobante nota = Comprobante.notaCredito(f, CDC).build();
        Assertions.assertNull(nota.getTipoCambio());
        Assertions.assertEquals("7.300,5", nota.getValoresNoAdmitidos().get("tipoCambio"));
        Assertions.assertFalse(nota.isTipoCambioPorItem());
    }
}
