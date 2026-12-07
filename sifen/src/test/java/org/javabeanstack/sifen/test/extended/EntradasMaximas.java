/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.sifen.test.extended;

import java.time.LocalDate;
import java.util.List;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Cuota;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.PagoCheque;
import org.javabeanstack.sifen.api.extended.PagoTarjeta;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Transportista;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.api.extended.Vendedor;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TTipReg;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TcCondNeg;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiCondAnt;
import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiForProPa;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;

/**
 * Comprobantes que cargan <b>todos</b> los métodos de la entrada, con valores distintos del de una instancia nueva de
 * {@code Tg*}, para el test de cobertura de setters ({@code CoberturaSettersTest}) y para el barrido de datos de D43
 * ({@code BarridoDatosEntradaTest}). No
 * tienen que validar: un dato de otro tipo de documento se carga igual (S13, DA14).
 *
 * <p>Las alternativas que no caben en un mismo objeto (receptor contribuyente y no contribuyente, transportista
 * contribuyente y no contribuyente, contado y crédito) van en comprobantes distintos: la cobertura es la unión.</p>
 */
public final class EntradasMaximas {

    private EntradasMaximas() {
    }

    private static Ubicacion ubicacion() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)", 1, "ASUNCION (CIUDAD)");
    }

    /** El emisor con todos sus datos. */
    public static Emisor emisor() {
        return Emisor.create()
                .ruc(CasosDePrueba.RUC_EMISOR)
                .dv(5)
                .tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .tipoRegimen(TTipReg.IMPORTADOR)
                .razonSocial("EMPRESA FICTICIA DE PRUEBA S.A.")
                .nombreFantasia("FANTASIA FICTICIA")
                .direccion("CALLE FICTICIA")
                .numeroCasa(123)
                .complementoDireccion("PISO 1", "OFICINA 2")
                .ubicacion(ubicacion())
                .telefono("0210000000")
                .email("facturacion@example.com")
                .sucursal("CASA CENTRAL")
                .actividad("46900", "VENTA AL POR MAYOR NO ESPECIALIZADA")
                .build();
    }

    /** El receptor contribuyente con todos sus datos. */
    public static Receptor receptorContribuyente() {
        return Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                .tipoOperacion(TiTiOpe.B2B)
                .pais(PaisType.PRY)
                .dv(3)
                .nombreFantasia("CLIENTE FANTASIA")
                .direccion("RUTA FICTICIA KM 1")
                .numeroCasa(7)
                .ubicacion(ubicacion())
                .telefono("0210000001")
                .celular("0981000000")
                .email("recepcion@example.com")
                .codigoCliente("CLI-001")
                .build();
    }

    /** El receptor no contribuyente con los datos que el contribuyente no tiene. */
    public static Receptor receptorNoContribuyente() {
        return Receptor.noContribuyente(TiTipDocRec.OTRO, "12345678000190", "IMPORTADORA FICTICIA LTDA")
                .tipoOperacion(TiTiOpe.B2F)
                .pais(PaisType.BRA)
                .descripcionTipoDocumento("Identificación tributaria")
                .build();
    }

    /** Un ítem con todos sus datos (la relevancia de la mercadería en una factura la informa JBS-E-75). */
    public static Item item() {
        return Item.create("ITEM-MAX", "PRODUCTO MAXIMO")
                .unidadMedida(TcUniMed.kg)
                .cantidad("2.5")
                .partidaArancelaria(1234)
                .ncm(12019000)
                .gtin(7891234567895L)
                .gtinPaquete("17891234567892")
                .paisOrigen(PaisType.BRA)
                .info("INFORMACION DEL ITEM")
                .relevanciaMercaderia(TcRelMerc.TOLERANCIO_DE_MERMA)
                .cantidadQuiebraMerma("1")
                .porcentajeQuiebraMerma("2")
                .cdcAnticipo(CasosDePrueba.CDC_FACTURA_SIMPLE)
                .precioUnitario("1000")
                .tipoCambio("7300.25")
                .descuento("10")
                .descuentoGlobal("5")
                .anticipo("20")
                .anticipoGlobal("30")
                .afectacionIva(TiAfecIVA.GRAVADO_PARCIAL)
                .tasaIva(5)
                .proporcionIva(30)
                .build();
    }

    /** Un pago con tarjeta con todos sus datos. */
    public static Pago pagoTarjeta() {
        return Pago.create(TiTiPago.TARJETA_DE_CREDITO)
                .descripcion("TARJETA DE CREDITO")
                .monto("100.50")
                .moneda(CMondT.USD)
                .tipoCambio("7300.25")
                .tarjeta(PagoTarjeta.create(TiDenTarj.VISA, TiForProPa.POS)
                        .descripcionDenominacion("VISA")
                        .procesadora("PROCESADORA FICTICIA S.A.", "80654321")
                        .dvProcesadora(4)
                        .codigoAutorizacion(1234567890L)
                        .titular("TITULAR FICTICIO")
                        .ultimosDigitos(1234)
                        .build())
                .build();
    }

    /** Un pago con cheque. */
    public static Pago pagoCheque() {
        return Pago.create(TiTiPago.CHEQUE).monto(1000).cheque(PagoCheque.create("12345678", "BANCO FICTICIO")).build();
    }

    /** Un transporte con todos sus datos y el transportista no contribuyente con su agente. */
    public static Transporte transporte(Transportista transportista) {
        return Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.RECEPTOR_FACTURA_ELECTRONICA)
                .tipo(TiTTrans.TERCERO)
                .condicionNegociacion(TcCondNeg.FOB)
                .numeroManifiesto("MANIF-0001")
                .numeroDespacho("DESP-0001")
                .traslado(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25))
                .paisDestino(PaisType.BRA)
                .salida(Local.create("CALLE SALIDA", ubicacion()).numeroCasa(10).complementoDireccion("A", "B").telefono("021111").build())
                .entrega(Local.create("CALLE ENTREGA", ubicacion()).numeroCasa(20).complementoDireccion("C", "D").telefono("021222").build())
                .vehiculo(Vehiculo.create("CAMION", "MARCA FICTICIA").identificacion("ID-001").matricula("AAA000")
                        .datosAdicionales("ADICIONAL").numeroVuelo("VUELO-1").tipoIdentificacion(1).build())
                .transportista(transportista)
                .build();
    }

    /** El transportista no contribuyente, con agente. */
    public static Transportista transportistaNoContribuyente() {
        return Transportista.noContribuyente(TiTipDoc.PASAPORTE, "XK000111", "TRANSPORTISTA EXTRANJERO")
                .nacionalidad(PaisType.BRA)
                .domicilioFiscal("DOMICILIO FISCAL")
                .chofer("3456789", "CHOFER FICTICIO", "CALLE CHOFER")
                .agente("AGENTE FICTICIO S.A.", "80654321", "CALLE AGENTE")
                .dvAgente(7)
                .build();
    }

    /** El transportista contribuyente, con su DV. */
    public static Transportista transportistaContribuyente() {
        return Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "EMPRESA FICTICIA DE PRUEBA S.A.").dv(5).build();
    }

    /** Un vendedor con todos sus datos (en una factura lo informa E300a). */
    public static Vendedor vendedor() {
        return Vendedor.noContribuyente(TiTipDoc.CEDULA_PARAGUAYA, "2345678", "VENDEDOR FICTICIO")
                .direccion("CAMINO FICTICIO")
                .numeroCasa(5)
                .ubicacion(ubicacion())
                .lugarTransaccion("LUGAR FICTICIO", ubicacion())
                .build();
    }

    /** Lo común: timbrado, numeración, fechas, emisor y datos sueltos, con valores distintos de los por omisión. */
    private static Comprobante.Builder comun(Comprobante.Builder b) {
        return b.timbrado(CasosDePrueba.TIMBRADO, CasosDePrueba.INICIO_TIMBRADO)
                .numero("001", "002", "3")
                .serie("AB")
                .fechaEmision(CasosDePrueba.FECHA_EMISION)
                .fechaFirma(CasosDePrueba.FECHA_FIRMA)
                .codigoSeguridad("000000099")
                .sistemaFacturacion(2)
                .tipoEmision(TTipEmi.CONTINGENCIA)
                .infoEmisor("INFO DEL EMISOR")
                .infoFisco("INFO DEL FISCO")
                .emisor(emisor());
    }

    /**
     * Factura con todo: contado con tarjeta y cheque, transporte con transportista no contribuyente, vendedor, datos de
     * la remisión y de la nota (grupos ajenos, DA14), los tres documentos asociados, comisión y redondeo apagado.
     *
     * @return el comprobante.
     */
    public static Comprobante facturaContado() {
        return comun(Comprobante.factura())
                .receptor(receptorContribuyente())
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA)
                .tipoImpuesto(TTImp.IVA_RENTA)
                .moneda(CMondT.USD)
                .tipoCambio("7300.25")
                .condicionAnticipo(TiCondAnt.ANTICIPO_GLOBAL)
                .indicadorPresencia(TiIndPres.OTRO)
                .descripcionPresencia("PRESENCIA FICTICIA")
                .fechaEmisionRemision(LocalDate.of(2026, 11, 20))
                .motivo(TiMotEmi.DEVOLUCION)
                .motivoTraslado(TiMotivTras.OTRO)
                .descripcionMotivoTraslado("MOTIVO FICTICIO")
                .responsableEmision(TiRespEmiNR.EMPRESA_TRANSPORTISTA)
                .kilometros(25)
                .fechaFactura(LocalDate.of(2026, 11, 21))
                .item(item())
                .contado(pagoTarjeta(), pagoCheque())
                .transporte(transporte(transportistaNoContribuyente()))
                .vendedor(vendedor())
                .documentoAsociado(DocumentoAsociado.electronico(CasosDePrueba.CDC_FACTURA_SIMPLE))
                .documentoAsociado(DocumentoAsociado.impreso("12345678", "1", "1", "99", TiTIpoDoc.FACTURA, LocalDate.of(2026, 10, 1)))
                .documentoAsociado(DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_MICROPRODUCTORES, 123L, "CONTROL-1"))
                .comision("1000")
                .redondeoSedeco(false)
                .build();
    }

    /**
     * Factura a crédito en cuotas con entrega inicial y moneda de las cuotas, con el receptor no contribuyente y el
     * transportista contribuyente.
     *
     * @return el comprobante.
     */
    public static Comprobante facturaCredito() {
        Credito credito = Credito.enCuotas()
                .monedaCuotas(CMondT.USD)
                .cantidadCuotas(2)
                .entregaInicial("100")
                .cuotas(List.of(Cuota.create("50", LocalDate.of(2026, 12, 23)), Cuota.create("50", LocalDate.of(2027, 1, 23))))
                .build();
        return comun(Comprobante.factura())
                .receptor(receptorNoContribuyente())
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA)
                .moneda(CMondT.PYG)
                .item(item())
                .credito(credito, Pago.create(TiTiPago.EFECTIVO).monto(100).build())
                .transporte(transporte(transportistaContribuyente()))
                .build();
    }

    /**
     * Las entradas máximas.
     *
     * @return lista inmutable.
     */
    public static List<Comprobante> todas() {
        return List.of(facturaContado(), facturaCredito());
    }
}
