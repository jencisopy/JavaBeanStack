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

import org.javabeanstack.sifen.Provisional;

/**
 * Gestor de eventos de la entrada (D18, D44): un objeto opcional y externo que el integrador asigna con
 * {@code Comprobante.Builder.gestor(...)}, al estilo de los {@code onSetter} de los modelos de JavaBeanStack. Por omisión
 * no hay ninguno, y no hay uno global.
 *
 * <p>La librería lo llama <b>una vez</b>, dentro de {@code build()}, con un solo evento, {@link #beforeBuild}, después
 * de las normalizaciones y los valores por omisión. El gestor <b>lee todo</b> ({@link VistaComprobante#getComprobante()}) y
 * <b>escribe solo lo permitido</b>: los 15 campos del techo ({@link PoliticaComprobante#getTecho()}), acotados por la
 * política del documento ({@code Comprobante.Builder.politica(...)}). Lo que no se puede escribir se ignora y se anota;
 * nada lanza. La librería compara antes y después y deja un {@link Ajuste} por cada campo que el gestor cambió o quiso
 * cambiar, en {@link Comprobante#getAjustes()}: conviene registrarlos.</p>
 *
 * <p>No valida ni repite reglas: decide con su propia lógica, y la validación corre después, sobre lo que quedó. El
 * techo y la política protegen de errores, no de código hostil: un gestor corre con los permisos de la aplicación.</p>
 *
 * <p><b>Si el gestor lanza</b> cualquier excepción, {@code build()} no lanza: se descarta todo lo que había escrito, el
 * comprobante queda como se cargó y queda un único ajuste {@code GESTOR_FALLIDO}, con la clase de la excepción y sin su
 * mensaje. Al log va una línea en {@code WARN} con la clase del gestor y la de la excepción; el mensaje y la traza, en
 * {@code DEBUG}. Un {@code Error} de la JVM no se atrapa. Si la excepción es un {@code InterruptedException}, el hilo
 * conserva la marca de interrupción.</p>
 *
 * <p><b>Contrato</b> (la librería no lo puede imponer):</p>
 * <ul>
 *   <li><b>Sin estado</b>: no guarda nada entre llamadas; todo lo que necesita lo lee de la vista.</li>
 *   <li><b>Seguro entre hilos</b>: una misma instancia se comparte entre todos los documentos y todos los hilos.</li>
 *   <li><b>Determinista</b>: el mismo comprobante da los mismos ajustes; no usa la hora, el azar ni datos de afuera.</li>
 *   <li><b>Sin efectos laterales</b>: no escribe en bases ni archivos, no llama a servicios, no lanza hilos, no guarda
 *       la vista ni arma otros comprobantes con él mismo como gestor.</li>
 *   <li><b>Rápido</b>: corre dentro de cada {@code build()}.</li>
 * </ul>
 *
 * <p>Un gestor no debe llamar a {@code build()} de un <i>builder</i> que lo tenga asignado: es una recursión sin fin
 * que termina en un {@code StackOverflowError}, que no se atrapa.</p>
 */
@Provisional
public interface IGestorComprobante {

    /**
     * El evento: corre en {@code build()}, sobre el comprobante ya normalizado y con sus valores por omisión.
     *
     * @param vista el comprobante para leer y la escritura acotada; se cierra al volver.
     */
    void beforeBuild(VistaComprobante vista);

    /**
     * El gestor de ejemplo de la librería. Hace dos cosas, las dos sobre el receptor:
     *
     * <ol>
     *   <li><b>F1</b>: vacía {@code receptor.telefono} y {@code receptor.celular} si tienen algún carácter que no es
     *       un dígito ASCII ({@code 0} a {@code 9}), un espacio, {@code +}, {@code -}, {@code (} o {@code )}.</li>
     *   <li><b>F2</b>: si el receptor tiene dirección y no tiene ciudad (sin ubicación, o con la ubicación sin ciudad),
     *       vacía {@code receptor.direccion}, {@code receptor.numeroCasa} y {@code receptor.ubicacion}. Es todo o nada:
     *       no actúa en la remisión ni en una operación con el exterior (B2F), donde la dirección es obligatoria, si la
     *       ubicación tiene un valor no admitido, ni si la política no deja vaciar alguna de las tres; en esos casos no
     *       deja ningún ajuste.</li>
     * </ol>
     *
     * <p>F2 es más estricta que SIFEN: desde la NT 003 el MT no obliga a informar la ciudad junto con la dirección, y
     * un receptor con dirección, departamento y distrito pero sin ciudad pierde la dirección entera. Es una elección
     * de limpieza; quedan los ajustes para verlo. Un gestor propio puede llamar a
     * {@code IGestorComprobante.flexible().beforeBuild(vista)} y seguir.</p>
     *
     * @return siempre la misma instancia, sin estado.
     */
    static IGestorComprobante flexible() {
        return GestorFlexible.INSTANCIA;
    }
}
