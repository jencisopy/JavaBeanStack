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
 * Validación local de identificadores fiscales por país y tipo (RUC, CNPJ, CPF,
 * CUIT...).
 *
 * <p>La entrada es {@link org.javabeanstack.taxid.TaxIds}. El motor es código
 * puro: sin estado, sin red y sin base de datos. Un resultado válido acredita
 * solo los controles locales (estructura y, donde corresponde, dígito
 * verificador), nunca la existencia ni la situación del contribuyente.</p>
 *
 * <p>Para agregar un país se escribe su clase de reglas (un {@code CountryRules}
 * con sus {@code TaxIdRule}) y se la registra en {@code TaxIds}.</p>
 */
package org.javabeanstack.taxid;
