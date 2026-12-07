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
package org.javabeanstack.sifen.api.entrada;

import java.security.SecureRandom;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.javabeanstack.sifen.internal.util.SifenUtil;

/**
 * Funciones comunes de la entrada neutra (plan JBSENT, Fase 2): textos (N4), ceros a la izquierda (N1), DV
 * calculado, código de seguridad al azar y copias inmodificables. No es parte del contrato (package-private) y no
 * lanza: toda operación que puede fallar está protegida (D43).
 */
final class Valores {
    /** Zona horaria de las fechas del documento (N3); propia del paquete para no depender de {@code core.validation}. */
    static final ZoneId ASUNCION = ZoneId.of("America/Asuncion");
    /** Mayor código de seguridad ({@code dCodSeg}): nueve dígitos. */
    private static final int MAX_CODIGO_SEGURIDAD = 999_999_999;

    private Valores() {
    }

    /**
     * Normaliza un texto (N4): {@code trim()}; vacío es «no cargado».
     *
     * @param valor el texto cargado.
     * @return el texto sin espacios a los costados, o {@code null} si es nulo o queda vacío.
     */
    static String texto(String valor) {
        if (valor == null) {
            return null;
        }
        String t = valor.trim();
        return t.isEmpty() ? null : t;
    }

    /**
     * Completa con ceros a la izquierda (N1) un texto que tiene solo dígitos y es más corto que {@code largo}. Un
     * texto con otro carácter o más largo pasa tal cual.
     *
     * @param valor el texto cargado (se normaliza con {@link #texto(String)}).
     * @param largo el largo del dato en el MT.
     * @return el texto normalizado, o {@code null} si no se cargó.
     */
    static String ceros(String valor, int largo) {
        String t = texto(valor);
        if (t == null || t.length() >= largo || !soloDigitos(t)) {
            return t;
        }
        StringBuilder sb = new StringBuilder(largo);
        for (int i = t.length(); i < largo; i++) {
            sb.append('0');
        }
        return sb.append(t).toString();
    }

    /**
     * Completa con ceros a la izquierda (N1) un número; un negativo pasa como texto, con su signo.
     *
     * @param valor el número cargado.
     * @param largo el largo del dato en el MT.
     * @return el texto normalizado, o {@code null} si no se cargó.
     */
    static String ceros(Integer valor, int largo) {
        return valor == null ? null : ceros(String.valueOf(valor), largo);
    }

    /**
     * Dice si el texto no está vacío y tiene solo dígitos ASCII.
     *
     * @param valor el texto.
     * @return {@code true} si son solo dígitos.
     */
    static boolean soloDigitos(String valor) {
        if (valor == null || valor.isEmpty()) {
            return false;
        }
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * Calcula el DV de un RUC con {@code SifenUtil.generateDv} (D29, D40).
     *
     * @param ruc el RUC sin DV ni guion.
     * @return el DV, o {@code null} si el RUC es nulo o no tiene solo dígitos.
     */
    static Integer dv(String ruc) {
        if (!soloDigitos(ruc) || ruc.length() > 20) {
            return null;
        }
        try {
            return Integer.valueOf(SifenUtil.generateDv(ruc));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Genera un código de seguridad al azar (D40): de 1 a 999.999.999, con ceros a la izquierda hasta 9 dígitos. Usa un
     * {@link SecureRandom} nuevo en cada llamada, como {@code SifenUtil.generateRandomNumber()}: sin estado estático en
     * el camino de {@code SifenClient} ({@code MultiCompanyClientTest}; plan JBSENT, Fase 3).
     *
     * @return el código, de nueve caracteres.
     */
    static String codigoSeguridad() {
        return ceros(new SecureRandom().nextInt(MAX_CODIGO_SEGURIDAD) + 1, 9);
    }

    /**
     * Copia una colección sin sus elementos nulos (los métodos de lista ignoran el elemento nulo).
     *
     * @param <T> el tipo de los elementos.
     * @param destino la lista donde se agregan.
     * @param origen la colección cargada; {@code null} no agrega nada.
     */
    static <T> void agregar(List<T> destino, Collection<? extends T> origen) {
        if (origen == null) {
            return;
        }
        for (T t : origen) {
            if (t != null) {
                destino.add(t);
            }
        }
    }

    /**
     * Copia inmodificable de una lista sin nulos.
     *
     * @param <T> el tipo de los elementos.
     * @param origen la lista.
     * @return la copia, vacía si {@code origen} es nulo.
     */
    static <T> List<T> lista(Collection<? extends T> origen) {
        List<T> l = new ArrayList<>();
        agregar(l, origen);
        return List.copyOf(l);
    }

    /**
     * Copia inmodificable de un mapa de valores no admitidos, en el orden de carga.
     *
     * @param origen el mapa.
     * @return la copia.
     */
    static Map<String, String> mapa(Map<String, String> origen) {
        if (origen == null || origen.isEmpty()) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(origen));
    }

    /**
     * Agrega al mapa {@code destino} los valores no admitidos de un objeto de la entrada, con el prefijo de su ruta.
     *
     * @param destino el mapa del objeto que contiene.
     * @param prefijo la ruta del objeto contenido ({@code items[2]}, {@code receptor}).
     * @param origen los valores no admitidos del objeto contenido.
     */
    static void conPrefijo(Map<String, String> destino, String prefijo, Map<String, String> origen) {
        if (origen == null) {
            return;
        }
        for (Map.Entry<String, String> e : origen.entrySet()) {
            destino.put(prefijo + "." + e.getKey(), e.getValue());
        }
    }

    /**
     * El nombre de una constante para el {@code toString} ({@code FACTURA_ELECTRONICA}), sin la descripción.
     *
     * @param valor la constante.
     * @return su {@code name()}, o {@code null}.
     */
    static String nombre(Enum<?> valor) {
        return valor == null ? null : valor.name();
    }

    /**
     * Las claves de los valores no admitidos para el {@code toString}: nunca los valores.
     *
     * @param noAdmitidos los valores no admitidos.
     * @return {@code ""} si no hay, o {@code ", noAdmitidos=[clave, ...]"}.
     */
    static String claves(Map<String, String> noAdmitidos) {
        return noAdmitidos.isEmpty() ? "" : ", noAdmitidos=" + noAdmitidos.keySet();
    }
}
