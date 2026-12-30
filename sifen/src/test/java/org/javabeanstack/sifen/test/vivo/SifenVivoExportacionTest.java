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

import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.ConnectionDiagnosis;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.test.SifenTestEnv;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Qué exige SIFEN-test de una factura de exportación: si admite la de bienes sin {@code gTransp}, y si controla que
 * {@code dInfoFisc} lleve los datos de la NT 007 o solo los pide la norma.
 *
 * <p>Los documentos salen de DE-34 y DE-35 ({@link CasosFase12}) sin {@code gTransp}, {@code gCamCarg}, {@code dNCM} ni
 * {@code cPaisOrig}. {@link #sinRed()} los valida con las reglas locales, sin credenciales ni conexión.
 * {@link #enVivo()} los envía de a uno, solo al ambiente {@code DEV} y solo con
 * {@code -Djbs.sifen.test.exportacion.vivo=SIFEN-test}: cada número se reserva antes en la tabla de equivalencias, no se
 * reintenta nada y un resultado desconocido corta la corrida.</p>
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
        List<String> rechazados = new ArrayList<>();

        try (ISifenClient cliente = SifenClient.create(config)) {
            ConnectionDiagnosis conexion = cliente.checkConnection();
            Assertions.assertTrue(conexion.isOk(), "sin conexión con SIFEN-test: no se reservó ningún número");
            for (Caso caso : CASOS) {
                if (caso.soloSiRechaza() != null && !rechazados.contains(caso.soloSiRechaza())) {
                    informar(salida, caso, "—", "no se envía", "", "SIFEN no rechazó " + caso.soloSiRechaza());
                    continue;
                }
                DocumentoElectronico de = caso.construir();
                de.getgDatGralOpe().setgEmis(emisorDeVenta());
                // Numeración ajena a la de prueba: la guarda de la reemisión exige que cambie
                de.getgTimb().setdEst("999");
                de.getgTimb().setdPunExp("999");
                LocalDateTime ahora = LocalDateTime.now().minusMinutes(1).truncatedTo(ChronoUnit.SECONDS);
                ReemisionPrueba.Reemision r = reemision.reemitir(caso.id(), de, ahora);
                SendResult resultado;
                try {
                    SignedDocument firmado = cliente.sign(de);
                    Files.writeString(salida.resolve(caso.id() + ".pedido.xml"), firmado.getXml(), StandardCharsets.UTF_8);
                    resultado = cliente.send(firmado);
                } catch (SifenException x) {
                    reemision.registrar(caso.id(), r, "ISifenClient:excepcion", 0, x.getCode(), null, x.getMessage());
                    informar(salida, caso, r.enviado, "excepción", x.getCode(), x.getMessage());
                    throw x;
                }
                Files.writeString(salida.resolve(caso.id() + ".respuesta.xml"), String.valueOf(resultado.getRawResponse()),
                        StandardCharsets.UTF_8);
                reemision.registrar(caso.id(), r, "ISifenClient.send", 200, resultado.getResponseCode(),
                        String.valueOf(resultado.getStatus()), resultado.getMessage());
                informar(salida, caso, r.enviado, String.valueOf(resultado.getStatus()), resultado.getResponseCode(),
                        resultado.getMessage());
                // 0260: aprobado; 1005: aprobado con observación
                if (!List.of("0260", "1005").contains(String.valueOf(resultado.getResponseCode()))) {
                    rechazados.add(caso.id());
                    if ("EXP-1".equals(caso.id())) {
                        informar(salida, caso, "—", "corte", "", "la factura completa no se aprobó: no se envía nada más");
                        return;
                    }
                }
                Thread.sleep(3000L);
            }
        }
    }

    /** Datos del emisor de una venta de prueba; el RUC, el nombre y el correo los pone la reemisión. */
    private static TgEmis emisorDeVenta() throws Exception {
        try (DirectoryStream<Path> ventas = Files.newDirectoryStream(
                Paths.get(System.getProperty(SifenVivoTest.PROP_VENTAS)), "venta-*.xml")) {
            return new DocumentoElectronico(Files.readString(ventas.iterator().next(), StandardCharsets.UTF_8))
                    .getgDatGralOpe().getgEmis();
        }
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
