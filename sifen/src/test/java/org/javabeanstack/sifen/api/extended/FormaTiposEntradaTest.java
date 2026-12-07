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
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiForProPa;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA2-02 (RF1): los tipos de la entrada neutra son finales e inmutables, se comparan por valor (la
 * escala de un {@code BigDecimal} cuenta) y su {@code toString} no muestra datos de personas.
 */
public class FormaTiposEntradaTest {
    /** Los doce tipos de la factura y las notas. */
    static final List<Class<?>> TIPOS = List.of(Comprobante.class, Emisor.class, ActividadEconomica.class,
            Receptor.class, Ubicacion.class, Item.class, Pago.class, PagoTarjeta.class, PagoCheque.class, Credito.class,
            Cuota.class, DocumentoAsociado.class);

    @Test
    public void losTiposYSusBuildersSonFinalesSinSettersNiConstructoresPublicos() {
        List<String> malos = new ArrayList<>();
        List<Class<?>> todos = new ArrayList<>(TIPOS);
        for (Class<?> t : TIPOS) {
            for (Class<?> anidada : t.getDeclaredClasses()) {
                if (Modifier.isPublic(anidada.getModifiers())) {
                    todos.add(anidada);
                }
            }
        }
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
        Assertions.assertTrue(malos.isEmpty(), String.join("\n", malos));
        Assertions.assertEquals(12, TIPOS.size());
    }

    @Test
    public void losCamposDeLosTiposSonFinales() {
        List<String> malos = new ArrayList<>();
        for (Class<?> c : TIPOS) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (!f.isSynthetic() && !Modifier.isFinal(f.getModifiers())) {
                    malos.add(c.getSimpleName() + "." + f.getName());
                }
            }
        }
        Assertions.assertTrue(malos.isEmpty(), "campos no finales: " + malos);
    }

    // ------------------------------------------------------------------ equals y hashCode por tipo

    /** Iguales con los mismos datos, distintos al cambiar uno, y el mismo hashCode cuando son iguales. */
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
    public void comprobantePorValor() {
        porValor(() -> DatosEntrada.factura().build(), DatosEntrada.factura().serie("AB").build());
        // la escala del BigDecimal cuenta: cambia el XML
        Assertions.assertNotEquals(DatosEntrada.factura().comision("10").build(),
                DatosEntrada.factura().comision("10.00").build());
    }

    @Test
    public void emisorPorValor() {
        porValor(DatosEntrada::emisor, Emisor.create().ruc(DatosEntrada.RUC_EMISOR).build());
    }

    @Test
    public void actividadEconomicaPorValor() {
        porValor(() -> ActividadEconomica.create("1", "A"), ActividadEconomica.create("1", "B"));
    }

    @Test
    public void receptorPorValor() {
        porValor(DatosEntrada::receptor, Receptor.contribuyente(DatosEntrada.RUC_RECEPTOR, 1, "OTRO").build());
    }

    @Test
    public void ubicacionPorValor() {
        porValor(DatosEntrada::ubicacion, Ubicacion.create(TDepartamento.CAPITAL, 2, "OTRA"));
    }

    @Test
    public void itemPorValor() {
        porValor(DatosEntrada::item, Item.create(DatosEntrada.item()).info("X").build());
        Assertions.assertNotEquals(Item.create("A", "B").cantidad("1").build(), Item.create("A", "B").cantidad("1.0").build());
    }

    @Test
    public void pagoPorValor() {
        porValor(() -> Pago.create(TiTiPago.EFECTIVO).monto(10).build(), Pago.create(TiTiPago.EFECTIVO).monto(11).build());
        Assertions.assertNotEquals(Pago.create(1).monto("10").build(), Pago.create(1).monto("10.00").build());
    }

    @Test
    public void pagoTarjetaPorValor() {
        porValor(() -> PagoTarjeta.create(TiDenTarj.VISA, TiForProPa.POS).titular("A").build(),
                PagoTarjeta.create(TiDenTarj.VISA, TiForProPa.POS).titular("B").build());
    }

    @Test
    public void pagoChequePorValor() {
        porValor(() -> PagoCheque.create("1", "BANCO"), PagoCheque.create("2", "BANCO"));
    }

    @Test
    public void creditoPorValor() {
        porValor(() -> Credito.aPlazo("30 dias").entregaInicial(5).build(), Credito.aPlazo("60 dias").entregaInicial(5).build());
        Assertions.assertNotEquals(Credito.aPlazo("30").entregaInicial("5").build(),
                Credito.aPlazo("30").entregaInicial("5.0").build());
        // los cuatro datos de la generación entran en equals aunque no tengan getter
        LocalDate d = LocalDate.of(2026, 1, 31);
        Assertions.assertNotEquals(Credito.enCuotas(3, 100, d, Period.ofMonths(1)).build(),
                Credito.enCuotas(3, 101, d, Period.ofMonths(1)).build());
        Assertions.assertEquals(Credito.enCuotas(3, 100, d, Period.ofMonths(1)).build(),
                Credito.enCuotas(3, 100, d, Period.ofMonths(1)).build());
    }

    @Test
    public void cuotaPorValor() {
        LocalDate d = LocalDate.of(2026, 1, 31);
        porValor(() -> Cuota.create(100, d), Cuota.create(100, d.plusDays(1)));
        Assertions.assertNotEquals(Cuota.create("100", d), Cuota.create("100.00", d));
    }

    @Test
    public void documentoAsociadoPorValor() {
        porValor(() -> DocumentoAsociado.impreso("12345678", 1, 1, 1, TiTIpoDoc.FACTURA, LocalDate.of(2026, 1, 1)),
                DocumentoAsociado.impreso("12345678", 1, 1, 2, TiTIpoDoc.FACTURA, LocalDate.of(2026, 1, 1)));
        Assertions.assertNotEquals(DocumentoAsociado.electronico("1"), DocumentoAsociado.electronico("2"));
    }

    @Test
    public void losValoresNoAdmitidosEntranEnEquals() {
        Assertions.assertNotEquals(Item.create("A", "B").unidadMedida(9999).build(),
                Item.create("A", "B").unidadMedida(9998).build());
    }

    // ------------------------------------------------------------------ inmutabilidad

    @Test
    public void cambiarLaColeccionDeOrigenDespuesDelBuildNoCambiaElObjeto() {
        // Given: una lista de ítems y un builder que la recibe
        List<Item> origen = new ArrayList<>();
        origen.add(DatosEntrada.item());
        Comprobante.Builder b = DatosEntrada.factura().items(origen);
        List<Cuota> cuotas = new ArrayList<>();
        cuotas.add(Cuota.create(1, LocalDate.of(2026, 1, 1)));
        Credito.Builder cb = Credito.enCuotas().cuotas(cuotas);
        // When: se construye y después se cambia la lista de origen y el builder
        Comprobante comprobante = b.build();
        Credito credito = cb.build();
        origen.add(DatosEntrada.item());
        cuotas.clear();
        b.item(DatosEntrada.item());
        // Then: el objeto construido no cambia
        Assertions.assertEquals(2, comprobante.getItems().size());
        Assertions.assertEquals(1, credito.getCuotas().size());
    }

    @Test
    public void lasListasYMapasDeLosGettersNoSePuedenModificar() {
        Comprobante e = DatosEntrada.factura().moneda("XYZ").credito(Credito.enCuotas().cuota(Cuota.create(1, null)).build())
                .documentoAsociado(DocumentoAsociado.electronico("1")).build();
        Assertions.assertThrows(UnsupportedOperationException.class, () -> e.getItems().add(DatosEntrada.item()));
        Assertions.assertThrows(UnsupportedOperationException.class, () -> e.getPagos().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> e.getDocumentosAsociados().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> e.getValoresNoAdmitidos().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> e.getCredito().getCuotas().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> e.getEmisor().getActividades().clear());
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> e.getEmisor().getValoresNoAdmitidos().put("a", "b"));
    }

    // ------------------------------------------------------------------ toString

    @Test
    public void elToStringNoMuestraDatosDePersonas() {
        // Given: objetos con datos de personas
        Emisor emisor = DatosEntrada.emisor();
        Receptor receptor = Receptor.contribuyente(DatosEntrada.RUC_RECEPTOR, TiTipCont.PERSONA_FISICA, "JUAN PEREZ")
                .direccion("MI CASA").telefono("0981000000").email("juan@example.com").build();
        Receptor noContribuyente = Receptor.noContribuyente(TiTipDocRec.CEDULA_PARAGUAYA, "7654321", "ANA GOMEZ").build();
        PagoTarjeta tarjeta = PagoTarjeta.create(TiDenTarj.VISA, TiForProPa.POS).titular("JUAN PEREZ")
                .procesadora("PROCESADORA", "2345678").build();
        PagoCheque cheque = PagoCheque.create("123", "BANCO FICTICIO");
        Comprobante comprobante = DatosEntrada.factura().receptor(receptor).build();
        // When / Then
        String todos = emisor + " " + receptor + " " + noContribuyente + " " + tarjeta + " " + cheque + " " + comprobante
                + " " + Pago.create(TiTiPago.TARJETA_DE_CREDITO).tarjeta(tarjeta).build();
        for (String dato : List.of(DatosEntrada.RUC_EMISOR, "EMPRESA FICTICIA", "CALLE FICTICIA", "ficticio@example.com",
                DatosEntrada.RUC_RECEPTOR, "JUAN PEREZ", "MI CASA", "0981000000", "juan@example.com", "7654321",
                "ANA GOMEZ", "2345678", "PROCESADORA", "BANCO FICTICIO", "00000123")) {
            Assertions.assertFalse(todos.contains(dato), "el toString muestra " + dato + ": " + todos);
        }
        Assertions.assertEquals("Receptor[contribuyente]", receptor.toString());
        Assertions.assertEquals("Receptor[noContribuyente]", noContribuyente.toString());
        Assertions.assertEquals("PagoCheque[]", cheque.toString());
        Assertions.assertEquals("Emisor[]", emisor.toString());
    }

    @Test
    public void elToStringMuestraLosDatosDelDocumentoYSoloLasClavesDeLoNoAdmitido() {
        Comprobante e = DatosEntrada.factura().moneda("XYZ").build();
        String s = e.toString();
        Assertions.assertTrue(s.contains("FACTURA_ELECTRONICA") && s.contains("0000001") && s.contains("items=1")
                && s.contains("2026-03-10T09:30"), s);
        Assertions.assertTrue(s.contains("noAdmitidos=[moneda]"), s);
        Assertions.assertFalse(s.contains("XYZ"), s);
        Item i = DatosEntrada.item();
        Assertions.assertEquals("Item[codigo=P001, cantidad=2, precioUnitario=11000, afectacionIva=GRAVADO]", i.toString());
        Assertions.assertEquals("Pago[tipo=EFECTIVO, moneda=PYG, monto=5]",
                Pago.create(TiTiPago.EFECTIVO).moneda(CMondT.PYG).monto(5).build().toString());
        Assertions.assertTrue(DocumentoAsociado.electronico("0180").toString().contains("cdc=0180"));
        Assertions.assertEquals(BigDecimal.valueOf(2), i.getCantidad());
    }
}
