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
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOblAfe;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgRespDE;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTipDocRec;
import org.javabeanstack.sifen.core.types.TiTipIDRespDE;

/**
 * Generador de la fuente (c) del diferencial de escritura del lote (a) de §7.2.3 (plan JBSSIF, Fase 7; M7-26; ADR,
 * «Grupos que ningún golden ejercita, después de delegar»). Es el de {@code XmlWriteDifferentialLotATest}, que salió de
 * la suite al delegar el lote (su copia está en {@code fase7/diferencial/}), extraído <b>sin cambiar lo que genera</b>:
 * las constantes, la lista de setters, {@link Generador} y el armado de cada documento son los mismos, en el mismo
 * orden de llamadas a {@link Random}. La prueba de eso es la propia foto ({@code caracterizacion/lote_a_generados.tsv},
 * que hizo el código viejo antes de delegar): {@code SeededDocumentsSnapshotTest} vuelve a generar los 1000 documentos
 * y la compara línea por línea.
 *
 * <p>No se generaliza para otros lotes: una entrada más en {@link #SETTERS} o un caso más en
 * {@link Generador#valor} movería la secuencia de números al azar y la foto dejaría de servir.</p>
 */
final class GeneradosLoteA {

    private GeneradosLoteA() {
    }

    /** Semilla de la fuente (c); el documento {@code i} usa {@code SEMILLA + i}. */
    static final long SEMILLA = 20261126L;
    /** Documentos de la foto: los que generó el diferencial (el mínimo bastó para cubrir setters y ramas). */
    static final int MINIMO_GENERADOS = 1000;
    /**
     * Factor de las probabilidades de nulo y de dato mal formado en los generados impares (modo completo), para que
     * {@code generarXml} arme el XML que reusa el diferencial de lectura de §7.2.4; los pares (modo libre) usan 1.
     */
    static final double FACTOR_COMPLETO = 0.1;

    /** Los 78 setters públicos del lote (a), tal como los enumera el encargo (README de {@code fase7}, §7.2.3). */
    static final Map<Class<?>, List<String>> SETTERS = new LinkedHashMap<>();

    static {
        SETTERS.put(TgOpeDE.class, List.of("setiTipEmi", "setdCodSeg", "setdInfoEmi", "setdInfoFisc"));
        SETTERS.put(TgTimb.class, List.of("setiTiDE", "setdNumTim", "setdEst", "setdPunExp", "setdNumDoc", "setdSerieNum",
                "setdFeIniT"));
        SETTERS.put(TdDatGralOpe.class, List.of("setdFeEmiDE", "setgOpeCom", "setgEmis", "setgDatRec"));
        SETTERS.put(TgOpeCom.class, List.of("setiTipTra", "setiTImp", "setcMoneOpe", "setdCondTiCam", "setdTiCam",
                "setiCondAnt", "setgOblAfeList"));
        SETTERS.put(TgOblAfe.class, List.of("setcOblAfe", "setiTipTra", "setiTImp", "setcMoneOpe", "setdCondTiCam",
                "setdTiCam", "setiCondAnt"));
        SETTERS.put(TgEmis.class, List.of("setdRucEm", "setdDVEmi", "setiTipCont", "setcTipReg", "setdNomEmi",
                "setdNomFanEmi", "setdDirEmi", "setdNumCas", "setdCompDir1", "setdCompDir2", "setcDepEmi", "setcDisEmi",
                "setdDesDisEmi", "setcCiuEmi", "setdDesCiuEmi", "setdTelEmi", "setdEmailE", "setdDenSuc",
                "setgActEcoList", "setgRespDE"));
        SETTERS.put(TgActEco.class, List.of("setcActEco", "setdDesActEco"));
        SETTERS.put(TgRespDE.class, List.of("setiTipIDRespDE", "setdDTipIDRespDE", "setdNumIDRespDE", "setdNomRespDE",
                "setdCarRespDE"));
        SETTERS.put(TgDatRec.class, List.of("setiNatRec", "setiTiOpe", "setcPaisRec", "setiTiContRec", "setdRucRec",
                "setdDVRec", "setiTipIDRec", "setdDTipIDRec", "setdNumIDRec", "setdNomRec", "setdNomFanRec", "setdDirRec",
                "setdNumCasRec", "setcDepRec", "setcDisRec", "setdDesDisRec", "setcCiuRec", "setdDesCiuRec", "setdTelRec",
                "setdCelRec", "setdEmailRec", "setdCodCliente"));
    }

    // ------------------------------------------------------------------ generador

    /** Marca de «no llamar al setter»: el campo queda en su valor por omisión. */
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

    /** Arma grupos al azar con sus setters públicos y anota qué setter recibió un valor no nulo. */
    static final class Generador {
        final Random r;
        final Map<String, Integer> cubiertos;
        final TTiDE iTiDEBase;
        /** Factor de las probabilidades de nulo y de dato mal formado: 1 en el modo libre, {@link #FACTOR_COMPLETO} en el completo. */
        final double f;

        Generador(Random r, Map<String, Integer> cubiertos, TTiDE iTiDEBase, double f) {
            this.r = r;
            this.cubiertos = cubiertos;
            this.iTiDEBase = iTiDEBase;
            this.f = f;
        }

        boolean p(double prob) {
            return r.nextDouble() < prob;
        }

        /** Probabilidad de un dato que falta o está mal formado: en el modo completo, reducida a {@link #f}. */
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

        @SuppressWarnings({"unchecked", "rawtypes"})
        Object valor(String clave, Method m) throws ReflectiveOperationException {
            Class<?> t = m.getParameterTypes()[0];
            switch (clave) {
                case "TgTimb.setiTiDE":
                    if (q(0.03)) {
                        return SALTEAR;
                    }
                    // en el modo completo, el de la base: otro tipo de DE no arma el resto del documento de la base
                    return iTiDEBase != null && (f < 1 || p(0.5)) ? iTiDEBase : alguno(TTiDE.class);
                case "TgOpeDE.setdCodSeg":
                    // siempre se llama: el constructor de TgOpeDE pone uno al azar sin semilla
                    return q(0.05) ? null : String.format("%09d", r.nextInt(1_000_000_000));
                // los datos del CDC, casi siempre con su forma numérica: si no, generarXml no arma el XML que
                // reusa el diferencial de lectura de §7.2.4
                case "TgEmis.setdRucEm":
                    return q(0.1) ? cadena() : digitos(1 + r.nextInt(8));
                case "TgEmis.setdDVEmi":
                    return q(0.1) ? cadena() : digitos(1);
                case "TgTimb.setdEst":
                case "TgTimb.setdPunExp":
                    return q(0.1) ? cadena() : digitos(1 + r.nextInt(3));
                case "TgTimb.setdNumDoc":
                    return q(0.1) ? cadena() : digitos(1 + r.nextInt(7));
                case "TgOpeDE.setdInfoFisc":
                case "TgOpeCom.setiCondAnt":
                    if (q(0.5)) {
                        return SALTEAR;
                    }
                    break;
                case "TgOpeDE.setdInfoEmi":
                case "TgDatRec.setdDirRec":
                    if (q(0.4)) {
                        return SALTEAR;
                    }
                    break;
                case "TgOpeCom.setcMoneOpe":
                    if (q(0.03)) {
                        return SALTEAR;
                    }
                    return p(0.5) ? CMondT.PYG : alguno(CMondT.class);
                case "TgOpeCom.setdTiCam":
                    return q(0.25) ? SALTEAR : new BigDecimal(BigInteger.valueOf(r.nextInt(10_000_000)), r.nextInt(5));
                case "TgOpeCom.setgOblAfeList":
                    return q(0.15) ? SALTEAR : lista(TgOblAfe.class, 0.15);
                case "TgOblAfe.setcOblAfe":
                    if (q(0.2)) {
                        return SALTEAR;
                    }
                    break;
                case "TgEmis.setcDisEmi":
                case "TgDatRec.setcDisRec":
                    return p(0.35) ? (short) 0 : (short) (1 + r.nextInt(9999));
                case "TgEmis.setgActEcoList":
                    return q(0.05) ? SALTEAR : lista(TgActEco.class, 0.08);
                case "TgEmis.setgRespDE":
                    return q(0.3) ? SALTEAR : grupo(TgRespDE.class);
                case "TgRespDE.setiTipIDRespDE":
                    if (q(0.03)) {
                        return SALTEAR;
                    }
                    return p(0.3) ? TiTipIDRespDE.OTRO : alguno(TiTipIDRespDE.class);
                case "TgDatRec.setiTiOpe":
                    if (q(0.03)) {
                        return SALTEAR;
                    }
                    return p(0.4) ? TiTiOpe.getByVal((short) 4) : alguno(TiTiOpe.class);
                case "TgDatRec.setiTipIDRec":
                    if (q(0.25)) {
                        return SALTEAR;
                    }
                    return p(0.4) ? TiTipDocRec.OTRO : alguno(TiTipDocRec.class);
                case "TgDatRec.setdCodCliente":
                    return cadena();   // leftPad de un nulo: no se le pasa
                case "TdDatGralOpe.setgOpeCom":
                case "TdDatGralOpe.setgEmis":
                case "TdDatGralOpe.setgDatRec":
                    return q(0.04) ? SALTEAR : grupo(t);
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
                return (short) r.nextInt(1000);
            }
            if (t == int.class) {
                return q(0.05) ? -r.nextInt(1000) : r.nextInt(100_000_000);
            }
            if (t == BigDecimal.class) {
                return q(0.1) ? SALTEAR : new BigDecimal(BigInteger.valueOf(r.nextInt(10_000_000)), r.nextInt(5));
            }
            if (t == LocalDate.class) {
                return q(0.03) ? SALTEAR : LocalDate.of(2015 + r.nextInt(15), 1 + r.nextInt(12), 1 + r.nextInt(28));
            }
            if (t == LocalDateTime.class) {
                return q(0.03) ? SALTEAR : LocalDateTime.of(2015 + r.nextInt(15), 1 + r.nextInt(12), 1 + r.nextInt(28),
                        r.nextInt(24), r.nextInt(60), r.nextInt(60), p(0.3) ? r.nextInt(1_000_000_000) : 0);
            }
            if (t == List.class) {
                Class<?> e = (Class<?>) ((ParameterizedType) m.getGenericParameterTypes()[0]).getActualTypeArguments()[0];
                return q(0.1) ? SALTEAR : lista(e, 0.12);
            }
            if (SETTERS.containsKey(t)) {
                return q(0.05) ? SALTEAR : grupo(t);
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
    }

    /** Un documento generado: número, semilla, modo, base y el DE armado (sin generar su XML). */
    record Generado(int indice, long semilla, String modo, String base, DocumentoElectronico de) {
    }

    /**
     * Arma el documento {@code i} como lo armaba la fuente (c) del diferencial del lote (a): una base del catálogo
     * corregida, elegida con la semilla {@code SEMILLA + i}, con {@code gOpeDE}, {@code gTimb} y {@code gDatGralOpe}
     * reemplazados por grupos al azar. Los pares van en modo libre y los impares en modo completo.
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
        double f = i % 2 == 0 ? 1 : FACTOR_COMPLETO;
        Generador g = new Generador(r, cubiertos, de.getgTimb() == null ? null : de.getgTimb().getiTiDE(), f);
        de.setgOpeDE(g.q(0.02) ? null : (TgOpeDE) g.grupo(TgOpeDE.class));
        de.setgTimb(g.q(0.02) ? null : (TgTimb) g.grupo(TgTimb.class));
        de.setgDatGralOpe(g.q(0.02) ? null : (TdDatGralOpe) g.grupo(TdDatGralOpe.class));
        return new Generado(i, semilla, i % 2 == 0 ? "libre" : "completo", base.id(), de);
    }

    /** {@link #generar(int, List, Map)} sin anotar los setters. */
    static Generado generar(int i, List<SoporteValidacion.Fuente> bases) throws ReflectiveOperationException {
        return generar(i, bases, new TreeMap<>());
    }

    /**
     * La línea de la foto, con el formato del diferencial: {@code documento TAB semilla TAB modo TAB base TAB iTiDE TAB
     * resultado}, donde el resultado es {@code OK <sha256 del XML>} o {@code ERROR <error normalizado>}.
     */
    static String linea(Generado d, String resultado) {
        TTiDE it = d.de().getgTimb() == null ? null : d.de().getgTimb().getiTiDE();
        return d.indice() + "\t" + d.semilla() + "\t" + d.modo() + "\t" + d.base() + "\t" + (it == null ? "null" : it.getVal())
                + "\t" + resultado;
    }
}
