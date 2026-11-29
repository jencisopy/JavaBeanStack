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
 * Transporta fuera del DAO la excepción que lanzó un {@link IRowConsumer}
 * durante {@link IGenericDAO#forEachObjsByQuery}.
 *
 * <p>Es <b>comprobada</b> a propósito: una excepción no comprobada que cruza la
 * frontera de un EJB es «de sistema» y el contenedor la envuelve en
 * {@code jakarta.ejb.EJBException} y descarta la instancia del bean. Envuelta en
 * esta, la falla del consumidor (una conversión, un tope, una escritura) llega
 * a quien llama como excepción de aplicación.</p>
 *
 * <p>{@code AbstractDataLink.forEachObjsByQuery} la desenvuelve y relanza la
 * causa: quien lee por {@link IDataLink} ve la misma excepción que lanzó su
 * consumidor. Quien llama al DAO directamente recibe esta, con la original en
 * {@link #getCause()}.</p>
 *
 * <p>Los errores de la lectura misma (base, driver, sentencia) <b>no</b> se
 * envuelven: salen como los lanza el proveedor de persistencia.</p>
 *
 * @author Jorge Enciso
 */
public class RowConsumerException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Crea la excepción con la que lanzó el consumidor.
     *
     * @param cause excepción original del consumidor.
     */
    public RowConsumerException(Throwable cause) {
        super(cause == null ? null : cause.toString(), cause);
    }
}
