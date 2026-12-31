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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEsp;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNCDE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgRasMerc;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.fields.request.de.TgVehNuevo;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiTiOpe;

/**
 * Generador de la fuente (c) del diferencial de escritura del lote (c) de §7.2.3 (plan JBSSIF, Fase 7; I7-22; M7-26;
 * ADR, «Prueba diferencial de §7.2.3 y §7.2.4», «Lotes (c) y (d): dos instancias»). Está fuera de la prueba desde el
 * principio para que, cuando el lote delegue y la prueba salga de la suite, la foto {@code lote_c_generados.tsv} lo use
 * sin volver a extraerlo.
 *
 * <p>El documento {@code i} usa la semilla {@code SEMILLA + i}: una base del catálogo corregida
 * ({@link SoporteValidacion#fuentes()}) con un {@code gDtipDE} nuevo, armado con sus 8 setters públicos: los hijos del
 * lote (b) se toman de la base, se generan con {@link GeneradosLoteB.Generador} o quedan nulos, y los ítems se arman al
 * azar con los setters de los 6 grupos del lote (c). Llamar dos veces a {@link #generar} con el mismo {@code i} da dos
 * instancias iguales: es lo que usa el diferencial, que corre cada lado sobre la suya.</p>
 *
 * <ul>
 * <li>Modo «libre» (pares): además de los datos al azar cambia el {@code iTiDE} de {@code gTimb} (con 4 y 7 más
 * probables), el {@code iTiOpe} de {@code gDatRec} y, de {@code gOpeCom}, {@code iTImp}, {@code dCondTiCam} y
 * {@code cMoneOpe} (también a nulo), para tocar las ramas de cada punto de entrega.</li>
 * <li>Modo «completo» (impares): conserva el {@code iTiDE}, el {@code iTiOpe} y {@code gOpeCom} de la base y multiplica
 * por {@link #FACTOR_COMPLETO} la probabilidad de un nulo o de un dato que falta, para que {@code generarXml} arme el
 * XML que reusa la foto de G6 (M7-26).</li>
 * </ul>
 *
 * <p>Una vez que haya una foto hecha con este generador, no se cambia: un caso más en {@link Generador#valor} o una
 * entrada más en {@link #SETTERS} mueve la secuencia de números al azar.</p>
 */
final class GeneradosLoteC {

    private GeneradosLoteC() {
    }

    /** Semilla de la fuente (c) del lote (c); el documento {@code i} usa {@code SEMILLA + i}. */
    static final long SEMILLA = 2026112603L;
    static final int MINIMO_GENERADOS = 1000;
    static final int MAXIMO_GENERADOS = 20000;
    /**
     * Unidades de medida que había al tomar las fotos de los lotes (c) y (d): se sortea solo entre esas, así las que
     * agregó la NT 023, al final del enum, no mueven la secuencia ni las fotos.
     */
    static final int UNIDADES_DE_LA_FOTO = TcUniMed.racion.ordinal() + 1;
    /** Factor de las probabilidades de nulo y de dato que falta en el modo completo; el libre usa 1. */
    static final double FACTOR_COMPLETO = 0.1;

    /** Los 66 setters públicos del lote (c), tal como los enumera el encargo (README de {@code fase7}, §7.2.3). */
    static final Map<Class<?>, List<String>> SETTERS = new LinkedHashMap<>();

    static {
        SETTERS.put(TgDtipDE.class, List.of("setgCamFE", "setgCamAE", "setgCamNCDE", "setgCamNRE", "setgCamCond",
                "setgCamItemList", "setgCamEsp", "setgTransp"));
        SETTERS.put(TgCamItem.class, List.of("setdCodInt", "setdParAranc", "setdNCM", "setdDncpG", "setdDncpE", "setdGtin",
                "setdGtinPq", "setdDesProSer", "setcUniMed", "setdCantProSer", "setcPaisOrig", "setdInfItem", "setcRelMerc",
                "setdCanQuiMer", "setdPorQuiMer", "setdCDCAnticipo", "setgValorItem", "setgCamIVA", "setgRasMerc",
                "setgVehNuevo"));
        SETTERS.put(TgValorItem.class, List.of("setdPUniProSer", "setdTiCamIt", "setgValorRestaItem"));
        SETTERS.put(TgValorRestaItem.class, List.of("setdDescItem", "setdDescGloItem", "setdAntPreUniIt",
                "setdAntGloPreUniIt"));
        SETTERS.put(TgCamIVA.class, List.of("setiAfecIVA", "setdPropIVA", "setdTasaIVA", "setdBasGravIVA", "setdLiqIVAItem",
                "setdBasExe"));
        SETTERS.put(TgRasMerc.class, List.of("setdNumLote", "setdVencMerc", "setdNSerie", "setdNumPedi", "setdNumSegui",
                "setdNomImp", "setdDirImp", "setdNumFir", "setdNumReg", "setdNumRegEntCom"));
        SETTERS.put(TgVehNuevo.class, List.of("setiTipOpVN", "setdChasis", "setdColor", "setdPotencia", "setdCapMot",
                "setdPNet", "setdPBruto", "setiTipCom", "setdDesTipCom", "setdNroMotor", "setdCapTracc", "setdAnoFab",
                "setcTipVeh", "setdCapac", "setdCilin"));
    }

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
        /** Factor de las probabilidades de nulo y de dato que falta. */
        final double f;
        /** El {@code gDtipDE} de la base, de donde se toman los hijos del lote (b). */
        final TgDtipDE base;
        /** Generador de los hijos del lote (b), con la misma secuencia de números al azar. */
        final GeneradosLoteB.Generador hijosB;

        Generador(Random r, Map<String, Integer> cubiertos, double f, TgDtipDE base) {
            this.r = r;
            this.cubiertos = cubiertos;
            this.f = f;
            this.base = base;
            this.hijosB = new GeneradosLoteB.Generador(r, new TreeMap<>(), f);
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

        /** Importe con 0 a 4 decimales; a veces 0. */
        BigDecimal importe() {
            if (p(0.04)) {
                return p(0.5) ? BigDecimal.ZERO : new BigDecimal("0.00");
            }
            return new BigDecimal(BigInteger.valueOf(r.nextInt(10_000_000)), r.nextInt(5));
        }

        /** Cantidad chica, con 0 a 4 decimales. */
        BigDecimal cantidad() {
            return new BigDecimal(BigInteger.valueOf(1 + r.nextInt(5000)), r.nextInt(5));
        }

        LocalDate fecha() {
            return LocalDate.of(2015 + r.nextInt(15), 1 + r.nextInt(12), 1 + r.nextInt(28));
        }

        /** Un hijo del lote (b) de {@code gDtipDE}: el de la base, uno generado con su generador o nulo. */
        Object hijoB(Class<?> c, Object deLaBase) throws ReflectiveOperationException {
            if (q(0.08)) {
                return null;
            }
            return p(0.5) && deLaBase != null ? deLaBase : hijosB.grupo(c);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        Object valor(String clave, Method m) throws ReflectiveOperationException {
            Class<?> t = m.getParameterTypes()[0];
            double x;
            switch (clave) {
                // gDtipDE: los hijos del lote (b) y los ítems
                case "TgDtipDE.setgCamAE":
                    return hijoB(TgCamAE.class, base == null ? null : base.getgCamAE());
                case "TgDtipDE.setgCamCond":
                    return hijoB(TgCamCond.class, base == null ? null : base.getgCamCond());
                case "TgDtipDE.setgCamEsp":
                    return p(0.4) ? null : hijoB(TgCamEsp.class, base == null ? null : base.getgCamEsp());
                case "TgDtipDE.setgCamFE":
                    return hijoB(TgCamFE.class, base == null ? null : base.getgCamFE());
                case "TgDtipDE.setgCamNCDE":
                    return hijoB(TgCamNCDE.class, base == null ? null : base.getgCamNCDE());
                case "TgDtipDE.setgCamNRE":
                    return hijoB(TgCamNRE.class, base == null ? null : base.getgCamNRE());
                case "TgDtipDE.setgTransp":
                    return p(0.3) ? null : hijoB(TgTransp.class, base == null ? null : base.getgTransp());
                case "TgDtipDE.setgCamItemList":
                    return items();
                // gCamItem
                case "TgCamItem.setdParAranc":
                    return p(0.6) ? (short) 0 : (short) (1 + r.nextInt(9999));
                case "TgCamItem.setdNCM":
                    return p(0.6) ? 0 : 1 + r.nextInt(99_999_999);
                case "TgCamItem.setdGtin":
                case "TgCamItem.setdGtinPq":
                    return p(0.6) ? 0L : 1L + (long) (r.nextDouble() * 99_999_999_999_999L);
                case "TgCamItem.setdCantProSer":
                    return q(0.03) ? SALTEAR : p(0.03) ? BigDecimal.ZERO : cantidad();
                case "TgCamItem.setcUniMed":
                    return q(0.03) ? SALTEAR : TcUniMed.values()[r.nextInt(UNIDADES_DE_LA_FOTO)];
                case "TgCamItem.setdDncpG":
                case "TgCamItem.setdDncpE":
                case "TgCamItem.setcPaisOrig":
                case "TgCamItem.setdInfItem":
                case "TgCamItem.setcRelMerc":
                case "TgCamItem.setdCDCAnticipo":
                    if (p(0.5)) {
                        return SALTEAR;
                    }
                    break;
                case "TgCamItem.setdCanQuiMer":
                case "TgCamItem.setdPorQuiMer":
                    return p(0.6) ? SALTEAR : cantidad();
                case "TgCamItem.setgValorItem":
                case "TgCamItem.setgCamIVA":
                    return q(0.06) ? SALTEAR : grupo(t);
                case "TgCamItem.setgRasMerc":
                    return p(0.6) ? SALTEAR : grupo(t);
                case "TgCamItem.setgVehNuevo":
                    return p(0.65) ? SALTEAR : grupo(t);
                // gValorItem
                case "TgValorItem.setdPUniProSer":
                    return q(0.03) ? SALTEAR : p(0.08) ? BigDecimal.ZERO : importe();
                case "TgValorItem.setdTiCamIt":
                    return p(0.3) ? SALTEAR : new BigDecimal(BigInteger.valueOf(60_000 + r.nextInt(30_000)), r.nextInt(5));
                case "TgValorItem.setgValorRestaItem":
                    return q(0.06) ? SALTEAR : grupo(t);
                // gValorRestaItem: dDescItem arranca en 0; null lo quita. En el modo completo los nulos de dDescItem y
                // dDescGloItem son raros: TotalsCalculator los multiplica sin guarda y el armado lanzaría casi siempre
                case "TgValorRestaItem.setdDescItem":
                    x = r.nextDouble();
                    return x < 0.15 * f ? null : x < 0.45 ? SALTEAR : importe();
                case "TgValorRestaItem.setdDescGloItem":
                    return q(0.45) ? SALTEAR : importe();
                case "TgValorRestaItem.setdAntPreUniIt":
                case "TgValorRestaItem.setdAntGloPreUniIt":
                    return p(0.45) ? SALTEAR : importe();
                // gCamIVA: las cuatro afectaciones, proporción y tasa; los calculados con un valor previo
                case "TgCamIVA.setiAfecIVA":
                    return q(0.03) ? SALTEAR : alguno((Class) t);
                case "TgCamIVA.setdPropIVA":
                    if (q(0.05)) {
                        return SALTEAR;
                    }
                    x = r.nextDouble();
                    return x < 0.45 ? new BigDecimal("100") : x < 0.6 ? new BigDecimal("50") : x < 0.7 ? new BigDecimal("30")
                            : x < 0.8 ? BigDecimal.ZERO : new BigDecimal(BigInteger.valueOf(r.nextInt(10001)), 2);
                case "TgCamIVA.setdTasaIVA":
                    if (q(0.05)) {
                        return SALTEAR;
                    }
                    x = r.nextDouble();
                    return x < 0.45 ? BigDecimal.TEN : x < 0.7 ? new BigDecimal("5") : x < 0.8 ? BigDecimal.ZERO
                            : x < 0.9 ? new BigDecimal("10.00") : new BigDecimal(BigInteger.valueOf(r.nextInt(2000)), 2);
                case "TgCamIVA.setdBasGravIVA":
                case "TgCamIVA.setdLiqIVAItem":
                case "TgCamIVA.setdBasExe":
                    return p(0.5) ? SALTEAR : importe();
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
                return p(0.3) ? 0 : 1 + r.nextInt(100_000_000);
            }
            if (t == BigDecimal.class) {
                return q(0.1) ? SALTEAR : importe();
            }
            if (t == LocalDate.class) {
                return q(0.1) ? SALTEAR : fecha();
            }
            if (SETTERS.containsKey(t)) {
                return q(0.1) ? SALTEAR : grupo(t);
            }
            throw new IllegalStateException("tipo no previsto en " + clave + ": " + t);
        }

        /** La lista de ítems: a veces nula, vacía o con un ítem nulo. */
        List<TgCamItem> items() throws ReflectiveOperationException {
            if (q(0.03)) {
                return null;
            }
            List<TgCamItem> l = new ArrayList<>();
            if (q(0.03)) {
                return l;
            }
            int n = 1 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                l.add(q(0.04) ? null : (TgCamItem) grupo(TgCamItem.class));
            }
            return l;
        }
    }

    /** Un documento generado: número, semilla, modo, base y el DE armado (sin generar su XML). */
    record Generado(int indice, long semilla, String modo, String base, DocumentoElectronico de) {
    }

    /**
     * Arma el documento {@code i}: base, en el modo libre {@code iTiDE}, {@code iTiOpe} y los datos de {@code gOpeCom}
     * al azar, y un {@code gDtipDE} nuevo armado con sus setters.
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
        Generador g = new Generador(r, cubiertos, libre ? 1 : FACTOR_COMPLETO, de.getgDtipDE());
        if (libre) {
            TTiDE iTiDE = g.p(0.04) ? null : g.p(0.2) ? TTiDE.AUTOFACTURA_ELECTRONICA
                    : g.p(0.2) ? TTiDE.NOTA_DE_REMISION_ELECTRONICA : g.alguno(TTiDE.class);
            TiTiOpe iTiOpe = g.p(0.04) ? null : g.p(0.3) ? TiTiOpe.B2G : g.alguno(TiTiOpe.class);
            if (de.getgTimb() != null) {
                de.getgTimb().setiTiDE(iTiDE);
            }
            TdDatGralOpe dg = de.getgDatGralOpe();
            TgDatRec dr = dg == null ? null : dg.getgDatRec();
            if (dr != null) {
                dr.setiTiOpe(iTiOpe);
            }
            if (dg != null) {
                if (g.p(0.05)) {
                    dg.setgOpeCom(null);
                } else {
                    if (dg.getgOpeCom() == null) {
                        dg.setgOpeCom(new TgOpeCom());
                    }
                    TgOpeCom oc = dg.getgOpeCom();
                    oc.setiTImp(g.p(0.12) ? null : g.p(0.2) ? TTImp.ISC : g.alguno(TTImp.class));
                    oc.setdCondTiCam(g.p(0.25) ? null : g.p(0.6) ? TdCondTiCam.POR_ITEM : TdCondTiCam.GLOBAL);
                    oc.setcMoneOpe(g.p(0.1) ? null : g.p(0.5) ? CMondT.PYG : g.p(0.5) ? CMondT.USD : g.alguno(CMondT.class));
                }
            }
        }
        TgDtipDE dt = (TgDtipDE) g.grupo(TgDtipDE.class);
        de.setgDtipDE(dt);
        return new Generado(i, semilla, libre ? "libre" : "completo", base.id(), de);
    }

    /** {@link #generar(int, List, Map)} sin anotar los setters. */
    static Generado generar(int i, List<SoporteValidacion.Fuente> bases) throws ReflectiveOperationException {
        return generar(i, bases, new TreeMap<>());
    }

    /**
     * La línea de la foto, con el formato de las de los lotes (a) y (b): {@code documento TAB semilla TAB modo TAB base
     * TAB iTiDE TAB resultado}, donde el resultado es {@code OK <sha256 del XML>} o {@code ERROR <error normalizado>}.
     */
    static String linea(Generado d, String resultado) {
        TTiDE it = d.de().getgTimb() == null ? null : d.de().getgTimb().getiTiDE();
        return d.indice() + "\t" + d.semilla() + "\t" + d.modo() + "\t" + d.base() + "\t" + (it == null ? "null" : it.getVal())
                + "\t" + resultado;
    }
}
