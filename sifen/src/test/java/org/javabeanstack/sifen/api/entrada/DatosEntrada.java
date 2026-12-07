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
package org.javabeanstack.sifen.api.entrada;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;

/**
 * Datos ficticios de los tests de la entrada neutra (plan JBSENT, Fase 2): RUC de siete dígitos que no son de nadie
 * (nunca el del emisor de prueba de SIFEN-test, RNF7), nombres inventados y una factura completa con código de
 * seguridad fijo para comparar entradas.
 */
final class DatosEntrada {
    /** RUC ficticio del emisor, sin DV. */
    static final String RUC_EMISOR = "4567890";
    /** RUC ficticio del receptor, sin DV. */
    static final String RUC_RECEPTOR = "1234567";
    /** Código de seguridad fijo, para que dos entradas iguales sean iguales. */
    static final String CODIGO_SEGURIDAD = "000000123";

    private DatosEntrada() {
    }

    static Ubicacion ubicacion() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)");
    }

    static Emisor emisor() {
        return Emisor.create()
                .ruc(RUC_EMISOR)
                .tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .razonSocial("EMPRESA FICTICIA S.A.")
                .direccion("CALLE FICTICIA")
                .numeroCasa(123)
                .ubicacion(ubicacion())
                .telefono("021 000000")
                .email("ficticio@example.com")
                .actividad("12345", "ACTIVIDAD FICTICIA")
                .build();
    }

    static Receptor receptor() {
        return Receptor.contribuyente(RUC_RECEPTOR, TiTipCont.PERSONA_FISICA, "CLIENTE FICTICIO")
                .tipoOperacion(TiTiOpe.B2B)
                .build();
    }

    static Item item() {
        return Item.create("P001", "PRODUCTO FICTICIO").cantidad(2).precioUnitario("11000").iva10().build();
    }

    static EntradaDE.Builder factura() {
        return EntradaDE.factura()
                .timbrado(12345678, LocalDate.of(2026, 1, 1))
                .numero(1, 1, 1)
                .fechaEmision(LocalDateTime.of(2026, 3, 10, 9, 30))
                .codigoSeguridad(CODIGO_SEGURIDAD)
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA)
                .moneda(CMondT.PYG)
                .emisor(emisor())
                .receptor(receptor())
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                .item(item())
                .contado(Pago.create(TiTiPago.EFECTIVO).monto(22000).build());
    }
}
