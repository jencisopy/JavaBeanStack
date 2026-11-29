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
package org.javabeanstack.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declara de dónde sale, en la <b>tabla</b>, el valor de un campo de un
 * <b>modelo de vista</b>. La usa la exportación tabla → modelo de vista
 * ({@code org.javabeanstack.data.ViewModelMapper}, en {@code jbs-business}):
 * se recorre la entidad de la tabla y cada fila se convierte en los valores de
 * las columnas del modelo de vista, sin consultar la vista SQL.
 *
 * <p>Hace falta solo en las columnas que la vista toma de un {@code join} o
 * calcula; las que tienen el mismo nombre en la tabla, las que declaran
 * {@link ColumnFunction} y las que coinciden con la columna de unión de una
 * asociación ya tienen origen sin anotar nada. Es una anotación aparte de
 * {@link ColumnFunction} a propósito: la importación (vista → tabla) recorre
 * los campos con {@link ColumnFunction}, y esta anotación no la afecta.</p>
 *
 * <p>Lleva <b>uno solo</b> de sus dos atributos; los dos vacíos o los dos
 * escritos es un error de configuración, que se informa al armar el plan de
 * columnas:</p>
 * <ul>
 * <li>{@link #path()}: camino de atributos de la entidad de la tabla,
 * separados por puntos. Un tramo nulo da nulo. Cada tramo tiene que ser un
 * atributo <b>persistente</b>: un {@code @Transient} o un getter sin campo es
 * un error del plan, porque el valor se proyecta en la consulta y JPQL no
 * puede navegarlo; lo calculado va por {@link #expression()}.</li>
 * <li>{@link #expression()}: expresión JPQL que la base calcula en la misma
 * consulta de la tabla, para las columnas que no son un camino
 * ({@code case}, aritmética, {@code function(...)}, subconsulta
 * correlacionada). Se escribe con los atributos calificados con el alias de
 * la raíz, {@code o}, y admite las constantes {@code {schema}} y
 * {@code {schemacatalog}}. La regla queda escrita dos veces (en la vista SQL y
 * en la anotación), así que cada expresión se prueba contra la vista.</li>
 * </ul>
 *
 * <p>Ejemplos, en el modelo de vista {@code CotizacionView} con la tabla
 * {@code Cotizacion} (que tiene la asociación {@code moneda}):</p>
 * <pre>
 * &#64;ColumnSource(path = "moneda.codigo")
 * &#64;Column(name = "moneda")
 * private String moneda;
 *
 * &#64;ColumnSource(path = "moneda.idempresa")
 * &#64;Column(name = "idempresa")
 * private Long idempresa;
 *
 * &#64;ColumnSource(expression = "case when o.iddocumento = 'FAC' then 'Factura' else 'Otro' end")
 * &#64;Column(name = "documentonombre")
 * private String documentonombre;
 * </pre>
 *
 * @author Jorge Enciso
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD})
public @interface ColumnSource {
    /**
     * Camino de atributos de la entidad de la tabla, con puntos (por ejemplo
     * {@code moneda.codigo}). Excluyente con {@link #expression()}.
     *
     * @return camino de atributos, o vacío si el origen es una expresión.
     */
    String path() default "";

    /**
     * Expresión JPQL sobre la fila de la tabla (alias {@code o}) que se agrega
     * a la consulta de la tabla. Excluyente con {@link #path()}.
     *
     * @return expresión JPQL, o vacío si el origen es un camino.
     */
    String expression() default "";
}
