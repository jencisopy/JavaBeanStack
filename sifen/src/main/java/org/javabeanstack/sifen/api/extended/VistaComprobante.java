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
package org.javabeanstack.sifen.api.extended;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;

/**
 * Lo que recibe el gestor de eventos de la entrada en {@link IGestorComprobante#beforeBuild(VistaComprobante)} (D44):
 * el comprobante completo para leer y la escritura acotada por el techo y la política. La crea la librería; no
 * tiene constructor público.
 *
 * <p><b>Leer.</b> {@link #getComprobante()} es el comprobante ya construido con lo que cargó el integrador: normalizado, con
 * sus valores por omisión y sus valores no admitidos, con objetos completos. No cambia con lo que el gestor escribe.
 * {@link #get(String)} da el valor de un campo del techo tal como va quedando.</p>
 *
 * <p><b>Escribir.</b> {@link #set(String, String)} deja un valor y {@link #clear(String)} deja el campo sin cargar. Lo
 * escrito primero se normaliza como una carga ({@code trim()}; vacío es «no cargado») y después se controla el permiso:
 * {@code clear(ruta)}, {@code set(ruta, null)} y {@code set(ruta, "   ")} son lo mismo, un vaciado. <b>Nunca
 * lanza</b>: una escritura que no se puede hacer se ignora y queda como un {@link Ajuste}
 * {@code IGNORADO_NO_PERMITIDO} con uno de estos motivos, evaluados en este orden (vale el primero):</p>
 *
 * <ol>
 *   <li>«La ruta no existe.»: no es una ruta de la entrada, es nula, o trae {@code []} o un índice con cero a la
 *       izquierda.</li>
 *   <li>«La ruta está fuera del techo: la librería no deja modificar este dato.»: un importe, el RUC, una fecha…</li>
 *   <li>«El objeto no está cargado.»: el receptor, el emisor, el transporte o su salida no están, o el índice está
 *       fuera de rango.</li>
 *   <li>«El campo tiene un valor no admitido: no se puede vaciar ni reemplazar.»: el gestor no sirve para esconder un
 *       dato mal cargado (D26).</li>
 *   <li>«Este campo solo se puede vaciar.»: un {@code set} con valor en {@code emisor.nombreFantasia},
 *       {@code receptor.numeroCasa} o {@code receptor.ubicacion}.</li>
 *   <li>«La política no permite modificar este campo.»</li>
 *   <li>«La política solo permite vaciar este campo.»: un {@code set} con valor en un {@code campoSoloVaciado}.</li>
 *   <li>«No se puede vaciar en este documento (remisión u operación con el exterior).»: la dirección del receptor, su
 *       número de casa o su ubicación en la remisión o en B2F.</li>
 * </ol>
 *
 * <p><b>Rutas.</b> Las de la entrada, con índice decimal desde 0 y sin ceros a la izquierda
 * ({@code transporte.entregas[0].telefono}). Las del techo están en {@link PoliticaComprobante#getTecho()}, con
 * {@code []}.</p>
 *
 * <p>La vista se <b>cierra</b> cuando {@code beforeBuild} termina, por la vía que sea: las escrituras posteriores se
 * ignoran, sin anotar, e {@link #isPermitido(String)} da {@code false}. Sus métodos están sincronizados con ese
 * cierre. El gestor no debe guardar la vista.</p>
 */
@Provisional
public final class VistaComprobante {
    /** M1. */
    static final String M1 = "La ruta no existe.";
    /** M2. */
    static final String M2 = "La ruta está fuera del techo: la librería no deja modificar este dato.";
    /** M3. */
    static final String M3 = "El objeto no está cargado.";
    /** M4. */
    static final String M4 = "El campo tiene un valor no admitido: no se puede vaciar ni reemplazar.";
    /** M5. */
    static final String M5 = "Este campo solo se puede vaciar.";
    /** M6. */
    static final String M6 = "La política no permite modificar este campo.";
    /** M7. */
    static final String M7 = "La política solo permite vaciar este campo.";
    /** M8. */
    static final String M8 = "No se puede vaciar en este documento (remisión u operación con el exterior).";

    /** Lo escrito sobre una ruta: el último valor aplicado y los intentos ignorados, por motivo. */
    private static final class Registro {
        private boolean aplicado;
        private Object valor;
        private final Map<String, Object[]> ignorados = new LinkedHashMap<>();
    }

    /**
     * Lo que quedó al cerrar la vista.
     *
     * @param cambios por ruta de la vista, el valor final de cada campo que cambió respecto del paso 1, en el orden de
     *                la primera escritura.
     * @param ajustes los ajustes, en su orden.
     */
    record Escritura(Map<String, Object> cambios, List<Ajuste> ajustes) {
    }

    private final Comprobante comprobante;
    private final PoliticaComprobante politica;
    private final Map<String, Registro> registros = new LinkedHashMap<>();
    /** Sincroniza las escrituras con el cierre (paso 3). */
    private final Object candado = new Object();
    private boolean cerrada;

    /**
     * La crea {@code Comprobante.Builder.build()} con el comprobante del paso 1.
     *
     * @param comprobante el comprobante del paso 1.
     * @param politica la política del documento.
     */
    VistaComprobante(Comprobante comprobante, PoliticaComprobante politica) {
        this.comprobante = comprobante;
        this.politica = politica;
    }

    /**
     * Devuelve el comprobante completo, tal como se cargó: normalizado, con sus valores por omisión y sus valores no
     * admitidos. Es de solo lectura y no cambia con lo que el gestor escribe.
     *
     * @return el comprobante.
     */
    public Comprobante getComprobante() {
        return comprobante;
    }

    /**
     * Devuelve el valor actual de un campo del techo, con lo que el gestor ya escribió en este evento: un
     * {@code String}, el {@code Integer} de {@code receptor.numeroCasa} o la {@link Ubicacion} de
     * {@code receptor.ubicacion}.
     *
     * @param ruta la ruta, con índice.
     * @return el valor; {@code null} si el campo está sin cargar, si la ruta es nula, no existe o no es del techo, o si
     *         su objeto no está cargado. Nunca lanza.
     */
    public Object get(String ruta) {
        synchronized (candado) {
            String forma = Techo.forma(ruta);
            if (Techo.fila(forma) == null) {
                return null;
            }
            Registro r = registros.get(ruta);
            if (r != null && r.aplicado) {
                return r.valor;
            }
            return Techo.leer(comprobante, forma, Techo.indice(ruta));
        }
    }

    /**
     * Devuelve si un {@code set(ruta, valor)} con un texto no vacío se aplicaría ahora: la ruta es del techo y admite
     * asignar, la política la tiene como {@code campo}, el objeto está cargado y el campo no tiene un valor no
     * admitido. Para vaciar no hay consulta: se llama a {@link #clear(String)} y, si no se puede, queda anotado.
     *
     * @param ruta la ruta, con índice.
     * @return {@code true} si se aplicaría; {@code false} si la ruta es nula o no existe, o si la vista ya se cerró.
     *         Nunca lanza.
     */
    public boolean isPermitido(String ruta) {
        synchronized (candado) {
            return !cerrada && motivo(ruta, false) == null;
        }
    }

    /**
     * Deja un valor en un campo del techo. El valor se normaliza como una carga ({@code trim()}); nulo o vacío es un
     * vaciado, como {@link #clear(String)}. Nunca lanza: si no se puede, se ignora y se anota.
     *
     * @param ruta la ruta, con índice.
     * @param valor el valor.
     */
    public void set(String ruta, String valor) {
        escribir(ruta, Valores.texto(valor));
    }

    /**
     * Deja un campo del techo sin cargar. En {@code receptor.ubicacion} vacía la ubicación entera. Nunca lanza: si no
     * se puede, se ignora y se anota.
     *
     * <p>Vaciar un campo que ya está vacío pasa igual por los controles: con una política que no lo permite, o en la
     * remisión y en B2F sobre la dirección del receptor, su número de casa o su ubicación, deja un ajuste
     * {@code IGNORADO_NO_PERMITIDO} aunque no hubiera nada que vaciar. Si se puede, no deja ningún ajuste (el valor
     * no cambió).</p>
     *
     * @param ruta la ruta, con índice.
     */
    public void clear(String ruta) {
        escribir(ruta, null);
    }

    /**
     * Si un vaciado de la ruta se aplicaría ahora. Es de paquete: la usa {@code GestorFlexible} para no dejar la
     * dirección a medias (F2); la API pública no tiene esta consulta.
     *
     * @param ruta la ruta, con índice.
     * @return {@code true} si {@code clear(ruta)} se aplicaría.
     */
    boolean isVaciable(String ruta) {
        synchronized (candado) {
            return !cerrada && motivo(ruta, true) == null;
        }
    }

    private void escribir(String ruta, String valor) {
        synchronized (candado) {
            if (cerrada) {
                return;
            }
            Object antes = get(ruta);
            String motivo = motivo(ruta, valor == null);
            Registro r = registros.computeIfAbsent(ruta, k -> new Registro());
            if (motivo == null) {
                r.aplicado = true;
                r.valor = valor;
                return;
            }
            Object[] ignorado = r.ignorados.get(motivo);
            if (ignorado == null) {
                r.ignorados.put(motivo, new Object[] {antes, valor});
            } else {
                ignorado[1] = valor;
            }
        }
    }

    /**
     * El motivo por el que no se puede escribir, en el orden de la tabla.
     *
     * @param ruta la ruta de la vista.
     * @param vaciar si la escritura, ya normalizada, es un vaciado.
     * @return el texto del motivo, o {@code null} si se puede.
     */
    private String motivo(String ruta, boolean vaciar) {
        String forma = Techo.forma(ruta);
        if (forma == null || !Rutas.existe(forma)) {
            return M1;
        }
        Techo.Fila fila = Techo.fila(forma);
        if (fila == null) {
            return M2;
        }
        if (!Techo.cargado(comprobante, forma, Techo.indice(ruta))) {
            return M3;
        }
        if (Techo.noAdmitido(comprobante, ruta)) {
            return M4;
        }
        if (!vaciar && fila.soloVaciar()) {
            return M5;
        }
        PoliticaComprobante.Nivel nivel = politica.nivel(forma);
        if (nivel == PoliticaComprobante.Nivel.NINGUNO) {
            return M6;
        }
        if (!vaciar && nivel == PoliticaComprobante.Nivel.SOLO_VACIAR) {
            return M7;
        }
        if (vaciar && fila.excepcion() && Techo.direccionObligatoria(comprobante)) {
            return M8;
        }
        return null;
    }

    /**
     * Cierra la vista y copia lo escrito, en una sola operación (paso 3). Lo que se escriba después no entra.
     *
     * @return los cambios y los ajustes: un ajuste por ruta para lo aplicado, con el efecto neto (ninguno si el valor
     *         final es el de antes), y uno por ruta y motivo para lo ignorado; las rutas por su primera escritura y,
     *         dentro de una ruta, primero lo aplicado.
     */
    Escritura cerrar() {
        synchronized (candado) {
            return cerrarSincronizado();
        }
    }

    private Escritura cerrarSincronizado() {
        cerrada = true;
        Map<String, Object> cambios = new LinkedHashMap<>();
        List<Ajuste> ajustes = new ArrayList<>();
        for (Map.Entry<String, Registro> e : registros.entrySet()) {
            String ruta = e.getKey();
            Registro r = e.getValue();
            if (r.aplicado) {
                Object antes = Techo.leer(comprobante, Techo.forma(ruta), Techo.indice(ruta));
                if (!Objects.equals(antes, r.valor)) {
                    cambios.put(ruta, r.valor);
                    ajustes.add(Ajuste.aplicado(ruta, antes, r.valor));
                }
            }
            for (Map.Entry<String, Object[]> i : r.ignorados.entrySet()) {
                ajustes.add(Ajuste.ignorado(ruta, i.getValue()[0], i.getValue()[1], i.getKey()));
            }
        }
        return new Escritura(Collections.unmodifiableMap(cambios), List.copyOf(ajustes));
    }

    /**
     * Cierra la vista sin copiar nada: el gestor lanzó una excepción y se descarta lo escrito (D47).
     */
    void descartar() {
        synchronized (candado) {
            cerrada = true;
            registros.clear();
        }
    }
}
