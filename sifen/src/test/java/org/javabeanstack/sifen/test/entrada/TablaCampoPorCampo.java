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
package org.javabeanstack.sifen.test.entrada;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNCDE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamSal;
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
import org.javabeanstack.sifen.core.fields.request.de.TgCuotas;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCred;
import org.javabeanstack.sifen.core.fields.request.de.TgPagTarCD;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;

/**
 * La «Tabla campo por campo» del diseño de la entrada neutra, en forma de datos (plan JBSENT, §5.2 y §5.4; diseño
 * {@code Jbs_sifen_entrada_neutra.md}, «Tabla campo por campo»), y el recorrido del grafo {@code Tg*} que usan el test
 * de cobertura de setters y la comparación grafo contra grafo.
 *
 * <p>Cada setter público de los 29 grupos y de la raíz ({@code DocumentoElectronico}) se identifica por su firma
 * ({@code TgCamItem.setdDncpG(String)}). Las listas de «Estructura», «Calculado» y «Excluido» son las del diseño, tal
 * cual; todo setter que no está en ellas es de «Entrada»: lo carga un método de la entrada. Cuenta del diseño:
 * <b>249</b> = 216 de entrada + 14 de estructura + 5 calculados + 14 excluidos.</p>
 *
 * <p><b>Alimentado por el conversor</b>: en alguna conversión, el getter del setter devuelve un valor distinto del de
 * una instancia recién creada del grupo. La comparación con la instancia nueva hace falta porque los getters de los
 * setters primitivos devuelven 0 sin cargar, y {@code TgTotSub.getRedondeo()} arranca en {@code true}. Las dos firmas de
 * {@code TgPagTarCD.setdCodAuOpe} comparten getter (la de {@code int} delega en la de {@code long}).</p>
 */
public final class TablaCampoPorCampo {

    /** Los 29 grupos del alcance y la raíz, en el orden de la tabla del diseño. */
    public static final List<Class<?>> CLASES = List.of(TdDatGralOpe.class, TgActEco.class, TgCamCond.class, TgCamDEAsoc.class,
            TgCamFE.class, TgCamItem.class, TgCamIVA.class, TgCamNCDE.class, TgCuotas.class, TgDatRec.class, TgDtipDE.class,
            TgEmis.class, TgOpeCom.class, TgOpeDE.class, TgPaConEIni.class, TgPagCheq.class, TgPagCred.class, TgPagTarCD.class,
            TgTimb.class, TgTotSub.class, TgValorItem.class, TgValorRestaItem.class, TgCamNRE.class, TgTransp.class,
            TgCamSal.class, TgCamEnt.class, TgVehTras.class, TgCamTrans.class, TgCamAE.class, DocumentoElectronico.class);

    /** «Estructura»: los crea el conversor según las reglas S1 a S15 (14). */
    public static final Set<String> ESTRUCTURA = Collections.unmodifiableSet(new LinkedHashSet<>(List.of(
            "TdDatGralOpe.setgOpeCom(TgOpeCom)",
            "TgCamItem.setgValorItem(TgValorItem)",
            "TgCamItem.setgCamIVA(TgCamIVA)",
            "TgDtipDE.setgCamFE(TgCamFE)",
            "TgDtipDE.setgCamAE(TgCamAE)",
            "TgDtipDE.setgCamNCDE(TgCamNCDE)",
            "TgDtipDE.setgCamNRE(TgCamNRE)",
            "TgDtipDE.setgCamCond(TgCamCond)",
            "TgValorItem.setgValorRestaItem(TgValorRestaItem)",
            "DocumentoElectronico.setgOpeDE(TgOpeDE)",
            "DocumentoElectronico.setgTimb(TgTimb)",
            "DocumentoElectronico.setgDatGralOpe(TdDatGralOpe)",
            "DocumentoElectronico.setgDtipDE(TgDtipDE)",
            "DocumentoElectronico.setgTotSub(TgTotSub)")));

    /** «Calculado»: los calcula el pipeline; la entrada no los tiene (5). */
    public static final Set<String> CALCULADO = Collections.unmodifiableSet(new LinkedHashSet<>(List.of(
            "TgCamIVA.setdBasGravIVA(BigDecimal)",
            "TgCamIVA.setdLiqIVAItem(BigDecimal)",
            "TgCamIVA.setdBasExe(BigDecimal)",
            "DocumentoElectronico.setId(String)",
            "DocumentoElectronico.setEnlaceQR(String)")));

    /** «Excluido»: fuera de alcance; se completan con {@code Tg*} sobre lo que devuelve {@code toDocument} (14). */
    public static final Set<String> EXCLUIDO = Collections.unmodifiableSet(new LinkedHashSet<>(List.of(
            "TgCamDEAsoc.setdNumComRet(String)",
            "TgCamDEAsoc.setdNumResCF(String)",
            "TgCamDEAsoc.setdRucFus(String)",
            "TgCamFE.setgCompPub(TgCompPub)",
            "TgCamItem.setdDncpG(String)",
            "TgCamItem.setdDncpE(String)",
            "TgCamItem.setgRasMerc(TgRasMerc)",
            "TgCamItem.setgVehNuevo(TgVehNuevo)",
            "TgDtipDE.setgCamEsp(TgCamEsp)",
            "TgEmis.setgRespDE(TgRespDE)",
            "TgOpeCom.setgOblAfeList(List)",
            "DocumentoElectronico.setupDE(GenerationCtx,SOAPElement,SifenConfig)",
            "DocumentoElectronico.setupDE(GenerationCtx,SOAPElement,SifenConfig,String)",
            "DocumentoElectronico.setgCamGen(TgCamGen)")));

    /**
     * Setters de «Entrada» que cargan <b>el mismo dato</b> que otro y que el conversor no usa (columna «Cómo se carga»
     * del diseño): cuentan como alimentados si lo está su par.
     * <ul>
     * <li>{@code DocumentoElectronico.setRedondeo(Boolean)}: «el mismo dato que {@code TgTotSub.setRedondeo}»; es un
     * atajo sin getter.</li>
     * <li>{@code TgPagTarCD.setdCodAuOpe(int)}: «el conversor usa la firma {@code long}»; la de {@code int} delega en
     * ella.</li>
     * </ul>
     */
    public static final Map<String, String> MISMO_DATO = Map.of(
            "DocumentoElectronico.setRedondeo(Boolean)", "TgTotSub.setRedondeo(Boolean)",
            "TgPagTarCD.setdCodAuOpe(int)", "TgPagTarCD.setdCodAuOpe(long)");

    private TablaCampoPorCampo() {
    }

    /**
     * La firma de un setter, como la escribe esta tabla.
     *
     * @param clase la clase que lo declara.
     * @param m el método.
     * @return {@code Clase.setX(Tipo,…)} con los nombres simples de los tipos.
     */
    public static String firma(Class<?> clase, Method m) {
        StringBuilder sb = new StringBuilder(clase.getSimpleName()).append('.').append(m.getName()).append('(');
        Class<?>[] p = m.getParameterTypes();
        for (int i = 0; i < p.length; i++) {
            sb.append(i == 0 ? "" : ",").append(p[i].getSimpleName());
        }
        return sb.append(')').toString();
    }

    /**
     * Los setters públicos {@code void} que declara cada clase (como el {@code grep -c 'public void set'} del diseño:
     * también los dos {@code setupDE}; no {@code setupSOAPElements}, que devuelve el mensaje).
     *
     * @param clases las clases.
     * @return firma del setter → método, en orden.
     */
    public static Map<String, Method> setters(Collection<Class<?>> clases) {
        Map<String, Method> m = new LinkedHashMap<>();
        for (Class<?> c : clases) {
            Method[] metodos = c.getDeclaredMethods();
            Arrays.sort(metodos, (a, b) -> firma(c, a).compareTo(firma(c, b)));
            for (Method x : metodos) {
                if (Modifier.isPublic(x.getModifiers()) && !x.isSynthetic() && x.getName().startsWith("set")
                        && x.getReturnType() == void.class) {
                    m.put(firma(c, x), x);
                }
            }
        }
        return m;
    }

    /**
     * Los setters de «Estructura», «Calculado» y «Excluido» juntos: lo que no carga un método de la entrada.
     *
     * @return conjunto inmutable.
     */
    public static Set<String> noEntrada() {
        Set<String> s = new LinkedHashSet<>(ESTRUCTURA);
        s.addAll(CALCULADO);
        s.addAll(EXCLUIDO);
        return Collections.unmodifiableSet(s);
    }

    /**
     * El getter de un setter de un solo parámetro ({@code setX} → {@code getX} o {@code isX}), o {@code null}.
     *
     * @param setter el setter.
     * @return el getter, o {@code null} si no tiene (o si el setter tiene más de un parámetro).
     */
    public static Method getter(Method setter) {
        if (setter.getParameterCount() != 1) {
            return null;
        }
        String resto = setter.getName().substring(3);
        for (String prefijo : new String[] {"get", "is"}) {
            try {
                Method g = setter.getDeclaringClass().getMethod(prefijo + resto);
                if (g.getParameterCount() == 0) {
                    return g;
                }
            } catch (NoSuchMethodException e) {
                // sigue con el otro prefijo
            }
        }
        return null;
    }

    /**
     * Lo que devuelve el getter en una instancia recién creada del grupo (el valor «sin cargar»).
     *
     * @param getter el getter.
     * @return el valor de la instancia nueva.
     */
    private static Object valorNuevo(Method getter) {
        try {
            Object nuevo = getter.getDeclaringClass().getDeclaredConstructor().newInstance();
            return getter.invoke(nuevo);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No se puede crear " + getter.getDeclaringClass().getSimpleName(), e);
        }
    }

    private static Object leer(Method getter, Object o) {
        try {
            return getter.invoke(o);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(getter + " lanzó " + e.getCause(), e);
        }
    }

    /**
     * Los setters alimentados en uno o más documentos: los que, en alguna instancia de su grupo alcanzable desde la
     * raíz, tienen el getter con un valor distinto del de una instancia nueva.
     *
     * @param clases las clases del grafo que se recorren.
     * @param documentos los documentos (tal como los devuelve {@code toDocument}, antes de generar el XML).
     * @return las firmas alimentadas.
     */
    public static Set<String> alimentados(Collection<Class<?>> clases, Collection<?> documentos) {
        Map<String, Method> setters = setters(clases);
        Map<Method, Object> nuevos = new IdentityHashMap<>();
        Set<String> alimentados = new TreeSet<>();
        Map<Object, Boolean> vistos = new IdentityHashMap<>();
        List<Object> pendientes = new ArrayList<>(documentos);
        while (!pendientes.isEmpty()) {
            Object o = pendientes.remove(pendientes.size() - 1);
            if (o == null || vistos.put(o, Boolean.TRUE) != null || !clases.contains(o.getClass())) {
                continue;
            }
            for (Map.Entry<String, Method> e : setters.entrySet()) {
                if (e.getValue().getDeclaringClass() != o.getClass()) {
                    continue;
                }
                Method g = getter(e.getValue());
                if (g == null) {
                    continue;
                }
                Object valor = leer(g, o);
                Object nuevo = nuevos.computeIfAbsent(g, TablaCampoPorCampo::valorNuevo);
                if (valor != null && !valor.equals(nuevo)) {
                    alimentados.add(e.getKey());
                }
                if (valor instanceof Collection<?> lista) {
                    pendientes.addAll(lista);
                } else if (valor != null) {
                    pendientes.add(valor);
                }
            }
        }
        for (Map.Entry<String, String> a : MISMO_DATO.entrySet()) {
            if (setters.containsKey(a.getKey()) && alimentados.contains(a.getValue())) {
                alimentados.add(a.getKey());
            }
        }
        return alimentados;
    }

    /**
     * Los setters sin destino: ni alimentados ni declarados en «Estructura», «Calculado» o «Excluido». Es la regla de
     * §5.4; separada para que su test negativo pueda pasarle otra clase.
     *
     * @param setters las firmas de los setters que hay.
     * @param declarados las firmas declaradas que no son de entrada.
     * @param alimentados las firmas que alimenta el conversor.
     * @return las firmas sin destino, en orden.
     */
    public static List<String> sinDestino(Collection<String> setters, Set<String> declarados, Set<String> alimentados) {
        List<String> l = new ArrayList<>();
        for (String s : setters) {
            if (!declarados.contains(s) && !alimentados.contains(s)) {
                l.add(s);
            }
        }
        return l;
    }

    /**
     * El grafo como mapa ruta → valor, solo con los setters indicados (para la comparación grafo contra grafo). Una
     * ruta de un grupo vale {@code "{TgX}"} (está presente); una lista vacía y una nula no dejan ninguna entrada
     * (regla «lista nula ≡ lista vacía», S6, S8, S9 y S11); los elementos de una lista se numeran
     * ({@code gDtipDE.gCamItem[0].dCantProSer}).
     *
     * @param raiz el documento.
     * @param comparados las firmas de los setters que se comparan.
     * @return el mapa, en orden de recorrido.
     */
    public static Map<String, Object> aplanar(Object raiz, Set<String> comparados) {
        Map<String, Object> m = new LinkedHashMap<>();
        aplanar(raiz, "", setters(CLASES), comparados, m);
        return m;
    }

    private static void aplanar(Object o, String prefijo, Map<String, Method> setters, Set<String> comparados, Map<String, Object> m) {
        for (Map.Entry<String, Method> e : setters.entrySet()) {
            if (e.getValue().getDeclaringClass() != o.getClass() || !comparados.contains(e.getKey())) {
                continue;
            }
            Method g = getter(e.getValue());
            if (g == null) {
                continue;
            }
            Object valor = leer(g, o);
            String nombre = e.getValue().getName().substring(3);
            if (valor instanceof List<?> lista) {
                String base = prefijo + (nombre.endsWith("List") ? nombre.substring(0, nombre.length() - 4) : nombre);
                for (int i = 0; i < lista.size(); i++) {
                    Object x = lista.get(i);
                    String ruta = base + "[" + i + "]";
                    if (x != null && CLASES.contains(x.getClass())) {
                        m.put(ruta, "{" + x.getClass().getSimpleName() + "}");
                        aplanar(x, ruta + ".", setters, comparados, m);
                    } else {
                        m.put(ruta, x);
                    }
                }
            } else if (valor != null && CLASES.contains(valor.getClass())) {
                m.put(prefijo + nombre, "{" + valor.getClass().getSimpleName() + "}");
                aplanar(valor, prefijo + nombre + ".", setters, comparados, m);
            } else {
                m.put(prefijo + nombre, valor);
            }
        }
    }
}
