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

import java.util.List;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.PoliticaComprobante;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.ResultadoAjuste;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA8-02: {@code IGestorComprobante.flexible()} hace lo que dicen F1 y F2 (diseño, «El gestor de ejemplo») y cada cambio
 * deja su ajuste.
 */
public class GestorFlexibleEntradaTest {

    /** El receptor de F2: dirección, número de casa 123 y una ubicación con departamento y sin ciudad. */
    private static Receptor.Builder sinCiudad() {
        return DatosGestor.receptor().telefono(null).celular(null).ubicacion(DatosGestor.sinCiudad());
    }

    private static void afirmar(Ajuste a, String ruta, ResultadoAjuste resultado, Object antes, Object despues) {
        Assertions.assertEquals(ruta, a.getRuta());
        Assertions.assertEquals(resultado, a.getResultado());
        Assertions.assertEquals(antes, a.getValorAnterior());
        Assertions.assertEquals(despues, a.getValorNuevo());
        Assertions.assertNull(a.getMotivo());
    }

    /** F2: dirección, número de casa 123 y ubicación sin ciudad salen sin los tres, con tres ajustes {@code VACIADO}. */
    @Test
    public void f2VaciaLaDireccionElNumeroDeCasaYLaUbicacionSinCiudad() {
        Receptor cargado = sinCiudad().build();
        Comprobante e = DatosGestor.factura().receptor(cargado).gestor(IGestorComprobante.flexible()).build();
        Assertions.assertNull(e.getReceptor().getDireccion());
        Assertions.assertNull(e.getReceptor().getNumeroCasa());
        Assertions.assertNull(e.getReceptor().getUbicacion());
        List<Ajuste> a = e.getAjustes();
        Assertions.assertEquals(3, a.size());
        afirmar(a.get(0), "receptor.direccion", ResultadoAjuste.VACIADO, "AVENIDA FICTICIA", null);
        afirmar(a.get(1), "receptor.numeroCasa", ResultadoAjuste.VACIADO, 123, null);
        afirmar(a.get(2), "receptor.ubicacion", ResultadoAjuste.VACIADO, DatosGestor.sinCiudad(), null);
        // el objeto que cargó el integrador no cambia
        Assertions.assertEquals("AVENIDA FICTICIA", cargado.getDireccion());
        Assertions.assertEquals(Integer.valueOf(123), cargado.getNumeroCasa());
        Assertions.assertEquals(DatosGestor.sinCiudad(), cargado.getUbicacion());
        // lo demás del receptor queda igual
        Assertions.assertEquals(cargado.getEmail(), e.getReceptor().getEmail());
        Assertions.assertEquals(cargado.getDv(), e.getReceptor().getDv());
    }

    /** F2 sin número de casa ni ubicación: un solo ajuste, el de la dirección. */
    @Test
    public void f2SinNumeroDeCasaNiUbicacionDejaUnAjuste() {
        Receptor cargado = sinCiudad().numeroCasa(null).ubicacion(null).build();
        Comprobante e = DatosGestor.factura().receptor(cargado).gestor(IGestorComprobante.flexible()).build();
        Assertions.assertNull(e.getReceptor().getDireccion());
        Assertions.assertEquals(1, e.getAjustes().size());
        afirmar(e.getAjustes().get(0), "receptor.direccion", ResultadoAjuste.VACIADO, "AVENIDA FICTICIA", null);
    }

    /** F2 no actúa en la remisión: la dirección es obligatoria (D213). */
    @Test
    public void f2NoActuaEnLaRemision() {
        Receptor cargado = sinCiudad().build();
        Comprobante e = DatosGestor.remision(cargado).gestor(IGestorComprobante.flexible()).build();
        Assertions.assertEquals(cargado, e.getReceptor());
        Assertions.assertTrue(e.getAjustes().isEmpty());
        Assertions.assertEquals(DatosGestor.remision(cargado).build(), e);
    }

    /** F2 no actúa en una operación con el exterior (B2F). */
    @Test
    public void f2NoActuaEnB2F() {
        Receptor cargado = sinCiudad().tipoOperacion(TiTiOpe.B2F).build();
        Comprobante e = DatosGestor.factura().receptor(cargado).gestor(IGestorComprobante.flexible()).build();
        Assertions.assertEquals(cargado, e.getReceptor());
        Assertions.assertTrue(e.getAjustes().isEmpty());
    }

    /** Con un código de departamento desconocido (valor no admitido) no toca nada. */
    @Test
    public void conUnDepartamentoDesconocidoNoTocaNada() {
        Ubicacion desconocido = Ubicacion.create(99, 1, "ASUNCION (DISTRITO)", null, null);
        Assertions.assertFalse(desconocido.getValoresNoAdmitidos().isEmpty());
        Receptor cargado = sinCiudad().ubicacion(desconocido).build();
        Comprobante e = DatosGestor.factura().receptor(cargado).gestor(IGestorComprobante.flexible()).build();
        Assertions.assertEquals(cargado, e.getReceptor());
        Assertions.assertTrue(e.getAjustes().isEmpty());
        Assertions.assertTrue(e.getValoresNoAdmitidos().containsKey("receptor.ubicacion.departamento"));
    }

    /** F2 es todo o nada: si la política no deja vaciar alguna de las tres, no actúa y no deja ajustes (M8-19). */
    @Test
    public void f2EsTodoONadaConUnaPoliticaParcial() {
        PoliticaComprobante parcial = PoliticaComprobante.create().campo("receptor.direccion").campo("receptor.ubicacion").build();
        Receptor cargado = sinCiudad().build();
        Comprobante e = DatosGestor.factura().receptor(cargado).politica(parcial).gestor(IGestorComprobante.flexible()).build();
        Assertions.assertEquals(cargado, e.getReceptor());
        Assertions.assertTrue(e.getAjustes().isEmpty());
    }

    /** F2 no actúa con ciudad. */
    @Test
    public void f2NoActuaConCiudad() {
        Comprobante e = DatosGestor.factura().receptor(DatosGestor.receptor().build()).gestor(IGestorComprobante.flexible())
                .build();
        Assertions.assertTrue(e.getAjustes().isEmpty());
        Assertions.assertEquals(DatosGestor.factura().build(), e);
    }

    /** F1: un teléfono con letras se vacía; uno con {@code +}, espacios, guiones y paréntesis queda. */
    @Test
    public void f1VaciaElTelefonoConLetrasYDejaElQueTieneSignosDeTelefono() {
        Receptor cargado = DatosGestor.receptor().telefono("021 ABC 123").celular("+595 (981) 123-456").build();
        Comprobante e = DatosGestor.factura().receptor(cargado).gestor(IGestorComprobante.flexible()).build();
        Assertions.assertNull(e.getReceptor().getTelefono());
        Assertions.assertEquals("+595 (981) 123-456", e.getReceptor().getCelular());
        Assertions.assertEquals(1, e.getAjustes().size());
        afirmar(e.getAjustes().get(0), "receptor.telefono", ResultadoAjuste.VACIADO, "021 ABC 123", null);
        Assertions.assertEquals("021 ABC 123", cargado.getTelefono());
    }

    /** F1 sobre el celular, y caracteres que no son ASCII (un dígito árabe, un espacio duro, un punto). */
    @Test
    public void f1MiraCadaCaracter() {
        for (String malo : List.of("0981.222222", "0981 222222", "0981٢", "0981/22")) {
            Receptor cargado = DatosGestor.receptor().telefono("021 111111").celular(malo).build();
            Comprobante e = DatosGestor.factura().receptor(cargado).gestor(IGestorComprobante.flexible()).build();
            Assertions.assertNull(e.getReceptor().getCelular(), malo);
            Assertions.assertEquals("021 111111", e.getReceptor().getTelefono(), malo);
            afirmar(e.getAjustes().get(0), "receptor.celular", ResultadoAjuste.VACIADO, malo, null);
        }
    }

    /** F1 y F2 juntas: primero el teléfono y el celular, después la dirección. */
    @Test
    public void f1YF2JuntasEnSuOrden() {
        Receptor cargado = sinCiudad().telefono("SIN TELEFONO").celular("N/A").build();
        Comprobante e = DatosGestor.factura().receptor(cargado).gestor(IGestorComprobante.flexible()).build();
        List<String> rutas = e.getAjustes().stream().map(Ajuste::getRuta).toList();
        Assertions.assertEquals(List.of("receptor.telefono", "receptor.celular", "receptor.direccion",
                "receptor.numeroCasa", "receptor.ubicacion"), rutas);
    }

    /** {@code flexible()} devuelve siempre la misma instancia. */
    @Test
    public void flexibleEsSiempreLaMismaInstancia() {
        Assertions.assertSame(IGestorComprobante.flexible(), IGestorComprobante.flexible());
    }
}
