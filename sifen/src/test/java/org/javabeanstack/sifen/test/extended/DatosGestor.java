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
package org.javabeanstack.sifen.test.extended;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;

/**
 * Datos ficticios de los tests del gestor de eventos de la entrada: una factura con los 15 campos del techo cargados
 * (RUC de siete dígitos que no son de nadie, RNF7) y el código de seguridad fijo, para comparar comprobantes con
 * {@code equals}.
 */
final class DatosGestor {
    /** Código de seguridad fijo. */
    static final String CODIGO_SEGURIDAD = "000000777";

    /** Las 15 rutas del techo, escritas acá como en el documento de diseño («El techo»), en su orden. */
    static final List<String> TECHO = List.of(
            "infoEmisor",
            "emisor.nombreFantasia",
            "emisor.complementoDireccion1",
            "emisor.complementoDireccion2",
            "emisor.sucursal",
            "receptor.nombreFantasia",
            "receptor.direccion",
            "receptor.numeroCasa",
            "receptor.ubicacion",
            "receptor.telefono",
            "receptor.celular",
            "receptor.email",
            "receptor.codigoCliente",
            "transporte.salida.telefono",
            "transporte.entregas[].telefono");

    /** Las tres rutas que solo se pueden vaciar (E8-01). */
    static final List<String> SOLO_VACIAR = List.of("emisor.nombreFantasia", "receptor.numeroCasa", "receptor.ubicacion");

    private DatosGestor() {
    }

    /** Asunción, con ciudad. */
    static Ubicacion conCiudad() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)");
    }

    /** Departamento y distrito, sin ciudad. */
    static Ubicacion sinCiudad() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)", null, null);
    }

    /** El emisor con los cuatro campos del techo cargados; el DV, por omisión. */
    static Emisor.Builder emisor() {
        return Emisor.create()
                .ruc("4567890")
                .tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .razonSocial("EMPRESA FICTICIA S.A.")
                .nombreFantasia("FICTICIA")
                .direccion("CALLE FICTICIA")
                .numeroCasa(10)
                .complementoDireccion("PISO 1", "OFICINA 2")
                .ubicacion(conCiudad())
                .telefono("021 000000")
                .email("ficticio@example.com")
                .sucursal("CASA CENTRAL")
                .actividad("12345", "ACTIVIDAD FICTICIA");
    }

    /** El receptor contribuyente B2B con los ocho campos del techo cargados; el DV y el país, por omisión. */
    static Receptor.Builder receptor() {
        return Receptor.contribuyente("1234567", TiTipCont.PERSONA_FISICA, "CLIENTE FICTICIO")
                .tipoOperacion(TiTiOpe.B2B)
                .nombreFantasia("CLIENTE")
                .direccion("AVENIDA FICTICIA")
                .numeroCasa(123)
                .ubicacion(conCiudad())
                .telefono("021 111111")
                .celular("0981 222222")
                .email("cliente@example.com")
                .codigoCliente("C-001");
    }

    /** Un local con teléfono. */
    static Local local(String direccion, String telefono) {
        return Local.create(direccion, conCiudad()).telefono(telefono).build();
    }

    /** El transporte con una salida y dos entregas, cada una con teléfono. */
    static Transporte.Builder transporte() {
        return Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.EMISOR_FACTURA_ELECTRONICA)
                .traslado(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 11))
                .salida(local("DEPOSITO FICTICIO", "021 333333"))
                .entrega(local("ENTREGA UNO", "021 444444"))
                .entrega(local("ENTREGA DOS", "021 555555"));
    }

    /** La factura con los 15 campos del techo cargados y el código de seguridad fijo. */
    static Comprobante.Builder factura() {
        return Comprobante.factura()
                .timbrado(12345678, LocalDate.of(2026, 1, 1))
                .numero(1, 1, 1)
                .fechaEmision(LocalDateTime.of(2026, 3, 10, 9, 30))
                .codigoSeguridad(CODIGO_SEGURIDAD)
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA)
                .moneda(CMondT.PYG)
                .infoEmisor("INFORMACION DEL EMISOR")
                .emisor(emisor().build())
                .receptor(receptor().build())
                .transporte(transporte().build())
                .item(Item.create("P001", "PRODUCTO FICTICIO").cantidad(1).precioUnitario(1000).iva10().build())
                .contado(Pago.create(TiTiPago.EFECTIVO).monto(1000).build());
    }

    /** Una nota de remisión con el receptor dado. */
    static Comprobante.Builder remision(Receptor receptor) {
        return Comprobante.notaRemision()
                .timbrado(12345678, LocalDate.of(2026, 1, 1))
                .numero(1, 1, 2)
                .fechaEmision(LocalDateTime.of(2026, 3, 10, 9, 30))
                .codigoSeguridad(CODIGO_SEGURIDAD)
                .emisor(emisor().build())
                .receptor(receptor)
                .transporte(transporte().build())
                .item(Item.create("P001", "PRODUCTO FICTICIO").cantidad(1).build());
    }

    /** El getter de cada ruta del techo, con el índice 0 en las entregas. */
    static Map<String, Function<Comprobante, Object>> getters() {
        Map<String, Function<Comprobante, Object>> m = new LinkedHashMap<>();
        m.put("infoEmisor", Comprobante::getInfoEmisor);
        m.put("emisor.nombreFantasia", e -> e.getEmisor().getNombreFantasia());
        m.put("emisor.complementoDireccion1", e -> e.getEmisor().getComplementoDireccion1());
        m.put("emisor.complementoDireccion2", e -> e.getEmisor().getComplementoDireccion2());
        m.put("emisor.sucursal", e -> e.getEmisor().getSucursal());
        m.put("receptor.nombreFantasia", e -> e.getReceptor().getNombreFantasia());
        m.put("receptor.direccion", e -> e.getReceptor().getDireccion());
        m.put("receptor.numeroCasa", e -> e.getReceptor().getNumeroCasa());
        m.put("receptor.ubicacion", e -> e.getReceptor().getUbicacion());
        m.put("receptor.telefono", e -> e.getReceptor().getTelefono());
        m.put("receptor.celular", e -> e.getReceptor().getCelular());
        m.put("receptor.email", e -> e.getReceptor().getEmail());
        m.put("receptor.codigoCliente", e -> e.getReceptor().getCodigoCliente());
        m.put("transporte.salida.telefono", e -> e.getTransporte().getSalida().getTelefono());
        m.put("transporte.entregas[].telefono", e -> e.getTransporte().getEntregas().get(0).getTelefono());
        return m;
    }

    /** La ruta de la vista de una ruta del techo: el índice 0 en las entregas. */
    static String enLaVista(String rutaDelTecho) {
        return rutaDelTecho.replace("[]", "[0]");
    }
}
