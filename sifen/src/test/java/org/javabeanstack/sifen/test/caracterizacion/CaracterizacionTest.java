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
package org.javabeanstack.sifen.test.caracterizacion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Fotos de caracterización del comportamiento actual (plan JBSSIF, Fase 7, §7.2.1; D62, G6, R47, R48): lo que §7.2
 * tiene que conservar y que los golden no miran. Validación previa apagada, como los golden (D20). Formato, propiedades
 * para regenerar y volcar: {@link Caracterizacion}.
 *
 * <ul>
 * <li>{@code sign}: el {@code rDE} de {@code SifenClient.sign} por cada DE del catálogo y de la Fase 12, armado por
 * objeto y leído de su XML de entrada; con el CDC, la huella del QR y del {@code rDE}, la fecha, el tipo, el número y
 * si el {@code rDE} es el mismo del golden o del candidato.</li>
 * <li>{@code modelo_leido}: el modelo que da {@code new DocumentoElectronico(xml)} (todos sus getters) desde cada XML
 * de entrada y desde cada {@code rDE} firmado de los golden y los candidatos (R48: un setter que normaliza).</li>
 * <li>{@code calculados}: el mismo volcado <b>después</b> de {@code generarXml} y después de {@code sign}: los
 * calculados que vuelven al modelo ({@code TgTotSub}, {@code TgValorRestaItem}, {@code TgCamIVA}, el CDC y el QR),
 * que §7.2.2 y §7.2.6 mueven.</li>
 * </ul>
 * <p>La salida o el error de cada mutación con la validación apagada está en
 * {@code core.validation.CaracterizacionMutacionesTest} (usa el recorrido de {@code GrafoDe}).</p>
 */
public class CaracterizacionTest {
    private static SifenConfig cfg;
    private static GenerationCtx ctx;

    @BeforeAll
    public static void configurar() {
        cfg = FixturesSifen.configuracion();
        ctx = FixturesSifen.contexto(cfg);
    }

    /** Un DE de la foto: clave, cómo se crea y el XML de referencia (golden o candidato) con que se compara su rDE. */
    record Fuente(String clave, Supplier<DocumentoElectronico> crear, String referencia) {
    }

    static List<Fuente> fuentes() {
        List<Fuente> l = new ArrayList<>();
        for (CasosDePrueba.Caso c : CasosDePrueba.documentos()) {
            String obj = FixturesSifen.existe("golden/" + c.getId() + ".obj.xml") ? "golden/" + c.getId() + ".obj.xml" : "golden/" + c.getId() + ".xml";
            if (c.tieneConstructor()) {
                l.add(new Fuente(c.getId() + "/obj", c::construir, obj));
            }
            l.add(new Fuente(c.getId() + "/xml", () -> {
                try {
                    return c.leer(FixturesSifen.entrada(c));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }, "golden/" + c.getId() + ".xml"));
        }
        for (CasosFase12.Caso c : CasosFase12.documentos()) {
            String ref = "golden/candidatos/" + c.id() + ".xml";
            l.add(new Fuente(c.id() + "/obj", c::construir, ref));
            l.add(new Fuente(c.id() + "/xml", () -> {
                try {
                    return new DocumentoElectronico(FixturesSifen.recurso("casos/fase12/" + c.archivo() + ".xml"));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }, ref));
        }
        return l;
    }

    @Test
    public void elRdeDeSignNoCambia() throws Exception {
        ISifenClient cliente = SifenClient.create(cfg);
        Map<String, String> foto = new LinkedHashMap<>();
        Map<String, List<String>> volcados = new LinkedHashMap<>();
        int igualesALaReferencia = 0;
        for (Fuente f : fuentes()) {
            DocumentoElectronico de = f.crear().get();
            // sin fecha de firma o código de seguridad, sign los completa con el reloj y al azar: la foto no sería estable
            Assertions.assertNotNull(de.getdFecFirma(), f.clave() + ": sin dFecFirma");
            Assertions.assertNotNull(de.getgOpeDE(), f.clave() + ": sin gOpeDE");
            Assertions.assertFalse(de.getgOpeDE().getdCodSeg() == null || de.getgOpeDE().getdCodSeg().isBlank(), f.clave() + ": sin dCodSeg");
            String valor;
            List<String> detalle = new ArrayList<>();
            try {
                SignedDocument s = cliente.sign(de);
                String rDE = Caracterizacion.elemento(s.getXml(), "rDE", 0);
                String ref = Caracterizacion.elemento(FixturesSifen.recurso(f.referencia()), "rDE", 0);
                boolean igual = rDE.equals(ref);
                igualesALaReferencia += igual ? 1 : 0;
                detalle.add("cdc = " + s.getCdc());
                detalle.add("rDE.sha256 = " + Caracterizacion.sha256(rDE));
                detalle.add("rDE = referencia " + igual);
                detalle.add("qr.sha256 = " + Caracterizacion.sha256(s.getQRLink()));
                detalle.add("digest = " + s.getDigestValue());
                detalle.add("signatureDate = " + s.getSignatureDate());
                detalle.add("documentType = " + (s.getDocumentType() == null ? null : s.getDocumentType().name()));
                detalle.add("number = " + s.getNumber());
                detalle.add("issuerRuc = " + s.getIssuerRuc());
                detalle.add("environment = " + s.getEnvironment());
                valor = Caracterizacion.sha256(rDE).substring(0, 16) + " " + s.getCdc() + " ref=" + igual + " " + Caracterizacion.resumen(detalle);
            } catch (Exception e) {
                valor = "ERROR " + Caracterizacion.error(e);
                detalle.add(valor);
            }
            foto.put(f.clave(), valor);
            volcados.put(f.clave(), detalle);
        }
        System.out.println("CaracterizacionTest.sign: " + foto.size() + " DE; rDE igual al golden o candidato: " + igualesALaReferencia);
        Caracterizacion.comparar("sign", foto, volcados);
    }

    @Test
    public void elModeloLeidoDeCadaXmlNoCambia() throws Exception {
        Map<String, String> foto = new LinkedHashMap<>();
        Map<String, List<String>> volcados = new LinkedHashMap<>();
        List<String[]> xmls = new ArrayList<>();
        for (CasosDePrueba.Caso c : CasosDePrueba.documentos()) {
            xmls.add(new String[] {"entrada/" + c.getId(), FixturesSifen.entrada(c)});
        }
        for (CasosFase12.Caso c : CasosFase12.documentos()) {
            xmls.add(new String[] {"entrada/" + c.id(), FixturesSifen.recurso("casos/fase12/" + c.archivo() + ".xml")});
        }
        for (String g : List.of("golden", "golden/candidatos")) {
            for (String a : listar(g)) {
                String xml = FixturesSifen.recurso(g + "/" + a);
                String base = (g.equals("golden") ? "golden/" : "candidato/") + a.substring(0, a.length() - 4);
                for (int i = 0; ; i++) {
                    String rDE = Caracterizacion.elemento(xml, "rDE", i);
                    if (rDE == null) {
                        break;
                    }
                    xmls.add(new String[] {i == 0 && Caracterizacion.elemento(xml, "rDE", 1) == null ? base : base + "#" + (i + 1), rDE});
                }
            }
        }
        for (String[] x : xmls) {
            List<String> v;
            try {
                v = Caracterizacion.volcar(new DocumentoElectronico(x[1]));
            } catch (Exception e) {
                v = List.of("ERROR " + Caracterizacion.error(e));
            }
            foto.put(x[0], Caracterizacion.resumen(v));
            volcados.put(x[0], v);
        }
        System.out.println("CaracterizacionTest.modelo_leido: " + foto.size() + " XML leídos");
        Caracterizacion.comparar("modelo_leido", foto, volcados);
    }

    @Test
    public void losCalculadosDespuesDeGenerarYDeFirmarNoCambian() throws Exception {
        ISifenClient cliente = SifenClient.create(cfg);
        Map<String, String> foto = new LinkedHashMap<>();
        Map<String, List<String>> volcados = new LinkedHashMap<>();
        for (Fuente f : fuentes()) {
            for (String como : List.of("generarXml", "sign")) {
                DocumentoElectronico de = f.crear().get();
                List<String> v;
                try {
                    if (como.equals("generarXml")) {
                        de.generarXml(ctx, cfg);
                    } else {
                        cliente.sign(de);
                    }
                    v = Caracterizacion.volcar(de);
                } catch (Exception e) {
                    v = List.of("ERROR " + Caracterizacion.error(e));
                }
                String clave = como + "/" + f.clave();
                foto.put(clave, Caracterizacion.resumen(v));
                volcados.put(clave, v);
            }
        }
        System.out.println("CaracterizacionTest.calculados: " + foto.size() + " volcados");
        Caracterizacion.comparar("calculados", foto, volcados);
    }

    /** El volcado es estable: dos lecturas del mismo XML dan lo mismo (si no, la foto no sirve). */
    @Test
    public void elVolcadoEsDeterminista() throws Exception {
        CasosDePrueba.Caso c = CasosDePrueba.documentos().get(4);
        Assertions.assertEquals(Caracterizacion.volcar(c.construir()), Caracterizacion.volcar(c.construir()));
        DocumentoElectronico a = c.construir();
        DocumentoElectronico b = c.construir();
        a.generarXml(ctx, cfg);
        b.generarXml(ctx, cfg);
        Assertions.assertEquals(Caracterizacion.volcar(a), Caracterizacion.volcar(b));
        // y es sensible: un importe distinto cambia el volcado
        DocumentoElectronico d = c.construir();
        d.getgDtipDE().getgCamItemList().get(0).getgValorItem().setdPUniProSer(new java.math.BigDecimal("47790"));
        d.generarXml(ctx, cfg);
        Assertions.assertNotEquals(Caracterizacion.volcar(a), Caracterizacion.volcar(d));
    }

    private static List<String> listar(String carpeta) throws Exception {
        java.nio.file.Path p = java.nio.file.Paths.get(FixturesSifen.class.getClassLoader().getResource(carpeta).toURI());
        List<String> out = new ArrayList<>();
        try (java.util.stream.Stream<java.nio.file.Path> s = java.nio.file.Files.list(p)) {
            s.filter(f -> f.getFileName().toString().endsWith(".xml")).sorted().forEach(f -> out.add(f.getFileName().toString()));
        }
        return out;
    }
}
