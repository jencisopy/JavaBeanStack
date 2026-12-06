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
package org.javabeanstack.sifen.internal.response;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.xml.XmlReaders;
import org.w3c.dom.Node;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Clase base heredada por las clases utilizadas como parte de las respuestas a las peticiones, y también
 * por el modelo de entrada ({@code DocumentoElectronico}, {@code EventosDE} y los grupos {@code Tg*}/{@code Tr*}).
 *
 * <p>Es de un paquete interno ({@code internal.*}: «no utilizar»), pero es la superclase de los
 * {@code Respuesta*} deprecados en favor de {@link org.javabeanstack.sifen.ISifenClient} (D42) y de los tipos de
 * respuesta que ellos exponen. Por eso, como excepción a lo interno, su firma pública
 * ({@link #setValueFromChildNode(Node)}) se mantiene sin cambios en toda la línea 2.x, sin {@code @Deprecated}
 * (decisión del usuario ESC-36, I8-35). No es contrato v1 ni se retira con lo deprecado: el modelo de entrada,
 * que sí es contrato, también la extiende.</p>
 *
 * <p>Desde §7.2.4 (plan JBSSIF, Fase 7, I7-75) la clase deja de ser abstracta: {@link #setValueFromChildNode(Node)}
 * despacha a la lectura de {@code internal.xml}. Una instancia de la base misma no tiene lectura registrada y su
 * {@code setValueFromChildNode} lanza {@code JBS-INT-00}.</p>
 */
public class SifenObjectBase {
    /** Lo que guardan {@link #internalDerived()} y {@link #internalDerived(Object)}; ver allí. */
    private Object derived;
    /**
     * La carga cruda en curso, o {@code null} si no hay ninguna (I7-73). Solo la tocan {@link #internalRaw} e
     * {@link #internalRawOr}.
     */
    private RawLoad raw;

    /**
     * Una carga cruda (I7-73, «Mecanismo de la carga cruda»): el hilo que la abrió, el valor tal como vino del XML y
     * si ya se entregó.
     */
    private static final class RawLoad {
        /** El hilo que abrió la carga: solo a él se le entrega el valor. */
        final Thread owner;
        /** El valor tal como vino del XML; puede ser {@code null}. */
        final Object value;
        /** Ya se entregó, o la carga terminó. */
        boolean taken;

        RawLoad(Thread owner, Object value) {
            this.owner = owner;
            this.value = value;
        }
    }

    /**
     * Carga uno de los hijos del elemento de este objeto. Deja de ser abstracto en §7.2.4 (plan JBSSIF, Fase 7,
     * I7-75; D60 del ADR {@code Jbs_sifen_arquitectura.md}): despacha al {@code readChild} de la clase {@code Xml}
     * registrada en {@code internal.xml.XmlReaders} para la clase de este objeto o, si no está, para la primera
     * superclase registrada. La firma no cambia (ESC-36).
     *
     * <p>Desde el renglón 4 de §7.2.4 la tabla tiene todo el modelo y ninguna clase de la librería redefine este
     * método, salvo {@code TgResProc} y {@code TxContRuc}, que lo redefinen sin {@code throws} y llaman a este (G5).
     * Una subclase de afuera que lo redefina sigue leyendo con su redefinición.</p>
     *
     * @param value el elemento hijo.
     * @throws SifenException {@code JBS-INT-00} si la clase no tiene lectura registrada; si no, lo que lance la
     *                        lectura del hijo.
     */
    public void setValueFromChildNode(Node value) throws SifenException {
        XmlReaders.readChild(this, value);
    }

    /**
     * Valores calculados o leídos del XML que el modelo no guarda en campos propios (plan JBSSIF, Fase 7, paso (c0) de
     * §7.2.3; D60 del ADR {@code Jbs_sifen_arquitectura.md}): un resultado inmutable de {@code internal.calc}. Hoy lo
     * usan {@code TgTotSub} ({@code DETotals}), {@code TgValorItem} ({@code ValorItemAmounts}) y
     * {@code TgValorRestaItem} ({@code ValorRestaItemAmounts}), cuyos getters leen de acá. No es contrato: es de un
     * paquete interno y se retira en la 3.0.
     *
     * @return el objeto guardado, o {@code null} si no se guardó ninguno.
     */
    public final Object internalDerived() {
        return derived;
    }

    /**
     * Reemplaza el objeto que devuelve {@link #internalDerived()}. No valida el tipo: un getter que encuentra
     * {@code null} o un objeto que no es el suyo contesta lo mismo que un objeto recién creado.
     *
     * @param derived el resultado inmutable de {@code internal.calc}; puede ser {@code null}.
     */
    public final void internalDerived(Object derived) {
        this.derived = derived;
    }

    /**
     * Carga un dato por su setter con el valor tal como vino del XML, sin que el setter lo normalice (plan JBSSIF,
     * Fase 7, §7.2.4, I7-73; Q60 (a); ADR {@code Jbs_sifen_arquitectura.md}, «I7-73 — Mecanismo de la carga cruda»).
     * Lo llama {@code internal.xml}, y solo para los 14 datos cuyo setter rellena con ceros o no admite el valor.
     * Interno: no es contrato y se retira en §7.3 (con R48 e I12-02) o con la base.
     *
     * <ul>
     * <li>Deja {@code raw} pendiente, corre {@code setter} y, en un {@code finally}, cierra la carga y repone la que
     * hubiera antes. El setter recibe {@code raw} en su primera llamada a {@link #internalRawOr}.</li>
     * <li>Una excepción de {@code setter} sale tal cual; después de ella, el setter llamado a mano vuelve a
     * normalizar.</li>
     * <li>La conversión del texto va antes, en quien llama: una conversión que falla sale sin abrir la carga.</li>
     * </ul>
     *
     * @param raw    el valor tal como vino del XML, ya convertido al tipo del campo; puede ser {@code null}.
     * @param setter la llamada a <b>un</b> setter, el del dato que se carga.
     * @throws NullPointerException si {@code setter} es {@code null}, antes de abrir la carga.
     */
    public final void internalRaw(Object raw, Runnable setter) {
        Objects.requireNonNull(setter, "setter");
        RawLoad previous = this.raw;
        RawLoad mine = new RawLoad(Thread.currentThread(), raw);
        this.raw = mine;
        try {
            setter.run();
        } finally {
            mine.taken = true;
            this.raw = previous;
        }
    }

    /**
     * Lo llama el setter de uno de los 14 datos de I7-73 con su expresión de hoy: devuelve el valor pendiente si hay
     * una carga cruda en curso ({@link #internalRaw}) y, si no, {@code normalized}. Interno: no es contrato y se
     * retira en §7.3 o con la base.
     *
     * <ul>
     * <li>Fuera de una carga devuelve {@code normalized}: para quien usa el modelo, el setter hace lo de siempre.</li>
     * <li>El valor pendiente se entrega una sola vez, y solo al hilo que abrió la carga; una segunda llamada, o la de
     * otro hilo, recibe {@code normalized}.</li>
     * <li>Un valor pendiente nulo se entrega como {@code null}. Uno que no es del tipo pedido no se entrega ni se
     * consume: devuelve {@code normalized}, sin lanzar.</li>
     * </ul>
     *
     * @param <T>        el tipo del campo.
     * @param type       el tipo del campo ({@code String.class}, {@code Long.class}).
     * @param normalized lo que asigna hoy el setter.
     * @return el valor pendiente o {@code normalized}.
     */
    protected final <T> T internalRawOr(Class<T> type, T normalized) {
        RawLoad r = this.raw;
        if (r == null || r.taken || r.owner != Thread.currentThread()) {
            return normalized;
        }
        if (r.value != null && !type.isInstance(r.value)) {
            return normalized;
        }
        r.taken = true;
        return type.cast(r.value);
    }

    /**
     * Guarda un dato que la clase no tiene en un campo, leído del XML o dejado por el armado ({@code dDVId},
     * {@code signedXml}; plan JBSSIF, Fase 7, §7.2.4, I7-74, y §7.2.6, I7-121; D60 del ADR). Lo llaman
     * {@code internal.xml} e {@code internal.facade}. Interno: no es contrato y se retira con la base, en la 3.0.
     *
     * <ul>
     * <li>El almacén es lo que devuelve {@link #internalDerived()}: un {@code Map<String, Object>} inmutable, ordenado
     * por nombre (así su {@code toString()} no depende del orden de la carga). Cada llamada lo reemplaza por una copia
     * con el dato cambiado: la base no gana otro campo.</li>
     * <li>La clave es el nombre del campo de hoy, el que nombra el getter ({@code dFecProc}, {@code id}).</li>
     * <li>{@code value == null} quita el dato.</li>
     * <li>Una clase guarda en la base su resultado de {@code internal.calc} <b>o</b> sus datos leídos, nunca las dos
     * cosas: si {@link #internalDerived()} tiene un objeto que no es el almacén, se reemplaza por un almacén nuevo.</li>
     * </ul>
     *
     * @param field el nombre del campo; no puede ser {@code null}.
     * @param value el dato tal como lo dejan la lectura o el armado; {@code null} lo quita.
     * @throws NullPointerException si {@code field} es {@code null}.
     */
    public final void internalStore(String field, Object value) {
        Objects.requireNonNull(field, "field");
        Map<String, Object> copy = new TreeMap<>();
        if (derived instanceof Map<?, ?> stored) {
            for (Map.Entry<?, ?> e : stored.entrySet()) {
                if (e.getKey() instanceof String key && e.getValue() != null) {
                    copy.put(key, e.getValue());
                }
            }
        }
        if (value == null) {
            copy.remove(field);
        } else {
            copy.put(field, value);
        }
        this.derived = Collections.unmodifiableMap(copy);
    }

    /**
     * Un dato guardado por {@link #internalStore} (plan JBSSIF, Fase 7, §7.2.4, I7-74). Lo llama el getter de la
     * clase, que con {@code null} contesta lo mismo que un objeto recién creado. Interno: no es contrato y se retira
     * con la base, en la 3.0.
     *
     * @param <T>   el tipo del dato.
     * @param field el nombre del campo.
     * @param type  el tipo del dato.
     * @return el dato, o {@code null} si no está, si es de otro tipo, si la base no tiene almacén o si
     * {@code field} es {@code null}. Con el almacén de {@link #internalStore} no lanza. Con un mapa ajeno puesto por
     * {@link #internalDerived(Object)} (por ejemplo, un {@code TreeMap} cuyas claves no son {@code String}), su
     * {@code get} puede lanzar {@code ClassCastException}; la librería no pone mapas ajenos (§7.3.3, M7-51).
     */
    protected final <T> T internalRead(String field, Class<T> type) {
        if (field != null && derived instanceof Map<?, ?> stored) {
            Object value = stored.get(field);
            if (type.isInstance(value)) {
                return type.cast(value);
            }
        }
        return null;
    }
}