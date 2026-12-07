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

import java.time.LocalDate;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Cuota;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Transportista;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.api.extended.Vendedor;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TcCondNeg;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiCondAnt;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;

/**
 * Casos de {@link CasosDePrueba} y {@link CasosFase12} armados por la entrada neutra: los
 * mismos datos, sin ningún setter {@code Tg*}. Fijan {@code codigoSeguridad} y {@code fechaFirma} como los casos, para que el
 * XML sea el del golden (CA3-06).
 *
 * <p>Los <i>builders</i> se devuelven sin {@code build()} para que cada test cambie lo que necesita.</p>
 */
public final class CasosEntrada {

    private CasosEntrada() {
    }

    /** El emisor ficticio de {@link CasosDePrueba#emisor()}, con el DV cargado. */
    public static Emisor emisor() {
        return Emisor.create()
                .ruc(CasosDePrueba.RUC_EMISOR)
                .dv(Integer.valueOf(CasosDePrueba.DV_EMISOR))
                .tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .razonSocial("EMPRESA FICTICIA DE PRUEBA S.A.")
                .direccion("CALLE FICTICIA")
                .numeroCasa(123)
                .ubicacion(Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)"))
                .telefono("0210000000")
                .email("facturacion@example.com")
                .actividad("46900", "VENTA AL POR MAYOR NO ESPECIALIZADA")
                .build();
    }

    /** El receptor contribuyente B2B de los casos, con el DV cargado (el RUC es ficticio). */
    public static Receptor receptorContribuyente() {
        return Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                .tipoOperacion(TiTiOpe.B2B)
                .dv(3)
                .direccion("RUTA FICTICIA KM 1")
                .numeroCasa(0)
                .ubicacion(Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)"))
                .email("recepcion@example.com")
                .build();
    }

    /** Ítem gravado al 10 %, como {@code gravado10} de los casos. */
    public static Item gravado10(String codigo, String descripcion, long cantidad, long precio) {
        return Item.create(codigo, descripcion).cantidad(cantidad).precioUnitario(precio).iva10().build();
    }

    /** Lo común de los casos: timbrado, numeración, fechas, código de seguridad, emisor y receptor. */
    private static Comprobante.Builder comun(Comprobante.Builder b, String numero, String codigoSeguridad) {
        return b.timbrado(CasosDePrueba.TIMBRADO, CasosDePrueba.INICIO_TIMBRADO)
                .numero("001", "001", numero)
                .fechaEmision(CasosDePrueba.FECHA_EMISION)
                .fechaFirma(CasosDePrueba.FECHA_FIRMA)
                .codigoSeguridad(codigoSeguridad)
                .emisor(emisor())
                .receptor(receptorContribuyente());
    }

    /**
     * DE-01 ({@code factura-simple-00}): factura PYG al contado en efectivo, dos ítems al 10 %, receptor contribuyente.
     * Sin condición de pago: la cargan los tests ({@link #de01()} o {@code contadoEfectivo()}).
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de01SinCondicion() {
        return comun(Comprobante.factura(), "1", "000000001")
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA)
                .moneda(CMondT.PYG)
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                .item(gravado10("ITEM-0001", "PRODUCTO DE PRUEBA 1", 2, 55000))
                .item(gravado10("ITEM-0002", "PRODUCTO DE PRUEBA 2", 1, 33000));
    }

    /**
     * DE-01 con el pago en efectivo de 143.000 cargado a mano.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de01() {
        return de01SinCondicion().contado(Pago.create(TiTiPago.EFECTIVO).monto(143000).build());
    }

    /**
     * DE-21: nota de crédito por devolución, asociada al CDC de DE-01, armada con la nota desde la factura (D33).
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de21() {
        Comprobante factura = de01().build();
        return Comprobante.notaCredito(factura, CasosDePrueba.CDC_FACTURA_SIMPLE)
                .timbrado(CasosDePrueba.TIMBRADO, CasosDePrueba.INICIO_TIMBRADO)
                .numero(1, 1, 21)
                .fechaEmision(CasosDePrueba.FECHA_EMISION)
                .fechaFirma(CasosDePrueba.FECHA_FIRMA)
                .codigoSeguridad("000000021")
                .motivo(TiMotEmi.DEVOLUCION)
                .item(gravado10("ITEM-0001", "PRODUCTO DE PRUEBA 1", 1, 55000));
    }

    /**
     * DE-22: nota de débito por recupero de gasto, asociada a una factura impresa.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de22() {
        return comun(Comprobante.notaDebito(), "22", "000000022")
                .moneda("PYG")
                .motivo(TiMotEmi.RECUPERO_DE_GASTO)
                .item(gravado10("ITEM-0221", "GASTO DE PRUEBA 221", 1, 22000))
                .documentoAsociado(DocumentoAsociado.impreso("12345678", "1", "1", "99", TiTIpoDoc.FACTURA,
                        LocalDate.of(2026, 10, 1)));
    }

    /**
     * DE-62 ({@code CasosFase12.comision()}): 1.100.000 al 10 % y una comisión de 110.000, sin la condición de pago.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de62SinCondicion() {
        return comun(Comprobante.factura(), "62", "000000062")
                .tipoTransaccion(TTipTra.PRESTACION_SERVICIOS)
                .moneda(CMondT.PYG)
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                .item(gravado10("SERV-062", "SERVICIO DE INTERMEDIACION", 1, 1100000))
                .comision(CasosFase12.COMISION);
    }

    // ------------------------------------------------------------------ autofactura, remisión y transporte

    /** La ubicación de todos los domicilios de los casos. */
    private static Ubicacion asuncion() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)");
    }

    /** El emisor ficticio como receptor: el de la autofactura (DE-20), sin dirección. */
    private static Receptor emisorComoReceptor() {
        return Receptor.contribuyente(CasosDePrueba.RUC_EMISOR, TiTipCont.PERSONA_JURIDICA, "EMPRESA FICTICIA DE PRUEBA S.A.")
                .tipoOperacion(TiTiOpe.B2B)
                .dv(Integer.valueOf(CasosDePrueba.DV_EMISOR))
                .build();
    }

    /**
     * DE-20 ({@code autofactura}): autofactura PYG al contado, a un vendedor no contribuyente, con la constancia de no
     * contribuyente. El receptor es el propio emisor (D17).
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de20() {
        return Comprobante.autofactura()
                .timbrado(CasosDePrueba.TIMBRADO, CasosDePrueba.INICIO_TIMBRADO)
                .numero("001", "001", "20")
                .fechaEmision(CasosDePrueba.FECHA_EMISION)
                .fechaFirma(CasosDePrueba.FECHA_FIRMA)
                .codigoSeguridad("000000020")
                .emisor(emisor())
                .receptor(emisorComoReceptor())
                .tipoTransaccion(TTipTra.COMPRA_PRODUCTOS)
                .moneda(CMondT.PYG)
                .vendedor(Vendedor.noContribuyente(TiTipDoc.CEDULA_PARAGUAYA, "2345678", "VENDEDOR FICTICIO")
                        .direccion("CAMINO FICTICIO")
                        .numeroCasa(0)
                        .ubicacion(asuncion())
                        .lugarTransaccion("CAMINO FICTICIO", asuncion())
                        .build())
                .item(Item.create("ITEM-0201", "PRODUCTO AGRICOLA DE PRUEBA").cantidad(10).precioUnitario(15000).build())
                .contado(Pago.create(TiTiPago.EFECTIVO).monto(150000).build())
                .documentoAsociado(DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE));
    }

    /**
     * El transporte terrestre de DE-23: propio, del 24 al 25/11/2026, una salida, una entrega, un camión con matrícula
     * y el emisor como transportista, con su chofer.
     *
     * @param marca la marca del camión («MARCA FICTICIA» en DE-23, «TOYOTA» en DE-57 a DE-60).
     * @return el transporte.
     */
    public static Transporte transporteTerrestre(String marca) {
        return transporteTerrestreBuilder(marca).build();
    }

    /**
     * El <i>builder</i> del transporte terrestre de DE-23, para que un caso le agregue datos (DE-59: condición de
     * negociación y país de destino).
     *
     * @param marca la marca del camión.
     * @return el <i>builder</i>, sin {@code build()}.
     */
    public static Transporte.Builder transporteTerrestreBuilder(String marca) {
        return Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.EMISOR_FACTURA_ELECTRONICA)
                .tipo(TiTTrans.PROPIO)
                .traslado(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25))
                .salida(Local.create("CALLE FICTICIA", asuncion()).numeroCasa(123).build())
                .entrega(Local.create("RUTA FICTICIA KM 1", asuncion()).numeroCasa(0).build())
                .vehiculo(Vehiculo.create("CAMION", marca).matricula("AAA000").build())
                .transportista(Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "EMPRESA FICTICIA DE PRUEBA S.A.")
                        .dv(Integer.valueOf(CasosDePrueba.DV_EMISOR))
                        .chofer("3456789", "CHOFER FICTICIO", "CALLE FICTICIA")
                        .domicilioFiscal("CALLE FICTICIA")
                        .build());
    }

    /**
     * DE-23 ({@code nota-remision}): remisión por ventas, sin {@code gOpeCom} ni {@code gTotSub}, con el transporte
     * terrestre. El ítem no trae la relevancia de la mercadería: {@code build()} pone el valor por omisión de D42, que
     * el golden no lleva; el test lo vacía por {@code Tg*} sobre lo que devuelve {@code toDocument} (diferencia
     * admitida, D42).
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de23() {
        return remision("23", "000000023", receptorContribuyente(), "MARCA FICTICIA")
                .motivoTraslado(TiMotivTras.TRASLADO_POR_VENTAS)
                .item(Item.create("ITEM-0231", "MERCADERIA DE PRUEBA 231").cantidad(12).build());
    }

    /**
     * DE-57 ({@code CasosFase12.nrEntreLocales()}): remisión por traslado entre locales, con el emisor como receptor y
     * las leyendas del ambiente de pruebas, armada solo por la entrada: la relevancia de la mercadería sale del valor
     * por omisión de D42 (CA4-06).
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de57() {
        return de57SinItems().item(itemDe57());
    }

    /**
     * El ítem de DE-57 tal como lo arma el integrador: sin la relevancia de la mercadería (la pone {@code build()}).
     *
     * @return el ítem.
     */
    public static Item itemDe57() {
        return Item.create("ITEM-0231", CasosFase12.LEYENDA_ITEM).cantidad(12).build();
    }

    /**
     * DE-57 sin ítems, para que cada test cargue los suyos (CA4-06).
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de57SinItems() {
        Receptor receptorEmisor = Receptor.contribuyente(CasosDePrueba.RUC_EMISOR, TiTipCont.PERSONA_JURIDICA,
                        "EMPRESA FICTICIA DE PRUEBA S.A.")
                .tipoOperacion(TiTiOpe.B2B)
                .dv(Integer.valueOf(CasosDePrueba.DV_EMISOR))
                .direccion("RUTA FICTICIA KM 1")
                .numeroCasa(0)
                .ubicacion(asuncion())
                .email("recepcion@example.com")
                .build();
        return remision("57", "000000057", receptorEmisor, "TOYOTA")
                .emisor(emisorConLeyenda())
                .motivoTraslado(TiMotivTras.TRASLADO_ENTRE_LOCALES);
    }

    /** El emisor de los casos con la leyenda del ambiente de pruebas (D105), como lo deja {@code CasosFase12.leyendas}. */
    public static Emisor emisorConLeyenda() {
        return Emisor.create()
                .ruc(CasosDePrueba.RUC_EMISOR)
                .dv(Integer.valueOf(CasosDePrueba.DV_EMISOR))
                .tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .razonSocial(CasosFase12.LEYENDA_EMISOR)
                .direccion("CALLE FICTICIA")
                .numeroCasa(123)
                .ubicacion(asuncion())
                .telefono("0210000000")
                .email("facturacion@example.com")
                .actividad("46900", "VENTA AL POR MAYOR NO ESPECIALIZADA")
                .build();
    }

    /** La remisión base de DE-23 sin el motivo ni los ítems, que pone cada caso. */
    private static Comprobante.Builder remision(String numero, String codigoSeguridad, Receptor receptor, String marca) {
        return Comprobante.notaRemision()
                .timbrado(CasosDePrueba.TIMBRADO, CasosDePrueba.INICIO_TIMBRADO)
                .numero("001", "001", numero)
                .fechaEmision(CasosDePrueba.FECHA_EMISION)
                .fechaFirma(CasosDePrueba.FECHA_FIRMA)
                .codigoSeguridad(codigoSeguridad)
                .infoFisco("Traslado de mercaderias de prueba")
                .emisor(emisor())
                .receptor(receptor)
                .responsableEmision(TiRespEmiNR.EMISOR_FACTURA)
                .kilometros(25)
                .fechaFactura(LocalDate.of(2026, 11, 24))
                .transporte(transporteTerrestre(marca));
    }

    // ------------------------------------------------------------------ los demás golden de CasosDePrueba

    /**
     * Ítem con los importes en texto, para conservar la escala del caso original (la escala cambia el XML).
     *
     * @param codigo código interno.
     * @param descripcion descripción.
     * @param cantidad cantidad, como en el caso.
     * @param precio precio unitario, como en el caso.
     * @return el <i>builder</i> del ítem, sin el IVA.
     */
    public static Item.Builder item(String codigo, String descripcion, String cantidad, String precio) {
        return Item.create(codigo, descripcion).cantidad(cantidad).precioUnitario(precio);
    }

    /** Ítem gravado al 10 % con los importes en texto. */
    private static Item gravado10(String codigo, String descripcion, String cantidad, String precio) {
        return item(codigo, descripcion, cantidad, precio).iva10().build();
    }

    /** Ítem gravado parcial: la proporción va cargada (el 100 por omisión es solo para la afectación 1). */
    private static Item parcial(String codigo, String descripcion, String cantidad, String precio, long proporcion, long tasa) {
        return item(codigo, descripcion, cantidad, precio).afectacionIva(TiAfecIVA.GRAVADO_PARCIAL)
                .proporcionIva(proporcion).tasaIva(tasa).build();
    }

    /** Pago en efectivo con el monto en texto; la moneda es la de la operación (valor por omisión). */
    private static Pago efectivo(String monto) {
        return Pago.create(TiTiPago.EFECTIVO).monto(monto).build();
    }

    /** Pago en efectivo en una moneda extranjera, con el tipo de cambio del pago. */
    private static Pago efectivo(String monto, String tipoCambio) {
        return Pago.create(TiTiPago.EFECTIVO).monto(monto).tipoCambio(tipoCambio).build();
    }

    /** Factura común de {@code CasosDePrueba.base}: venta presencial, receptor contribuyente B2B. */
    private static Comprobante.Builder factura(String numero, CMondT moneda, TTipTra tipoTransaccion) {
        return comun(Comprobante.factura(), numero, String.format("%09d", Integer.parseInt(numero)))
                .tipoTransaccion(tipoTransaccion)
                .moneda(moneda)
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL);
    }

    /** El receptor no contribuyente con cédula de {@code CasosDePrueba.receptorCedula()}: B2C, Paraguay cargado. */
    public static Receptor receptorCedula() {
        return Receptor.noContribuyente(TiTipDocRec.CEDULA_PARAGUAYA, "1234567", "PERSONA FICTICIA")
                .tipoOperacion(TiTiOpe.B2C)
                .pais(PaisType.PRY)
                .build();
    }

    /** DE-05: factura PYG al contado, receptor con cédula, total no múltiplo de 50 (redondeo). */
    public static Comprobante.Builder de05() {
        return factura("5", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .receptor(receptorCedula())
                .item(gravado10("ITEM-0005", "PRODUCTO DE PRUEBA 5", "1", "47789"))
                .contado(efectivo("47750"));
    }

    /** DE-06: DE-05 sin el redondeo; su golden es el «por objeto» ({@code DE-06.obj.xml}). */
    public static Comprobante.Builder de06() {
        return factura("6", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .receptor(receptorCedula())
                .item(gravado10("ITEM-0005", "PRODUCTO DE PRUEBA 5", "1", "47789"))
                .contado(efectivo("47789"))
                .redondeoSedeco(false);
    }

    /** DE-07: factura USD a crédito a plazo, con tipo de cambio global. */
    public static Comprobante.Builder de07() {
        return factura("7", CMondT.USD, TTipTra.VENTA_MERCADERIA)
                .tipoCambio("7300.25")
                .item(gravado10("ITEM-0071", "PRODUCTO DE PRUEBA 71", "3", "1234.56"))
                .item(gravado10("ITEM-0072", "PRODUCTO DE PRUEBA 72", "1", "99.99"))
                .credito(Credito.aPlazo("30 dias").build());
    }

    /** DE-08: factura USD al contado con tipo de cambio por ítem. */
    public static Comprobante.Builder de08() {
        return factura("8", CMondT.USD, TTipTra.VENTA_MERCADERIA)
                .tipoCambioPorItem()
                .item(item("ITEM-0081", "PRODUCTO DE PRUEBA 81", "2", "150.25").tipoCambio("7300.25").iva10().build())
                .item(item("ITEM-0082", "PRODUCTO DE PRUEBA 82", "1", "80.10").tipoCambio("7310.50").iva10().build())
                .contado(efectivo("380.60", "7300.25"));
    }

    /** DE-09: factura PYG con IVA 10 %, IVA 5 % y exento. */
    public static Comprobante.Builder de09() {
        return factura("9", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .item(gravado10("ITEM-0091", "PRODUCTO DE PRUEBA 91", "1", "110000"))
                .item(item("ITEM-0092", "PRODUCTO DE PRUEBA 92", "2", "52500").iva5().build())
                .item(item("ITEM-0093", "PRODUCTO DE PRUEBA 93", "1", "30000").exento().build())
                .contado(efectivo("245000"));
    }

    /** DE-10: factura PYG con un ítem gravado parcial (30 % al 10 %). */
    public static Comprobante.Builder de10() {
        return factura("10", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .item(parcial("ITEM-0101", "PRODUCTO DE PRUEBA 101", "1", "1000000", 30, 10))
                .contado(efectivo("1000000"));
    }

    /** DE-11: factura USD con un ítem gravado parcial (50 % al 5 %). */
    public static Comprobante.Builder de11() {
        return factura("11", CMondT.USD, TTipTra.VENTA_MERCADERIA)
                .tipoCambio("7300.25")
                .item(parcial("ITEM-0111", "PRODUCTO DE PRUEBA 111", "1", "1500.75", 50, 5))
                .contado(efectivo("1500.75", "7300.25"));
    }

    /** DE-12: factura PYG con un ítem exonerado. */
    public static Comprobante.Builder de12() {
        return factura("12", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .item(item("ITEM-0121", "PRODUCTO DE PRUEBA 121", "4", "25000").exonerado().build())
                .contado(efectivo("100000"));
    }

    /** DE-13: factura PYG con descuento por ítem y descuento global prorrateado. */
    public static Comprobante.Builder de13() {
        return factura("13", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .item(item("ITEM-0131", "PRODUCTO DE PRUEBA 131", "2", "100000").descuento("10000").descuentoGlobal("2000").iva10().build())
                .item(item("ITEM-0132", "PRODUCTO DE PRUEBA 132", "1", "50000").descuentoGlobal("1000").iva10().build())
                .contado(efectivo("225000"));
    }

    /** DE-14: factura PYG con anticipo por ítem. */
    public static Comprobante.Builder de14() {
        return factura("14", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .condicionAnticipo(TiCondAnt.ANTICIPO_POR_ITEM)
                .item(item("ITEM-0141", "PRODUCTO DE PRUEBA 141", "3", "200000").anticipo("50000").iva10().build())
                .contado(efectivo("450000"));
    }

    /** DE-16: factura PYG a un receptor innominado. */
    public static Comprobante.Builder de16() {
        return factura("16", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .receptor(Receptor.innominado().build())
                .item(gravado10("ITEM-0161", "PRODUCTO DE PRUEBA 161", "1", "35000"))
                .contado(efectivo("35000"));
    }

    /** El receptor extranjero con pasaporte de DE-17 y DE-24 (B2C o B2F), de Argentina. */
    private static Receptor.Builder receptorExtranjero(String numeroDocumento, TiTiOpe tipoOperacion) {
        return Receptor.noContribuyente(TiTipDocRec.PASAPORTE, numeroDocumento, "CLIENTE EXTRANJERO FICTICIO")
                .tipoOperacion(tipoOperacion)
                .pais(PaisType.ARG);
    }

    /** DE-17: factura USD a un receptor extranjero con pasaporte. */
    public static Comprobante.Builder de17() {
        return factura("17", CMondT.USD, TTipTra.VENTA_MERCADERIA)
                .tipoCambio("7300.25")
                .receptor(receptorExtranjero("AB123456", TiTiOpe.B2C).build())
                .item(gravado10("ITEM-0171", "PRODUCTO DE PRUEBA 171", "2", "45.30"))
                .contado(efectivo("90.60", "7300.25"));
    }

    /** DE-18: factura PYG con la tasa del IVA en {@code 10.00} (escala 2). */
    public static Comprobante.Builder de18() {
        return factura("18", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .item(item("ITEM-0181", "PRODUCTO DE PRUEBA 181", "1", "110000").afectacionIva(TiAfecIVA.GRAVADO)
                        .proporcionIva("100").tasaIva("10.00").build())
                .contado(efectivo("110000"));
    }

    /** DE-19: factura PYG a crédito en tres cuotas cargadas a mano. */
    public static Comprobante.Builder de19() {
        Credito.Builder credito = Credito.enCuotas();
        for (int i = 1; i <= 3; i++) {
            credito.cuota(Cuota.create("100000", LocalDate.of(2026, 12, 23).plusMonths(i - 1L)));
        }
        return factura("19", CMondT.PYG, TTipTra.VENTA_MERCADERIA)
                .item(gravado10("ITEM-0191", "PRODUCTO DE PRUEBA 191", "1", "300000"))
                .credito(credito.build());
    }

    /** DE-24: DE-17 como B2F, con dirección y sin número de documento (sin número de casa: la librería escribe 0). */
    public static Comprobante.Builder de24() {
        return factura("24", CMondT.USD, TTipTra.VENTA_MERCADERIA)
                .tipoCambio("7300.25")
                .receptor(receptorExtranjero(null, TiTiOpe.B2F).direccion("AVENIDA FICTICIA 123").build())
                .item(gravado10("ITEM-0171", "PRODUCTO DE PRUEBA 171", "2", "45.30"))
                .contado(efectivo("90.60", "7300.25"));
    }

    /** El lote de la inmobiliaria: gravado parcial, IVA 5 % sobre el 30 %. */
    private static Item lote(String descripcion, String cantidad, String precio) {
        return parcial("LOTE-015", descripcion, cantidad, precio, 30, 5);
    }

    /** DE-25 y DE-26: inmobiliaria PYG con los tres tipos de ítem, con redondeo (DE-25) o sin (DE-26). */
    public static Comprobante.Builder inmobiliariaPyg(boolean redondeo) {
        Comprobante.Builder b = factura(redondeo ? "25" : "26", CMondT.PYG, TTipTra.VENTA_ACTIVO_FIJO)
                .item(lote("LOTE 15 MANZANA B - CUOTA", "1", "12345679"))
                .item(gravado10("ADM-001", "GASTOS DE ADMINISTRACION", "1", "1234567"))
                .item(item("EXE-001", "TASA MUNICIPAL (EXENTA)", "3", "111111").exento().build())
                .contado(efectivo(redondeo ? "13913550" : "13913579"));
        return redondeo ? b : b.redondeoSedeco(false);
    }

    /** DE-27, DE-28 y DE-29: inmobiliaria USD con cambio global; {@code exento} 100.00 baja y 100.16 sube. */
    public static Comprobante.Builder inmobiliariaUsd(boolean redondeo, String exento) {
        String numero = !redondeo ? "28" : exento.equals("100.00") ? "27" : "29";
        Comprobante.Builder b = factura(numero, CMondT.USD, TTipTra.VENTA_ACTIVO_FIJO)
                .tipoCambio("7300.25")
                .item(lote("LOTE 15 MANZANA B - CUOTA", "1", "1234.57"))
                .item(gravado10("ADM-001", "GASTOS DE ADMINISTRACION", "1", "345.67"))
                .item(item("EXE-001", "TASA MUNICIPAL (EXENTA)", "1", exento).exento().build())
                .contado(efectivo("1680.00", "7300.25"));
        return redondeo ? b : b.redondeoSedeco(false);
    }

    /** DE-30: factura de anticipo de 1.100.000, sin redondeo. */
    public static Comprobante.Builder de30() {
        return factura("30", CMondT.PYG, TTipTra.ANTICIPO)
                .item(lote("ANTICIPO LOTE 15 MANZANA B", "1", "1100000"))
                .contado(efectivo("1100000"))
                .redondeoSedeco(false);
    }

    /** DE-31: factura final con el anticipo de DE-30 por ítem (550.000 por unidad, cantidad 2). */
    public static Comprobante.Builder de31() {
        String cdc = CasosDePrueba.cdcAnticipo();
        return factura("31", CMondT.PYG, TTipTra.VENTA_ACTIVO_FIJO)
                .condicionAnticipo(TiCondAnt.ANTICIPO_POR_ITEM)
                .item(Item.create(lote("LOTE 15 MANZANA B - CUOTA", "2", "1100000")).anticipo("550000").cdcAnticipo(cdc).build())
                .documentoAsociado(DocumentoAsociado.electronico(cdc))
                .contado(efectivo("1100000"))
                .redondeoSedeco(false);
    }

    /** DE-32: factura final con anticipo global, el mismo por unidad en cada ítem. */
    public static Comprobante.Builder de32() {
        String cdc = CasosDePrueba.cdcAnticipo();
        return factura("32", CMondT.PYG, TTipTra.VENTA_ACTIVO_FIJO)
                .condicionAnticipo(TiCondAnt.ANTICIPO_GLOBAL)
                .item(Item.create(lote("LOTE 15 MANZANA B - CUOTA", "3", "1000000")).anticipoGlobal("100000").cdcAnticipo(cdc).build())
                .item(item("ADM-001", "GASTOS DE ADMINISTRACION", "1", "500000").anticipoGlobal("100000").cdcAnticipo(cdc).iva10().build())
                .documentoAsociado(DocumentoAsociado.electronico(cdc))
                .contado(efectivo("3100000"))
                .redondeoSedeco(false);
    }

    // ------------------------------------------------------------------ candidatos de CasosFase12

    /**
     * El receptor del exterior de la exportación ({@code CasosFase12.receptorExterior()}): B2F, Brasil, tipo de
     * documento «Otro» con su descripción.
     */
    public static Receptor receptorExterior() {
        return Receptor.noContribuyente(TiTipDocRec.OTRO, "12345678000190", "IMPORTADORA FICTICIA LTDA")
                .tipoOperacion(TiTiOpe.B2F)
                .pais(PaisType.BRA)
                .descripcionTipoDocumento(CasosFase12.IDENTIFICACION_TRIBUTARIA)
                .direccion("RUA FICTICIA 100")
                .numeroCasa(100)
                .email("compras@example.com")
                .build();
    }

    /**
     * DE-34 ({@code CasosFase12.exportacionBienes()}): exportación de bienes, FE común B2F exenta en USD, crédito a
     * plazo y transporte fluvial FOB. Sin {@code gCamGen}/{@code gCamCarg}, que están fuera del alcance de la entrada:
     * los completa el caso por {@code Tg*} sobre lo que devuelve {@code toDocument} (D3, D24, RF10).
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de34() {
        return factura("34", CMondT.USD, TTipTra.VENTA_MERCADERIA)
                .emisor(emisorConLeyenda())
                .receptor(receptorExterior())
                .infoFisco(CasosFase12.INFO_FISCAL_EXPORTACION)
                .tipoCambio("7300.25")
                .item(item("SOJA-001", CasosFase12.LEYENDA_ITEM, "25000", "0.40").exento()
                        .unidadMedida(TcUniMed.kg).ncm(12019000).paisOrigen(PaisType.PRY).build())
                .credito(Credito.aPlazo("30 dias").build())
                .transporte(Transporte.create(TiModTrans.FLUVIAL, TiRespFlete.RECEPTOR_FACTURA_ELECTRONICA)
                        .condicionNegociacion(TcCondNeg.FOB)
                        .numeroManifiesto("MANIF-0001")
                        .traslado(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 12, 5))
                        .paisDestino(PaisType.BRA)
                        .build());
    }

    /**
     * DE-42 ({@code CasosFase12.autofacturaExtranjeroPasaporte()}): la autofactura de DE-20 con el receptor B2C y un
     * vendedor extranjero con pasaporte, que conserva la ubicación y el lugar de la transacción de DE-20.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de42() {
        return autofacturaExtranjero("42", TiTipDoc.PASAPORTE, "XK998877");
    }

    /**
     * DE-43 ({@code CasosFase12.autofacturaExtranjeroCedula()}): DE-42 con cédula extranjera.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de43() {
        return autofacturaExtranjero("43", TiTipDoc.CEDULA_EXTRANJERA, "98765432");
    }

    private static Comprobante.Builder autofacturaExtranjero(String numero, TiTipDoc tipoDocumento, String documento) {
        Receptor receptor = Receptor.contribuyente(CasosDePrueba.RUC_EMISOR, TiTipCont.PERSONA_JURIDICA, "EMPRESA FICTICIA DE PRUEBA S.A.")
                .tipoOperacion(TiTiOpe.B2C)
                .dv(Integer.valueOf(CasosDePrueba.DV_EMISOR))
                .build();
        // Los datos de DE-20 (CasosFase12 parte de CasosDePrueba.autofactura()); las listas acumulan, así que se arma
        // de nuevo en lugar de partir de de20().
        return Comprobante.autofactura()
                .timbrado(CasosDePrueba.TIMBRADO, CasosDePrueba.INICIO_TIMBRADO)
                .numero("001", "001", numero)
                .fechaEmision(CasosDePrueba.FECHA_EMISION)
                .fechaFirma(CasosDePrueba.FECHA_FIRMA)
                .codigoSeguridad(String.format("%09d", Integer.parseInt(numero)))
                .emisor(emisorConLeyenda())
                .receptor(receptor)
                .tipoTransaccion(TTipTra.COMPRA_PRODUCTOS)
                .moneda(CMondT.PYG)
                .vendedor(Vendedor.extranjero(tipoDocumento, documento, "VENDEDOR EXTRANJERO FICTICIO")
                        .direccion("MERCADO FICTICIO DE ABASTO")
                        .numeroCasa(0)
                        .ubicacion(asuncion())
                        .lugarTransaccion("CAMINO FICTICIO", asuncion())
                        .build())
                .item(Item.create("ITEM-0201", CasosFase12.LEYENDA_ITEM).cantidad(10).precioUnitario(15000).build())
                .contado(Pago.create(TiTiPago.EFECTIVO).monto(150000).build())
                .documentoAsociado(DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE));
    }

    /** La remisión de {@code CasosFase12.remision}: la base de DE-23 con la leyenda en el emisor y en el ítem. */
    private static Comprobante.Builder remisionFase12(String numero, TiMotivTras motivo, Receptor receptor, Transporte transporte) {
        return remision(numero, String.format("%09d", Integer.parseInt(numero)), receptor, "TOYOTA")
                .emisor(emisorConLeyenda())
                .motivoTraslado(motivo)
                .transporte(transporte)
                .item(itemDe57());
    }

    /**
     * DE-58 ({@code CasosFase12.nrConsignacion()}): remisión por consignación, solo por la entrada.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de58() {
        return remisionFase12("58", TiMotivTras.TRASLADO_POR_CONSIGNACION, receptorContribuyente(), transporteTerrestre("TOYOTA"));
    }

    /**
     * DE-59 ({@code CasosFase12.nrExportacion()}): remisión por exportación al receptor del exterior de DE-34, con la
     * condición FOB y el país de destino en el transporte, solo por la entrada.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de59() {
        return remisionFase12("59", TiMotivTras.EXPORTACION, receptorExterior(),
                transporteTerrestreBuilder("TOYOTA").condicionNegociacion(TcCondNeg.FOB).paisDestino(PaisType.BRA).build());
    }

    /**
     * DE-60 ({@code CasosFase12.nrMotivoOtro()}): remisión con el motivo «Otro» y su texto libre, solo por la entrada.
     *
     * @return el <i>builder</i>.
     */
    public static Comprobante.Builder de60() {
        return remisionFase12("60", TiMotivTras.OTRO, receptorContribuyente(), transporteTerrestre("TOYOTA"))
                .descripcionMotivoTraslado("TRASLADO PARA PRUEBA DE CALIDAD");
    }
}
