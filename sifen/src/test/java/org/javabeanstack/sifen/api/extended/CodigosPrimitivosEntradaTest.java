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
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TTipReg;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiCondAnt;
import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiForProPa;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * CA2-04 (RF12; D13, D26, D27): las firmas con enum siguen, las sobrecargas con el código del MT dan
 * lo mismo, un {@code Integer} nulo es «no cargado», y un código desconocido o un número fuera del rango del modelo
 * dejan el getter en {@code null} y el valor original en {@code getValoresNoAdmitidos()}, con su ruta en
 * {@code Comprobante}. Un caso por sobrecarga de los doce tipos de la factura y las notas.
 */
public class CodigosPrimitivosEntradaTest {
    private static final LocalDate FECHA = LocalDate.of(2026, 1, 1);

    @Test
    public void laFirmaConEnumYLaDelCodigoDanLoMismo() {
        Comprobante conEnum = DatosEntrada.factura().moneda(CMondT.PYG).build();
        Comprobante conCodigo = DatosEntrada.factura().moneda("pyg").build();
        Assertions.assertEquals(CMondT.PYG, conCodigo.getMoneda());
        Assertions.assertEquals(conEnum, conCodigo);
    }

    @Test
    public void unIntegerNuloEsNoCargado() {
        Integer nulo = null;
        Item i = Item.create("A", "B").unidadMedida(nulo).afectacionIva(nulo).partidaArancelaria(nulo).build();
        Assertions.assertEquals(TcUniMed.UNI, i.getUnidadMedida());
        Assertions.assertNull(i.getAfectacionIva());
        Assertions.assertNull(i.getPartidaArancelaria());
        Assertions.assertTrue(i.getValoresNoAdmitidos().isEmpty());
        String nada = null;
        Comprobante e = Comprobante.factura().tipoImpuesto(nulo).moneda(nada).build();
        Assertions.assertEquals(TTImp.IVA, e.getTipoImpuesto());
        Assertions.assertNull(e.getMoneda());
        Assertions.assertTrue(e.getValoresNoAdmitidos().isEmpty());
    }

    @Test
    public void unCodigoDesconocidoQuedaComoValorNoAdmitidoConSuRuta() {
        // Given: una moneda que no existe en la factura y en un pago
        Comprobante e = DatosEntrada.factura().moneda("XYZ").contado(Pago.create(1).moneda("ABC").monto(1).build()).build();
        // Then: el getter es nulo y el valor original queda con la ruta de la entrada
        Assertions.assertNull(e.getMoneda());
        Assertions.assertNull(e.getPagos().get(0).getMoneda());
        Assertions.assertEquals("XYZ", e.getValoresNoAdmitidos().get("moneda"));
        Assertions.assertEquals("ABC", e.getValoresNoAdmitidos().get("pagos[0].moneda"));
    }

    @Test
    public void unDistritoDe40000QuedaComoValorNoAdmitidoConSuRuta() {
        // Given: un distrito que no cabe en el short de Tg* (cDisRec)
        Ubicacion u = Ubicacion.create(TDepartamento.CAPITAL, 40000, "X", 1, "Y");
        Comprobante e = DatosEntrada.factura().receptor(Receptor.contribuyente("1", 1, "X").ubicacion(u).build()).build();
        // Then
        Assertions.assertNull(u.getDistrito());
        Assertions.assertEquals(Map.of("distrito", "40000"), u.getValoresNoAdmitidos());
        Assertions.assertEquals("40000", e.getValoresNoAdmitidos().get("receptor.ubicacion.distrito"));
        Assertions.assertEquals(Integer.valueOf(32767), Ubicacion.create(1, 32767, "X", 1, "Y").getDistrito());
        Assertions.assertTrue(Ubicacion.create(1, 32767, "X", 1, "Y").getValoresNoAdmitidos().isEmpty());
    }

    @Test
    public void unCodigoQueNoCabeEnUnShortNoSeConfundeConOtro() {
        // (short) 65537 sería 1: tiene que quedar como no admitido, no como PERSONA_FISICA
        Emisor e = Emisor.create().tipoContribuyente(65537).build();
        Assertions.assertNull(e.getTipoContribuyente());
        Assertions.assertEquals("65537", e.getValoresNoAdmitidos().get("tipoContribuyente"));
    }

    @Test
    public void laRutaCompletaReuneLosValoresDeTodosLosObjetos() {
        Comprobante e = DatosEntrada.factura()
                .emisor(Emisor.create().ubicacion(Ubicacion.create(99, 1, "X")).build())
                .item(Item.create("A", "B").unidadMedida(9999).build())
                .contado(Pago.create(3).tarjeta(PagoTarjeta.create(98, 1).build()).build())
                .credito(Credito.enCuotas().cuota(Cuota.create("x", FECHA)).build())
                .documentoAsociado(DocumentoAsociado.impreso("1", 1, 1, 1, 99, FECHA))
                .build();
        Map<String, String> m = e.getValoresNoAdmitidos();
        Assertions.assertEquals("99", m.get("emisor.ubicacion.departamento"));
        Assertions.assertEquals("9999", m.get("items[1].unidadMedida"));
        Assertions.assertEquals("x", m.get("credito.cuotas[0].monto"));
        Assertions.assertEquals("99", m.get("documentosAsociados[0].tipoDocumentoImpreso"));
        // credito(...) reemplazó al contado: el pago con tarjeta ya no está
        Assertions.assertFalse(m.containsKey("pagos[0].tarjeta.denominacion"));
        Comprobante conTarjeta = DatosEntrada.factura().contado(Pago.create(3).tarjeta(PagoTarjeta.create(98, 1).build()).build()).build();
        Assertions.assertEquals("98", conTarjeta.getValoresNoAdmitidos().get("pagos[0].tarjeta.denominacion"));
    }

    // ------------------------------------------------------------------ una fila por sobrecarga

    /**
     * Cada sobrecarga con el código del MT: el código válido da la constante, y uno desconocido deja el valor
     * original con la ruta de la entrada.
     */
    static Stream<Arguments> sobrecargas() {
        return Stream.of(
                fila("tipoEmision", TTipEmi.NORMAL, c -> Comprobante.factura().tipoEmision(c).build(), Comprobante::getTipoEmision, 1),
                fila("tipoTransaccion", TTipTra.MIXTO, c -> Comprobante.factura().tipoTransaccion(c).build(), Comprobante::getTipoTransaccion, 3),
                fila("tipoImpuesto", TTImp.ISC, c -> Comprobante.factura().tipoImpuesto(c).build(), Comprobante::getTipoImpuesto, 2),
                fila("condicionAnticipo", TiCondAnt.ANTICIPO_GLOBAL, c -> Comprobante.factura().condicionAnticipo(c).build(), Comprobante::getCondicionAnticipo, 1),
                fila("indicadorPresencia", TiIndPres.OTRO, c -> Comprobante.factura().indicadorPresencia(c).build(), Comprobante::getIndicadorPresencia, 9),
                fila("motivo", TiMotEmi.DEVOLUCION, c -> Comprobante.notaCredito().motivo(c).build(), Comprobante::getMotivo, 2),
                fila("emisor.tipoContribuyente", TiTipCont.PERSONA_FISICA, c -> conEmisor(Emisor.create().tipoContribuyente(c).build()), e -> e.getEmisor().getTipoContribuyente(), 1),
                fila("emisor.tipoRegimen", TTipReg.getByVal((short) 1), c -> conEmisor(Emisor.create().tipoRegimen(c).build()), e -> e.getEmisor().getTipoRegimen(), 1),
                fila("emisor.ubicacion.departamento", TDepartamento.CAPITAL, c -> conEmisor(Emisor.create().ubicacion(Ubicacion.create(c, 1, "X")).build()), e -> e.getEmisor().getUbicacion().getDepartamento(), 1),
                fila("receptor.tipoContribuyente", TiTipCont.PERSONA_JURIDICA, c -> conReceptor(Receptor.contribuyente("1", c, "X").build()), e -> e.getReceptor().getTipoContribuyente(), 2),
                fila("receptor.tipoDocumento", TiTipDocRec.PASAPORTE, c -> conReceptor(Receptor.noContribuyente(c, "1", "X").build()), e -> e.getReceptor().getTipoDocumento(), 2),
                fila("receptor.tipoOperacion", TiTiOpe.B2G, c -> conReceptor(Receptor.contribuyente("1", 1, "X").tipoOperacion(c).build()), e -> e.getReceptor().getTipoOperacion(), 3),
                fila("items[1].unidadMedida", TcUniMed.kg, c -> conItem(Item.create("A", "B").unidadMedida(c).build()), e -> e.getItems().get(1).getUnidadMedida(), 83),
                fila("items[1].afectacionIva", TiAfecIVA.EXENTO, c -> conItem(Item.create("A", "B").afectacionIva(c).build()), e -> e.getItems().get(1).getAfectacionIva(), 3),
                fila("items[1].relevanciaMercaderia", TcRelMerc.TOLERANCIO_DE_MERMA, c -> conItem(Item.create("A", "B").relevanciaMercaderia(c).build()), e -> e.getItems().get(1).getRelevanciaMercaderia(), 2),
                fila("pagos[0].tipo", TiTiPago.CHEQUE, c -> conPago(Pago.create(c).build()), e -> e.getPagos().get(0).getTipo(), 2),
                fila("pagos[0].tarjeta.denominacion", TiDenTarj.VISA, c -> conPago(Pago.create(3).tarjeta(PagoTarjeta.create(c, 1).build()).build()), e -> e.getPagos().get(0).getTarjeta().getDenominacion(), 1),
                fila("pagos[0].tarjeta.formaProcesamiento", TiForProPa.POS, c -> conPago(Pago.create(3).tarjeta(PagoTarjeta.create(1, c).build()).build()), e -> e.getPagos().get(0).getTarjeta().getFormaProcesamiento(), 1),
                fila("documentosAsociados[0].tipoDocumentoImpreso", TiTIpoDoc.NOTA_DE_CREDITO, c -> Comprobante.notaCredito().documentoAsociado(DocumentoAsociado.impreso("1", 1, 1, 1, c, FECHA)).build(), e -> e.getDocumentosAsociados().get(0).getTipoDocumentoImpreso(), 2),
                fila("documentosAsociados[0].tipoDocumentoImpreso", TiTIpoDoc.FACTURA, c -> Comprobante.notaCredito().documentoAsociado(DocumentoAsociado.impreso("1", "1", "1", "1", c, FECHA)).build(), e -> e.getDocumentosAsociados().get(0).getTipoDocumentoImpreso(), 1));
    }

    static Stream<Arguments> sobrecargasAlfabeticas() {
        return Stream.of(
                filaTexto("moneda", CMondT.USD, c -> Comprobante.factura().moneda(c).build(), Comprobante::getMoneda, "usd"),
                filaTexto("receptor.pais", PaisType.ARG, c -> conReceptor(Receptor.contribuyente("1", 1, "X").pais(c).build()), e -> e.getReceptor().getPais(), " arg "),
                filaTexto("items[1].paisOrigen", PaisType.BRA, c -> conItem(Item.create("A", "B").paisOrigen(c).build()), e -> e.getItems().get(1).getPaisOrigen(), "Bra"),
                filaTexto("pagos[0].moneda", CMondT.USD, c -> conPago(Pago.create(1).moneda(c).build()), e -> e.getPagos().get(0).getMoneda(), "USD"),
                filaTexto("credito.monedaCuotas", CMondT.EUR, c -> DatosEntrada.factura().credito(Credito.enCuotas().monedaCuotas(c).build()).build(), e -> e.getCredito().getMonedaCuotas(), "eur"));
    }

    private static Arguments fila(String ruta, Object esperado, Function<Integer, Comprobante> armar,
            Function<Comprobante, Object> leer, int codigo) {
        return Arguments.of(ruta, esperado, armar, leer, codigo);
    }

    private static Arguments filaTexto(String ruta, Object esperado, Function<String, Comprobante> armar,
            Function<Comprobante, Object> leer, String codigo) {
        return Arguments.of(ruta, esperado, armar, leer, codigo);
    }

    private static Comprobante conEmisor(Emisor e) {
        return DatosEntrada.factura().emisor(e).build();
    }

    private static Comprobante conReceptor(Receptor r) {
        return DatosEntrada.factura().receptor(r).build();
    }

    private static Comprobante conItem(Item i) {
        return DatosEntrada.factura().item(i).build();
    }

    private static Comprobante conPago(Pago p) {
        return DatosEntrada.factura().contado(p).build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("sobrecargas")
    public void elCodigoNumericoDaLaConstanteYElDesconocidoQuedaNoAdmitido(String ruta, Object esperado,
            Function<Integer, Comprobante> armar, Function<Comprobante, Object> leer, int codigo) {
        // Given / When: el código válido
        Comprobante valido = armar.apply(codigo);
        // Then: la constante, sin valores no admitidos
        Assertions.assertEquals(esperado, leer.apply(valido));
        Assertions.assertFalse(valido.getValoresNoAdmitidos().containsKey(ruta));
        // Given / When: un código que no existe
        Comprobante desconocido = armar.apply(30000);
        // Then: getter nulo y el valor original con su ruta
        Assertions.assertNull(leer.apply(desconocido));
        Assertions.assertEquals("30000", desconocido.getValoresNoAdmitidos().get(ruta), desconocido.getValoresNoAdmitidos().toString());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("sobrecargasAlfabeticas")
    public void elCodigoAlfabeticoDaLaConstanteYElDesconocidoQuedaNoAdmitido(String ruta, Object esperado,
            Function<String, Comprobante> armar, Function<Comprobante, Object> leer, String codigo) {
        Comprobante valido = armar.apply(codigo);
        Assertions.assertEquals(esperado, leer.apply(valido));
        Assertions.assertFalse(valido.getValoresNoAdmitidos().containsKey(ruta));
        Comprobante desconocido = armar.apply("QQQ");
        Assertions.assertNull(leer.apply(desconocido));
        Assertions.assertEquals("QQQ", desconocido.getValoresNoAdmitidos().get(ruta));
    }

    // ------------------------------------------------------------------ números que no son importes (D27)

    /** Los números que van a un {@code short} de {@code Tg*}: 32767 cabe, 32768 es un valor no admitido. */
    static Stream<Arguments> numerosCortos() {
        return Stream.of(
                filaNumero("sistemaFacturacion", n -> Comprobante.factura().sistemaFacturacion(n).build(), Comprobante::getSistemaFacturacion),
                filaNumero("emisor.dv", n -> conEmisor(Emisor.create().dv(n).build()), e -> e.getEmisor().getDv()),
                filaNumero("emisor.ubicacion.distrito", n -> conEmisor(Emisor.create().ubicacion(Ubicacion.create(1, n, "X", 1, "Y")).build()), e -> e.getEmisor().getUbicacion().getDistrito()),
                filaNumero("receptor.dv", n -> conReceptor(Receptor.contribuyente("1", 1, "X").dv(n).build()), e -> e.getReceptor().getDv()),
                filaNumero("items[1].partidaArancelaria", n -> conItem(Item.create("A", "B").partidaArancelaria(n).build()), e -> e.getItems().get(1).getPartidaArancelaria()),
                filaNumero("pagos[0].tarjeta.dvProcesadora", n -> conPago(Pago.create(3).tarjeta(PagoTarjeta.create(1, 1).dvProcesadora(n).build()).build()), e -> e.getPagos().get(0).getTarjeta().getDvProcesadora()),
                filaNumero("pagos[0].tarjeta.ultimosDigitos", n -> conPago(Pago.create(3).tarjeta(PagoTarjeta.create(1, 1).ultimosDigitos(n).build()).build()), e -> e.getPagos().get(0).getTarjeta().getUltimosDigitos()),
                filaNumero("credito.cantidadCuotas", n -> DatosEntrada.factura().credito(Credito.enCuotas().cantidadCuotas(n).build()).build(), e -> e.getCredito().getCantidadCuotas()));
    }

    private static Arguments filaNumero(String ruta, Function<Integer, Comprobante> armar, Function<Comprobante, Object> leer) {
        return Arguments.of(ruta, armar, leer);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("numerosCortos")
    public void unNumeroQueNoCabeEnElShortDelModeloEsUnValorNoAdmitido(String ruta, Function<Integer, Comprobante> armar,
            Function<Comprobante, Object> leer) {
        Comprobante cabe = armar.apply(32767);
        Assertions.assertEquals(Integer.valueOf(32767), leer.apply(cabe));
        Assertions.assertFalse(cabe.getValoresNoAdmitidos().containsKey(ruta));
        Comprobante noCabe = armar.apply(32768);
        Assertions.assertNull(leer.apply(noCabe));
        Assertions.assertEquals("32768", noCabe.getValoresNoAdmitidos().get(ruta));
        Comprobante negativo = armar.apply(-40000);
        Assertions.assertEquals("-40000", negativo.getValoresNoAdmitidos().get(ruta));
    }

    @Test
    public void losNumerosQueVanAUnIntOLongCabenSiempre() {
        Comprobante e = DatosEntrada.factura().timbrado(Integer.MAX_VALUE, FECHA)
                .item(Item.create("A", "B").ncm(Integer.MAX_VALUE).build())
                .contado(Pago.create(3).tarjeta(PagoTarjeta.create(1, 1).codigoAutorizacion(9_999_999_999L).build()).build())
                .receptor(Receptor.contribuyente("1", 1, "X").numeroCasa(Integer.MAX_VALUE)
                        .ubicacion(Ubicacion.create(1, Integer.MAX_VALUE, "C")).build())
                .build();
        Assertions.assertTrue(e.getValoresNoAdmitidos().isEmpty(), e.getValoresNoAdmitidos().toString());
        Assertions.assertEquals(Integer.valueOf(Integer.MAX_VALUE), e.getNumeroTimbrado());
        Assertions.assertEquals(Long.valueOf(9_999_999_999L), e.getPagos().get(0).getTarjeta().getCodigoAutorizacion());
        Assertions.assertEquals(Long.valueOf(123456), PagoTarjeta.create(1, 1).codigoAutorizacion(123456).build().getCodigoAutorizacion());
    }
}
