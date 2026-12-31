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
package org.javabeanstack.sifen.core.validation;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import javax.xml.parsers.DocumentBuilderFactory;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCarg;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamGen;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.event.TgGroupTiEvt;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeCan;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeConf;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeDescon;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeDisconf;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNom;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNotRec;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeTr;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiCarCarga;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.request.MensajesSifen;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Generador de la fuente (c) del diferencial de escritura del lote (d) de §7.2.3 (plan JBSSIF, Fase 7; I7-22; M7-26,
 * M7-30, M7-31; ADR, «Prueba diferencial de §7.2.3 y §7.2.4», «Lotes (c) y (d): dos instancias» y «Lote (d)»). Está
 * fuera de la prueba desde el principio para que, cuando el lote delegue y la prueba salga de la suite, la foto
 * {@code lote_d_generados.tsv} lo use sin volver a extraerlo.
 *
 * <p>El documento {@code i} usa la semilla {@code SEMILLA + i}. Los pares son <b>DE</b> y los impares <b>eventos</b>;
 * dentro de cada tipo se alternan el modo «libre» y el «completo» ({@code (i / 2) % 2}).</p>
 *
 * <ul>
 * <li><b>DE</b>: una base corregida de {@link SoporteValidacion#fuentes()} con {@code gTotSub}, {@code gCamGen} (con
 * {@code gCamCarg}) y {@code gCamDEAsoc} nuevos o de la base. En los dos modos, a veces moneda extranjera con
 * {@code dCondTiCam} 1 (y {@code dTiCam} nulo), 2 o nulo, para que la foto vea {@code dTotalGs} (M7-30); a veces una
 * retención entre los pagos y, a veces, todos los precios en 0 con descuento global (E7-02). En el modo libre cambia
 * además {@code iTiDE}, {@code iTImp}, la moneda y {@code iTipTra}, también a nulo, o deja {@code gOpeCom} nulo.</li>
 * <li><b>Eventos</b>: un evento de {@link SoporteValidacion#fuentesEvento()} con un {@code gGroupTiEvt} nuevo: uno de
 * los ocho tipos que se escriben, a veces dos (gana el primero de la cadena de {@code else if}) o ninguno, y a veces uno
 * de los siete automáticos cargado por la lectura (no tienen setter). {@code Id} y {@code dFecFirma} pueden quedar
 * nulos. El XML de la foto es el del camino de {@code ReqRecEventoDe}, con la firma (M7-31).</li>
 * </ul>
 *
 * <p>Llamar dos veces a {@link #generar} con el mismo {@code i} da dos instancias iguales: es lo que usa el
 * diferencial, que corre cada lado sobre la suya. Una vez que haya una foto hecha con este generador, no se cambia: un
 * caso más en {@link Generador#valor} o una entrada más en {@link #SETTERS} mueve la secuencia de números al azar.</p>
 */
final class GeneradosLoteD {

    private GeneradosLoteD() {
    }

    /** Semilla de la fuente (c) del lote (d); el documento {@code i} usa {@code SEMILLA + i}. */
    static final long SEMILLA = 2026112604L;
    /** Documentos de la foto: 1000 DE y 1000 eventos. */
    static final int MINIMO_GENERADOS = 2000;
    static final int MAXIMO_GENERADOS = 20000;
    /** Factor de las probabilidades de nulo y de dato que falta en el modo completo; el libre usa 1. */
    static final double FACTOR_COMPLETO = 0.1;

    /**
     * Los setters públicos de dato de las 14 clases del lote (d), como los enumera el encargo (README de {@code fase7},
     * §7.2.3, lote (d)) y confirmados contra el modelo. {@code TgGroupTiEvt} tiene setter solo para los ocho eventos que
     * escribe: los siete automáticos se cargan por la lectura.
     */
    static final Map<Class<?>, List<String>> SETTERS = new LinkedHashMap<>();

    static {
        SETTERS.put(TgTotSub.class, List.of("setRedondeo", "setdComi"));
        SETTERS.put(TgCamGen.class, List.of("setdOrdCompra", "setdOrdVta", "setdAsiento", "setgCamCarg"));
        SETTERS.put(TgCamCarg.class, List.of("setcUniMedTotVol", "setdTotVolMerc", "setcUniMedTotPes", "setdTotPesMerc",
                "setiCarCarga", "setdDesCarCarga"));
        SETTERS.put(TgCamDEAsoc.class, List.of("setiTipDocAso", "setdCdCDERef", "setdNTimDI", "setdEstDocAso",
                "setdPExpDocAso", "setdNumDocAso", "setiTipoDocAso", "setdFecEmiDI", "setdNumComRet", "setdNumResCF",
                "setiTipCons", "setdNumCons", "setdNumControl", "setdRucFus"));
        SETTERS.put(TrGesEve.class, List.of("setId", "setdFecFirma", "setgGroupTiEvt"));
        SETTERS.put(TgGroupTiEvt.class, List.of("setrGeVeCan", "setrGeVeNom", "setrGeVeInu", "setrGeVeNotRec",
                "setrGeVeConf", "setrGeVeDisconf", "setrGeVeDescon", "setrGeVeTr"));
        SETTERS.put(TrGeVeCan.class, List.of("setId", "setmOtEve"));
        SETTERS.put(TrGeVeInu.class, List.of("setdNumTim", "setdEst", "setdPunExp", "setdNumIn", "setdNumFin", "setiTiDE",
                "setmOtEve"));
        SETTERS.put(TrGeVeNotRec.class, List.of("setId", "setdFecEmi", "setdFecRecep", "setiTipRec", "setdNomRec",
                "setdRucRec", "setdDVRec", "setdTipIDRec", "setdNumID", "setdTotalGs"));
        SETTERS.put(TrGeVeConf.class, List.of("setId", "setiTipConf", "setdFecRecep"));
        SETTERS.put(TrGeVeDisconf.class, List.of("setId", "setmOtEve"));
        SETTERS.put(TrGeVeDescon.class, List.of("setId", "setdFecEmi", "setdFecRecep", "setiTipRec", "setdNomRec",
                "setdRucRec", "setdDVRec", "setdTipIDRec", "setdNumID", "setmOtEve"));
        SETTERS.put(TrGeVeTr.class, List.of("setId", "setdMotEv", "setcDepEnt", "setcDisEnt", "setdDesDisEnt", "setcCiuEnt",
                "setdDesCiuEnt", "setdDirEnt", "setdNumCas", "setdCompDir1", "setdNomChof", "setdNumIDChof", "setiNatTrans",
                "setdRucTrans", "setdDVTrans", "setdNomTrans", "setiTipIDTrans", "setdNumIDTrans", "setiTipTrans",
                "setiModTrans", "setdTiVehTras", "setdMarVeh", "setdTipIdenVeh", "setdNroIDVeh", "setdNroMatVeh"));
        SETTERS.put(TrGeVeNom.class, List.of("setId", "setmOtEve", "setiTipRec", "setiNatRec", "setiTiOpe", "setcPaisRec",
                "setiTiContRec", "setdRucRec", "setdDVRec", "setiTipIDRec", "setdNumIDRec", "setdNomRec", "setdNomFanRec",
                "setdDirRec", "setdNumCasRec", "setcCiuRec", "setdTelRec", "setdCelRec", "setdEmailRec", "setdCodCliente",
                "setcDepRec", "setdDesDepRec", "setcDisRec", "setdDesDisRec", "setdDesCiuRec", "setdDTipIDRec",
                "setdDesPaisRe"));
    }

    /** Los ocho eventos que escribe {@code gGroupTiEvt}, en el orden de su cadena de {@code else if}. */
    static final Map<String, Class<?>> EVENTOS = new LinkedHashMap<>();

    static {
        EVENTOS.put("Can", TrGeVeCan.class);
        EVENTOS.put("Inu", TrGeVeInu.class);
        EVENTOS.put("NotRec", TrGeVeNotRec.class);
        EVENTOS.put("Conf", TrGeVeConf.class);
        EVENTOS.put("Disconf", TrGeVeDisconf.class);
        EVENTOS.put("Descon", TrGeVeDescon.class);
        EVENTOS.put("Tr", TrGeVeTr.class);
        EVENTOS.put("Nom", TrGeVeNom.class);
    }

    /** Elementos de los siete eventos automáticos, los que solo carga la lectura de {@code gGroupTiEvt}. */
    static final List<String> AUTOMATICOS = List.of("rGeVeRetAce", "rGeVeRetAnu", "rGeVeCCFF", "rGeDevCCFFCue",
            "rGeDevCCFFDev", "rGeVeAnt", "rGeVeRem");

    /** Marca de «no llamar al setter»: el campo queda en su valor por omisión (o en el de la base). */
    private static final Object SALTEAR = new Object();

    /** Setters públicos de un grupo, como los ve quien lo arma: los declarados, sin la escritura ni la lectura. */
    static List<Method> setters(Class<?> c) {
        List<Method> l = new ArrayList<>();
        for (Method m : c.getDeclaredMethods()) {
            if (Modifier.isPublic(m.getModifiers()) && !Modifier.isStatic(m.getModifiers()) && !m.isSynthetic()
                    && !m.isBridge() && m.getName().startsWith("set") && m.getParameterCount() == 1
                    && !m.getName().equals("setupSOAPElements") && !m.getName().equals("setValueFromChildNode")) {
                l.add(m);
            }
        }
        l.sort(Comparator.comparing(Method::getName));
        return l;
    }

    /** Un documento generado: número, semilla, tipo ({@code de} o {@code evento}), modo, base, el objeto y sus marcas. */
    record Generado(int indice, long semilla, String tipo, String modo, String base, DocumentoElectronico de,
            TrGesEve evento, Set<String> marcas) {
        boolean esEvento() {
            return evento != null || "evento".equals(tipo);
        }
    }

    /** Arma grupos al azar con sus setters públicos y anota qué setter recibió un valor no nulo. */
    static final class Generador {
        final Random r;
        final Map<String, Integer> cubiertos;
        /** Factor de las probabilidades de nulo y de dato que falta. */
        final double f;
        /** Lo que se decidió al generar y no se ve en el objeto (constructor, grupo de la base, carga por lectura). */
        final Set<String> marcas = new LinkedHashSet<>();

        Generador(Random r, Map<String, Integer> cubiertos, double f) {
            this.r = r;
            this.cubiertos = cubiertos;
            this.f = f;
        }

        boolean p(double prob) {
            return r.nextDouble() < prob;
        }

        /** Probabilidad de un dato que falta: en el modo completo, reducida a {@link #f}. */
        boolean q(double prob) {
            return r.nextDouble() < prob * f;
        }

        Object grupo(Class<?> c) throws Exception {
            Object o = c.getConstructor().newInstance();
            aplicar(o, c);
            return o;
        }

        /** Llama a los setters de {@code c} sobre {@code o} (uno nuevo o el de la base) con valores al azar. */
        void aplicar(Object o, Class<?> c) throws Exception {
            for (Method m : setters(c)) {
                Object v = valor(c.getSimpleName() + "." + m.getName(), m);
                if (v == SALTEAR) {
                    continue;
                }
                m.invoke(o, v);
                if (v != null) {
                    cubiertos.merge(c.getSimpleName() + "." + m.getName(), 1, Integer::sum);
                }
            }
        }

        <E extends Enum<E>> E alguno(Class<E> e) {
            E[] v = e.getEnumConstants();
            return v[r.nextInt(v.length)];
        }

        String cadena() {
            double x = r.nextDouble();
            if (x < 0.08 * f) {
                return "";
            }
            if (x < 0.18) {
                return "a&b<c>\"d'ñá€ " + r.nextInt(100);   // caracteres que el serializador escapa
            }
            String abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
            StringBuilder b = new StringBuilder();
            int n = 1 + r.nextInt(12);
            for (int i = 0; i < n; i++) {
                b.append(abc.charAt(r.nextInt(abc.length())));
            }
            return b.toString();
        }

        String digitos(int n) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < n; i++) {
                b.append((char) ('0' + r.nextInt(10)));
            }
            return b.toString();
        }

        /** Importe con 0 a 4 decimales; a veces 0. */
        BigDecimal importe() {
            if (p(0.04)) {
                return p(0.5) ? BigDecimal.ZERO : new BigDecimal("0.00");
            }
            return new BigDecimal(BigInteger.valueOf(r.nextInt(10_000_000)), r.nextInt(5));
        }

        LocalDate fecha() {
            return LocalDate.of(2015 + r.nextInt(15), 1 + r.nextInt(12), 1 + r.nextInt(28));
        }

        /** Fecha y hora; a veces con nanosegundos, que el formato de los dos lados descarta. */
        LocalDateTime fechaHora() {
            LocalDateTime t = LocalDateTime.of(2018 + r.nextInt(10), 1 + r.nextInt(12), 1 + r.nextInt(28), r.nextInt(24),
                    r.nextInt(60), r.nextInt(60));
            return p(0.1) ? t.withNano(1 + r.nextInt(999_999_999)) : t;
        }

        /** El {@code gGroupTiEvt} de un evento: ninguno, uno o dos de los ocho tipos, y a veces un automático. */
        TgGroupTiEvt grupoTiEvt(boolean libre) throws Exception {
            TgGroupTiEvt gt = new TgGroupTiEvt();
            double x = r.nextDouble();
            int n = x < (libre ? 0.06 : 0.02) ? 0 : x < (libre ? 0.22 : 0.07) ? 2 : 1;
            List<String> nombres = new ArrayList<>(EVENTOS.keySet());
            for (int k = 0; k < n; k++) {
                String e = nombres.remove(r.nextInt(nombres.size()));
                Class<?> c = EVENTOS.get(e);
                Method m = TgGroupTiEvt.class.getMethod("setrGeVe" + e, c);
                m.invoke(gt, grupo(c));
                cubiertos.merge("TgGroupTiEvt." + m.getName(), 1, Integer::sum);
            }
            if (p(libre ? 0.12 : 0.03)) {
                String nombre = AUTOMATICOS.get(r.nextInt(AUTOMATICOS.size()));
                Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
                Element el = d.createElementNS(Constants.SIFEN_NS_URI, nombre);
                Element id = d.createElementNS(Constants.SIFEN_NS_URI, "Id");
                id.setTextContent(digitos(44));
                el.appendChild(id);
                gt.setValueFromChildNode(el);
                marcas.add("automático cargado por la lectura: " + nombre);
            }
            return gt;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        Object valor(String clave, Method m) throws Exception {
            Class<?> t = m.getParameterTypes()[0];
            double x;
            switch (clave) {
                // gTotSub
                case "TgTotSub.setRedondeo":
                    x = r.nextDouble();
                    if (x >= 0.8) {
                        marcas.add("setRedondeo(null)");   // el setter lo normaliza: el objeto no lo muestra
                        return null;
                    }
                    return x < 0.4 ? SALTEAR : x < 0.6 ? Boolean.TRUE : Boolean.FALSE;
                case "TgTotSub.setdComi":
                    x = r.nextDouble();
                    if (x >= 0.35 && x < 0.5) {
                        marcas.add("setdComi(null)");
                        return null;
                    }
                    return x < 0.35 ? SALTEAR : x < 0.6 ? BigDecimal.ZERO : importe();
                // gCamGen y gCamCarg
                case "TgCamGen.setdOrdCompra":
                case "TgCamGen.setdOrdVta":
                case "TgCamGen.setdAsiento":
                    return p(0.4) ? SALTEAR : cadena();
                case "TgCamGen.setgCamCarg":
                    return p(0.4) ? SALTEAR : grupo(t);
                case "TgCamCarg.setcUniMedTotVol":
                case "TgCamCarg.setcUniMedTotPes":
                    return p(0.25) ? SALTEAR : TcUniMed.values()[r.nextInt(GeneradosLoteC.UNIDADES_DE_LA_FOTO)];
                case "TgCamCarg.setdTotVolMerc":
                case "TgCamCarg.setdTotPesMerc":
                    return p(0.25) ? SALTEAR : BigInteger.valueOf(r.nextInt(1_000_000));
                case "TgCamCarg.setiCarCarga":
                    return q(0.2) ? SALTEAR : p(0.35) ? TiCarCarga.OTRO : alguno((Class) t);
                case "TgCamCarg.setdDesCarCarga":
                    return p(0.4) ? SALTEAR : cadena();
                // gCamDEAsoc
                case "TgCamDEAsoc.setiTipDocAso":
                    return q(0.04) ? SALTEAR : alguno((Class) t);
                case "TgCamDEAsoc.setiTipCons":
                    return q(0.05) ? SALTEAR : alguno((Class) t);
                case "TgCamDEAsoc.setdRucFus":
                    x = r.nextDouble();
                    return x < 0.3 ? SALTEAR : x < 0.4 ? "" : x < 0.5 ? "   " : digitos(8);
                // rGesEve: en los dos modos, Id y dFecFirma a veces cambian y a veces quedan nulos
                case "TrGesEve.setId":
                    x = r.nextDouble();
                    return x < 0.06 * f ? null : x < 0.3 ? digitos(1 + r.nextInt(10)) : SALTEAR;
                case "TrGesEve.setdFecFirma":
                    x = r.nextDouble();
                    return x < 0.06 * f ? null : x < 0.3 ? fechaHora() : SALTEAR;
                case "TrGesEve.setgGroupTiEvt":
                    return q(0.04) ? null : grupoTiEvt(f == 1);
                // eventos
                case "TrGeVeConf.setiTipConf":
                    return q(0.05) ? SALTEAR : alguno((Class) t);
                case "TrGeVeConf.setdFecRecep":
                    return p(0.25) ? SALTEAR : fechaHora();
                case "TrGeVeNotRec.setiTipRec":
                case "TrGeVeDescon.setiTipRec":
                    return q(0.05) ? SALTEAR : alguno((Class) t);
                case "TrGeVeTr.setdMotEv":
                    return q(0.03) ? SALTEAR : alguno((Class) t);
                case "TrGeVeTr.setcDisEnt":
                case "TrGeVeTr.setcCiuEnt":
                    return p(0.35) ? (short) 0 : (short) (1 + r.nextInt(9999));
                case "TrGeVeNom.setiNatRec":
                    x = r.nextDouble();
                    return x < 0.45 ? (short) 1 : x < 0.9 ? (short) 2 : (short) (3 + r.nextInt(5));
                case "TrGeVeNom.setdDirRec":
                    x = r.nextDouble();
                    return x < 0.2 ? "" : x < 0.4 ? SALTEAR : cadena();
                case "TrGeVeNom.setdNomFanRec":
                    x = r.nextDouble();
                    return x < 0.2 ? "" : x < 0.5 ? SALTEAR : cadena();
                case "TrGeVeNom.setcDisRec":
                    x = r.nextDouble();
                    return x < 0.25 ? SALTEAR : x < 0.5 ? (short) 0 : (short) (1 + r.nextInt(999));
                case "TrGeVeNom.setcDepRec":
                    return p(0.3) ? SALTEAR : (short) (1 + r.nextInt(17));
                case "TrGeVeNom.setdTelRec":
                case "TrGeVeNom.setdCelRec":
                case "TrGeVeNom.setdEmailRec":
                case "TrGeVeNom.setdCodCliente":
                case "TrGeVeNom.setdDTipIDRec":
                    return p(0.3) ? SALTEAR : cadena();
                default:
                    break;
            }
            if (t == String.class) {
                return q(0.12) ? SALTEAR : cadena();
            }
            if (t.isEnum()) {
                return q(0.06) ? SALTEAR : alguno((Class) t);
            }
            if (t == short.class) {
                return p(0.3) ? (short) 0 : (short) (1 + r.nextInt(9999));
            }
            if (t == Short.class) {
                return p(0.3) ? SALTEAR : (short) (1 + r.nextInt(999));
            }
            if (t == int.class) {
                return p(0.3) ? 0 : 1 + r.nextInt(100_000_000);
            }
            if (t == BigDecimal.class) {
                return q(0.1) ? SALTEAR : importe();
            }
            if (t == BigInteger.class) {
                return q(0.1) ? SALTEAR : BigInteger.valueOf(r.nextInt(10_000_000));
            }
            if (t == LocalDate.class) {
                return q(0.1) ? SALTEAR : fecha();
            }
            if (t == LocalDateTime.class) {
                return q(0.1) ? SALTEAR : fechaHora();
            }
            if (SETTERS.containsKey(t)) {
                return q(0.1) ? SALTEAR : grupo(t);
            }
            throw new IllegalStateException("tipo no previsto en " + clave + ": " + t);
        }
    }

    /**
     * Arma el documento {@code i}: un DE (pares) o un evento (impares), en modo libre o completo.
     *
     * @param i número de documento.
     * @param bases las fuentes de {@link SoporteValidacion#fuentes()}, en su orden.
     * @param eventos las fuentes de {@link SoporteValidacion#fuentesEvento()}, en su orden.
     * @param cubiertos dónde se anota qué setter recibió un valor no nulo (no consume números al azar).
     * @return el documento armado.
     * @throws Exception si un grupo no se puede crear o un setter falla.
     */
    static Generado generar(int i, List<SoporteValidacion.Fuente> bases, List<SoporteValidacion.FuenteEvento> eventos,
            Map<String, Integer> cubiertos) throws Exception {
        long semilla = SEMILLA + i;
        Random r = new Random(semilla);
        boolean evento = i % 2 == 1;
        boolean libre = (i / 2) % 2 == 0;
        Generador g = new Generador(r, cubiertos, libre ? 1 : FACTOR_COMPLETO);
        String modo = libre ? "libre" : "completo";
        if (evento) {
            SoporteValidacion.FuenteEvento base = eventos.get(r.nextInt(eventos.size()));
            TrGesEve ev = base.crear();
            g.aplicar(ev, TrGesEve.class);
            return new Generado(i, semilla, "evento", modo, base.id(), null, ev, g.marcas);
        }
        SoporteValidacion.Fuente base = bases.get(r.nextInt(bases.size()));
        DocumentoElectronico de = base.crearCorregido();
        TdDatGralOpe dg = de.getgDatGralOpe();
        if (libre) {
            double x = r.nextDouble();
            TTiDE iTiDE = x < 0.04 ? null : x < 0.22 ? TTiDE.FACTURA_ELECTRONICA : x < 0.4 ? TTiDE.AUTOFACTURA_ELECTRONICA
                    : x < 0.55 ? TTiDE.NOTA_DE_CREDITO_ELECTRONICA : x < 0.7 ? TTiDE.NOTA_DE_DEBITO_ELECTRONICA
                    : x < 0.85 ? TTiDE.NOTA_DE_REMISION_ELECTRONICA : g.alguno(TTiDE.class);
            if (de.getgTimb() != null) {
                de.getgTimb().setiTiDE(iTiDE);
            }
            if (dg != null) {
                if (g.p(0.05)) {
                    dg.setgOpeCom(null);
                } else {
                    if (dg.getgOpeCom() == null) {
                        dg.setgOpeCom(new TgOpeCom());
                    }
                    TgOpeCom oc = dg.getgOpeCom();
                    x = r.nextDouble();
                    oc.setiTImp(x < 0.1 ? null : x < 0.4 ? TTImp.IVA : x < 0.6 ? TTImp.IVA_RENTA : g.alguno(TTImp.class));
                    x = r.nextDouble();
                    oc.setcMoneOpe(x < 0.1 ? null : x < 0.55 ? CMondT.PYG : x < 0.8 ? CMondT.USD : g.alguno(CMondT.class));
                    x = r.nextDouble();
                    if (x < 0.15) {
                        oc.setiTipTra(TTipTra.VENTA_CREDITO_FISCAL);
                    } else if (x < 0.22) {
                        oc.setiTipTra(null);
                    }
                }
            }
        }
        // M7-30: moneda extranjera con dCondTiCam 1 (a veces con dTiCam nulo), 2 o nulo, en los dos modos
        TgOpeCom oc = dg == null ? null : dg.getgOpeCom();
        if (oc != null && g.p(0.4)) {
            CMondT m = CMondT.USD;
            if (g.p(0.3)) {
                do {
                    m = g.alguno(CMondT.class);
                } while (m == CMondT.PYG);
            }
            oc.setcMoneOpe(m);
            double x = r.nextDouble();
            if (x < 0.45) {
                oc.setdCondTiCam(TdCondTiCam.GLOBAL);
                oc.setdTiCam(g.q(0.15) ? null : new BigDecimal(BigInteger.valueOf(700_000 + r.nextInt(50_000)), 2));
            } else if (x < 0.9) {
                oc.setdCondTiCam(TdCondTiCam.POR_ITEM);
                for (TgCamItem it : items(de)) {
                    if (it != null && it.getgValorItem() != null) {
                        it.getgValorItem().setdTiCamIt(g.q(0.1) ? null
                                : new BigDecimal(BigInteger.valueOf(700_000 + r.nextInt(50_000)), 2));
                    }
                }
            } else {
                oc.setdCondTiCam(null);
            }
        }
        // retención entre los pagos: la condición de withholdingExists
        if (g.p(libre ? 0.15 : 0.06) && de.getgDtipDE() != null && de.getgDtipDE().getgCamCond() != null) {
            TgCamCond cond = de.getgDtipDE().getgCamCond();
            List<TgPaConEIni> pagos = cond.getgPaConEIniList();
            if (pagos != null && !pagos.isEmpty() && pagos.get(0) != null) {
                pagos.get(0).setiTiPago(TiTiPago.RETENCION);
            } else {
                TgPaConEIni p = new TgPaConEIni();
                p.setiTiPago(TiTiPago.RETENCION);
                p.setdMonTiPag(new BigDecimal("1000"));
                p.setcMoneTiPag(CMondT.PYG);
                List<TgPaConEIni> l = new ArrayList<>();
                l.add(p);
                cond.setgPaConEIniList(l);
            }
            g.marcas.add("retención entre los pagos");
        }
        // E7-02: todos los precios en 0 y descuento global
        if (g.p(0.04)) {
            for (TgCamItem it : items(de)) {
                if (it != null && it.getgValorItem() != null) {
                    it.getgValorItem().setdPUniProSer(BigDecimal.ZERO);
                    if (it.getgValorItem().getgValorRestaItem() != null) {
                        it.getgValorItem().getgValorRestaItem().setdDescGloItem(BigDecimal.TEN);
                    }
                }
            }
            g.marcas.add("E7-02: precios en 0 con descuento global");
        }
        // gTotSub: nulo, el de la base (valor previo), uno nuevo o uno con el redondeo en el constructor
        TgTotSub deLaBase = de.getgTotSub();
        double x = r.nextDouble();
        TgTotSub t;
        if (x < 0.03 * g.f) {
            t = null;
        } else if (x < 0.3 && deLaBase != null) {
            t = deLaBase;
            g.marcas.add("gTotSub de la base");
        } else if (x < 0.5) {
            t = new TgTotSub();
            g.marcas.add("new TgTotSub()");
        } else {
            double y = r.nextDouble();
            Boolean red = y < 1.0 / 3 ? Boolean.TRUE : y < 2.0 / 3 ? Boolean.FALSE : null;
            t = new TgTotSub(red);
            g.marcas.add("new TgTotSub(" + red + ")");
        }
        if (t != null) {
            g.aplicar(t, TgTotSub.class);
        }
        de.setgTotSub(t);
        // gCamGen (con gCamCarg)
        de.setgCamGen(g.p(0.35) ? null : (TgCamGen) g.grupo(TgCamGen.class));
        // gCamDEAsoc: la de la base, nula, vacía o de 1 a 3 nuevos
        x = r.nextDouble();
        if (x < 0.3) {
            g.marcas.add("gCamDEAsoc de la base");
        } else if (x < 0.3 + 0.05 * g.f) {
            de.setgCamDEAsocList(null);
        } else if (x < 0.38) {
            de.setgCamDEAsocList(new ArrayList<>());
        } else {
            List<TgCamDEAsoc> l = new ArrayList<>();
            int n = 1 + r.nextInt(3);
            for (int k = 0; k < n; k++) {
                l.add((TgCamDEAsoc) g.grupo(TgCamDEAsoc.class));
            }
            de.setgCamDEAsocList(l);
        }
        return new Generado(i, semilla, "de", modo, base.id(), de, null, g.marcas);
    }

    /** {@link #generar(int, List, List, Map)} sin anotar los setters. */
    static Generado generar(int i, List<SoporteValidacion.Fuente> bases, List<SoporteValidacion.FuenteEvento> eventos)
            throws Exception {
        return generar(i, bases, eventos, new TreeMap<>());
    }

    static List<TgCamItem> items(DocumentoElectronico de) {
        if (de.getgDtipDE() == null || de.getgDtipDE().getgCamItemList() == null) {
            return List.of();
        }
        return de.getgDtipDE().getgCamItemList();
    }

    /** Los tipos de evento cargados en el grupo, en el orden de la cadena: {@code Can+Inu}, {@code ninguno}. */
    static String cargados(TgGroupTiEvt gt) {
        if (gt == null) {
            return "grupo-nulo";
        }
        List<String> l = new ArrayList<>();
        for (String e : EVENTOS.keySet()) {
            try {
                if (TgGroupTiEvt.class.getMethod("getrGeVe" + e).invoke(gt) != null) {
                    l.add(e);
                }
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException(ex);
            }
        }
        return l.isEmpty() ? "ninguno" : String.join("+", l);
    }

    /**
     * La clase del documento en la foto: {@code iTiDE=<n>} para un DE y los eventos cargados para un evento
     * ({@code ev=Can}, {@code ev=Conf+Nom}, {@code ev=ninguno} o {@code ev=grupo-nulo}).
     */
    static String clase(Generado d) {
        if (d.esEvento()) {
            return "ev=" + cargados(d.evento().getgGroupTiEvt());
        }
        TTiDE it = d.de().getgTimb() == null ? null : d.de().getgTimb().getiTiDE();
        return "iTiDE=" + (it == null ? "null" : it.getVal());
    }

    /**
     * El resultado del documento por el camino público de hoy: {@code generarXml} para un DE y el mensaje de
     * {@code ReqRecEventoDe}, firmado, para un evento. {@code OK <sha256>} o {@code ERROR <error normalizado>}.
     *
     * @param d el documento, recién generado.
     * @param ctx contexto de generación.
     * @param cfg configuración, con la validación apagada.
     * @return el texto del resultado y, si terminó bien, el XML (para contar lo que trae; nunca se imprime).
     */
    static String[] resultado(Generado d, GenerationCtx ctx, SifenConfig cfg) {
        try {
            String xml = d.esEvento() ? MensajesSifen.mensajeEvento(NullSafetyMutationTest.envolver(d.evento()), cfg)
                    : d.de().generarXml(ctx, cfg);
            return new String[]{"OK " + Caracterizacion.sha256(xml), xml};
        } catch (Throwable t) {
            return new String[]{"ERROR " + Caracterizacion.error(t), null};
        }
    }

    /**
     * La línea de la foto: {@code documento TAB semilla TAB tipo TAB modo TAB base TAB clase TAB resultado}, donde el
     * resultado es {@code OK <sha256 del XML>} o {@code ERROR <error normalizado>}.
     */
    static String linea(Generado d, String resultado) {
        return d.indice() + "\t" + d.semilla() + "\t" + d.tipo() + "\t" + d.modo() + "\t" + d.base() + "\t" + clase(d)
                + "\t" + resultado;
    }
}
