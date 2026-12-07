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

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TcCondNeg;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Los tipos de la remisión, el transporte y la autofactura de la entrada neutra: {@code Transporte}, {@code Local},
 * {@code Vehiculo}, {@code Transportista} y {@code Vendedor}, los campos de la remisión en {@code Comprobante} y la
 * constancia de {@code DocumentoAsociado}, con las reglas de los tipos de la factura: forma (RF1), normalizaciones
 * (D12), códigos primitivos (D13), números con rango (D27), valores no admitidos (D26), valores por omisión en
 * {@code build()} (D29, D40, D42), D43, {@code equals}/{@code hashCode} por valor y {@code toString} sin datos de
 * personas. Los casos salen de las tablas (diseño, «Interfaz completa» y «Valores por omisión»), no del código.
 */
public class TiposRemisionEntradaTest {
    /**
     * RUC del agente: el del receptor ficticio de {@code CasosDePrueba} y {@code CasosEntrada}, nunca un número con
     * forma de RUC asignado (M4-02, RNF7).
     */
    private static final String RUC_AGENTE = "80654321";

    /** Los cinco tipos de la remisión, el transporte y la autofactura. */
    static final List<Class<?>> TIPOS = List.of(Transporte.class, Local.class, Vehiculo.class, Transportista.class,
            Vendedor.class);

    private static Ubicacion asuncion() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)");
    }

    private static Transportista transportista() {
        return Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "TRANSPORTES FICTICIOS")
                .chofer("7654321", "CHOFER FICTICIO", "CASA DEL CHOFER").domicilioFiscal("DOMICILIO FISCAL")
                .agente("AGENTE FICTICIO", RUC_AGENTE, "CASA DEL AGENTE").build();
    }

    private static Transporte transporte() {
        return Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.EMISOR_FACTURA_ELECTRONICA).tipo(TiTTrans.PROPIO)
                .traslado(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2))
                .salida(Local.create("CALLE DE SALIDA", asuncion()).numeroCasa(1).telefono("0981111111").build())
                .entrega(Local.create("CALLE DE ENTREGA", asuncion()).build())
                .vehiculo(Vehiculo.create("CAMION", "MARCA").matricula("ABC123").build())
                .transportista(transportista()).build();
    }

    private static Vendedor vendedor() {
        return Vendedor.noContribuyente(TiTipDoc.CEDULA_PARAGUAYA, "2345678", "VENDEDOR FICTICIO").direccion("CAMINO")
                .numeroCasa(0).ubicacion(asuncion()).lugarTransaccion("LUGAR", asuncion()).build();
    }

    // ------------------------------------------------------------------ forma (RF1)

    @Test
    public void losTiposYSusBuildersSonFinalesSinSettersNiConstructoresPublicos() {
        List<String> malos = new ArrayList<>();
        List<Class<?>> todos = new ArrayList<>(TIPOS);
        for (Class<?> t : TIPOS) {
            Assertions.assertTrue(t.isAnnotationPresent(org.javabeanstack.sifen.Provisional.class), t.getName());
            for (Class<?> anidada : t.getDeclaredClasses()) {
                if (Modifier.isPublic(anidada.getModifiers())) {
                    todos.add(anidada);
                }
            }
        }
        Assertions.assertEquals(10, todos.size(), "cinco tipos con su builder");
        for (Class<?> c : todos) {
            if (!Modifier.isFinal(c.getModifiers())) {
                malos.add(c.getName() + " no es final");
            }
            for (Constructor<?> k : c.getDeclaredConstructors()) {
                if (Modifier.isPublic(k.getModifiers()) || Modifier.isProtected(k.getModifiers())) {
                    malos.add(c.getName() + " tiene un constructor público");
                }
            }
            for (Method m : c.getDeclaredMethods()) {
                if (Modifier.isPublic(m.getModifiers()) && m.getName().startsWith("set")) {
                    malos.add(c.getName() + "." + m.getName());
                }
            }
        }
        for (Class<?> c : TIPOS) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (!f.isSynthetic() && !Modifier.isFinal(f.getModifiers())) {
                    malos.add(c.getSimpleName() + "." + f.getName() + " no es final");
                }
            }
        }
        Assertions.assertTrue(malos.isEmpty(), String.join("\n", malos));
    }

    // ------------------------------------------------------------------ equals y hashCode

    private static <T> void porValor(Supplier<T> uno, T distinto) {
        T a = uno.get();
        T b = uno.get();
        Assertions.assertNotSame(a, b);
        Assertions.assertEquals(a, b);
        Assertions.assertEquals(a.hashCode(), b.hashCode());
        Assertions.assertNotEquals(a, distinto);
        Assertions.assertNotEquals(a, null);
    }

    @Test
    public void losTiposNuevosSeComparanPorValor() {
        porValor(TiposRemisionEntradaTest::transporte, Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.TERCERO).build());
        porValor(() -> Local.create("A", asuncion()).numeroCasa(1).build(), Local.create("A", asuncion()).numeroCasa(2).build());
        porValor(() -> Vehiculo.create("A", "B").matricula("M").build(), Vehiculo.create("A", "B").identificacion("M").build());
        porValor(TiposRemisionEntradaTest::transportista, Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "OTRO").build());
        porValor(TiposRemisionEntradaTest::vendedor, Vendedor.extranjero(TiTipDoc.CEDULA_PARAGUAYA, "2345678",
                "VENDEDOR FICTICIO").build());
        porValor(() -> DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_MICROPRODUCTORES, 1L, "C"),
                DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_MICROPRODUCTORES, 2L, "C"));
        Assertions.assertNotEquals(DocumentoAsociado.constancia(1), DocumentoAsociado.constancia(2));
        Assertions.assertNotEquals(DocumentoAsociado.constancia(1, 1L, "A"), DocumentoAsociado.constancia(1, 1L, "B"));
        // los campos de la remisión entran en el equals de Comprobante
        porValor(() -> remision().build(), remision().kilometros(26).build());
        Assertions.assertNotEquals(remision().build(), remision().vendedor(vendedor()).build());
        Assertions.assertNotEquals(remision().build(), remision().motivoTraslado(TiMotivTras.OTRO).build());
        Assertions.assertNotEquals(remision().build(), remision().fechaFactura(LocalDate.of(2026, 1, 1)).build());
        Assertions.assertNotEquals(remision().build(), remision().responsableEmision(2).build());
        Assertions.assertNotEquals(remision().build(), remision().descripcionMotivoTraslado("X").build());
        Assertions.assertNotEquals(remision().build(), remision().transporte(Transporte.create(1, 2).build()).build());
        // los valores no admitidos de los tipos nuevos también
        Assertions.assertNotEquals(Local.create("A", null).numeroCasa(40000).build(), Local.create("A", null).numeroCasa(40001).build());
    }

    private static Comprobante.Builder remision() {
        return Comprobante.notaRemision().codigoSeguridad("000000001").motivoTraslado(TiMotivTras.TRASLADO_POR_VENTAS)
                .responsableEmision(TiRespEmiNR.EMISOR_FACTURA).kilometros(25).transporte(transporte())
                .item(Item.create("A", "B").cantidad(1).build());
    }

    // ------------------------------------------------------------------ inmutabilidad

    @Test
    public void lasListasDelTransporteNoSePuedenModificarNiCambianConElBuilder() {
        Transporte.Builder b = Transporte.create(1, 1).entrega(Local.create("A", null).build())
                .vehiculo(Vehiculo.create("A", "B").build());
        Transporte t = b.build();
        b.entrega(Local.create("B", null).build()).vehiculo(Vehiculo.create("C", "D").build());
        Assertions.assertEquals(1, t.getEntregas().size());
        Assertions.assertEquals(1, t.getVehiculos().size());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> t.getEntregas().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> t.getVehiculos().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> t.getValoresNoAdmitidos().put("a", "b"));
        // los métodos de lista acumulan e ignoran el null
        Transporte t2 = Transporte.create(1, 1).entrega(null).vehiculo(null).entrega(Local.create("A", null).build()).build();
        Assertions.assertEquals(1, t2.getEntregas().size());
        Assertions.assertEquals(0, t2.getVehiculos().size());
    }

    // ------------------------------------------------------------------ toString

    @Test
    public void elToStringNoMuestraDatosDePersonas() {
        Comprobante comprobante = remision().vendedor(vendedor()).build();
        String todos = transporte() + " " + transportista() + " " + vendedor() + " "
                + Local.create("CALLE DE SALIDA", asuncion()).telefono("0981111111").build() + " "
                + Vehiculo.create("CAMION", "MARCA").matricula("ABC123").identificacion("CHASIS-1").build() + " "
                + DocumentoAsociado.constancia(1, 1234567L, "CONTROL-1") + " " + comprobante;
        for (String dato : List.of(CasosDePrueba.RUC_EMISOR, "TRANSPORTES FICTICIOS", "7654321", "CHOFER FICTICIO", "CASA DEL CHOFER",
                "DOMICILIO FISCAL", "AGENTE FICTICIO", RUC_AGENTE, "CASA DEL AGENTE", "2345678", "VENDEDOR FICTICIO",
                "CAMINO", "LUGAR", "CALLE DE SALIDA", "0981111111", "ABC123", "CHASIS-1", "1234567", "CONTROL-1")) {
            Assertions.assertFalse(todos.contains(dato), "el toString muestra " + dato + ": " + todos);
        }
        Assertions.assertEquals("Transportista[contribuyente]", transportista().toString());
        Assertions.assertEquals("Transportista[noContribuyente]", Transportista.noContribuyente(1, "1", "X").build().toString());
        Assertions.assertEquals("Vendedor[noContribuyente]", vendedor().toString());
        Assertions.assertEquals("Vendedor[extranjero]", Vendedor.extranjero(1, "1", "X").build().toString());
        Assertions.assertEquals("Transporte[modalidad=TERRESTRE]", transporte().toString());
        Assertions.assertEquals("Local[departamento=CAPITAL, ciudad=1]", Local.create("X", asuncion()).build().toString());
        Assertions.assertEquals("Vehiculo[tipo=CAMION, marca=MARCA]", Vehiculo.create("CAMION", "MARCA").matricula("ABC123").build().toString());
        Assertions.assertEquals("DocumentoAsociado[constancia]", DocumentoAsociado.constancia(1).toString());
        Assertions.assertTrue(comprobante.toString().contains("NOTA_DE_REMISION_ELECTRONICA"), comprobante.toString());
        // con un valor no admitido, solo la clave
        String conNoAdmitido = Transporte.create(9, 1).build().toString();
        Assertions.assertTrue(conNoAdmitido.contains("noAdmitidos=[modalidad]"), conNoAdmitido);
    }

    // ------------------------------------------------------------------ fábricas (CA4-05)

    @Test
    public void lasFabricasFijanLoQueDiceElDiseno() {
        Assertions.assertEquals(TTiDE.NOTA_DE_REMISION_ELECTRONICA, Comprobante.notaRemision().build().getTipoDocumento());
        Assertions.assertEquals(TTiDE.AUTOFACTURA_ELECTRONICA, Comprobante.autofactura().build().getTipoDocumento());
        Assertions.assertTrue(Transportista.contribuyente("1", "A").build().isContribuyente());
        Assertions.assertFalse(Transportista.noContribuyente(TiTipDoc.PASAPORTE, "1", "A").build().isContribuyente());
        Assertions.assertFalse(Transportista.noContribuyente(2, "1", "A").build().isContribuyente());
        Assertions.assertEquals(TiTipDoc.PASAPORTE, Transportista.noContribuyente(2, "1", "A").build().getTipoDocumento());
        Assertions.assertFalse(Vendedor.noContribuyente(TiTipDoc.PASAPORTE, "1", "A").build().isExtranjero());
        Assertions.assertFalse(Vendedor.noContribuyente(2, "1", "A").build().isExtranjero());
        Assertions.assertTrue(Vendedor.extranjero(TiTipDoc.PASAPORTE, "1", "A").build().isExtranjero());
        Assertions.assertTrue(Vendedor.extranjero(2, "1", "A").build().isExtranjero());
        DocumentoAsociado c = DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE);
        Assertions.assertTrue(c.isConstancia());
        Assertions.assertFalse(c.isElectronico());
        Assertions.assertFalse(c.isImpreso());
        Assertions.assertEquals(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE, c.getTipoConstancia());
        Assertions.assertNull(c.getNumeroConstancia());
        Assertions.assertNull(c.getNumeroControl());
        DocumentoAsociado m = DocumentoAsociado.constancia(2, 123L, " CTRL ");
        Assertions.assertEquals(TdTipCons.CONSTANCIA_MICROPRODUCTORES, m.getTipoConstancia());
        Assertions.assertEquals(Long.valueOf(123L), m.getNumeroConstancia());
        Assertions.assertEquals("CTRL", m.getNumeroControl(), "N4");
        Assertions.assertFalse(DocumentoAsociado.electronico("1").isConstancia());
        Assertions.assertFalse(DocumentoAsociado.impreso("1", 1, 1, 1, 1, null).isConstancia());
        Assertions.assertNull(DocumentoAsociado.electronico("1").getTipoConstancia());
        Transporte t = Transporte.create(TiModTrans.FLUVIAL, TiRespFlete.TERCERO).build();
        Assertions.assertEquals(TiModTrans.FLUVIAL, t.getModalidad());
        Assertions.assertEquals(TiRespFlete.TERCERO, t.getResponsableFlete());
        Transporte t2 = Transporte.create(2, 3).build();
        Assertions.assertEquals(t, t2, "las dos firmas dan lo mismo");
    }

    // ------------------------------------------------------------------ valores por omisión (D29, D40, D42; DA1)

    @Test
    public void elDvDelTransportistaYDelAgenteSeCalculan() {
        Transportista t = transportista();
        Assertions.assertEquals(Integer.valueOf(SifenUtil.generateDv(CasosDePrueba.RUC_EMISOR)), t.getDv());
        Assertions.assertEquals(Integer.valueOf(SifenUtil.generateDv(RUC_AGENTE)), t.getDvAgente());
        // cargado pasa tal cual, aunque esté mal (lo informa la validación)
        Transportista mal = Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "T").dv(9).agente("A", RUC_AGENTE, "D").dvAgente(9).build();
        Assertions.assertEquals(Integer.valueOf(9), mal.getDv());
        Assertions.assertEquals(Integer.valueOf(9), mal.getDvAgente());
        // el no contribuyente no recibe DV; sin RUC del agente, tampoco el agente
        Transportista nc = Transportista.noContribuyente(1, "1", "T").build();
        Assertions.assertNull(nc.getDv());
        Assertions.assertNull(nc.getDvAgente());
        // un RUC con guion no se parte: no hay DV
        Assertions.assertNull(Transportista.contribuyente(CasosDePrueba.RUC_EMISOR + "-" + CasosDePrueba.DV_EMISOR, "T").build().getDv());
        // un DV no admitido no recibe el calculado (E1-23)
        Transportista na = Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "T").dv(40000).agente("A", RUC_AGENTE, "D").dvAgente(40000).build();
        Assertions.assertNull(na.getDv());
        Assertions.assertNull(na.getDvAgente());
        Assertions.assertEquals(Map.of("dv", "40000", "dvAgente", "40000"), na.getValoresNoAdmitidos());
    }

    @Test
    public void elTipoDeIdentificacionDelVehiculoSeDeduce() {
        Assertions.assertEquals(Integer.valueOf(2), Vehiculo.create("A", "B").matricula("M").build().getTipoIdentificacion());
        Assertions.assertEquals(Integer.valueOf(2), Vehiculo.create("A", "B").matricula("M").identificacion("I").build().getTipoIdentificacion());
        Assertions.assertEquals(Integer.valueOf(1), Vehiculo.create("A", "B").identificacion("I").build().getTipoIdentificacion());
        Assertions.assertNull(Vehiculo.create("A", "B").build().getTipoIdentificacion());
        Assertions.assertNull(Vehiculo.create("A", "B").matricula("   ").build().getTipoIdentificacion(), "N4: vacío es no cargado");
        Assertions.assertEquals(Integer.valueOf(1), Vehiculo.create("A", "B").matricula("M").tipoIdentificacion(1).build().getTipoIdentificacion());
        Vehiculo na = Vehiculo.create("A", "B").matricula("M").tipoIdentificacion(40000).build();
        Assertions.assertNull(na.getTipoIdentificacion(), "no admitido: sin el valor por omisión (E1-23)");
        Assertions.assertEquals("40000", na.getValoresNoAdmitidos().get("tipoIdentificacion"));
        // null después de un no admitido lo borra y vuelve el valor por omisión (DA2)
        Assertions.assertEquals(Integer.valueOf(2), Vehiculo.create("A", "B").matricula("M").tipoIdentificacion(40000)
                .tipoIdentificacion(null).build().getTipoIdentificacion());
    }

    @Test
    public void laRemisionTieneSusPropiosValoresPorOmision() {
        Item original = Item.create("A", "B").cantidad(1).build();
        Comprobante r = Comprobante.notaRemision().item(original).build();
        // DA1
        Assertions.assertNull(r.getTipoImpuesto());
        Assertions.assertNull(r.getRedondeoSedeco());
        // D42, en el getter del comprobante; el ítem original no cambia
        Assertions.assertEquals(TcRelMerc.TOLERANCIA_DE_QUIEBRA, r.getItems().get(0).getRelevanciaMercaderia());
        Assertions.assertEquals(BigDecimal.ZERO, r.getItems().get(0).getCantidadQuiebraMerma());
        Assertions.assertEquals(BigDecimal.ZERO, r.getItems().get(0).getPorcentajeQuiebraMerma());
        Assertions.assertNull(original.getRelevanciaMercaderia());
        // los demás valores por omisión siguen (D40)
        Assertions.assertNotNull(r.getTipoEmision());
        Assertions.assertEquals(Integer.valueOf(1), r.getSistemaFacturacion());
        Assertions.assertEquals(9, r.getCodigoSeguridad().length());
        // cargados se conservan
        Comprobante c = Comprobante.notaRemision().tipoImpuesto(TTImp.IVA).redondeoSedeco(true).build();
        Assertions.assertEquals(TTImp.IVA, c.getTipoImpuesto());
        Assertions.assertEquals(Boolean.TRUE, c.getRedondeoSedeco());
        // el ítem que trae el porcentaje solo no se completa
        Comprobante p = Comprobante.notaRemision().item(Item.create("A", "B").porcentajeQuiebraMerma("0").build()).build();
        Assertions.assertNull(p.getItems().get(0).getRelevanciaMercaderia());
        Assertions.assertNull(p.getItems().get(0).getCantidadQuiebraMerma());
        // la autofactura no es remisión: IVA y redondeo por omisión, sin relevancia
        Comprobante af = Comprobante.autofactura().item(original).build();
        Assertions.assertEquals(TTImp.IVA, af.getTipoImpuesto());
        Assertions.assertEquals(Boolean.TRUE, af.getRedondeoSedeco());
        Assertions.assertNull(af.getItems().get(0).getRelevanciaMercaderia());
        Assertions.assertSame(original, af.getItems().get(0));
    }

    // ------------------------------------------------------------------ normalizaciones y códigos (N2, N4; D13, D26, D27)

    @Test
    public void textosConTrimYVacioEsNoCargado() {
        Transportista t = Transportista.contribuyente(" " + CasosDePrueba.RUC_EMISOR + " ", "  ").chofer(" 1 ", "", null).domicilioFiscal(" D ").build();
        Assertions.assertEquals(CasosDePrueba.RUC_EMISOR, t.getRuc());
        Assertions.assertNull(t.getNombre());
        Assertions.assertEquals("1", t.getDocumentoChofer());
        Assertions.assertNull(t.getNombreChofer());
        Assertions.assertNull(t.getDireccionChofer());
        Assertions.assertEquals("D", t.getDomicilioFiscal());
        Local l = Local.create(" CALLE ", null).complementoDireccion(" A ", " ").telefono(" ").build();
        Assertions.assertEquals("CALLE", l.getDireccion());
        Assertions.assertEquals("A", l.getComplementoDireccion1());
        Assertions.assertNull(l.getComplementoDireccion2());
        Assertions.assertNull(l.getTelefono());
        Vendedor v = Vendedor.noContribuyente(1, " 1 ", " V ").direccion(" ").lugarTransaccion(" L ", null).build();
        Assertions.assertEquals("1", v.getNumeroDocumento());
        Assertions.assertEquals("V", v.getNombre());
        Assertions.assertNull(v.getDireccion());
        Assertions.assertEquals("L", v.getDireccionTransaccion());
        Comprobante r = Comprobante.notaRemision().descripcionMotivoTraslado("  ").build();
        Assertions.assertNull(r.getDescripcionMotivoTraslado());
        Transporte tr = Transporte.create(1, 1).numeroManifiesto(" M ").numeroDespacho(" ").build();
        Assertions.assertEquals("M", tr.getNumeroManifiesto());
        Assertions.assertNull(tr.getNumeroDespacho());
    }

    @Test
    public void lasFirmasConEnumYConCodigoDanLoMismo() {
        Assertions.assertEquals(Transporte.create(TiModTrans.AEREO, TiRespFlete.TERCERO).tipo(TiTTrans.TERCERO)
                        .condicionNegociacion(TcCondNeg.FOB).paisDestino(PaisType.BRA).build(),
                Transporte.create(3, 3).tipo(2).condicionNegociacion(" fob ").paisDestino("bra").build());
        Assertions.assertEquals(Transportista.noContribuyente(TiTipDoc.PASAPORTE, "1", "A").nacionalidad(PaisType.BRA).build(),
                Transportista.noContribuyente(2, "1", "A").nacionalidad("Bra").build());
        Assertions.assertEquals(Vendedor.extranjero(TiTipDoc.CEDULA_EXTRANJERA, "1", "A").build(),
                Vendedor.extranjero(3, "1", "A").build());
        Assertions.assertEquals(DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_MICROPRODUCTORES, 1L, "C"),
                DocumentoAsociado.constancia(2, 1L, "C"));
        Assertions.assertEquals(Comprobante.notaRemision().codigoSeguridad("1").motivoTraslado(TiMotivTras.EXPORTACION)
                        .responsableEmision(TiRespEmiNR.DESPACHANTE_DE_ADUANAS).build(),
                Comprobante.notaRemision().codigoSeguridad("1").motivoTraslado(3).responsableEmision(4).build());
        // un Integer nulo es «no cargado»
        Integer nulo = null;
        Assertions.assertNull(Comprobante.notaRemision().motivoTraslado(nulo).build().getMotivoTraslado());
        Assertions.assertTrue(Comprobante.notaRemision().motivoTraslado(nulo).build().getValoresNoAdmitidos().isEmpty());
    }

    @Test
    public void codigosDesconocidosYNumerosFueraDeRangoSonValoresNoAdmitidos() {
        // Given: un dato mal en cada objeto nuevo
        Transporte t = Transporte.create(9, 9).tipo(7).condicionNegociacion("XXX").paisDestino("ZZZ")
                .salida(Local.create("S", Ubicacion.create(TDepartamento.CAPITAL, 40000, "D", 1, "C")).numeroCasa(32768).build())
                .entrega(Local.create("E", asuncion()).numeroCasa(-32769).build())
                .vehiculo(Vehiculo.create("A", "B").tipoIdentificacion(Integer.MAX_VALUE).build())
                .transportista(Transportista.noContribuyente(9, "1", "T").nacionalidad("ZZZ").dvAgente(40000).build())
                .build();
        Vendedor v = Vendedor.noContribuyente(9, "1", "V").ubicacion(Ubicacion.create(99, 1, "C"))
                .lugarTransaccion("L", Ubicacion.create(TDepartamento.CAPITAL, 40000, "D", 1, "C")).build();
        // When
        Comprobante e = Comprobante.notaRemision().motivoTraslado(999).responsableEmision(9).transporte(t).vendedor(v)
                .documentoAsociado(DocumentoAsociado.constancia(9, 1L, "C")).build();
        // Then: getters nulos y el valor original con la ruta completa de la entrada
        Assertions.assertNull(e.getMotivoTraslado());
        Assertions.assertNull(e.getResponsableEmision());
        Assertions.assertNull(t.getModalidad());
        Assertions.assertNull(t.getSalida().getNumeroCasa());
        Assertions.assertNull(t.getEntregas().get(0).getNumeroCasa());
        Assertions.assertNull(v.getTipoDocumento());
        Map<String, String> na = e.getValoresNoAdmitidos();
        Map<String, String> esperado = new java.util.LinkedHashMap<>();
        esperado.put("motivoTraslado", "999");
        esperado.put("responsableEmision", "9");
        esperado.put("documentosAsociados[0].tipoConstancia", "9");
        esperado.put("transporte.modalidad", "9");
        esperado.put("transporte.responsableFlete", "9");
        esperado.put("transporte.tipo", "7");
        esperado.put("transporte.condicionNegociacion", "XXX");
        esperado.put("transporte.paisDestino", "ZZZ");
        esperado.put("transporte.salida.numeroCasa", "32768");
        esperado.put("transporte.salida.ubicacion.distrito", "40000");
        esperado.put("transporte.entregas[0].numeroCasa", "-32769");
        esperado.put("transporte.vehiculos[0].tipoIdentificacion", String.valueOf(Integer.MAX_VALUE));
        esperado.put("transporte.transportista.tipoDocumento", "9");
        esperado.put("transporte.transportista.nacionalidad", "ZZZ");
        esperado.put("transporte.transportista.dvAgente", "40000");
        esperado.put("vendedor.tipoDocumento", "9");
        esperado.put("vendedor.ubicacion.departamento", "99");
        esperado.put("vendedor.ubicacionTransaccion.distrito", "40000");
        Assertions.assertEquals(esperado, na);
        Assertions.assertEquals(new ArrayList<>(esperado.keySet()), new ArrayList<>(na.keySet()), "en orden de carga");
        // cada clave es la ruta que da pathOf para el dato del MT (la del error de regla del mismo dato)
        Assertions.assertEquals("transporte.salida.numeroCasa", Comprobante.pathOf("gDtipDE.gTransp.gCamSal.dNumCasSal"));
        Assertions.assertEquals("transporte.entregas[0].numeroCasa", Comprobante.pathOf("gDtipDE.gTransp.gCamEnt[0].dNumCasEnt"));
        Assertions.assertEquals("transporte.vehiculos[0].tipoIdentificacion", Comprobante.pathOf("gDtipDE.gTransp.gVehTras[0].dTipIdenVeh"));
        Assertions.assertEquals("transporte.transportista.dvAgente", Comprobante.pathOf("gDtipDE.gTransp.gCamTrans.dDVAg"));
        Assertions.assertEquals("vendedor.ubicacionTransaccion.distrito", Comprobante.pathOf("gDtipDE.gCamAE.cDisProv"));
        Assertions.assertEquals("documentosAsociados[0].tipoConstancia", Comprobante.pathOf("gCamDEAsoc[0].iTipCons"));
        Assertions.assertEquals("motivoTraslado", Comprobante.pathOf("gDtipDE.gCamNRE.iMotEmiNR"));
    }

    @Test
    public void numerosEnElBorde() {
        // el número de casa del local cabe hasta 32767 (I1-01, D39)
        Assertions.assertEquals(Integer.valueOf(32767), Local.create("A", null).numeroCasa(32767).build().getNumeroCasa());
        Assertions.assertEquals(Integer.valueOf(-32768), Local.create("A", null).numeroCasa(-32768).build().getNumeroCasa());
        // el del vendedor y los kilómetros van a un int: caben siempre
        Assertions.assertEquals(Integer.valueOf(Integer.MAX_VALUE), Vendedor.noContribuyente(1, "1", "V").numeroCasa(Integer.MAX_VALUE).build().getNumeroCasa());
        Assertions.assertEquals(Integer.valueOf(Integer.MAX_VALUE), Comprobante.notaRemision().kilometros(Integer.MAX_VALUE).build().getKilometros());
        // el número de la constancia es Long y cabe en el BigInteger del modelo
        Assertions.assertEquals(Long.valueOf(Long.MAX_VALUE), DocumentoAsociado.constancia(1, Long.MAX_VALUE, null).getNumeroConstancia());
        // un no admitido se borra con una carga válida posterior: la última llamada gana (DA2)
        Assertions.assertTrue(Local.create("A", null).numeroCasa(40000).numeroCasa(5).build().getValoresNoAdmitidos().isEmpty());
    }

    // ------------------------------------------------------------------ D43

    /** D43: ningún método de carga de los tipos nuevos lanza con nulos, vacíos o códigos inexistentes. */
    @Test
    public void ningunDatoDelDocumentoLanza() {
        Assertions.assertDoesNotThrow(() -> {
            Integer i = null;
            String s = null;
            TiModTrans m = null;
            TiRespFlete r = null;
            TiTipDoc d = null;
            TdTipCons c = null;
            Transporte t = Transporte.create(m, r).tipo(i).condicionNegociacion(s).numeroManifiesto(s).numeroDespacho(s)
                    .traslado(null, null).paisDestino(s).salida(null).entrega(null).vehiculo(null).transportista(null).build();
            Transporte.create(i, i).tipo((TiTTrans) null).condicionNegociacion((TcCondNeg) null).paisDestino((PaisType) null).build();
            Local.create(null, null).numeroCasa(null).complementoDireccion(null, null).telefono(null).build();
            Vehiculo.create(null, null).matricula(null).identificacion(null).tipoIdentificacion(null).datosAdicionales(null)
                    .numeroVuelo(null).build();
            Transportista.contribuyente(null, null).dv(null).nacionalidad(s).domicilioFiscal(null).chofer(null, null, null)
                    .agente(null, null, null).dvAgente(null).build();
            Transportista.noContribuyente(d, null, null).nacionalidad((PaisType) null).build();
            Transportista.noContribuyente(i, null, null).build();
            Vendedor.noContribuyente(d, null, null).direccion(null).numeroCasa(null).ubicacion(null).lugarTransaccion(null, null).build();
            Vendedor.extranjero(i, null, null).build();
            DocumentoAsociado.constancia(c);
            DocumentoAsociado.constancia(i);
            DocumentoAsociado.constancia(c, null, null);
            DocumentoAsociado.constancia(i, null, null);
            Comprobante e = Comprobante.notaRemision().motivoTraslado((TiMotivTras) null).motivoTraslado(i).descripcionMotivoTraslado(null)
                    .responsableEmision((TiRespEmiNR) null).responsableEmision(i).kilometros(null).fechaFactura(null)
                    .transporte(t).vendedor(null).build();
            Assertions.assertTrue(e.getValoresNoAdmitidos().isEmpty());
            Comprobante.autofactura().vendedor(Vendedor.noContribuyente(-1, null, null).numeroCasa(Integer.MIN_VALUE).build())
                    .transporte(Transporte.create(Integer.MIN_VALUE, Integer.MAX_VALUE).build()).build();
        });
    }
}
