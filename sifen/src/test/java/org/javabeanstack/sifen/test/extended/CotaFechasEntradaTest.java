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

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Cuota;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * La cota de fechas de DA16 (M5-03, I5-05): una fecha con año fuera de 1 a 9999 (formato AAAA del
 * MT) no se carga; queda como valor no admitido con la clave de su dato y el {@code toString()} de lo que se pasó, antes
 * de N3, y {@code validate} la informa. Se mira después de N3: llevarla a la hora de Asunción puede cambiar el año.
 */
public class CotaFechasEntradaTest {
    private static SifenConfig cfg;
    private static GenerationCtx ctx;
    private static ISifenClient cliente;

    @BeforeAll
    public static void configurar() throws Exception {
        cfg = FixturesSifen.configuracion();
        ctx = FixturesSifen.contexto(cfg);
        cliente = SifenClient.create(cfg);
    }

    @AfterAll
    public static void cerrar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    /** DE-01 con la leyenda del emisor: valida sin errores. */
    private static Comprobante.Builder valida() {
        return CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda());
    }

    /**
     * Lo que exige DA16 de una fecha rechazada: queda como no admitida bajo {@code ruta} con su original,
     * {@code validate} la informa en esa ruta, el comprobante no es válido y el XML no lleva el año de cinco dígitos.
     */
    private static void rechazada(Comprobante comprobante, String ruta, String original, String enElXml) throws Exception {
        Assertions.assertEquals(original, comprobante.getValoresNoAdmitidos().get(ruta), "no admitido en " + ruta);
        ComprobanteValidado v = cliente.validate(comprobante);
        Assertions.assertFalse(v.isValida());
        Assertions.assertTrue(v.getErrores().stream().anyMatch(e -> e.isValorNoAdmitido() && e.getRuta().equals(ruta)
                && original.equals(e.getValor())), "validate informa " + ruta + ": " + rutas(v.getErrores()));
        String xml;
        try {
            xml = cliente.toDocument(comprobante).generarXml(ctx, cfg);
        } catch (SifenException x) {
            // sin fecha de emisión no hay CDC y no se arma ningún XML: tampoco lleva el año
            Assertions.assertEquals("fechaEmision", ruta);
            Assertions.assertTrue(x.getMessage().contains("dFeEmiDE"), x.getMessage());
            return;
        }
        Assertions.assertFalse(xml.contains(enElXml), "el XML no lleva " + enElXml);
    }

    private static List<String> rutas(List<ErrorComprobante> errores) {
        return errores.stream().map(ErrorComprobante::getRuta).toList();
    }

    // ------------------------------------------------------------------ el error de tipeo realista (M5-03)

    /** Una cuota cargada a mano con vencimiento 20262: no admitida en {@code credito.cuotas[0].vencimiento}. */
    @Test
    public void unaCuotaConAnioDeCincoDigitosNoSeCarga() throws Exception {
        Cuota c = Cuota.create(143000, LocalDate.of(20262, 1, 15));
        Assertions.assertNull(c.getVencimiento());
        Credito credito = Credito.enCuotas().cuota(c).build();
        Assertions.assertEquals("+20262-01-15", credito.getValoresNoAdmitidos().get("cuotas[0].vencimiento"));
        Comprobante comprobante = CasosEntrada.de01SinCondicion().emisor(CasosEntrada.emisorConLeyenda()).credito(credito).build();
        rechazada(comprobante, "credito.cuotas[0].vencimiento", "+20262-01-15", "+20262");
    }

    /** {@code fechaEmision} con año 20262, en {@code LocalDateTime} y en {@code ZonedDateTime}. */
    @Test
    public void unaFechaDeEmisionConAnioDeCincoDigitosNoSeCarga() throws Exception {
        LocalDateTime local = LocalDateTime.of(20262, 11, 23, 10, 0);
        Comprobante e1 = valida().fechaEmision(local).build();
        Assertions.assertNull(e1.getFechaEmision());
        rechazada(e1, "fechaEmision", local.toString(), "+20262");
        ZonedDateTime zona = ZonedDateTime.of(local, ZoneOffset.ofHours(-3));
        Comprobante e2 = valida().fechaEmision(zona).build();
        Assertions.assertNull(e2.getFechaEmision());
        rechazada(e2, "fechaEmision", zona.toString(), "+20262");
    }

    /** {@code fechaFactura} de la remisión con año 20262. */
    @Test
    public void unaFechaDeFacturaConAnioDeCincoDigitosNoSeCarga() throws Exception {
        Comprobante e = CasosEntrada.de57().fechaFactura(LocalDate.of(20262, 11, 24)).build();
        Assertions.assertNull(e.getFechaFactura());
        rechazada(e, "fechaFactura", "+20262-11-24", "+20262");
    }

    // ------------------------------------------------------------------ bordes

    /** Los años 1 y 9999 pasan; 0 y 10000 no. */
    @Test
    public void bordesDelAnio() {
        for (int anio : new int[] {1, 9999}) {
            Cuota c = Cuota.create(1, LocalDate.of(anio, 6, 1));
            Assertions.assertEquals(LocalDate.of(anio, 6, 1), c.getVencimiento(), "pasa " + anio);
            Comprobante e = valida().fechaEmision(LocalDateTime.of(anio, 6, 1, 10, 0)).build();
            Assertions.assertEquals(LocalDateTime.of(anio, 6, 1, 10, 0), e.getFechaEmision(), "pasa " + anio);
            Assertions.assertFalse(e.getValoresNoAdmitidos().containsKey("fechaEmision"));
        }
        for (int anio : new int[] {0, 10000}) {
            Assertions.assertNull(Cuota.create(1, LocalDate.of(anio, 6, 1)).getVencimiento(), "no pasa " + anio);
            Comprobante e = valida().fechaEmision(LocalDateTime.of(anio, 6, 1, 10, 0)).build();
            Assertions.assertNull(e.getFechaEmision(), "no pasa " + anio);
            Assertions.assertEquals(LocalDateTime.of(anio, 6, 1, 10, 0).toString(), e.getValoresNoAdmitidos().get("fechaEmision"));
        }
    }

    /** {@code MIN} y {@code MAX} de las cuatro firmas no se cargan; el original es su {@code toString()}. */
    @Test
    public void minYMaxNoSeCargan() {
        Comprobante local = valida().fechaFirma(LocalDateTime.MAX).build();
        Assertions.assertNull(local.getFechaFirma());
        Assertions.assertEquals(LocalDateTime.MAX.toString(), local.getValoresNoAdmitidos().get("fechaFirma"),
                "el original, antes de N3 (con las fracciones de segundo)");
        Assertions.assertNull(valida().fechaFirma(LocalDateTime.MIN).build().getFechaFirma());
        Assertions.assertNull(valida().fechaEmision(Instant.MAX).build().getFechaEmision());
        Assertions.assertNull(valida().fechaEmision(Instant.MIN).build().getFechaEmision());
        Assertions.assertNull(valida().fechaEmision(ZonedDateTime.of(LocalDateTime.MAX, ZoneOffset.MIN)).build().getFechaEmision());
        for (LocalDate f : new LocalDate[] {LocalDate.MIN, LocalDate.MAX}) {
            Comprobante e = valida().timbrado(CasosDePrueba.TIMBRADO, f).fechaEmisionRemision(f).build();
            Assertions.assertNull(e.getInicioTimbrado());
            Assertions.assertNull(e.getFechaEmisionRemision());
            Assertions.assertEquals(f.toString(), e.getValoresNoAdmitidos().get("inicioTimbrado"));
            Assertions.assertEquals(f.toString(), e.getValoresNoAdmitidos().get("fechaEmisionRemision"));
        }
    }

    /** Un {@code ZonedDateTime} que, en la hora de Asunción, cae en un año fuera de rango (por arriba y por abajo). */
    @Test
    public void unaFechaQueCambiaDeAnioAlPasarAAsuncion() {
        ZonedDateTime arriba = ZonedDateTime.of(9999, 12, 31, 23, 0, 0, 0, ZoneOffset.ofHours(-14));
        Comprobante e = valida().fechaEmision(arriba).build();
        Assertions.assertNull(e.getFechaEmision(), "9999 en su zona, 10000 en Asunción");
        Assertions.assertEquals(arriba.toString(), e.getValoresNoAdmitidos().get("fechaEmision"));
        ZonedDateTime abajo = ZonedDateTime.of(1, 1, 1, 0, 0, 0, 0, ZoneOffset.ofHours(14));
        Assertions.assertNull(valida().fechaFirma(abajo).build().getFechaFirma(), "1 en su zona, 0 en Asunción");
        // y la misma hora en un año que sigue en rango, pasa
        Assertions.assertNotNull(valida().fechaEmision(ZonedDateTime.of(9999, 12, 31, 10, 0, 0, 0, ZoneOffset.ofHours(-3)))
                .build().getFechaEmision());
    }

    /** Cada fecha con su clave, también en los métodos de dos fechas ({@code traslado}, {@code timbrado}). */
    @Test
    public void cadaFechaConSuClave() {
        LocalDate mala = LocalDate.of(20262, 1, 1);
        Comprobante r = CasosEntrada.de57().transporte(CasosEntrada.transporteTerrestreBuilder("TOYOTA")
                .traslado(mala, LocalDate.of(2026, 11, 25)).build()).build();
        Assertions.assertNull(r.getTransporte().getInicioTraslado());
        Assertions.assertEquals(LocalDate.of(2026, 11, 25), r.getTransporte().getFinTraslado());
        Assertions.assertEquals("+20262-01-01", r.getValoresNoAdmitidos().get("transporte.inicioTraslado"));
        Assertions.assertFalse(r.getValoresNoAdmitidos().containsKey("transporte.finTraslado"));
        Comprobante fin = CasosEntrada.de57().transporte(CasosEntrada.transporteTerrestreBuilder("TOYOTA")
                .traslado(LocalDate.of(2026, 11, 24), mala).build()).build();
        Assertions.assertEquals("+20262-01-01", fin.getValoresNoAdmitidos().get("transporte.finTraslado"));
        Comprobante t = valida().timbrado(CasosDePrueba.TIMBRADO, mala).build();
        Assertions.assertEquals(CasosDePrueba.TIMBRADO, t.getNumeroTimbrado().intValue(), "el número del timbrado se carga");
        Assertions.assertEquals("+20262-01-01", t.getValoresNoAdmitidos().get("inicioTimbrado"));
        Comprobante d = CasosEntrada.de22().documentoAsociado(DocumentoAsociado.impreso("12345678", 1, 1, 99, 1, mala)).build();
        Assertions.assertEquals("+20262-01-01", d.getValoresNoAdmitidos().get("documentosAsociados[1].fecha"));
        Assertions.assertNull(d.getDocumentosAsociados().get(1).getFecha());
    }

    /** La última llamada gana: una fecha válida después de una rechazada quita el valor no admitido. */
    @Test
    public void unaFechaValidaDespuesQuitaElNoAdmitido() {
        Comprobante e = valida().fechaEmision(LocalDateTime.of(20262, 1, 1, 0, 0)).fechaEmision(CasosDePrueba.FECHA_EMISION).build();
        Assertions.assertEquals(CasosDePrueba.FECHA_EMISION, e.getFechaEmision());
        Assertions.assertFalse(e.getValoresNoAdmitidos().containsKey("fechaEmision"));
    }

    // ------------------------------------------------------------------ cuotas generadas

    /** Un {@code enCuotas} mensual cuyo último vencimiento pasa de 9999: no genera ninguna cuota y lo informa validate. */
    @Test
    public void cuotasGeneradasQuePasanDe9999NoSeGeneran() throws Exception {
        Credito c = Credito.enCuotas(3, 143000, LocalDate.of(9999, 11, 30), Period.ofMonths(1)).build();
        Comprobante e = CasosEntrada.de01SinCondicion().emisor(CasosEntrada.emisorConLeyenda()).credito(c).build();
        Assertions.assertEquals(List.of(), e.getCredito().getCuotas(), "la tercera vencería en 10000: ninguna");
        Assertions.assertFalse(cliente.validate(e).isValida());
        // con dos cuotas, la última vence en 9999-12-30: se generan
        Credito dos = Credito.enCuotas(2, 143000, LocalDate.of(9999, 11, 30), Period.ofMonths(1)).build();
        Comprobante e2 = CasosEntrada.de01SinCondicion().emisor(CasosEntrada.emisorConLeyenda()).credito(dos).build();
        Assertions.assertEquals(2, e2.getCredito().getCuotas().size());
    }

    /** Un primer vencimiento fuera de rango queda en {@code credito.cuotas} (DA3); con el total malo, los dos, en orden. */
    @Test
    public void unPrimerVencimientoFueraDeRangoQuedaEnCuotas() throws Exception {
        Credito c = Credito.enCuotas(3, 143000, LocalDate.of(10000, 1, 1), Period.ofMonths(1)).build();
        Assertions.assertEquals("+10000-01-01", c.getValoresNoAdmitidos().get("cuotas"));
        Assertions.assertFalse(c.getValoresNoAdmitidos().containsKey("primerVencimiento"));
        Comprobante e = CasosEntrada.de01SinCondicion().emisor(CasosEntrada.emisorConLeyenda()).credito(c).build();
        Assertions.assertEquals(List.of(), e.getCredito().getCuotas());
        Assertions.assertEquals("+10000-01-01", e.getValoresNoAdmitidos().get("credito.cuotas"));
        ComprobanteValidado v = cliente.validate(e);
        Assertions.assertTrue(v.getErrores().stream().anyMatch(x -> x.isValorNoAdmitido() && x.getRuta().equals("credito.cuotas")));
        Credito dosMalos = Credito.enCuotas(3, "abc", LocalDate.of(10000, 1, 1), Period.ofMonths(1)).build();
        Assertions.assertEquals("abc; +10000-01-01", dosMalos.getValoresNoAdmitidos().get("cuotas"), "en el orden de los parámetros (DA4)");
    }
}
