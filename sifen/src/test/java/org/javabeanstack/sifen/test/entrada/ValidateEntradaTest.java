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
package org.javabeanstack.sifen.test.entrada;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.entrada.Credito;
import org.javabeanstack.sifen.api.entrada.Emisor;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.EntradaValidada;
import org.javabeanstack.sifen.api.entrada.ErrorEntrada;
import org.javabeanstack.sifen.api.entrada.Item;
import org.javabeanstack.sifen.api.entrada.Ubicacion;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@code ISifenClient.validate(EntradaDE)} (plan JBSENT, §3.3, CA3-03; §3.6, cláusula JBS-E-49 de CA2-05; I2-10).
 *
 * <p>La base es DE-01 por la entrada con la leyenda del emisor del ambiente de pruebas (D105), que valida sin
 * errores: así cada caso mide solo lo que cambia. Los casos se derivan de los criterios, no del código: los errores de
 * {@code validate} tienen que ser exactamente los de {@code validateDE(toDocument(entrada))}, con la ruta de
 * {@code pathOf}, más un error por cada valor no admitido.</p>
 */
public class ValidateEntradaTest {
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        cliente.close();
    }

    /** El emisor de los casos con la leyenda del ambiente de pruebas (D105). */
    private static Emisor.Builder emisorConLeyenda() {
        return Emisor.create().ruc(CasosDePrueba.RUC_EMISOR).dv(5).tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .razonSocial(CasosFase12.LEYENDA_EMISOR).direccion("CALLE FICTICIA").numeroCasa(123)
                .ubicacion(Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)")).telefono("0210000000")
                .email("facturacion@example.com").actividad("46900", "VENTA AL POR MAYOR NO ESPECIALIZADA");
    }

    /** DE-01 por la entrada, que valida sin errores. */
    private static EntradaDE.Builder base() {
        return CasosEntrada.de01().emisor(emisorConLeyenda().build());
    }

    /** Lo que espera CA3-03: los errores de {@code validateDE(toDocument)} con la ruta traducida, en su orden. */
    private static List<String> esperados(EntradaDE entrada) throws SifenException {
        DocumentoElectronico de = cliente.toDocument(entrada);
        ValidationResult r = cliente.validateDE(de);
        List<String> l = new ArrayList<>();
        for (ValidationError e : r.getErrors()) {
            l.add(EntradaDE.pathOf(e.getPath()) + " " + e.getCode());
        }
        return l;
    }

    private static List<String> deRegla(List<ErrorEntrada> errores) {
        List<String> l = new ArrayList<>();
        for (ErrorEntrada e : errores) {
            if (!e.isValorNoAdmitido()) {
                l.add(e.getRuta() + " " + e.getError().getCode());
            }
        }
        return l;
    }

    @Test
    public void laBaseValidaSinErrores() throws Exception {
        EntradaValidada v = cliente.validate(base().build());
        Assertions.assertTrue(v.isValida(), v.getErrores().toString());
        Assertions.assertTrue(v.getValidacion().isValid());
        Assertions.assertNotNull(v.getDocumento());
        // los avisos de DEValidator se traducen igual (la leyenda del primer ítem, D105 de la Guía)
        Assertions.assertTrue(v.getAvisos().stream().anyMatch(a -> a.getRuta().equals("items[0].descripcion")), v.getAvisos().toString());
    }

    /** CA3-03: una factura con tres errores conocidos; son exactamente los de validateDE, con la ruta de la entrada. */
    @Test
    public void tresErroresConocidosConLaRutaDeLaEntrada() throws Exception {
        EntradaDE entrada = base().timbrado(null, null)
                .item(Item.create("ITEM-0003", "PRODUCTO DE PRUEBA 3").precioUnitario(55000).iva10().build())
                .build();
        EntradaValidada v = cliente.validate(entrada);
        List<String> obtenidos = deRegla(v.getErrores());
        Assertions.assertEquals(esperados(entrada), obtenidos);
        Assertions.assertTrue(obtenidos.contains("numeroTimbrado JBS-C-04"), obtenidos.toString());
        Assertions.assertTrue(obtenidos.contains("inicioTimbrado JBS-C-13"), obtenidos.toString());
        Assertions.assertTrue(obtenidos.contains("items[2].cantidad JBS-E-72"), obtenidos.toString());
        Assertions.assertEquals(3, obtenidos.size(), obtenidos.toString());
        Assertions.assertFalse(v.isValida());
        Assertions.assertEquals(v.getValidacion().getErrors().size(), v.getErrores().size(), "sin valores no admitidos");
        for (ErrorEntrada e : v.getErrores()) {
            Assertions.assertFalse(e.isValorNoAdmitido());
            Assertions.assertNull(e.getValor());
            Assertions.assertEquals(e.getError().getMessage(), e.getMensaje());
        }
    }

    /** CA3-03: un código desconocido en un dato opcional: un solo error, sin código del catálogo, y no es válida. */
    @Test
    public void codigoDesconocidoEnUnDatoOpcional() throws Exception {
        EntradaDE entrada = base().emisor(emisorConLeyenda().tipoRegimen(99).build()).build();
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertFalse(v.isValida());
        Assertions.assertTrue(v.getValidacion().isValid(), "DEValidator no ve el dato: no se cargó (D9, D26)");
        Assertions.assertEquals(1, v.getErrores().size(), v.getErrores().toString());
        ErrorEntrada e = v.getErrores().get(0);
        Assertions.assertTrue(e.isValorNoAdmitido());
        Assertions.assertNull(e.getError());
        Assertions.assertEquals("emisor.tipoRegimen", e.getRuta());
        Assertions.assertEquals("99", e.getValor());
        Assertions.assertTrue(e.getMensaje().contains("«99»"), e.getMensaje());
        Assertions.assertNull(v.getDocumento().getgDatGralOpe().getgEmis().getcTipReg(), "no se carga (D26)");
    }

    /** CA3-03: un código desconocido en un dato obligatorio: la regla de «falta» y el valor no admitido, en ese orden. */
    @Test
    public void codigoDesconocidoEnUnDatoObligatorio() throws Exception {
        EntradaDE entrada = base().moneda("XYZ").build();
        EntradaValidada v = cliente.validate(entrada);
        List<String> obtenidos = deRegla(v.getErrores());
        Assertions.assertEquals(esperados(entrada), obtenidos);
        Assertions.assertTrue(obtenidos.contains("moneda JBS-D-04"), obtenidos.toString());
        ErrorEntrada ultimo = v.getErrores().get(v.getErrores().size() - 1);
        Assertions.assertTrue(ultimo.isValorNoAdmitido(), "los valores no admitidos van después");
        Assertions.assertEquals("moneda", ultimo.getRuta());
        Assertions.assertEquals("XYZ", ultimo.getValor());
        long sobreMoneda = v.getErrores().stream().filter(e -> e.getRuta().equals("moneda")).count();
        Assertions.assertEquals(2, sobreMoneda, "dos errores sobre el mismo dato: " + v.getErrores());
    }

    /** El valor original se guarda y se muestra hasta 40 caracteres. */
    @Test
    public void elValorNoAdmitidoSeRecortaA40Caracteres() throws Exception {
        String largo = "1,".repeat(30);
        EntradaValidada v = cliente.validate(base().comision(largo).build());
        ErrorEntrada e = v.getErrores().get(v.getErrores().size() - 1);
        Assertions.assertEquals("comision", e.getRuta());
        Assertions.assertEquals(40, e.getValor().length());
        Assertions.assertEquals(largo.substring(0, 40), e.getValor());
    }

    /** §3.6 (DA8): cantidadCuotas(5) sobre enCuotas(3, …): 3 cuotas, dCuotas 5 y validate informa JBS-E-49 (aviso). */
    @Test
    public void cantidadCuotasDistintaDeLasGeneradasInformaJbsE49() throws Exception {
        Credito credito = Credito.enCuotas(3, 143000, LocalDate.of(2026, 12, 23), Period.ofMonths(1)).cantidadCuotas(5).build();
        EntradaDE entrada = CasosEntrada.de01SinCondicion().emisor(emisorConLeyenda().build()).credito(credito).build();
        Assertions.assertEquals(3, entrada.getCredito().getCuotas().size());
        Assertions.assertEquals(Integer.valueOf(5), entrada.getCredito().getCantidadCuotas());
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertEquals((short) 5, v.getDocumento().getgDtipDE().getgCamCond().getgPagCred().getdCuotas());
        Assertions.assertEquals(3, v.getDocumento().getgDtipDE().getgCamCond().getgPagCred().getgCuotasList().size());
        ErrorEntrada aviso = v.getAvisos().stream().filter(a -> "JBS-E-49".equals(a.getError().getCode())).findFirst()
                .orElseThrow(() -> new AssertionError("falta JBS-E-49 en " + v.getAvisos()));
        Assertions.assertEquals("credito.cantidadCuotas", aviso.getRuta());
        // negativo: con cantidadCuotas(3), o sin cargarla, no hay JBS-E-49
        Credito igual = Credito.enCuotas(3, 143000, LocalDate.of(2026, 12, 23), Period.ofMonths(1)).build();
        EntradaValidada sinAviso = cliente.validate(CasosEntrada.de01SinCondicion().emisor(emisorConLeyenda().build())
                .credito(igual).build());
        Assertions.assertTrue(sinAviso.getAvisos().stream().noneMatch(a -> "JBS-E-49".equals(a.getError().getCode())));
    }

    /** I2-10 (DA2): credito(null) no lanza; gCamCond con iCondOpe 2 sin gPagCred, y validate informa E640. */
    @Test
    public void creditoNuloInformaE640() throws Exception {
        EntradaDE entrada = CasosEntrada.de01SinCondicion().emisor(emisorConLeyenda().build()).credito(null).build();
        EntradaValidada v = cliente.validate(entrada);
        Assertions.assertEquals(2, v.getDocumento().getgDtipDE().getgCamCond().getiCondOpe().getVal());
        Assertions.assertNull(v.getDocumento().getgDtipDE().getgCamCond().getgPagCred());
        List<String> obtenidos = deRegla(v.getErrores());
        Assertions.assertEquals(List.of("credito E640"), obtenidos);
    }

    /** CA3-01: validate(null) lanza lo mismo que toDocument(null) y sign(null): JBS-VAL-01. */
    @Test
    public void validateNuloLanzaJbsVal01() {
        SifenException e = Assertions.assertThrows(SifenException.class, () -> cliente.validate(null));
        Assertions.assertEquals("JBS-VAL-01", e.getCode());
    }

    @Test
    public void createConUnParametroNuloLanzaElErrorDeUso() throws Exception {
        EntradaDE entrada = base().build();
        DocumentoElectronico de = cliente.toDocument(entrada);
        ValidationResult r = cliente.validateDE(de);
        for (Object[] caso : new Object[][] {{null, de, r, "entrada"}, {entrada, null, r, "documento"}, {entrada, de, null, "validacion"}}) {
            IllegalArgumentException x = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> EntradaValidada.create((EntradaDE) caso[0], (DocumentoElectronico) caso[1], (ValidationResult) caso[2]));
            Assertions.assertEquals("EntradaValidada.create: el parámetro \"" + caso[3] + "\" es nulo. Este método lo llama "
                    + "ISifenClient.validate; para validar una entrada use validate(entrada).", x.getMessage());
        }
    }

    /** Forma del resultado: listas inmodificables, toString sin datos de personas. */
    @Test
    public void elResultadoEsInmutableYSuToStringNoMuestraDatos() throws Exception {
        EntradaValidada v = cliente.validate(base().moneda("XYZ").build());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> v.getErrores().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> v.getAvisos().clear());
        Assertions.assertTrue(v.toString().startsWith("EntradaValidada[errores=" + v.getErrores().size()), v.toString());
        Assertions.assertFalse(v.toString().contains("80654321"));
        ErrorEntrada e = v.getErrores().get(0);
        Assertions.assertEquals("ErrorEntrada[" + e.getRuta() + ": " + e.getMensaje() + "]", e.toString());
        Assertions.assertEquals(e, cliente.validate(base().moneda("XYZ").build()).getErrores().get(0));
    }
}
