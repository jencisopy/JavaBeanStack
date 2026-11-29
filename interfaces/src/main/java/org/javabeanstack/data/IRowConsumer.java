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
package org.javabeanstack.data;

/**
 * Consumidor de las filas de una lectura recorrida con cursor
 * ({@link IGenericDAO#forEachObjsByQuery} e {@link IDataLink#forEachObjsByQuery}).
 *
 * <p>El DAO abre la consulta, entrega cada fila a {@link #accept(Object[])} y
 * cierra el cursor al terminar, al cortar o ante una excepción: el recurso no
 * sale nunca del método que lo abre. Por eso el consumidor <b>corre dentro de
 * la invocación del DAO</b>, con la sesión y la conexión de esa lectura
 * abiertas, y tiene que respetar tres reglas:</p>
 * <ul>
 * <li>No guardar el arreglo recibido ni sus elementos mutables más allá de la
 * llamada: se consume (se convierte, se escribe) y se suelta.</li>
 * <li>No llamar a operaciones de escritura (persist, merge, save): una
 * lectura simple, sin lecturas anidadas, no tiene por qué estar dentro de una
 * transacción.</li>
 * <li>Ser breve por fila: mientras el consumidor trabaja, el cursor y la
 * conexión siguen tomados.</li>
 * </ul>
 * <p><b>Una lectura anidada requiere una transacción del que llama.</b> Si el
 * consumidor hace otra lectura (otra llamada a {@code forEachObjsByQuery} o a
 * cualquier otro método del DAO, por ejemplo la hoja hija de un libro), quien
 * llama tiene que abrir la transacción <b>antes</b> del recorrido de afuera
 * (por ejemplo con {@code jakarta.transaction.UserTransaction}, con su propio
 * tope de tiempo) y cerrarla después. El porqué: sin transacción, la lectura
 * anidada es otra invocación del DAO y, al volver de ella, el cursor de afuera
 * queda sin conexión administrada; el siguiente avance falla
 * ({@code IJ031040} «Connection is not associated with a managed connection»
 * en WildFly; hallazgo {@code I8-31} del plan {@code XLSEXP}). Dentro de una
 * transacción el método, que es {@code SUPPORTS}, se une a ella: las dos
 * lecturas usan la misma sesión y la misma conexión. El costo: en SQL Server
 * una segunda sentencia sobre la misma conexión obliga al driver a guardar en
 * memoria el resto del resultado de afuera.</p>
 *
 * <p>Lo que lance el consumidor sale del DAO envuelto en una
 * {@link RowConsumerException} (comprobada) con la original como causa; por
 * {@link IDataLink} quien llama recibe la original.</p>
 *
 * @author Jorge Enciso
 */
@FunctionalInterface
public interface IRowConsumer {

    /**
     * Recibe una fila de la lectura.
     *
     * @param row columnas de la fila, en el orden de la proyección. Una
     * proyección de una sola columna llega igual como arreglo de un elemento.
     * @return {@code true} para seguir leyendo, {@code false} para cortar la
     * lectura; el cursor se cierra igual y la fila recibida cuenta como
     * entregada.
     * @throws Exception cualquier error del consumidor; corta la lectura y sale
     * del DAO como {@link RowConsumerException}.
     */
    boolean accept(Object[] row) throws Exception;
}
