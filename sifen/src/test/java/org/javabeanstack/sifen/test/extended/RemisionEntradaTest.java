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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * La remisión y el transporte por la entrada neutra contra la validación: CA4-06 (la remisión
 * DE-57 armada solo por la entrada valida con el valor por omisión de D42, y sus tres negativos), CA4-02 (la factura con
 * transporte terrestre) y las cláusulas de la remisión en otros criterios: la relevancia leída de una remisión, de
 * CA2-10 (DA8; M1-24), los getters nulos de la remisión (DA1) y la remisión con {@code contadoEfectivo()} de CA3-04
 * (DA12).
 *
 * <p>Los casos salen de los criterios de aceptación: lo que se mide es lo que informa {@code validate} con la ruta de la
 * entrada, no cómo lo hace el conversor.</p>
 */
public class RemisionEntradaTest {
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        cliente.close();
    }

    /** Ruta de la entrada y código de cada error de regla. */
    private static List<String> errores(ComprobanteValidado v) {
        List<String> l = new ArrayList<>();
        for (ErrorComprobante e : v.getErrores()) {
            l.add(e.getRuta() + " " + (e.getError() == null ? "NO_ADMITIDO" : e.getError().getCode()));
        }
        return l;
    }

    private static List<String> avisos(ComprobanteValidado v) {
        List<String> l = new ArrayList<>();
        for (ErrorComprobante e : v.getAvisos()) {
            l.add(e.getRuta() + " " + e.getError().getCode());
        }
        return l;
    }

    // ------------------------------------------------------------------ CA4-06

    /** Precondición de CA4-06: el caso DE-57 por {@code Tg*}, con las leyendas, valida sin errores. */
    @Test
    public void de57PorTgValidaSinErrores() throws Exception {
        DocumentoElectronico de = CasosFase12.documentos().stream().filter(c -> c.id().equals("DE-57"))
                .findFirst().orElseThrow().construir();
        ValidationResult r = cliente.validateDE(de);
        Assertions.assertTrue(r.isValid(), r.getErrors().toString());
    }

    /**
     * CA4-06: DE-57 por la entrada, sin cargar la relevancia y sin ningún setter {@code Tg*}, valida; el getter muestra
     * el valor por omisión, el ítem original no cambia y el documento lleva 1, 0 y 0.
     */
    @Test
    @CasoDeLista("V15")
    public void de57SoloPorLaEntradaValidaConElValorPorOmision() throws Exception {
        // Given: el ítem tal como lo arma el integrador, sin la relevancia
        Item original = CasosEntrada.itemDe57();
        // When
        Comprobante comprobante = CasosEntrada.de57SinItems().item(original).build();
        ComprobanteValidado v = cliente.validate(comprobante);
        // Then
        Assertions.assertTrue(v.isValida(), errores(v).toString());
        Item resuelto = comprobante.getItems().get(0);
        Assertions.assertEquals(TcRelMerc.TOLERANCIA_DE_QUIEBRA, resuelto.getRelevanciaMercaderia());
        Assertions.assertEquals(BigDecimal.ZERO, resuelto.getCantidadQuiebraMerma());
        Assertions.assertEquals(BigDecimal.ZERO, resuelto.getPorcentajeQuiebraMerma());
        Assertions.assertNull(original.getRelevanciaMercaderia(), "el ítem que armó el integrador no cambia");
        Assertions.assertNull(original.getCantidadQuiebraMerma());
        Assertions.assertNull(original.getPorcentajeQuiebraMerma());
        Assertions.assertNotSame(original, resuelto);
        TgCamItem i = v.getDocumento().getgDtipDE().getgCamItemList().get(0);
        Assertions.assertEquals(TcRelMerc.TOLERANCIA_DE_QUIEBRA, i.getcRelMerc());
        Assertions.assertEquals(0, BigDecimal.ZERO.compareTo(i.getdCanQuiMer()));
        Assertions.assertEquals(0, BigDecimal.ZERO.compareTo(i.getdPorQuiMer()));
    }

    /** CA4-06, negativo: con solo {@code relevanciaMercaderia(2)} no se completa nada y se informa E717. */
    @Test
    public void conSoloLaRelevanciaNoSeCompletaNadaEInformaE717() throws Exception {
        Comprobante comprobante = CasosEntrada.de57SinItems()
                .item(Item.create(CasosEntrada.itemDe57()).relevanciaMercaderia(2).build()).build();
        Item i = comprobante.getItems().get(0);
        Assertions.assertEquals(TcRelMerc.TOLERANCIO_DE_MERMA, i.getRelevanciaMercaderia());
        Assertions.assertNull(i.getCantidadQuiebraMerma());
        Assertions.assertNull(i.getPorcentajeQuiebraMerma());
        List<String> errores = errores(cliente.validate(comprobante));
        Assertions.assertTrue(errores.contains("items[0].cantidadQuiebraMerma E717"), errores.toString());
    }

    /** CA4-06, negativo: con solo {@code cantidadQuiebraMerma(5)} no se completa nada y se informa E715. */
    @Test
    public void conSoloLaCantidadNoSeCompletaNadaEInformaE715() throws Exception {
        Comprobante comprobante = CasosEntrada.de57SinItems()
                .item(Item.create(CasosEntrada.itemDe57()).cantidadQuiebraMerma(5).build()).build();
        Item i = comprobante.getItems().get(0);
        Assertions.assertNull(i.getRelevanciaMercaderia());
        Assertions.assertEquals(BigDecimal.valueOf(5), i.getCantidadQuiebraMerma());
        Assertions.assertNull(i.getPorcentajeQuiebraMerma());
        List<String> errores = errores(cliente.validate(comprobante));
        Assertions.assertTrue(errores.contains("items[0].relevanciaMercaderia E715"), errores.toString());
    }

    /** CA4-06, negativo: con un código de relevancia no admitido tampoco se completa nada (E1-23). */
    @Test
    public void conUnaRelevanciaNoAdmitidaNoSeCompletaNada() throws Exception {
        Comprobante comprobante = CasosEntrada.de57SinItems()
                .item(Item.create(CasosEntrada.itemDe57()).relevanciaMercaderia(9).build()).build();
        Item i = comprobante.getItems().get(0);
        Assertions.assertNull(i.getRelevanciaMercaderia());
        Assertions.assertNull(i.getCantidadQuiebraMerma());
        Assertions.assertNull(i.getPorcentajeQuiebraMerma());
        Assertions.assertEquals("9", comprobante.getValoresNoAdmitidos().get("items[0].relevanciaMercaderia"));
        List<String> errores = errores(cliente.validate(comprobante));
        Assertions.assertTrue(errores.contains("items[0].relevanciaMercaderia NO_ADMITIDO"), errores.toString());
    }

    /** CA4-06, negativo: una factura no recibe el valor por omisión de la remisión. */
    @Test
    public void unaFacturaNoRecibeElValorPorOmision() throws Exception {
        Comprobante factura = CasosEntrada.de01().item(CasosEntrada.itemDe57()).build();
        for (Item i : factura.getItems()) {
            Assertions.assertNull(i.getRelevanciaMercaderia());
            Assertions.assertNull(i.getCantidadQuiebraMerma());
            Assertions.assertNull(i.getPorcentajeQuiebraMerma());
        }
        for (TgCamItem i : cliente.toDocument(factura).getgDtipDE().getgCamItemList()) {
            Assertions.assertNull(i.getcRelMerc());
        }
    }

    /**
     * CA3-03 en la remisión: los errores de {@code validate} son los de {@code validateDE(toDocument)} con la ruta de la
     * entrada (E4, E6 y E10), más los valores no admitidos de los tipos nuevos con su ruta completa.
     */
    @Test
    public void losErroresDeLaRemisionLlevanLaRutaDeLaEntrada() throws Exception {
        // Given: DE-57 sin transportista, con la salida sin dirección y un número de casa que no cabe
        Comprobante comprobante = CasosEntrada.de57().transporte(Transporte.create(1, 1)
                .tipo(1).traslado(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25))
                .salida(Local.create(null,
                        Ubicacion.create(1, 1, "ASUNCION (DISTRITO)")).numeroCasa(40000).build())
                .entrega(Local.create("RUTA FICTICIA KM 1",
                        Ubicacion.create(1, 1, "ASUNCION (DISTRITO)")).build())
                .vehiculo(Vehiculo.create("CAMION", "TOYOTA").matricula("AAA000").build())
                .build()).build();
        // When
        ComprobanteValidado v = cliente.validate(comprobante);
        // Then: los de regla, exactamente los de validateDE con pathOf
        List<String> esperados = new ArrayList<>();
        for (ValidationError e : cliente.validateDE(cliente.toDocument(comprobante)).getErrors()) {
            esperados.add(Comprobante.pathOf(e.getPath()) + " " + e.getCode());
        }
        List<String> obtenidos = new ArrayList<>();
        for (ErrorComprobante e : v.getErrores()) {
            if (!e.isValorNoAdmitido()) {
                obtenidos.add(e.getRuta() + " " + e.getError().getCode());
            }
        }
        Assertions.assertEquals(esperados, obtenidos);
        Assertions.assertFalse(obtenidos.isEmpty());
        Assertions.assertTrue(obtenidos.stream().anyMatch(s -> s.startsWith("transporte.salida.direccion ")), obtenidos.toString());
        Assertions.assertTrue(obtenidos.stream().anyMatch(s -> s.startsWith("transporte")), obtenidos.toString());
        for (String o : obtenidos) {
            Assertions.assertFalse(o.startsWith("gDtipDE.gTransp.gCam"), "ruta sin traducir: " + o);
        }
        // y el valor no admitido, al final, con su ruta completa y su valor
        ErrorComprobante ultimo = v.getErrores().get(v.getErrores().size() - 1);
        Assertions.assertTrue(ultimo.isValorNoAdmitido());
        Assertions.assertEquals("transporte.salida.numeroCasa", ultimo.getRuta());
        Assertions.assertEquals("40000", ultimo.getValor());
        Assertions.assertNull(ultimo.getError());
    }

    // ------------------------------------------------------------------ CA4-02

    /** CA4-02: una factura con el transporte terrestre completo produce {@code gTransp} y pasa {@code validateDE}. */
    @Test
    public void facturaConTransporteTerrestreValidaSinErrores() throws Exception {
        Comprobante comprobante = CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda())
                .transporte(CasosEntrada.transporteTerrestre("TOYOTA")).build();
        DocumentoElectronico de = cliente.toDocument(comprobante);
        Assertions.assertNotNull(de.getgDtipDE().getgTransp());
        Assertions.assertEquals(1, de.getgDtipDE().getgTransp().getgCamEntList().size());
        Assertions.assertEquals(1, de.getgDtipDE().getgTransp().getgVehTrasList().size());
        Assertions.assertNotNull(de.getgDtipDE().getgTransp().getgCamSal());
        Assertions.assertNotNull(de.getgDtipDE().getgTransp().getgCamTrans());
        ValidationResult r = cliente.validateDE(de);
        Assertions.assertTrue(r.isValid(), r.getErrors().toString());
        Assertions.assertTrue(cliente.validate(comprobante).isValida());
    }

    /**
     * CA4-02, negativo: la misma factura con un transporte incompleto (salida sin dirección, sin transportista) no es
     * válida, y los errores salen con la ruta de la entrada bajo {@code transporte}, iguales a los de
     * {@code validateDE(toDocument)}.
     */
    @Test
    public void facturaConTransporteIncompletoNoValida() throws Exception {
        Transporte incompleto = Transporte.create(1, 1).tipo(1).traslado(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25))
                .salida(Local.create(null, Ubicacion.create(1, 1, "ASUNCION (DISTRITO)")).build())
                .entrega(Local.create("RUTA FICTICIA KM 1", Ubicacion.create(1, 1, "ASUNCION (DISTRITO)")).build())
                .vehiculo(Vehiculo.create("CAMION", "TOYOTA").matricula("AAA000").build())
                .build();
        Comprobante comprobante = CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda()).transporte(incompleto).build();
        ComprobanteValidado v = cliente.validate(comprobante);
        Assertions.assertFalse(v.isValida());
        List<String> esperados = new ArrayList<>();
        for (ValidationError e : cliente.validateDE(cliente.toDocument(comprobante)).getErrors()) {
            esperados.add(Comprobante.pathOf(e.getPath()) + " " + e.getCode());
        }
        List<String> obtenidos = errores(v);
        Assertions.assertEquals(esperados, obtenidos);
        Assertions.assertFalse(obtenidos.isEmpty());
        for (String o : obtenidos) {
            Assertions.assertTrue(o.startsWith("transporte"), "un error fuera del transporte: " + obtenidos);
        }
        Assertions.assertTrue(obtenidos.stream().anyMatch(o -> o.startsWith("transporte.salida.direccion ")), obtenidos.toString());
    }

    /** CA4-02 y S9: el transporte de la factura sale con el mismo código que el de la remisión (el mismo XML). */
    @Test
    public void elTransporteDeLaFacturaEsElMismoQueElDeLaRemision() throws Exception {
        String factura = cliente.sign(cliente.toDocument(CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda())
                .transporte(CasosEntrada.transporteTerrestre("TOYOTA")).build())).getXml();
        String remision = cliente.sign(cliente.toDocument(CasosEntrada.de57().build())).getXml();
        Assertions.assertEquals(gTransp(remision), gTransp(factura));
    }

    private static String gTransp(String xml) {
        int desde = xml.indexOf("<gTransp>");
        int hasta = xml.indexOf("</gTransp>");
        Assertions.assertTrue(desde >= 0 && hasta > desde, "sin gTransp");
        return xml.substring(desde, hasta);
    }

    // ------------------------------------------------------------------ cláusulas de la remisión en otros criterios

    /**
     * Cláusula de CA2-10 (DA8; M1-24): los ítems leídos de una remisión llevan el valor por omisión de la
     * relevancia; pasados a una factura viajan como cargados y la validación los informa con JBS-E-75.
     */
    @Test
    public void m1_24_itemsDeUnaRemisionEnUnaFacturaInformanJbsE75() throws Exception {
        // Given: una remisión cuyos ítems recibieron el valor por omisión
        Comprobante remision = CasosEntrada.de23().build();
        Assertions.assertEquals(TcRelMerc.TOLERANCIA_DE_QUIEBRA, remision.getItems().get(0).getRelevanciaMercaderia());
        // When: la factura reutiliza esos ítems
        Comprobante factura = CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda()).items(remision.getItems()).build();
        ComprobanteValidado v = cliente.validate(factura);
        // Then: la relevancia llega a la factura y la validación la informa en el ítem que vino de la remisión
        List<String> errores = errores(v);
        Assertions.assertFalse(v.isValida());
        Assertions.assertTrue(errores.contains("items[2].relevanciaMercaderia JBS-E-75"), errores.toString());
        Assertions.assertFalse(errores.contains("items[0].relevanciaMercaderia JBS-E-75"), errores.toString());
    }

    /** DA1: en la remisión, {@code getTipoImpuesto()} y {@code getRedondeoSedeco()} quedan nulos. */
    @Test
    public void da1_laRemisionNoTieneTipoDeImpuestoNiRedondeoPorOmision() throws Exception {
        Comprobante remision = CasosEntrada.de23().build();
        Assertions.assertNull(remision.getTipoImpuesto());
        Assertions.assertNull(remision.getRedondeoSedeco());
        // contraste: la factura los recibe
        Comprobante factura = CasosEntrada.de01().build();
        Assertions.assertNotNull(factura.getTipoImpuesto());
        Assertions.assertEquals(Boolean.TRUE, factura.getRedondeoSedeco());
    }

    /** DA1 (positivo): cargados en la remisión, se conservan. */
    @Test
    public void da1_cargadosEnLaRemisionSeConservan() throws Exception {
        Comprobante remision = CasosEntrada.de23().tipoImpuesto(1).redondeoSedeco(false).build();
        Assertions.assertNotNull(remision.getTipoImpuesto());
        Assertions.assertEquals(Boolean.FALSE, remision.getRedondeoSedeco());
    }

    /**
     * DA12 (cláusula de CA3-04): una remisión con {@code contadoEfectivo()} no lanza en {@code toDocument}, el pago
     * queda sin monto (la remisión no tiene totales) y {@code validate} informa la condición que no corresponde (E600a).
     */
    @Test
    public void da12_remisionConContadoEfectivoNoLanzaYInformaE600a() throws Exception {
        Comprobante comprobante = CasosEntrada.de23().contadoEfectivo().build();
        DocumentoElectronico de = Assertions.assertDoesNotThrow(() -> cliente.toDocument(comprobante));
        Assertions.assertEquals(TiCondOpe.CONTADO, de.getgDtipDE().getgCamCond().getiCondOpe());
        TgPaConEIni pago = de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0);
        Assertions.assertEquals(TiTiPago.EFECTIVO, pago.getiTiPago());
        Assertions.assertNull(pago.getdMonTiPag(), "sin totales, el pago queda sin monto");
        ComprobanteValidado v = cliente.validate(comprobante);
        Assertions.assertTrue(avisos(v).contains("condicion E600a"), avisos(v).toString());
        // la misma regla que da validateDE sobre el documento convertido
        List<String> directos = new ArrayList<>();
        for (ValidationError e : cliente.validateDE(cliente.toDocument(comprobante)).getWarnings()) {
            directos.add(e.getCode() + " " + e.getPath());
        }
        Assertions.assertTrue(directos.contains("E600a gDtipDE.gCamCond"), directos.toString());
    }
}
