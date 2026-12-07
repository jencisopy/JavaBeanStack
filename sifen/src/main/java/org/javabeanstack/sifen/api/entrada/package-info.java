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
/**
 * <b>Entrada neutra</b> de {@code jbs-sifen} (plan JBSENT, PROVISIONAL): tipos inmutables, en español y con
 * <i>builder</i> para armar una factura, una autofactura, una nota de crédito, una nota de débito o una nota de
 * remisión (con su transporte, que también admite la factura) sin tocar el grafo {@code Tg*}.
 * La entrada no reemplaza al modelo: se convierte al {@code DocumentoElectronico} de siempre, que sigue por el
 * pipeline de siempre (validación, firma, grabación y envío). Lo que la entrada no cubre (compra pública, grupos
 * sectoriales, carga y campos generales) se completa con setters {@code Tg*} sobre lo que devuelve {@code toDocument}.
 *
 * <p>Reglas comunes:</p>
 * <ul>
 *   <li>Clases finales con constructor privado, sin setters; se arman con una fábrica que devuelve un
 *       <i>builder</i> ({@code Emisor.create()}, {@code Item.create(codigo, descripcion)}) o con una fábrica directa
 *       ({@code Ubicacion.create(...)}, {@code Cuota.create(...)}). En un <i>builder</i> la última llamada gana y
 *       los métodos de lista acumulan; {@code null} es «no cargado»: deja el dato sin cargar y descarta lo anterior
 *       de ese dato, incluido un valor no admitido, que es la única diferencia con no llamar al método (DA2). Los
 *       métodos que fijan la condición de pago ({@code contado}, {@code credito}) la fijan aunque lleguen
 *       {@code null}.</li>
 *   <li>{@code build()} no valida ni lanza por contenido: aplica las normalizaciones (ceros a la izquierda, códigos,
 *       fechas en hora de Asunción, {@code trim()}, importes y GTIN como texto) y pone los valores por omisión, que
 *       devuelven los getters. Lo que calcula la librería (totales, IVA, CDC, QR) no está en los getters.</li>
 *   <li>Los códigos son los enums de {@code org.javabeanstack.sifen.core.types}; todo método que recibe uno tiene
 *       además una sobrecarga con el código del MT ({@code String} o {@code Integer}). Un código que no existe, un
 *       número que no cabe en el modelo o un importe en texto que no es un número no lanzan: son <b>valores no
 *       admitidos</b>, que quedan en {@code getValoresNoAdmitidos()} y la validación informa como error. Un
 *       {@code null} literal en un método con varias firmas no compila: se pasa una variable tipada.</li>
 *   <li>Importes y cantidades con {@code BigDecimal} y los atajos {@code String} ({@code "2.5"}) y {@code long};
 *       sin {@code double}. {@code "100.000"} es cien: sin separador de miles. Un importe con más de 18 dígitos enteros
 *       o más de 18 decimales no se carga: queda como valor no admitido (DA9).</li>
 *   <li><b>Importes con exponente</b> (defecto conocido M3-02, DA10): el armado de la librería escribe los importes con
 *       {@code BigDecimal.toString()}; uno de escala negativa sale en el XML como {@code 1E+3} y uno menor que 0,000001
 *       como {@code 1E-8}, que SIFEN rechaza y la validación no detecta, hasta que se corrija el armado. Cargue los
 *       importes como texto plano ({@code "1000"}) o con un {@code BigDecimal} armado desde texto plano o con
 *       {@code setScale}; no use {@code "1E+3"} ni el resultado de {@code stripTrailingZeros()}. Un valor menor que
 *       0,000001 sale con exponente se cargue como se cargue.</li>
 *   <li>Solo lanzan los errores de uso de la lista cerrada (un argumento nulo sin el cual el método no puede hacer
 *       nada), con {@code IllegalArgumentException} y un mensaje que dice el método, el parámetro, la causa y la
 *       corrección.</li>
 *   <li>{@code equals} y {@code hashCode} por valor; los {@code toString} no muestran datos de personas.</li>
 *   <li>Idioma (D7): un dato del documento va en español, una acción o un patrón de Java en inglés, solo ASCII; es
 *       una excepción acotada a este paquete.</li>
 * </ul>
 */
package org.javabeanstack.sifen.api.entrada;
