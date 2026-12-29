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
package org.javabeanstack.check;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * Cantidad de resultados por estado y por severidad.
 *
 * <p>Solo {@link CheckStatus#ISSUE} suma por severidad. Para contar una parte de
 * los resultados se arma el resumen con esa parte.</p>
 *
 * @author Jorge Enciso
 */
public final class CheckSummary {

    private final Map<CheckStatus, Integer> byStatus = new EnumMap<>(CheckStatus.class);
    private final Map<CheckSeverity, Integer> bySeverity = new EnumMap<>(CheckSeverity.class);

    /**
     * Cuenta los resultados.
     *
     * @param results resultados a contar.
     */
    public CheckSummary(Collection<CheckResult> results) {
        for (CheckResult result : results) {
            byStatus.merge(result.status(), 1, Integer::sum);
            if (result.severity() != null) {
                bySeverity.merge(result.severity(), 1, Integer::sum);
            }
        }
    }

    /**
     * Devuelve la cantidad de resultados con un estado.
     *
     * @param status estado.
     * @return cantidad, cero si no hay ninguno.
     */
    public int count(CheckStatus status) {
        return byStatus.getOrDefault(status, 0);
    }

    /**
     * Devuelve la cantidad de resultados por atender con una severidad.
     *
     * @param severity severidad.
     * @return cantidad, cero si no hay ninguno.
     */
    public int count(CheckSeverity severity) {
        return bySeverity.getOrDefault(severity, 0);
    }
}
