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
import org.javabeanstack.sifen.api.entrada.DocumentoAsociado;
import org.javabeanstack.sifen.api.entrada.Emisor;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.Item;
import org.javabeanstack.sifen.api.entrada.Pago;
import org.javabeanstack.sifen.api.entrada.Receptor;
import org.javabeanstack.sifen.api.entrada.Ubicacion;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;

/**
 * Casos de {@link CasosDePrueba} y {@link CasosFase12} armados por la entrada neutra (plan JBSENT, Fase 3): los mismos
 * datos, sin ningún setter {@code Tg*}. Fijan {@code codigoSeguridad} y {@code fechaFirma} como los casos, para que el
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
    private static EntradaDE.Builder comun(EntradaDE.Builder b, String numero, String codigoSeguridad) {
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
    public static EntradaDE.Builder de01SinCondicion() {
        return comun(EntradaDE.factura(), "1", "000000001")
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
    public static EntradaDE.Builder de01() {
        return de01SinCondicion().contado(Pago.create(TiTiPago.EFECTIVO).monto(143000).build());
    }

    /**
     * DE-21: nota de crédito por devolución, asociada al CDC de DE-01, armada con la nota desde la factura (D33).
     *
     * @return el <i>builder</i>.
     */
    public static EntradaDE.Builder de21() {
        EntradaDE factura = de01().build();
        return EntradaDE.notaCredito(factura, CasosDePrueba.CDC_FACTURA_SIMPLE)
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
    public static EntradaDE.Builder de22() {
        return comun(EntradaDE.notaDebito(), "22", "000000022")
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
    public static EntradaDE.Builder de62SinCondicion() {
        return comun(EntradaDE.factura(), "62", "000000062")
                .tipoTransaccion(TTipTra.PRESTACION_SERVICIOS)
                .moneda(CMondT.PYG)
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                .item(gravado10("SERV-062", "SERVICIO DE INTERMEDIACION", 1, 1100000))
                .comision(CasosFase12.COMISION);
    }
}
