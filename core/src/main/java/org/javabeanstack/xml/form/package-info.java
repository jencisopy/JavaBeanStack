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
/**
 * Formulario definido en XML: qué campos tiene, con qué control se carga cada
 * uno y qué se le exige.
 *
 * <p>{@link org.javabeanstack.xml.form.XmlFormDefinition} lee la definición,
 * {@link org.javabeanstack.xml.form.XmlFormField} describe cada campo,
 * {@link org.javabeanstack.xml.form.XmlFormData} tiene los valores cargados, los
 * valida y los lee y escribe en JSON, y
 * {@link org.javabeanstack.xml.form.XmlFormProblem} es lo que la validación
 * encontró. La definición y los valores van por separado: en el JSON se guardan
 * solo los valores, por el {@code id} de su campo.</p>
 */
package org.javabeanstack.xml.form;
