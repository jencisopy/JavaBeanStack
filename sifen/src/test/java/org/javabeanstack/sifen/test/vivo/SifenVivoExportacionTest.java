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
package org.javabeanstack.sifen.test.vivo;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.ConnectionDiagnosis;
import org.javabeanstack.sifen.api.ResultStatus;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;
import org.javabeanstack.sifen.test.SifenTestEnv;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Qué exige SIFEN-test de una factura de exportación: si admite la de bienes sin {@code gTransp}, y si controla que
 * {@code dInfoFisc} lleve los datos de la NT 007 o solo los pide la norma.
 *
 * <p>Los documentos salen de DE-34 y DE-35 ({@link CasosFase12}) sin {@code gTransp}, {@code gCamCarg}, {@code dNCM} ni
 * {@code cPaisOrig}. {@link #sinRed()} los valida con las reglas locales, sin credenciales ni conexión.
 * {@link #enVivo()} los envía de a uno, solo al ambiente {@code DEV} y solo con
 * {@code -Djbs.sifen.test.exportacion.vivo=SIFEN-test}: cada número se reserva antes en la tabla de equivalencias, no se
 * reintenta nada y un resultado desconocido corta la corrida. Termina en error si SIFEN rechazó algún documento, después
 * de enviar los que correspondan. Las pruebas {@code envio*} y {@link #ventaBasePorOrdenDeNombre()} comprueban eso contra
 * el simulador, sin red.</p>
 */
public class SifenVivoExportacionTest {
    private static final String LLAVE = "jbs.sifen.test.exportacion.vivo";
    private static final String SALIDA = "jbs.sifen.test.exportacion.salida";

    /** Los datos de la NT 007 en su orden, con rótulos. */
    static final String TEXTO_COMPLETO = "Tipo de operación: Exportación. Condición de negociación: FOB. País de destino: Brasil."
            + " Empresa fletera o exportador nacional: TRANSPORTADORA FICTICIA S.A. Agente de transporte: AGENTE FICTICIO S.A."
            + " Instrucciones de pago: Transferencia a 30 días. BANCO FICTICIO, cuenta 000-0000, SWIFT FICTPYPA."
            + " Conocimiento de embarque: BL-0001. Manifiesto internacional de carga: MANIF-0001."
            + " Barcaza o remolcador: BARCAZA FICTICIA 01, 25000 kg de soja en grano.";
    /** Los cinco datos que completa el ejemplo impreso de la NT 007. */
    static final String TEXTO_EJEMPLO_NT = "Tipo de operación: Exportación. Condición de negociación: FOB. País de destino: Brasil."
            + " Empresa fletera o exportador nacional: TRANSPORTADORA FICTICIA S.A. Agente de transporte: AGENTE FICTICIO S.A.";
    static final String TEXTO_MINIMO = "Tipo de operación: Exportación. País de destino: Brasil.";

    /** Un documento de la prueba; {@code soloSiRechaza} nombra el caso que tiene que haber sido rechazado para enviarlo. */
    record Caso(String id, String base, String texto, String soloSiRechaza) {
        DocumentoElectronico construir() {
            DocumentoElectronico de = CasosFase12.leyendas(CasosFase12.todos().get(base).get());
            de.getgOpeDE().setdInfoFisc(texto);
            de.getgDtipDE().setgTransp(null);
            de.setgCamGen(null);
            for (TgCamItem item : de.getgDtipDE().getgCamItemList()) {
                item.setdNCM(0);
                item.setcPaisOrig(null);
            }
            return de;
        }
    }

    static final List<Caso> CASOS = List.of(
            new Caso("EXP-1", "DE-34", TEXTO_COMPLETO, null),
            new Caso("EXP-2", "DE-34", null, null),
            new Caso("EXP-3", "DE-35", null, null),
            new Caso("EXP-4", "DE-34", TEXTO_MINIMO, "EXP-2"),
            new Caso("EXP-5", "DE-34", TEXTO_EJEMPLO_NT, "EXP-4"));

    @Test
    public void sinRed() throws Exception {
        SifenConfig config = FixturesSifen.configuracionConValidacion();
        for (Caso caso : CASOS) {
            DocumentoElectronico de = caso.construir();
            List<String> errores = new ArrayList<>();
            for (ValidationError e : DEValidator.standard().validate(de, FixturesSifen.contexto(config)).getErrors()) {
                errores.add(e.toString());
            }
            Assertions.assertEquals(List.of(), errores, caso.id());
            String xml = de.generateSignedXml(config);
            Assertions.assertFalse(xml.contains("<gTransp>"), caso.id() + " no lleva transporte");
            Assertions.assertFalse(xml.contains("<gCamCarg>"), caso.id() + " no lleva carga");
            Assertions.assertFalse(xml.contains("<dNCM>"), caso.id() + " no lleva NCM");
            Assertions.assertFalse(xml.contains("<cPaisOrig>"), caso.id() + " no lleva país de origen");
            Assertions.assertEquals(caso.texto() != null, xml.contains("<dInfoFisc>"), caso.id() + " dInfoFisc");
        }
    }

    @Test
    @Tag("sifen-live")
    public void enVivo() throws Exception {
        Assumptions.assumeTrue("SIFEN-test".equals(System.getProperty(LLAVE)), "falta la llave " + LLAVE);
        SifenTestEnv.Entorno entorno = SifenTestEnv.entornoOSaltar();
        SifenTestEnv.Emisor emisor = SifenTestEnv.emisorOSaltar();
        SifenConfig config = entorno.getConfiguracion();
        Assertions.assertEquals(SifenConfig.Environment.DEV, config.getEnvironment(), "solo el ambiente de pruebas");
        Assertions.assertTrue(config.isPreValidationEnabled(), "la validación previa va activa");
        Path tabla = Paths.get(System.getProperty(SifenVivoTest.PROP_EQUIVALENCIAS));
        Path salida = Paths.get(System.getProperty(SALIDA));
        Files.createDirectories(salida);
        ReemisionPrueba reemision = new ReemisionPrueba(emisor, entorno.getNumeroInicial(), tabla);
        try (ISifenClient cliente = SifenClient.create(config)) {
            ConnectionDiagnosis conexion = cliente.checkConnection();
            Assertions.assertTrue(conexion.isOk(), "sin conexión con SIFEN-test: no se reservó ningún número");
            enviar(cliente, reemision, ventaBase(Paths.get(System.getProperty(SifenVivoTest.PROP_VENTAS))), salida, 3000L);
        }
    }

    /**
     * Envía los casos de a uno. Toda excepción queda registrada antes de cortar la corrida.
     *
     * @param ventaBase XML de la venta de prueba de la que se toma el emisor.
     * @param pausa milisegundos entre un envío y el siguiente.
     * @throws AssertionError si SIFEN rechazó algún documento.
     */
    private static void enviar(ISifenClient cliente, ReemisionPrueba reemision, Path ventaBase, Path salida, long pausa) throws Exception {
        List<String> rechazados = new ArrayList<>();
        for (Caso caso : CASOS) {
            if (caso.soloSiRechaza() != null && !rechazados.contains(caso.soloSiRechaza())) {
                informar(salida, caso, "—", "no se envía", "", "SIFEN no rechazó " + caso.soloSiRechaza());
                continue;
            }
            ReemisionPrueba.Reemision r = null;
            SendResult resultado;
            try {
                DocumentoElectronico de = caso.construir();
                de.getgDatGralOpe().setgEmis(emisorDeVenta(ventaBase));
                // Numeración ajena a la de prueba: la guarda de la reemisión exige que cambie
                de.getgTimb().setdEst("999");
                de.getgTimb().setdPunExp("999");
                LocalDateTime ahora = LocalDateTime.now().minusMinutes(1).truncatedTo(ChronoUnit.SECONDS);
                r = reemision.reemitir(caso.id(), de, ahora);
                SignedDocument firmado = cliente.sign(de);
                Files.writeString(salida.resolve(caso.id() + ".pedido.xml"), firmado.getXml(), StandardCharsets.UTF_8);
                resultado = cliente.send(firmado);
            } catch (Throwable x) {
                String codigo = x instanceof SifenException s ? s.getCode() : x.getClass().getSimpleName();
                informar(salida, caso, r == null ? "—" : r.enviado, "excepción", codigo, x.getMessage());
                if (r != null) {
                    reemision.registrar(caso.id(), r, "ISifenClient:excepcion", 0, codigo, null, x.getMessage());
                }
                throw x;
            }
            // Primero el resultado y después el archivo: si no se puede escribir, el resultado no se pierde
            reemision.registrar(caso.id(), r, "ISifenClient.send", 200, resultado.getResponseCode(),
                    String.valueOf(resultado.getStatus()), resultado.getMessage());
            informar(salida, caso, r.enviado, String.valueOf(resultado.getStatus()), resultado.getResponseCode(),
                    resultado.getMessage());
            Files.writeString(salida.resolve(caso.id() + ".respuesta.xml"), String.valueOf(resultado.getRawResponse()),
                    StandardCharsets.UTF_8);
            if (resultado.getStatus() == ResultStatus.REJECTED) {
                rechazados.add(caso.id());
                if ("EXP-1".equals(caso.id())) {
                    informar(salida, caso, "—", "corte", "", "la factura completa no se aprobó: no se envía nada más");
                    break;
                }
            } else if (resultado.getStatus() != ResultStatus.APPROVED
                    && resultado.getStatus() != ResultStatus.APPROVED_WITH_OBSERVATION) {
                informar(salida, caso, "—", "corte", "", "resultado desconocido: no se envía nada más");
                Assertions.fail("SIFEN no dijo si aprobó o rechazó " + caso.id() + ": " + resultado.getStatus()
                        + "; rechazados antes: " + rechazados);
            }
            Thread.sleep(pausa);
        }
        Assertions.assertEquals(List.of(), rechazados, "SIFEN no aprobó; el motivo está en resultados.tsv");
    }

    @Test
    public void envioAprobado(@TempDir Path dir) throws Exception {
        List<String> filas = enviarAlSimulador(dir, c -> c, Scenario.approved());
        Assertions.assertEquals(List.of("EXP-1 0260", "EXP-2 0260", "EXP-3 0260"), filas);
    }

    @Test
    public void envioRechazadoTerminaEnError(@TempDir Path dir) throws Exception {
        AssertionError error = Assertions.assertThrows(AssertionError.class,
                () -> enviarAlSimulador(dir, c -> c, Scenario.rejected("1303", "Rechazo de prueba")));
        Assertions.assertTrue(error.getMessage().contains("[EXP-1]"), error.getMessage());
        Assertions.assertEquals(List.of("EXP-1 1303"), resultados(dir), "la primera rechazada corta los envíos");
    }

    @Test
    public void envioConUnRechazoIntermedioSigueYTerminaEnError(@TempDir Path dir) throws Exception {
        AssertionError error = Assertions.assertThrows(AssertionError.class,
                () -> enviarAlSimulador(dir, c -> c, Scenario.approved(), Scenario.rejected("1303", "Rechazo de prueba"),
                        Scenario.approved()));
        Assertions.assertTrue(error.getMessage().contains("[EXP-2]"), error.getMessage());
        Assertions.assertEquals(List.of("EXP-1 0260", "EXP-2 1303", "EXP-3 0260", "EXP-4 0260"), resultados(dir));
    }

    @Test
    public void envioConExcepcionQuedaRegistrado(@TempDir Path dir) throws Exception {
        for (Throwable falla : List.of(new SifenException("JBS-PRUEBA", "falla de la librería"),
                new IllegalStateException("falla inesperada"), new NoClassDefFoundError("falta una clase"))) {
            Path carpeta = Files.createDirectories(dir.resolve(falla.getClass().getSimpleName()));
            Throwable lanzada = Assertions.assertThrows(falla.getClass(),
                    () -> enviarAlSimulador(carpeta, c -> queFallaAlEnviar(c, falla), Scenario.approved()));
            Assertions.assertSame(falla, lanzada);
            String codigo = falla instanceof SifenException s ? s.getCode() : falla.getClass().getSimpleName();
            Assertions.assertEquals(List.of("EXP-1 " + codigo), resultados(carpeta));
        }
    }

    @Test
    public void envioSinRespuestaClaraCortaYNoEsUnRechazo(@TempDir Path dir) throws Exception {
        for (ResultStatus estado : new ResultStatus[]{null, ResultStatus.UNRECOGNIZED, ResultStatus.IN_PROCESS}) {
            Path carpeta = Files.createDirectories(dir.resolve(String.valueOf(estado)));
            AssertionError error = Assertions.assertThrows(AssertionError.class,
                    () -> enviarAlSimulador(carpeta, c -> queAlEnviarElSegundo(c, estado), Scenario.approved()));
            Assertions.assertTrue(error.getMessage().contains("no dijo si aprobó o rechazó EXP-2"), error.getMessage());
            Assertions.assertEquals(List.of("EXP-1 0260", "EXP-2 "), resultados(carpeta), "ni EXP-3 ni EXP-4");
        }
        for (Scenario respuesta : List.of(Scenario.emptyBody(), Scenario.notSoap(), Scenario.gatewayTimeout())) {
            Path carpeta = Files.createTempDirectory(dir, "respuesta");
            Assertions.assertThrows(Throwable.class,
                    () -> enviarAlSimulador(carpeta, c -> c, Scenario.approved(), respuesta, Scenario.approved()));
            List<String> filas = resultados(carpeta);
            Assertions.assertEquals(2, filas.size(), filas + ": ni EXP-3 ni EXP-4");
            Assertions.assertTrue(filas.get(1).startsWith("EXP-2 "), filas.toString());
        }
    }

    @Test
    public void envioConLaVentaBaseIlegibleQuedaInformado(@TempDir Path dir) throws Exception {
        Path venta = Files.writeString(dir.resolve("venta-1.xml"), "esto no es un XML");
        Assertions.assertThrows(Exception.class, () -> enviar(null, null, venta, dir, 0L));
        List<String> filas = Files.readAllLines(dir.resolve("resultados.tsv"));
        Assertions.assertEquals(1, filas.size());
        Assertions.assertTrue(filas.get(0).contains("\tEXP-1\t—\texcepción\t"), filas.get(0));
    }

    @Test
    public void ventaBasePorOrdenDeNombre(@TempDir Path dir) throws Exception {
        for (String nombre : List.of("venta-30.xml", "venta-10.xml", "nota-01.xml", "venta-20.xml")) {
            Files.writeString(dir.resolve(nombre), "<x/>");
        }
        Assertions.assertEquals("venta-10.xml", ventaBase(dir).getFileName().toString());
        Path vacia = Files.createDirectory(dir.resolve("vacia"));
        Assertions.assertThrows(NoSuchElementException.class, () -> ventaBase(vacia));
    }

    /** Corre {@link #enviar} contra el simulador, que contesta los escenarios en orden y repite el último. */
    private static List<String> enviarAlSimulador(Path dir, UnaryOperator<ISifenClient> envoltura, Scenario... escenarios) throws Exception {
        Path env = dir.resolve("prueba.env");
        Files.writeString(env, "SIFEN_AMBIENTE=DEV\nSIFEN_CERT_PATH=" + FixturesSifen.copiarPfx(dir.resolve("a.pfx"))
                + "\nSIFEN_CERT_PASS=x\nSIFEN_CSC_ID=0001\nSIFEN_CSC=y\nSIFEN_EMISOR_RUC=80123456\nSIFEN_EMISOR_DV=5\n"
                + "SIFEN_TIMBRADO=80123456\nSIFEN_TIMBRADO_FECHA_INICIO=2024-10-31\nSIFEN_ESTABLECIMIENTO=001\n"
                + "SIFEN_PUNTO_EXPEDICION=001\nSIFEN_EMISOR_EMAIL=emisor.prueba@example.com\n");
        Path venta = dir.resolve("venta-1.xml");
        try (SifenSimulator simulador = SifenSimulator.start(); ISifenClient cliente = SifenClient.create(simulador.config())) {
            Files.writeString(venta, CASOS.get(0).construir().generateSignedXml(simulador.config()));
            for (int i = 0; i < escenarios.length - 1; i++) {
                simulador.once(SimulatedService.RECEIVE_DE, escenarios[i]);
            }
            simulador.on(SimulatedService.RECEIVE_DE, escenarios[escenarios.length - 1]);
            enviar(envoltura.apply(cliente), new ReemisionPrueba(SifenTestEnv.cargar(env).getEmisor(),
                    SifenTestEnv.NUMERO_INICIAL_MINIMO, dir.resolve("equivalencias.csv")), venta, dir, 0L);
        }
        return resultados(dir);
    }

    /** Caso y código de cada envío con resultado, según la tabla de equivalencias. */
    private static List<String> resultados(Path dir) throws Exception {
        return Files.readAllLines(dir.resolve("equivalencias.csv")).stream().map(l -> l.split(";", -1))
                .filter(c -> c[6].startsWith("ISifenClient")).map(c -> c[0] + " " + c[8]).toList();
    }

    /** El mismo cliente, que al enviar lanza esa falla. */
    private static ISifenClient queFallaAlEnviar(ISifenClient cliente, Throwable falla) {
        return conEnvio(cliente, firmado -> {
            throw falla;
        });
    }

    /** El mismo cliente, que contesta el segundo envío con ese estado y sin mensajes. */
    private static ISifenClient queAlEnviarElSegundo(ISifenClient cliente, ResultStatus estado) {
        AtomicInteger envios = new AtomicInteger();
        return conEnvio(cliente, firmado -> envios.incrementAndGet() == 2
                ? SendResult.builder().status(estado).build() : cliente.send(firmado));
    }

    private interface Envio {
        SendResult enviar(SignedDocument firmado) throws Throwable;
    }

    private static ISifenClient conEnvio(ISifenClient cliente, Envio envio) {
        return (ISifenClient) Proxy.newProxyInstance(ISifenClient.class.getClassLoader(), new Class<?>[]{ISifenClient.class},
                (p, metodo, args) -> "send".equals(metodo.getName()) ? envio.enviar((SignedDocument) args[0])
                        : metodo.invoke(cliente, args));
    }

    /** La venta de la que se toma el emisor: la primera por nombre, para que todas las corridas usen la misma. */
    static Path ventaBase(Path carpeta) throws IOException {
        try (Stream<Path> ventas = Files.list(carpeta)) {
            return ventas.filter(v -> v.getFileName().toString().matches("venta-.*\\.xml")).sorted().findFirst().orElseThrow();
        }
    }

    /** Datos del emisor de una venta de prueba; el RUC, el nombre y el correo los pone la reemisión. */
    private static TgEmis emisorDeVenta(Path venta) throws Exception {
        return new DocumentoElectronico(Files.readString(venta, StandardCharsets.UTF_8)).getgDatGralOpe().getgEmis();
    }

    /** Escribe el resultado en pantalla y en {@code resultados.tsv}, con los CDC enmascarados. */
    private static void informar(Path salida, Caso caso, String numero, String estado, String codigo, String mensaje) throws Exception {
        String linea = String.join("\t", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString(), caso.id(), numero, estado,
                String.valueOf(codigo), String.valueOf(mensaje).replaceAll("\\s+", " ").replaceAll("\\d{44}", "<CDC>"));
        System.out.println("EXPORTACION\t" + linea);
        Files.writeString(salida.resolve("resultados.tsv"), linea + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
    }
}
