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
import java.lang.reflect.ParameterizedType;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEsp;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNCDE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamSal;
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
import org.javabeanstack.sifen.core.fields.request.de.TgCompPub;
import org.javabeanstack.sifen.core.fields.request.de.TgCuotas;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupAdi;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupEner;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupPolSeg;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupSeg;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupSup;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCred;
import org.javabeanstack.sifen.core.fields.request.de.TgPagTarCD;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;

/**
 * Generador de la fuente (c) del diferencial de escritura del lote (b) de §7.2.3 (plan JBSSIF, Fase 7; I7-22; M7-26 y
 * M7-27; ADR, «Prueba diferencial de §7.2.3 y §7.2.4»). Está fuera de la prueba desde el principio para que, cuando el
 * lote delegue y la prueba salga de la suite, la foto {@code lote_b_generados.tsv} lo use sin volver a extraerlo.
 *
 * <p>El documento {@code i} usa la semilla {@code SEMILLA + i}: una base del catálogo corregida
 * ({@link SoporteValidacion#fuentes()}) con los siete hijos de {@code gDtipDE} del lote reemplazados por grupos al azar,
 * armados con sus setters públicos. Los ítems quedan los de la base. Los pares van en modo «libre»: además del dato al
 * azar, el {@code iTiDE} de {@code gTimb} y el {@code iTiOpe} de {@code gDatRec} se cambian (también a nulo), para tocar
 * cada rama de las clases {@code Xml}. Los impares van en modo «completo»: conservan el {@code iTiDE} y el
 * {@code iTiOpe} de la base y multiplican por {@link #FACTOR_COMPLETO} la probabilidad de un nulo o de un dato que
 * falta, para que {@code generarXml} arme el XML que reusa el diferencial de lectura de §7.2.4.</p>
 *
 * <p>Una vez que haya una foto hecha con este generador, no se cambia: un caso más en {@link Generador#valor} o una
 * entrada más en {@link #SETTERS} mueve la secuencia de números al azar.</p>
 */
final class GeneradosLoteB {

    private GeneradosLoteB() {
    }

    /** Semilla de la fuente (c) del lote (b); el documento {@code i} usa {@code SEMILLA + i}. */
    static final long SEMILLA = 2026112602L;
    static final int MINIMO_GENERADOS = 1000;
    static final int MAXIMO_GENERADOS = 20000;
    /** Factor de las probabilidades de nulo y de dato que falta en el modo completo; el libre usa 1. */
    static final double FACTOR_COMPLETO = 0.1;

    /** Los 147 setters públicos del lote (b), tal como los enumera el encargo (README de {@code fase7}, §7.2.3). */
    static final Map<Class<?>, List<String>> SETTERS = new LinkedHashMap<>();

    static {
        SETTERS.put(TgCamFE.class, List.of("setiIndPres", "setdDesIndPres", "setdFecEmNR", "setgCompPub"));
        SETTERS.put(TgCompPub.class, List.of("setdModCont", "setdEntCont", "setdAnoCont", "setdSecCont", "setdFeCodCont"));
        SETTERS.put(TgCamAE.class, List.of("setiNatVen", "setiTipIDVen", "setdNumIDVen", "setdNomVen", "setdDirVen",
                "setdNumCasVen", "setcDepVen", "setcDisVen", "setdDesDisVen", "setcCiuVen", "setdDesCiuVen", "setdDirProv",
                "setcDepProv", "setcDisProv", "setcCiuProv", "setdDesCiuProv", "setdDesDisProv"));
        SETTERS.put(TgCamNCDE.class, List.of("setiMotEmi"));
        SETTERS.put(TgCamNRE.class, List.of("setiMotEmiNR", "setiRespEmiNR", "setdKmR", "setdFecEm", "setdDesMotEmiNR"));
        SETTERS.put(TgCamCond.class, List.of("setiCondOpe", "setgPagCred", "setgPaConEIniList"));
        SETTERS.put(TgPaConEIni.class, List.of("setiTiPago", "setdDesTiPag", "setdMonTiPag", "setcMoneTiPag",
                "setdTiCamTiPag", "setgPagTarCD", "setgPagCheq"));
        SETTERS.put(TgPagTarCD.class, List.of("setiDenTarj", "setdDesDenTarj", "setdRSProTar", "setdRUCProTar",
                "setdDVProTar", "setiForProPa", "setdCodAuOpe", "setdNomTit", "setdNumTarj"));
        SETTERS.put(TgPagCheq.class, List.of("setdNumCheq", "setdBcoEmi"));
        SETTERS.put(TgPagCred.class, List.of("setiCondCred", "setdPlazoCre", "setdCuotas", "setdMonEnt", "setgCuotasList"));
        SETTERS.put(TgCuotas.class, List.of("setcMoneCuo", "setdMonCuota", "setdVencCuo"));
        SETTERS.put(TgTransp.class, List.of("setiTipTrans", "setiModTrans", "setiRespFlete", "setcCondNeg", "setdNuManif",
                "setdNuDespImp", "setdIniTras", "setdFinTras", "setcPaisDest", "setgCamSal", "setgCamEntList",
                "setgVehTrasList", "setgCamTrans"));
        SETTERS.put(TgCamSal.class, List.of("setdDirLocSal", "setdNumCasSal", "setdComp1Sal", "setdComp2Sal", "setcDepSal",
                "setcDisSal", "setdDesDisSal", "setcCiuSal", "setdDesCiuSal", "setdTelSal"));
        SETTERS.put(TgCamEnt.class, List.of("setdDirLocEnt", "setdNumCasEnt", "setdComp1Ent", "setdComp2Ent", "setcDepEnt",
                "setcDisEnt", "setdDesDisEnt", "setcCiuEnt", "setdDesCiuEnt", "setdTelEnt"));
        SETTERS.put(TgVehTras.class, List.of("setdTiVehTras", "setdMarVeh", "setdTipIdenVeh", "setdNroIDVeh", "setdAdicVeh",
                "setdNroMatVeh", "setdNroVuelo"));
        SETTERS.put(TgCamTrans.class, List.of("setiNatTrans", "setdNomTrans", "setdRucTrans", "setdDVTrans",
                "setiTipIDTrans", "setdNumIDTrans", "setcNacTrans", "setdNumIDChof", "setdNomChof", "setdDomFisc",
                "setdDirChof", "setdNombAg", "setdRucAg", "setdDVAg", "setdDirAge"));
        SETTERS.put(TgCamEsp.class, List.of("setgGrupEner", "setgGrupSeg", "setgGrupSup", "setgGrupAdi"));
        SETTERS.put(TgGrupEner.class, List.of("setdNroMed", "setdActiv", "setdCateg", "setdLecAnt", "setdLecAct",
                "setdConKwh"));
        SETTERS.put(TgGrupSeg.class, List.of("setdCodEmpSeg", "setgGrupPolSegList"));
        SETTERS.put(TgGrupPolSeg.class, List.of("setdPoliza", "setdUnidVig", "setdVigencia", "setdNumPoliza",
                "setdFecIniVig", "setdFecFinVig", "setdCodInt"));
        SETTERS.put(TgGrupSup.class, List.of("setdNomCaj", "setdEfectivo", "setdVuelto", "setdDonac", "setdDesDonac"));
        SETTERS.put(TgGrupAdi.class, List.of("setdCiclo", "setdFecIniC", "setdFecFinC", "setdVencPagList", "setdContrato",
                "setdSalAnt", "setdCodConDncp"));
    }

    /** Marca de «no llamar al setter»: el campo queda en su valor por omisión. */
    private static final Object SALTEAR = new Object();

    /**
     * Setters públicos de un grupo, como los ve quien lo arma: los declarados, sin la escritura ni la lectura. Sin
     * {@code TgPagTarCD.setdCodAuOpe(long)} (§7.8, ESC-90), posterior a las fotos: con él la secuencia al azar se mueve.
     */
    static List<Method> setters(Class<?> c) {
        List<Method> l = new ArrayList<>();
        for (Method m : c.getDeclaredMethods()) {
            if (Modifier.isPublic(m.getModifiers()) && !Modifier.isStatic(m.getModifiers()) && !m.isSynthetic()
                    && !m.isBridge() && m.getName().startsWith("set") && m.getParameterCount() == 1
                    && !m.getName().equals("setupSOAPElements") && !m.getName().equals("setValueFromChildNode")
                    && !(c == TgPagTarCD.class && m.getName().equals("setdCodAuOpe") && m.getParameterTypes()[0] == long.class)) {
                l.add(m);
            }
        }
        l.sort(Comparator.comparing(Method::getName));
        return l;
    }

    /** Arma grupos al azar con sus setters públicos y anota qué setter recibió un valor no nulo. */
    static final class Generador {
        final Random r;
        final Map<String, Integer> cubiertos;
        /** Factor de las probabilidades de nulo y de dato que falta. */
        final double f;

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

        Object grupo(Class<?> c) throws ReflectiveOperationException {
            Object o = c.getConstructor().newInstance();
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
            return o;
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

        BigDecimal importe() {
            return new BigDecimal(BigInteger.valueOf(r.nextInt(10_000_000)), r.nextInt(5));
        }

        LocalDate fecha() {
            return LocalDate.of(2015 + r.nextInt(15), 1 + r.nextInt(12), 1 + r.nextInt(28));
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        Object valor(String clave, Method m) throws ReflectiveOperationException {
            Class<?> t = m.getParameterTypes()[0];
            double x;
            switch (clave) {
                case "TgCamFE.setiIndPres":
                    return q(0.03) ? SALTEAR : p(0.35) ? TiIndPres.OTRO : alguno(TiIndPres.class);
                case "TgCamNRE.setiMotEmiNR":
                    if (q(0.03)) {
                        return SALTEAR;
                    }
                    x = r.nextDouble();
                    return x < 0.3 ? TiMotivTras.OTRO : x < 0.55 ? TiMotivTras.IMPORTACION : alguno(TiMotivTras.class);
                case "TgPaConEIni.setiTiPago":
                    if (q(0.03)) {
                        return SALTEAR;
                    }
                    x = r.nextDouble();
                    return x < 0.2 ? TiTiPago.CHEQUE : x < 0.4 ? TiTiPago.TARJETA_DE_CREDITO
                            : x < 0.55 ? TiTiPago.TARJETA_DE_DEBITO : x < 0.7 ? TiTiPago.OTRO : alguno(TiTiPago.class);
                case "TgPaConEIni.setcMoneTiPag":
                    return q(0.03) ? SALTEAR : p(0.5) ? CMondT.PYG : alguno(CMondT.class);
                case "TgPagTarCD.setiDenTarj":
                    return q(0.03) ? SALTEAR : p(0.3) ? TiDenTarj.OTRO : alguno(TiDenTarj.class);
                case "TgTransp.setiModTrans":
                    if (q(0.05)) {
                        return SALTEAR;
                    }
                    x = r.nextDouble();
                    return x < 0.3 ? TiModTrans.TERRESTRE : x < 0.6 ? TiModTrans.AEREO : alguno(TiModTrans.class);
                case "TgVehTras.setdTipIdenVeh":
                    x = r.nextDouble();
                    return x < 0.4 ? (short) 1 : x < 0.8 ? (short) 2 : p(0.5) ? (short) 0 : (short) (3 + r.nextInt(5));
                case "TgPagCheq.setdNumCheq":
                    // nunca nulo: leftPad(null) da «0000null» (M12-03, §7.3)
                    return p(0.5) ? digitos(1 + r.nextInt(8)) : cadena();
                // opcionales: con su rama de nulo más probable
                case "TgCamFE.setdDesIndPres":
                case "TgCamNRE.setdDesMotEmiNR":
                case "TgPaConEIni.setdDesTiPag":
                case "TgPagTarCD.setdDesDenTarj":
                case "TgPaConEIni.setdTiCamTiPag":
                case "TgPagCred.setdPlazoCre":
                case "TgPagCred.setdMonEnt":
                case "TgCamTrans.setdNombAg":
                case "TgCamTrans.setdRucAg":
                case "TgCamTrans.setdDirAge":
                    if (q(0.4)) {
                        return SALTEAR;
                    }
                    break;
                case "TgCamFE.setgCompPub":
                case "TgCamCond.setgPagCred":
                case "TgTransp.setiTipTrans":
                case "TgTransp.setdIniTras":
                case "TgTransp.setdFinTras":
                case "TgTransp.setdNuDespImp":
                case "TgCuotas.setdVencCuo":
                case "TgCamTrans.setiTipIDTrans":
                case "TgCamTrans.setcNacTrans":
                case "TgCamEsp.setgGrupEner":
                case "TgCamEsp.setgGrupSeg":
                case "TgCamEsp.setgGrupSup":
                case "TgCamEsp.setgGrupAdi":
                case "TgGrupPolSeg.setdFecIniVig":
                case "TgGrupPolSeg.setdFecFinVig":
                case "TgGrupAdi.setdCiclo":
                    if (q(0.3)) {
                        return SALTEAR;
                    }
                    break;
                case "TgCompPub.setdSecCont":
                case "TgGrupPolSeg.setdVigencia":
                case "TgGrupAdi.setdFecIniC":
                case "TgGrupAdi.setdFecFinC":
                    if (q(0.25)) {
                        return SALTEAR;
                    }
                    break;
                case "TgCamCond.setgPaConEIniList":
                case "TgPagCred.setgCuotasList":
                case "TgTransp.setgCamEntList":
                case "TgTransp.setgVehTrasList":
                case "TgTransp.setgCamSal":
                case "TgTransp.setgCamTrans":
                case "TgGrupSeg.setgGrupPolSegList":
                case "TgGrupAdi.setdVencPagList":
                case "TgPaConEIni.setgPagTarCD":
                case "TgPaConEIni.setgPagCheq":
                    if (q(0.2)) {
                        return SALTEAR;
                    }
                    break;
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
            if (t == int.class) {
                return p(0.3) ? 0 : q(0.05) ? -r.nextInt(1000) : 1 + r.nextInt(100_000_000);
            }
            if (t == BigDecimal.class) {
                return q(0.1) ? SALTEAR : importe();
            }
            if (t == LocalDate.class) {
                return q(0.05) ? SALTEAR : fecha();
            }
            if (t == LocalDateTime.class) {
                return q(0.05) ? SALTEAR : LocalDateTime.of(2015 + r.nextInt(15), 1 + r.nextInt(12), 1 + r.nextInt(28),
                        r.nextInt(24), r.nextInt(60), r.nextInt(60), p(0.3) ? r.nextInt(1_000_000_000) : 0);
            }
            if (t == List.class) {
                Class<?> e = (Class<?>) ((ParameterizedType) m.getGenericParameterTypes()[0]).getActualTypeArguments()[0];
                return e == LocalDate.class ? fechas(0.2) : lista(e, 0.15);
            }
            if (SETTERS.containsKey(t)) {
                return q(0.1) ? SALTEAR : grupo(t);
            }
            throw new IllegalStateException("tipo no previsto en " + clave + ": " + t);
        }

        List<Object> lista(Class<?> e, double nulo) throws ReflectiveOperationException {
            List<Object> l = new ArrayList<>();
            if (p(0.1)) {
                return l;
            }
            int n = 1 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                l.add(q(nulo) ? null : grupo(e));
            }
            return l;
        }

        List<LocalDate> fechas(double nulo) {
            List<LocalDate> l = new ArrayList<>();
            if (p(0.1)) {
                return l;
            }
            int n = 1 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                l.add(q(nulo) ? null : fecha());
            }
            return l;
        }
    }

    /** Un documento generado: número, semilla, modo, base y el DE armado (sin generar su XML). */
    record Generado(int indice, long semilla, String modo, String base, DocumentoElectronico de) {
    }

    /**
     * Arma el documento {@code i}: base, en el modo libre {@code iTiDE} e {@code iTiOpe} al azar, y los siete hijos de
     * {@code gDtipDE} del lote al azar.
     *
     * @param i número de documento.
     * @param bases las fuentes de {@link SoporteValidacion#fuentes()}, en su orden.
     * @param cubiertos dónde se anota qué setter recibió un valor no nulo (no consume números al azar).
     * @return el documento armado.
     * @throws ReflectiveOperationException si un grupo no se puede crear o un setter falla.
     */
    static Generado generar(int i, List<SoporteValidacion.Fuente> bases, Map<String, Integer> cubiertos)
            throws ReflectiveOperationException {
        long semilla = SEMILLA + i;
        Random r = new Random(semilla);
        SoporteValidacion.Fuente base = bases.get(r.nextInt(bases.size()));
        DocumentoElectronico de = base.crearCorregido();
        boolean libre = i % 2 == 0;
        // modo completo: casi todas las bases son facturas B2B o B2C, y la foto vería poco el XML de gCamAE, gCamNCDE,
        // gCamNRE y gCompPub; hasta tres veces se vuelve a elegir la base si es una de esas
        for (int k = 0; !libre && k < 3 && facturaComun(de) && r.nextDouble() < 0.7; k++) {
            base = bases.get(r.nextInt(bases.size()));
            de = base.crearCorregido();
        }
        Generador g = new Generador(r, cubiertos, libre ? 1 : FACTOR_COMPLETO);
        if (libre) {
            TTiDE iTiDE = g.p(0.04) ? null : g.alguno(TTiDE.class);
            TiTiOpe iTiOpe = g.p(0.04) ? null : g.p(0.4) ? TiTiOpe.B2G : g.alguno(TiTiOpe.class);
            if (de.getgTimb() != null) {
                de.getgTimb().setiTiDE(iTiDE);
            }
            TgDatRec dr = de.getgDatGralOpe() == null ? null : de.getgDatGralOpe().getgDatRec();
            if (dr != null) {
                dr.setiTiOpe(iTiOpe);
            }
        }
        TgDtipDE dt = de.getgDtipDE();
        if (dt == null) {
            dt = new TgDtipDE();
            de.setgDtipDE(dt);
        }
        dt.setgCamFE(g.q(0.03) ? null : (TgCamFE) g.grupo(TgCamFE.class));
        dt.setgCamAE(g.q(0.03) ? null : (TgCamAE) g.grupo(TgCamAE.class));
        dt.setgCamNCDE(g.q(0.03) ? null : (TgCamNCDE) g.grupo(TgCamNCDE.class));
        dt.setgCamNRE(g.q(0.03) ? null : (TgCamNRE) g.grupo(TgCamNRE.class));
        dt.setgCamCond(g.q(0.03) ? null : (TgCamCond) g.grupo(TgCamCond.class));
        dt.setgCamEsp(g.q(0.3) ? null : (TgCamEsp) g.grupo(TgCamEsp.class));
        dt.setgTransp(g.q(0.15) ? null : (TgTransp) g.grupo(TgTransp.class));
        return new Generado(i, semilla, libre ? "libre" : "completo", base.id(), de);
    }

    /** Una factura ({@code iTiDE} 1) que no es B2G ({@code iTiOpe} distinto de 3). */
    static boolean facturaComun(DocumentoElectronico de) {
        TTiDE it = de.getgTimb() == null ? null : de.getgTimb().getiTiDE();
        TgDatRec dr = de.getgDatGralOpe() == null ? null : de.getgDatGralOpe().getgDatRec();
        TiTiOpe ope = dr == null ? null : dr.getiTiOpe();
        return it != null && it.getVal() == 1 && (ope == null || ope.getVal() != 3);
    }

    /** {@link #generar(int, List, Map)} sin anotar los setters. */
    static Generado generar(int i, List<SoporteValidacion.Fuente> bases) throws ReflectiveOperationException {
        return generar(i, bases, new TreeMap<>());
    }

    /**
     * La línea de la foto, con el formato de la del lote (a): {@code documento TAB semilla TAB modo TAB base TAB iTiDE
     * TAB resultado}, donde el resultado es {@code OK <sha256 del XML>} o {@code ERROR <error normalizado>}.
     */
    static String linea(Generado d, String resultado) {
        TTiDE it = d.de().getgTimb() == null ? null : d.de().getgTimb().getiTiDE();
        return d.indice() + "\t" + d.semilla() + "\t" + d.modo() + "\t" + d.base() + "\t" + (it == null ? "null" : it.getVal())
                + "\t" + resultado;
    }
}
