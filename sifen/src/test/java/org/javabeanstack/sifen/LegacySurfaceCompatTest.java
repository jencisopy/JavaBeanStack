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
package org.javabeanstack.sifen;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaLoteDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaRUC;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionEvento;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionLoteDE;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.event.TgGroupTiEvt;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeCan;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeDisconf;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNom;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.core.fields.response.TgResProc;
import org.javabeanstack.sifen.core.fields.response.TxProtDe;
import org.javabeanstack.sifen.core.fields.response.batch.TgResProcLote;
import org.javabeanstack.sifen.core.fields.response.event.TgResProcEVe;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TcCondNeg;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.simulator.RecordedRequest;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.javabeanstack.sifen.test.casos.XmlCanonico;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

/**
 * Superficie heredada de §0.3 (plan JBSSIF, Fase 7, §7.2.1; CA7-02, D62; R50): lo que invocan las cinco clases de
 * SifenEE-Web 2.0.3 ({@code AppConfig}, {@code DataCtrl}, {@code EventoCtrl}, {@code CreateDE}, {@code Scheduler};
 * informe {@code Jbs_20261123_sifen_relevamiento_linea_base_fork.md}, §0.3.1) <b>compila</b> y <b>responde igual</b>
 * contra el simulador de SIFEN, sin red.
 *
 * <p>Los nombres de {@code SifenConfig} son los de D42 (Fase 11): {@code cargarConfiguracion} → {@code load},
 * {@code setAmbiente} → {@code setEnvironment}, {@code setCertificadoCliente} → {@code setClientCertificate},
 * {@code setContrasenaCertificadoCliente} → {@code setClientCertificatePassword}, {@code setIdCSC} →
 * {@code setCscId}, {@code setCSC} → {@code setCsc}, {@code TipoAmbiente} → {@code Environment}
 * ({@code Jbs_sifen_mapa_rshk_a_jbs.md}). Lo demás conserva el nombre del fork.</p>
 *
 * <p><b>Responde igual</b>: lo observado se escribe en líneas {@code clave = valor} y se compara con la foto
 * {@code src/test/resources/caracterizacion/legacy_surface.txt} (G6). Las líneas de lo que la librería <b>lee de
 * las respuestas</b> de SIFEN llevan el prefijo {@code lectura.}: §7.2.8 es el único paso de §7.2 que puede
 * corregirlas, con la diferencia justificada; el resto no cambia en ningún paso. Lo enviado se compara por la
 * huella SHA-256 del C14N (nunca la firma completa) y, para el DE, además contra el golden. La foto se regenera con
 * {@code -Djbs.sifen.legado.foto=<archivo>} (el mismo test escribe en vez de comparar).</p>
 *
 * <p>Usa la variante de un argumento después de {@code Sifen.setSifenConfig}, como los consumidores, y deja la
 * configuración estática como estaba. La validación previa va apagada, como en los golden (D20): el fork no
 * validaba y las fechas fijas de los casos no dependen del reloj. El número de pedido ({@code dId}) no entra en la
 * foto: depende del orden de los tests.</p>
 */
@SuppressWarnings("deprecation")
public class LegacySurfaceCompatTest {
    static final String FOTO = "caracterizacion/legacy_surface.txt";
    private static final String GENERAR = System.getProperty("jbs.sifen.legado.foto");

    @Test
    public void laSuperficieDeSifenEeCompilaYRespondeIgual() throws Exception {
        List<String> foto = new ArrayList<>();
        SifenConfig antes = Sifen.getSifenConfig();
        try (SifenSimulator sim = SifenSimulator.start()) {
            SifenConfig cfg = configuracionComoAppConfig(sim);
            Sifen.setSifenConfig(cfg);
            foto.add("config.environment = " + cfg.getEnvironment());
            foto.add("config.preValidation = " + cfg.isPreValidationEnabled());
            dataCtrl(sim, cfg, foto);
            createDE(cfg, foto);
            eventoCtrl(sim, foto);
            tipos(foto);
            firma(cfg, foto);
        } finally {
            restaurar(antes);
        }
        comparar(foto);
    }

    // ------------------------------------------------------------------ AppConfig / DataCtrl / Scheduler

    /** {@code SifenConfig.load(Properties)} y los siete setters que llaman {@code DataCtrl} y {@code Scheduler}. */
    private static SifenConfig configuracionComoAppConfig(SifenSimulator sim) throws Exception {
        SifenConfig desde = sim.config();
        Properties p = new Properties();
        p.setProperty("sifen.ambiente", "DEV");
        p.setProperty("sifen.url_base", desde.getBaseUrl());
        p.setProperty("sifen.certificado_cliente.usar", "true");
        p.setProperty("sifen.certificado_cliente.tipo", desde.getClientCertificateType().name());
        p.setProperty("sifen.certificado_cliente.archivo", desde.getClientCertificate());
        p.setProperty("sifen.certificado_cliente.contrasena", desde.getClientCertificatePassword());
        p.setProperty("sifen.csc.id", desde.getCscId());
        p.setProperty("sifen.csc", desde.getCsc());
        p.setProperty("sifen.validacion_previa", "false");
        SifenConfig cfg = SifenConfig.load(p);
        cfg.setEnvironment(SifenConfig.Environment.valueOf("DEV"));
        cfg.setUseClientCertificate(true);
        cfg.setClientCertificateType(desde.getClientCertificateType());
        cfg.setClientCertificate(desde.getClientCertificate());
        cfg.setClientCertificatePassword(desde.getClientCertificatePassword());
        cfg.setCscId(desde.getCscId());
        cfg.setCsc(desde.getCsc());
        cfg.setHabilitarNotaTecnica13(true);
        cfg.setPreValidationEnabled(false);
        Assertions.assertEquals(desde.getBaseUrl(), cfg.getBaseUrl());
        return cfg;
    }

    private static void dataCtrl(SifenSimulator sim, SifenConfig cfg, List<String> foto) throws Exception {
        // consulta de RUC
        sim.on(SimulatedService.QUERY_RUC, Scenario.rucFound());
        RespuestaConsultaRUC ruc = Sifen.consultaRUC("80123456");
        foto.add("lectura.consultaRUC.dCodRes = " + ruc.getdCodRes());
        foto.add("lectura.consultaRUC.dMsgRes = " + ruc.getdMsgRes());
        foto.add("lectura.consultaRUC.xContRUC.dRazCons = " + (ruc.getxContRUC() == null ? null : ruc.getxContRUC().getdRazCons()));
        foto.add("lectura.consultaRUC.respuestaBruta = " + (ruc.getRespuestaBruta() != null));
        // consulta de DE
        sim.on(SimulatedService.QUERY_DE, Scenario.deFound());
        RespuestaConsultaDE cde = Sifen.consultaDE(CasosDePrueba.CDC_FACTURA_SIMPLE);
        foto.add("lectura.consultaDE.dCodRes = " + cde.getdCodRes());
        foto.add("lectura.consultaDE.dMsgRes = " + cde.getdMsgRes());
        foto.add("lectura.consultaDE.xContenDE = " + (cde.getxContenDE() != null));
        foto.add("lectura.consultaDE.respuestaBruta = " + (cde.getRespuestaBruta() != null));
        // consulta de lote
        sim.on(SimulatedService.QUERY_BATCH, Scenario.batchCompleted());
        RespuestaConsultaLoteDE clo = Sifen.consultaLoteDE(Scenario.BATCH_NUMBER);
        foto.add("lectura.consultaLoteDE.dCodResLot = " + clo.getdCodResLot());
        foto.add("lectura.consultaLoteDE.dMsgResLot = " + clo.getdMsgResLot());
        List<TgResProcLote> lotes = clo.getgResProcLoteList();
        foto.add("lectura.consultaLoteDE.gResProcLote = " + (lotes == null ? null : lotes.size()));
        for (int i = 0; lotes != null && i < lotes.size(); i++) {
            TgResProcLote l = lotes.get(i);
            foto.add("lectura.consultaLoteDE.gResProcLote[" + i + "] = " + l.getId() + " " + l.getdEstRes() + " " + procesos(l.getgResProc()));
        }
        // recepción de un DE leído del XML (DataCtrl: new DocumentoElectronico(xml), getgTotSub, setgTotSub)
        sim.on(SimulatedService.RECEIVE_DE, Scenario.approved());
        CasosDePrueba.Caso de05 = CasosDePrueba.documentos().get(4);
        Assertions.assertEquals("DE-05", de05.getId());
        DocumentoElectronico leido = new DocumentoElectronico(FixturesSifen.entrada(de05));
        foto.add("de.leido.gTotSub.dTotOpe = " + leido.getgTotSub().getdTotOpe());
        foto.add("de.leido.gTotSub.dTotalGs = " + leido.getgTotSub().getdTotalGs());
        RespuestaRecepcionDE rde = Sifen.recepcionDE(leido);
        RecordedRequest pedido = sim.requests(SimulatedService.RECEIVE_DE).get(0);
        TxProtDe prot = rde.getxProtDE();
        foto.add("lectura.recepcionDE.dCodRes = " + rde.getdCodRes());
        foto.add("lectura.recepcionDE.dMsgRes = " + rde.getdMsgRes());
        foto.add("lectura.recepcionDE.xProtDE.dEstRes = " + prot.getdEstRes());
        foto.add("lectura.recepcionDE.xProtDE.gResProc = " + procesos(prot.getgResProc()));
        foto.add("lectura.recepcionDE.xProtDE.Id = pedido " + pedido.getCdc().equals(prot.getId()));
        foto.add("lectura.recepcionDE.xProtDE.dDigVal = pedido " + pedido.text("DigestValue").trim().equals(prot.getdDigVal()));
        foto.add("lectura.recepcionDE.respuestaBruta = " + (rde.getRespuestaBruta() != null));
        String rDEEnviado = rDE(pedido.getBody());
        foto.add("enviado.recepcionDE.rDE.sha256 = " + sha256(rDEEnviado));
        // el rDE que recibe SIFEN es el del golden (firma incluida): la fachada heredada firma lo mismo que generarXml
        Assertions.assertEquals(rDE(FixturesSifen.recurso("golden/DE-05.xml")), rDEEnviado, "el rDE enviado por Sifen.recepcionDE no es el del golden DE-05");
        // setgTotSub(new TgTotSub(Boolean)) después de leer (DE-03, camino del consumidor que conserva el flag)
        DocumentoElectronico sinRedondeo = new DocumentoElectronico(FixturesSifen.entrada(de05));
        sinRedondeo.setgTotSub(new TgTotSub(false));
        String xml = sinRedondeo.generarXml(GenerationCtx.getDefaultFromConfig(cfg), cfg);
        foto.add("de.leido.setgTotSub(false).dTotGralOpe = " + sinRedondeo.getgTotSub().getdTotGralOpe());
        foto.add("de.leido.setgTotSub(false).sha256 = " + sha256(XmlCanonico.canonicoTexto(xml)));
        // lote (DataCtrl ×2, Scheduler ×2)
        sim.on(SimulatedService.RECEIVE_BATCH, Scenario.batchReceived());
        List<DocumentoElectronico> lista = new ArrayList<>();
        lista.add(new DocumentoElectronico(FixturesSifen.entrada(de05)));
        RespuestaRecepcionLoteDE rlo = Sifen.recepcionLoteDE(lista);
        foto.add("lectura.recepcionLoteDE.dCodRes = " + rlo.getdCodRes());
        foto.add("lectura.recepcionLoteDE.dMsgRes = " + rlo.getdMsgRes());
        foto.add("lectura.recepcionLoteDE.dProtConsLote = " + rlo.getdProtConsLote());
        foto.add("lectura.recepcionLoteDE.respuestaBruta = " + (rlo.getRespuestaBruta() != null));
    }

    // ------------------------------------------------------------------ CreateDE

    /** {@code CreateDE}: el DE por objeto, {@code generarXml(GenerationCtx, SifenConfig)}, CDC, QR y totales. */
    private static void createDE(SifenConfig cfg, List<String> foto) throws Exception {
        for (int i : new int[] {0, 4, 8, 19, 20, 22}) {
            CasosDePrueba.Caso caso = CasosDePrueba.documentos().get(i);
            if (!caso.tieneConstructor()) {
                continue;
            }
            DocumentoElectronico de = caso.construir();
            String xml = de.generarXml(GenerationCtx.getDefaultFromConfig(cfg), cfg);
            String id = caso.getId();
            foto.add("createDE." + id + ".obtenerCDC = " + de.obtenerCDC());
            foto.add("createDE." + id + ".enlaceQR.sha256 = " + sha256(de.getEnlaceQR()));
            foto.add("createDE." + id + ".gTotSub.dTotGralOpe = " + (de.getgTotSub() == null ? null : de.getgTotSub().getdTotGralOpe()));
            foto.add("createDE." + id + ".xml.sha256 = " + sha256(XmlCanonico.canonicoTexto(xml)));
        }
        TgTotSub t = new TgTotSub(Boolean.TRUE);
        foto.add("createDE.new TgTotSub(true).dTotGralOpe = " + t.getdTotGralOpe());
    }

    // ------------------------------------------------------------------ EventoCtrl

    /** {@code EventoCtrl}: los cuatro eventos armados por setters y {@code Sifen.recepcionEvento(EventosDE)}. */
    private static void eventoCtrl(SifenSimulator sim, List<String> foto) throws Exception {
        sim.on(SimulatedService.EVENT, Scenario.eventRegistered());
        String[] nombres = {"can", "inu", "disconf", "nom"};
        for (int i = 0; i < nombres.length; i++) {
            TgGroupTiEvt g = new TgGroupTiEvt();
            switch (nombres[i]) {
                case "can" -> {
                    TrGeVeCan can = new TrGeVeCan();
                    can.setId(CasosDePrueba.CDC_FACTURA_SIMPLE);
                    can.setmOtEve("Cancelacion de prueba del documento");
                    g.setrGeVeCan(can);
                }
                case "inu" -> {
                    TrGeVeInu inu = new TrGeVeInu();
                    inu.setdNumTim(CasosDePrueba.TIMBRADO);
                    inu.setdEst("001");
                    inu.setdPunExp("001");
                    inu.setdNumIn("0000050");
                    inu.setdNumFin("0000055");
                    inu.setiTiDE(TTiDE.FACTURA_ELECTRONICA);
                    inu.setmOtEve("Inutilizacion de prueba de numeracion");
                    g.setrGeVeInu(inu);
                }
                case "disconf" -> {
                    TrGeVeDisconf d = new TrGeVeDisconf();
                    d.setId(CasosDePrueba.CDC_FACTURA_SIMPLE);
                    d.setmOtEve("Disconformidad de prueba del receptor");
                    g.setrGeVeDisconf(d);
                }
                default -> g.setrGeVeNom(nominacion());
            }
            TrGesEve ges = new TrGesEve();
            ges.setId(String.valueOf(i + 1));
            ges.setdFecFirma(CasosDePrueba.FECHA_FIRMA);
            ges.setgGroupTiEvt(g);
            List<TrGesEve> l = new ArrayList<>();
            l.add(ges);
            EventosDE ev = new EventosDE();
            ev.setrGesEveList(l);
            RespuestaRecepcionEvento r = Sifen.recepcionEvento(ev);
            List<RecordedRequest> pedidos = sim.requests(SimulatedService.EVENT);
            RecordedRequest pedido = pedidos.get(pedidos.size() - 1);
            foto.add("enviado.recepcionEvento." + nombres[i] + ".gGroupGesEve.sha256 = " + sha256(elemento(pedido.getBody(), "gGroupGesEve")));
            List<TgResProcEVe> res = r.getgResProcEVe();
            foto.add("lectura.recepcionEvento." + nombres[i] + ".gResProcEVe = " + (res == null ? null : res.size()));
            for (int k = 0; res != null && k < res.size(); k++) {
                foto.add("lectura.recepcionEvento." + nombres[i] + ".gResProcEVe[" + k + "] = " + res.get(k).getdEstRes() + " "
                        + procesos(res.get(k).getgResProc()));
            }
            foto.add("lectura.recepcionEvento." + nombres[i] + ".requestSent = " + (r.getRequestSent() != null));
            foto.add("lectura.recepcionEvento." + nombres[i] + ".respuestaBruta = " + (r.getRespuestaBruta() != null));
        }
    }

    /** {@code TrGeVeNom} con los 26 setters que usa {@code EventoCtrl} (no usa {@code setiTipRec}). */
    private static TrGeVeNom nominacion() {
        TrGeVeNom n = new TrGeVeNom();
        n.setId(CasosDePrueba.CDC_FACTURA_SIMPLE);
        n.setmOtEve("Nominacion de prueba del receptor");
        n.setiNatRec((short) 2);
        n.setiTiOpe((short) 2);
        n.setcPaisRec("PRY");
        n.setdDesPaisRe("Paraguay");
        n.setiTiContRec((short) 1);
        n.setdRucRec(null);
        n.setdDVRec((short) 0);
        n.setiTipIDRec((short) 1);
        n.setdDTipIDRec("Cédula paraguaya");
        n.setdNumIDRec("1234567");
        n.setdNomRec("PERSONA FICTICIA");
        n.setdNomFanRec(null);
        n.setdDirRec("CALLE FICTICIA");
        n.setdNumCasRec(123);
        n.setcDepRec((short) 1);
        n.setdDesDepRec("CAPITAL");
        n.setcDisRec((short) 1);
        n.setdDesDisRec("ASUNCION (DISTRITO)");
        n.setcCiuRec((short) 1);
        n.setdDesCiuRec("ASUNCION (DISTRITO)");
        n.setdTelRec("0210000000");
        n.setdCelRec(null);
        n.setdEmailRec("receptor@example.com");
        n.setdCodCliente("CLI-0001");
        return n;
    }

    // ------------------------------------------------------------------ tipos y firma

    /** Enums con {@code getByVal}, {@code getByName}, {@code getDescripcion}, {@code getVal} y {@code ordinal}. */
    private static void tipos(List<String> foto) {
        foto.add("tipos.TcUniMed.UNI = " + TcUniMed.UNI.getVal() + " " + TcUniMed.UNI.getDescripcion() + " " + TcUniMed.values().length);
        foto.add("tipos.TiAfecIVA = " + TiAfecIVA.GRAVADO.ordinal() + " " + TiAfecIVA.EXENTO.ordinal() + " " + TiAfecIVA.getByVal((short) 3));
        foto.add("tipos.TTiDE.getByVal(1) = " + TTiDE.getByVal((short) 1) + " " + TTiDE.getByVal((short) 1).getDescripcion());
        foto.add("tipos.TiTipDoc.getByVal(1) = " + TiTipDoc.getByVal((short) 1) + " " + TiTipDoc.getByVal((short) 1).getDescripcion());
        foto.add("tipos.TTipTra.getByVal(2) = " + TTipTra.getByVal((short) 2) + " " + TTipTra.PRESTACION_SERVICIOS.getDescripcion());
        foto.add("tipos.CMondT = " + CMondT.valueOf("PYG") + " " + CMondT.getByName("USD") + " " + CMondT.getByName("USD").getDescripcion());
        foto.add("tipos.TiTiOpe = " + TiTiOpe.B2C + " " + TiTiOpe.getByVal((short) 3) + " " + TiTiOpe.B2C.equals(TiTiOpe.getByVal((short) 2)));
        foto.add("tipos.TDepartamento.getByVal(1) = " + TDepartamento.getByVal((short) 1));
        foto.add("tipos.PaisType.getByName(PRY) = " + PaisType.getByName("PRY") + " " + PaisType.getByName("PRY").getNombre());
        foto.add("tipos.TiTIpoDoc.getByVal(1) = " + TiTIpoDoc.getByVal((short) 1));
        // getByDescription busca por el código, no por la descripción (heredado del fork; así lee cCondNeg TgTransp): I7-21
        foto.add("tipos.TcCondNeg.getByDescription(FOB) = " + TcCondNeg.getByDescription("FOB"));
        foto.add("tipos.TcCondNeg.getByDescription(descripcion de FOB) = " + TcCondNeg.getByDescription(TcCondNeg.FOB.getDescripcion()));
    }

    /** {@code Sifen.validarFirmaDEDesdeXml} sobre el golden DE-05 (firmado con el certificado autofirmado). */
    private static void firma(SifenConfig cfg, List<String> foto) throws Exception {
        ValidezFirmaDigital v = Sifen.validarFirmaDEDesdeXml(rDE(FixturesSifen.recurso("golden/DE-05.xml")));
        foto.add("firma.DE-05.valido = " + v.isValido() + " " + v.getCode() + " " + v.getMotivoInvalidez());
        foto.add("firma.DE-05.sujetos = " + (v.getSujetosCertificado() == null ? null : v.getSujetosCertificado().size()));
        try {
            ValidezFirmaDigital mal = Sifen.validarFirmaDEDesdeXml("<rDE/>");
            foto.add("firma.vacio.valido = " + mal.isValido() + " " + mal.getCode());
        } catch (RuntimeException e) {
            foto.add("firma.vacio.lanza = " + e.getClass().getName());
        }
        try {
            Sifen.consultaRUC(null, cfg);
            foto.add("error.consultaRUC(null) = sin error");
        } catch (SifenException e) {
            foto.add("error.consultaRUC(null) = " + e.getClass().getSimpleName() + " " + e.getCode());
        }
    }

    // ------------------------------------------------------------------ apoyo

    /**
     * Deja la configuración estática de la fachada como estaba. {@code Sifen.sifenConfig} arranca en {@code null} y
     * {@code setSifenConfig(null)} lanza: el {@code null} se repone por reflexión, para no dejar la fachada apuntando a
     * un simulador cerrado (el resultado de otras pruebas dependería del orden).
     */
    private static void restaurar(SifenConfig antes) throws Exception {
        if (antes != null) {
            Sifen.setSifenConfig(antes);
            return;
        }
        java.lang.reflect.Field f = Sifen.class.getDeclaredField("sifenConfig");
        f.setAccessible(true);
        f.set(null, null);
        Assertions.assertNull(Sifen.getSifenConfig());
    }

    private static String procesos(List<TgResProc> l) {
        if (l == null) {
            return "null";
        }
        List<String> out = new ArrayList<>();
        for (TgResProc p : l) {
            out.add(p.getdCodRes() + ":" + p.getdMsgRes());
        }
        return out.toString();
    }

    /** El {@code rDE} del documento, en C14N exclusiva. */
    static String rDE(String xml) throws Exception {
        return elemento(xml, "rDE");
    }

    private static String elemento(String xml, String nombre) throws Exception {
        Document doc = XmlCanonico.parsear(xml);
        Node n = doc.getElementsByTagNameNS("*", nombre).item(0);
        Assertions.assertNotNull(n, "sin " + nombre);
        Document d = XmlCanonico.parsear("<x/>");
        d.replaceChild(d.importNode(n, true), d.getDocumentElement());
        javax.xml.transform.Transformer t = javax.xml.transform.TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(javax.xml.transform.OutputKeys.OMIT_XML_DECLARATION, "yes");
        java.io.StringWriter w = new java.io.StringWriter();
        t.transform(new javax.xml.transform.dom.DOMSource(d), new javax.xml.transform.stream.StreamResult(w));
        return XmlCanonico.canonicoTexto(w.toString());
    }

    static String sha256(String s) throws Exception {
        if (s == null) {
            return "null";
        }
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    }

    private static void comparar(List<String> foto) throws Exception {
        if (GENERAR != null) {
            Path destino = Paths.get(GENERAR);
            if (destino.getParent() != null) {
                Files.createDirectories(destino.getParent());
            }
            List<String> l = new ArrayList<>();
            l.add("# Superficie heredada de §0.3 contra el simulador (plan JBSSIF, Fase 7, §7.2.1; CA7-02, G6). Generado por LegacySurfaceCompatTest.");
            l.add("# «lectura.*»: lo que se lee de las respuestas; solo §7.2.8 puede cambiarlo, con la diferencia justificada.");
            l.addAll(foto);
            Files.write(destino, l, StandardCharsets.UTF_8);
            return;
        }
        List<String> fijada = new ArrayList<>();
        try (InputStream in = LegacySurfaceCompatTest.class.getClassLoader().getResourceAsStream(FOTO)) {
            Assertions.assertNotNull(in, "falta la foto " + FOTO);
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (!l.isBlank() && !l.startsWith("#")) {
                    fijada.add(l.stripTrailing());
                }
            }
        }
        List<String> difieren = new ArrayList<>();
        for (int i = 0; i < Math.max(fijada.size(), foto.size()); i++) {
            String f = i < fijada.size() ? fijada.get(i) : "(nada)";
            String a = i < foto.size() ? foto.get(i) : "(nada)";
            if (!f.equals(a)) {
                difieren.add("  foto  : " + f + "\n  actual: " + a);
            }
        }
        Assertions.assertTrue(difieren.isEmpty(), "la superficie heredada responde distinto (CA7-02):\n" + String.join("\n", difieren));
    }
}
