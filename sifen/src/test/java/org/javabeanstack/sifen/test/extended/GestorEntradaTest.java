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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.PoliticaComprobante;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.ResultadoAjuste;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.api.extended.VistaComprobante;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * CA8-03 (sin gestor no cambia nada y el gestor no cambia lo que no toca) y CA8-04 (el gestor no puede tocar lo que
 * no debe y no lanza: un test por motivo, M1 a M8, con el texto exacto de {@code getMotivo()}).
 */
public class GestorEntradaTest {
    private static final String M1 = "La ruta no existe.";
    private static final String M2 = "La ruta está fuera del techo: la librería no deja modificar este dato.";
    private static final String M3 = "El objeto no está cargado.";
    private static final String M4 = "El campo tiene un valor no admitido: no se puede vaciar ni reemplazar.";
    private static final String M5 = "Este campo solo se puede vaciar.";
    private static final String M6 = "La política no permite modificar este campo.";
    private static final String M7 = "La política solo permite vaciar este campo.";
    private static final String M8 = "No se puede vaciar en este documento (remisión u operación con el exterior).";

    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        cliente.close();
    }

    // ------------------------------------------------------------------ CA8-03

    /** Sin gestor: {@code getAjustes()} vacía y los valores tal como se cargaron. */
    @Test
    public void sinGestorNoCambiaNada() {
        Comprobante e = DatosGestor.factura().build();
        Assertions.assertTrue(e.getAjustes().isEmpty());
        Assertions.assertEquals(DatosGestor.receptor().build(), e.getReceptor());
        Assertions.assertEquals(DatosGestor.emisor().build(), e.getEmisor());
        Assertions.assertEquals(DatosGestor.transporte().build(), e.getTransporte());
        Assertions.assertEquals("INFORMACION DEL EMISOR", e.getInfoEmisor());
        Comprobante nulo = DatosGestor.factura().gestor(null).build();
        Assertions.assertTrue(nulo.getAjustes().isEmpty());
        Assertions.assertEquals(e, nulo);
    }

    /** Con el código de seguridad fijo, el comprobante con un gestor que no escribe es igual al mismo sin gestor. */
    @Test
    public void unGestorQueNoEscribeDaLaMismaEntrada() {
        Comprobante sin = DatosGestor.factura().build();
        Comprobante lee = DatosGestor.factura().gestor(v -> v.get("receptor.telefono")).build();
        Assertions.assertEquals(sin, lee);
        Assertions.assertEquals(sin.hashCode(), lee.hashCode());
        Assertions.assertTrue(lee.getAjustes().isEmpty());
        // escribe y vuelve al valor de antes: sin efecto neto, sin ajuste
        Comprobante vuelve = DatosGestor.factura().gestor(v -> {
            v.set("receptor.telefono", "021 999999");
            v.set("receptor.telefono", "  021 111111  ");
        }).build();
        Assertions.assertEquals(sin, vuelve);
        Assertions.assertTrue(vuelve.getAjustes().isEmpty());
    }

    /** Sin fijarlo, el código de seguridad del comprobante final es el de {@code vista.getComprobante()}. */
    @Test
    public void elCodigoDeSeguridadEsElDelComprobanteDelPaso1() {
        AtomicReference<String> visto = new AtomicReference<>();
        Comprobante e = DatosGestor.factura().codigoSeguridad(null).gestor(v -> {
            visto.set(v.getComprobante().getCodigoSeguridad());
            v.set("receptor.email", "otro@example.com");
        }).build();
        Assertions.assertNotNull(visto.get());
        Assertions.assertEquals(visto.get(), e.getCodigoSeguridad());
        Assertions.assertEquals("otro@example.com", e.getReceptor().getEmail());
    }

    /**
     * Un gestor que modifica {@code receptor.telefono}, {@code emisor.sucursal} y
     * {@code transporte.entregas[0].telefono} en objetos con valores no admitidos en otros campos y un DV por omisión:
     * el comprobante final tiene los mismos valores no admitidos que el del paso 1, los mismos DV y país, y los objetos
     * que cargó el integrador no cambian.
     */
    @Test
    public void elObjetoRearmadoConservaLoQueElGestorNoToco() {
        Receptor receptor = DatosGestor.receptor().tipoOperacion(99).build();
        Emisor emisor = DatosGestor.emisor().tipoRegimen(99).build();
        Local entrega = Local.create("ENTREGA UNO", Ubicacion.create(99, 1, "X")).numeroCasa(40000).telefono("021 444444")
                .build();
        Transporte transporte = Transporte.create(1, 1).salida(DatosGestor.local("DEPOSITO", "021 333333"))
                .entrega(entrega).build();
        AtomicReference<Comprobante> paso1 = new AtomicReference<>();
        Comprobante e = DatosGestor.factura().receptor(receptor).emisor(emisor).transporte(transporte).gestor(v -> {
            paso1.set(v.getComprobante());
            v.set("receptor.telefono", "021 999999");
            v.set("emisor.sucursal", "SUCURSAL NUEVA");
            v.set("transporte.entregas[0].telefono", "021 888888");
        }).build();
        Assertions.assertEquals(List.of("emisor.tipoRegimen", "receptor.tipoOperacion",
                "transporte.entregas[0].numeroCasa", "transporte.entregas[0].ubicacion.departamento"),
                new ArrayList<>(paso1.get().getValoresNoAdmitidos().keySet()));
        Assertions.assertEquals(paso1.get().getValoresNoAdmitidos(), e.getValoresNoAdmitidos());
        Assertions.assertEquals("021 999999", e.getReceptor().getTelefono());
        Assertions.assertEquals("SUCURSAL NUEVA", e.getEmisor().getSucursal());
        Assertions.assertEquals("021 888888", e.getTransporte().getEntregas().get(0).getTelefono());
        Assertions.assertEquals(3, e.getAjustes().size());
        for (Ajuste a : e.getAjustes()) {
            Assertions.assertEquals(ResultadoAjuste.MODIFICADO, a.getResultado(), a.getRuta());
        }
        // DV y país por omisión, sin recalcular
        Assertions.assertNotNull(paso1.get().getReceptor().getDv());
        Assertions.assertEquals(paso1.get().getReceptor().getDv(), e.getReceptor().getDv());
        Assertions.assertEquals(paso1.get().getReceptor().getPais(), e.getReceptor().getPais());
        Assertions.assertEquals(paso1.get().getEmisor().getDv(), e.getEmisor().getDv());
        Assertions.assertEquals(paso1.get().getReceptor().getValoresNoAdmitidos(), e.getReceptor().getValoresNoAdmitidos());
        Assertions.assertEquals(paso1.get().getEmisor().getValoresNoAdmitidos(), e.getEmisor().getValoresNoAdmitidos());
        Assertions.assertEquals(paso1.get().getTransporte().getValoresNoAdmitidos(),
                e.getTransporte().getValoresNoAdmitidos());
        // los objetos que cargó el integrador no cambian
        Assertions.assertEquals("021 111111", receptor.getTelefono());
        Assertions.assertEquals("CASA CENTRAL", emisor.getSucursal());
        Assertions.assertEquals("021 444444", transporte.getEntregas().get(0).getTelefono());
        Assertions.assertSame(transporte.getSalida(), e.getTransporte().getSalida());
        Assertions.assertSame(transporte.getVehiculos(), e.getTransporte().getVehiculos());
        // lo demás del comprobante es lo mismo
        Assertions.assertEquals(paso1.get().getItems(), e.getItems());
        Assertions.assertEquals(paso1.get().getPagos(), e.getPagos());
        Assertions.assertEquals(paso1.get().getCodigoSeguridad(), e.getCodigoSeguridad());
    }

    /** Una nota desde una factura con gestor no hereda el gestor ni la política. */
    @Test
    public void unaNotaDesdeLaFacturaNoHeredaElGestorNiLaPolitica() {
        AtomicInteger llamadas = new AtomicInteger();
        IGestorComprobante gestor = v -> {
            llamadas.incrementAndGet();
            v.set("receptor.codigoCliente", "C-999");
        };
        PoliticaComprobante nada = PoliticaComprobante.create().build();
        Comprobante factura = DatosGestor.factura().gestor(gestor).build();
        Assertions.assertEquals(1, llamadas.get());
        Assertions.assertEquals(1, factura.getAjustes().size());
        Comprobante nota = Comprobante.notaCredito(factura, "0".repeat(44)).motivo(1).build();
        Assertions.assertEquals(1, llamadas.get(), "la nota no llama al gestor de la factura");
        Assertions.assertTrue(nota.getAjustes().isEmpty());
        // la nota copia el receptor de la factura ya construida, como lo dejó su gestor
        Assertions.assertEquals("C-999", nota.getReceptor().getCodigoCliente());
        // la política tampoco se hereda: un gestor nuevo en la nota escribe con todo el techo
        Comprobante conPolitica = DatosGestor.factura().politica(nada).gestor(v -> v.set("receptor.email", "x@example.com"))
                .build();
        Assertions.assertEquals(M6, conPolitica.getAjustes().get(0).getMotivo());
        Comprobante notaConGestor = Comprobante.notaCredito(conPolitica, "0".repeat(44))
                .gestor(v -> v.set("receptor.email", "x@example.com")).build();
        Assertions.assertEquals("x@example.com", notaConGestor.getReceptor().getEmail());
    }

    /** {@code ComprobanteValidado.getAjustes()} devuelve los del comprobante. */
    @Test
    public void laValidacionLlevaLosAjustes() throws Exception {
        Comprobante e = DatosGestor.factura().gestor(v -> v.clear("receptor.telefono")).build();
        ComprobanteValidado v = cliente.validate(e);
        Assertions.assertEquals(e.getAjustes(), v.getAjustes());
        Assertions.assertEquals(1, v.getAjustes().size());
        Assertions.assertTrue(cliente.validate(DatosGestor.factura().build()).getAjustes().isEmpty());
    }

    // ------------------------------------------------------------------ CA8-04

    /** Corre un gestor sobre la factura, comprueba que no cambió nada y devuelve su único ajuste. */
    private static Ajuste ignorado(Comprobante.Builder b, Consumer<VistaComprobante> escritura) {
        Comprobante esperada = b.build();
        Comprobante e = b.gestor(escritura::accept).build();
        Assertions.assertEquals(esperada, e, "el dato queda como estaba");
        Assertions.assertEquals(1, e.getAjustes().size(), e.getAjustes().toString());
        Ajuste a = e.getAjustes().get(0);
        Assertions.assertEquals(ResultadoAjuste.IGNORADO_NO_PERMITIDO, a.getResultado());
        return a;
    }

    private static void motivo(String esperado, Comprobante.Builder b, Consumer<VistaComprobante> escritura) {
        Assertions.assertEquals(esperado, ignorado(b, escritura).getMotivo());
    }

    /** M1: una ruta inexistente, {@code []} y {@code [01]} en la vista, y una nula. */
    @Test
    public void m1LaRutaNoExiste() {
        motivo(M1, DatosGestor.factura(), v -> v.set("receptor.noExiste", "x"));
        motivo(M1, DatosGestor.factura(), v -> v.set("transporte.entregas[].telefono", "021 1"));
        motivo(M1, DatosGestor.factura(), v -> v.set("transporte.entregas[01].telefono", "021 1"));
        motivo(M1, DatosGestor.factura(), v -> v.clear("transporte.entregas[-1].telefono"));
        Ajuste nula = ignorado(DatosGestor.factura(), v -> v.set(null, "x"));
        Assertions.assertEquals(M1, nula.getMotivo());
        Assertions.assertNull(nula.getRuta());
        Assertions.assertNull(nula.getValorAnterior());
        Assertions.assertEquals("x", nula.getValorNuevo());
    }

    /** M2: el RUC, un importe, una fecha y un índice fuera de rango en una ruta que no es del techo. */
    @Test
    public void m2LaRutaEstaFueraDelTecho() {
        motivo(M2, DatosGestor.factura(), v -> v.set("receptor.ruc", "7654321"));
        motivo(M2, DatosGestor.factura(), v -> v.set("items[0].precioUnitario", "1"));
        motivo(M2, DatosGestor.factura(), v -> v.clear("fechaEmision"));
        motivo(M2, DatosGestor.factura(), v -> v.clear("items[99].cantidad"));
        motivo(M2, DatosGestor.factura(), v -> v.clear("receptor"));
        motivo(M2, DatosGestor.factura(), v -> v.clear("receptor.ubicacion.ciudad"));
    }

    /** M3: {@code receptor.telefono} sin receptor, un índice fuera de rango y la salida sin transporte. */
    @Test
    public void m3ElObjetoNoEstaCargado() {
        motivo(M3, DatosGestor.factura().receptor(null), v -> v.set("receptor.telefono", "021 1"));
        motivo(M3, DatosGestor.factura(), v -> v.set("transporte.entregas[5].telefono", "021 1"));
        motivo(M3, DatosGestor.factura(), v -> v.set("transporte.entregas[99999999999].telefono", "021 1"));
        motivo(M3, DatosGestor.factura().transporte(null), v -> v.clear("transporte.salida.telefono"));
        motivo(M3, DatosGestor.factura().emisor(null), v -> v.clear("emisor.sucursal"));
    }

    /** M4: vaciar una ubicación con un código desconocido; la validación lo sigue informando. */
    @Test
    public void m4ElCampoTieneUnValorNoAdmitido() throws Exception {
        Receptor receptor = DatosGestor.receptor().ubicacion(Ubicacion.create(99, 1, "ASUNCION (DISTRITO)")).build();
        Ajuste a = ignorado(DatosGestor.factura().receptor(receptor), v -> v.clear("receptor.ubicacion"));
        Assertions.assertEquals(M4, a.getMotivo());
        Assertions.assertEquals(receptor.getUbicacion(), a.getValorAnterior());
        Assertions.assertNull(a.getValorNuevo());
        Comprobante e = DatosGestor.factura().receptor(receptor).gestor(v -> v.clear("receptor.ubicacion")).build();
        ComprobanteValidado validado = cliente.validate(e);
        List<String> rutas = validado.getErrores().stream().filter(ErrorComprobante::isValorNoAdmitido).map(ErrorComprobante::getRuta)
                .toList();
        Assertions.assertTrue(rutas.contains("receptor.ubicacion.departamento"), rutas.toString());
        Assertions.assertFalse(validado.isValida());
        // tampoco se reemplaza: M4 se evalúa antes que M5, así que un set con valor también da M4, no M5
        motivo(M4, DatosGestor.factura().receptor(receptor), v -> v.set("receptor.ubicacion", "ASUNCION"));
    }

    /** M5: {@code set} con valor en las tres rutas de solo vaciado. */
    @Test
    public void m5EsteCampoSoloSePuedeVaciar() {
        motivo(M5, DatosGestor.factura(), v -> v.set("receptor.numeroCasa", "5"));
        motivo(M5, DatosGestor.factura(), v -> v.set("receptor.ubicacion", "ASUNCION"));
        motivo(M5, DatosGestor.factura(), v -> v.set("emisor.nombreFantasia", "OTRO NOMBRE"));
    }

    /** M6: un campo fuera de la política. */
    @Test
    public void m6LaPoliticaNoPermite() {
        PoliticaComprobante soloEmail = PoliticaComprobante.create().campo("receptor.email").build();
        motivo(M6, DatosGestor.factura().politica(soloEmail), v -> v.set("receptor.telefono", "021 1"));
        motivo(M6, DatosGestor.factura().politica(soloEmail), v -> v.clear("receptor.telefono"));
    }

    /** M7: {@code set} con valor en un campo de solo vaciado de la política. */
    @Test
    public void m7LaPoliticaSoloPermiteVaciar() {
        PoliticaComprobante p = PoliticaComprobante.create().campoSoloVaciado("receptor.email").build();
        Ajuste a = ignorado(DatosGestor.factura().politica(p), v -> v.set("receptor.email", " nuevo@example.com "));
        Assertions.assertEquals(M7, a.getMotivo());
        Assertions.assertEquals("cliente@example.com", a.getValorAnterior());
        Assertions.assertEquals("nuevo@example.com", a.getValorNuevo(), "el valor que se quiso poner, ya normalizado");
    }

    /** M8: en una remisión, {@code clear}, {@code set(ruta, null)} y {@code set(ruta, "   ")} sobre la dirección. */
    @Test
    public void m8NoSePuedeVaciarEnLaRemision() {
        Receptor receptor = DatosGestor.receptor().build();
        String nulo = null;
        motivo(M8, DatosGestor.remision(receptor), v -> v.clear("receptor.direccion"));
        motivo(M8, DatosGestor.remision(receptor), v -> v.set("receptor.direccion", nulo));
        motivo(M8, DatosGestor.remision(receptor), v -> v.set("receptor.direccion", "   "));
        motivo(M8, DatosGestor.remision(receptor), v -> v.clear("receptor.numeroCasa"));
        motivo(M8, DatosGestor.remision(receptor), v -> v.clear("receptor.ubicacion"));
        Receptor b2f = DatosGestor.receptor().tipoOperacion(TiTiOpe.B2F).build();
        motivo(M8, DatosGestor.factura().receptor(b2f), v -> v.clear("receptor.direccion"));
        // asignar la dirección sí se puede en la remisión
        Comprobante e = DatosGestor.remision(receptor).gestor(v -> v.set("receptor.direccion", "OTRA")).build();
        Assertions.assertEquals("OTRA", e.getReceptor().getDireccion());
    }

    /** Los motivos se evalúan en orden: vale el primero. */
    @Test
    public void losMotivosSeEvaluanEnOrden() {
        // fuera de la política y de solo vaciado: M5 antes que M6
        motivo(M5, DatosGestor.factura().politica(PoliticaComprobante.create().build()), v -> v.set("receptor.numeroCasa", "5"));
        // sin receptor y no admitido no puede darse; sin receptor y fuera de la política: M3 antes que M6
        motivo(M3, DatosGestor.factura().receptor(null).politica(PoliticaComprobante.create().build()),
                v -> v.clear("receptor.telefono"));
        // remisión y política vacía: M6 antes que M8
        motivo(M6, DatosGestor.remision(DatosGestor.receptor().build()).politica(PoliticaComprobante.create().build()),
                v -> v.clear("receptor.direccion"));
    }

    /** Un {@code set} ignorado y después un {@code clear} aplicado sobre la misma ruta: dos ajustes, primero el aplicado. */
    @Test
    public void unIgnoradoYUnAplicadoSobreLaMismaRuta() {
        Comprobante e = DatosGestor.factura().gestor(v -> {
            v.set("receptor.numeroCasa", "5");
            v.clear("receptor.numeroCasa");
        }).build();
        Assertions.assertNull(e.getReceptor().getNumeroCasa());
        Assertions.assertEquals(2, e.getAjustes().size());
        Assertions.assertEquals(ResultadoAjuste.VACIADO, e.getAjustes().get(0).getResultado());
        Assertions.assertEquals(ResultadoAjuste.IGNORADO_NO_PERMITIDO, e.getAjustes().get(1).getResultado());
        Assertions.assertEquals(M5, e.getAjustes().get(1).getMotivo());
        Assertions.assertEquals(123, e.getAjustes().get(1).getValorAnterior());
        Assertions.assertEquals("5", e.getAjustes().get(1).getValorNuevo());
    }

    /**
     * El mismo intento repetido se anota una vez, con el valor anterior del primer intento (con lo ya escrito) y el
     * último que se quiso poner; las rutas, por su primera escritura.
     */
    @Test
    public void elMismoIntentoSeAnotaUnaVezYLasRutasVanPorSuPrimeraEscritura() {
        PoliticaComprobante p = PoliticaComprobante.create().campo("receptor.telefono").campoSoloVaciado("receptor.email").build();
        Comprobante e = DatosGestor.factura().politica(p).gestor(v -> {
            v.set("receptor.email", "uno@example.com");        // M7
            v.set("receptor.telefono", "021 999999");          // aplicado
            v.set("receptor.email", "dos@example.com");        // M7 otra vez
            v.set("receptor.ruc", "1");                        // M2
            v.clear("receptor.email");                         // aplicado
        }).build();
        List<Ajuste> a = e.getAjustes();
        Assertions.assertEquals(4, a.size(), a.toString());
        Assertions.assertEquals("receptor.email", a.get(0).getRuta());
        Assertions.assertEquals(ResultadoAjuste.VACIADO, a.get(0).getResultado());
        Assertions.assertEquals("receptor.email", a.get(1).getRuta());
        Assertions.assertEquals(M7, a.get(1).getMotivo());
        Assertions.assertEquals("cliente@example.com", a.get(1).getValorAnterior());
        Assertions.assertEquals("dos@example.com", a.get(1).getValorNuevo());
        Assertions.assertEquals("receptor.telefono", a.get(2).getRuta());
        Assertions.assertEquals(ResultadoAjuste.MODIFICADO, a.get(2).getResultado());
        Assertions.assertEquals("receptor.ruc", a.get(3).getRuta());
        Assertions.assertEquals(M2, a.get(3).getMotivo());
        Assertions.assertNull(a.get(3).getValorAnterior(), "vista.get de una ruta fuera del techo es null");
        // el valor anterior de un ignorado es el del momento del intento, con lo ya escrito
        Comprobante ya = DatosGestor.factura().politica(p).gestor(v -> {
            v.set("receptor.telefono", "021 999999");
            v.clear("receptor.telefono");
            v.set("receptor.telefono", "021 888888");
            v.set("receptor.email", "otro@example.com");
        }).build();
        Assertions.assertEquals("021 888888", ya.getReceptor().getTelefono());
    }

    /** {@code ASIGNADO}: el campo estaba sin cargar. */
    @Test
    public void asignadoEnUnCampoSinCargar() {
        Comprobante e = DatosGestor.factura().receptor(DatosGestor.receptor().codigoCliente(null).build())
                .gestor(v -> v.set("receptor.codigoCliente", " C-777 ")).build();
        Assertions.assertEquals("C-777", e.getReceptor().getCodigoCliente());
        Ajuste a = e.getAjustes().get(0);
        Assertions.assertEquals(ResultadoAjuste.ASIGNADO, a.getResultado());
        Assertions.assertNull(a.getValorAnterior());
        Assertions.assertEquals("C-777", a.getValorNuevo());
        Assertions.assertEquals("Ajuste[ruta=receptor.codigoCliente, resultado=ASIGNADO]", a.toString());
    }

    /** {@code isPermitido}: una fila por caso de su definición. */
    @Test
    public void isPermitidoUnaFilaPorCaso() {
        PoliticaComprobante p = PoliticaComprobante.create().campo("receptor.telefono").campo("receptor.numeroCasa")
                .campoSoloVaciado("receptor.email").campo("receptor.ubicacion").build();
        Receptor desconocido = DatosGestor.receptor().ubicacion(Ubicacion.create(99, 1, "X")).build();
        Object[][] filas = {
            // ruta, receptor, se esperaba
            {"receptor.telefono", DatosGestor.receptor().build(), true},        // del techo, asignable, campo, cargado
            {"receptor.telefono", DatosGestor.receptor().telefono(null).build(), true},   // sin valor: igual se asigna
            {null, DatosGestor.receptor().build(), false},                      // nula
            {"receptor.noExiste", DatosGestor.receptor().build(), false},       // no existe
            {"receptor.ruc", DatosGestor.receptor().build(), false},            // fuera del techo
            {"receptor.numeroCasa", DatosGestor.receptor().build(), false},     // solo vaciar en el techo
            {"receptor.celular", DatosGestor.receptor().build(), false},        // fuera de la política
            {"receptor.email", DatosGestor.receptor().build(), false},          // campoSoloVaciado
            {"receptor.telefono", null, false},                                 // objeto no cargado
            {"receptor.ubicacion", desconocido, false},                         // valor no admitido
        };
        for (Object[] f : filas) {
            String ruta = (String) f[0];
            boolean[] permitido = new boolean[1];
            DatosGestor.factura().receptor((Receptor) f[1]).politica(p).gestor(v -> permitido[0] = v.isPermitido(ruta))
                    .build();
            Assertions.assertEquals(f[2], permitido[0], ruta + " / " + f[1]);
        }
        // después del cierre, false
        AtomicReference<VistaComprobante> guardada = new AtomicReference<>();
        DatosGestor.factura().gestor(guardada::set).build();
        Assertions.assertFalse(guardada.get().isPermitido("receptor.telefono"));
    }

    /** {@code vista.get}: el valor actual de un campo del techo, con lo ya escrito; {@code null} fuera del techo. */
    @Test
    public void getDevuelveElValorActual() {
        List<Object> leidos = new ArrayList<>();
        DatosGestor.factura().gestor(v -> {
            leidos.add(v.get("receptor.telefono"));
            v.set("receptor.telefono", "021 999999");
            leidos.add(v.get("receptor.telefono"));
            leidos.add(v.getComprobante().getReceptor().getTelefono());
            leidos.add(v.get("receptor.ruc"));
            leidos.add(v.get(null));
            leidos.add(v.get("transporte.entregas[1].telefono"));
            leidos.add(v.get("transporte.entregas[2].telefono"));
            leidos.add(v.get("receptor.numeroCasa"));
            leidos.add(v.get("receptor.ubicacion"));
        }).build();
        List<Object> esperados = new ArrayList<>();
        esperados.add("021 111111");
        esperados.add("021 999999");
        esperados.add("021 111111");
        esperados.add(null);
        esperados.add(null);
        esperados.add("021 555555");
        esperados.add(null);
        esperados.add(123);
        esperados.add(DatosGestor.conCiudad());
        Assertions.assertEquals(esperados, leidos);
    }
}
