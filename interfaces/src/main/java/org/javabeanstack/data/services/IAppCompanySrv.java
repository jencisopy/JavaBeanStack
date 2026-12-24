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
package org.javabeanstack.data.services;

import java.util.List;
import org.javabeanstack.model.IAppCompany;
import org.javabeanstack.security.model.IUserSession;

/**
 * Contrato del servicio de empresas: expone las empresas ({@link IAppCompany})
 * visibles para una sesión de usuario, tanto en versión reducida (light) como
 * completa.
 *
 * @author Jorge Enciso
 */
public interface IAppCompanySrv extends IDataService {
    /**
     * Propiedad de la fila que indica que quien la carga elige el tipo de
     * identificador fiscal: un alta sin tipo se rechaza en vez de deducirlo. Vale
     * para la empresa y para otras filas con identificador fiscal.
     */
    String TAXID_TYPE_REQUIRED = "TAXID_TYPE_REQUIRED";

    /**
     * Devuelve la lista reducida (light) de empresas visibles para la sesión.
     *
     * @param userSession sesión del usuario.
     * @return lista reducida de empresas.
     */
    List<IAppCompany> getAppCompanySimpleList(IUserSession userSession);

    /**
     * Devuelve la lista completa de empresas visibles para la sesión.
     *
     * @param userSession sesión del usuario.
     * @return lista de empresas.
     */
    List<IAppCompany> getAppCompany(IUserSession userSession);
}
