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

import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Ejecuta controles de a uno y en orden. Un control que falla queda como
 * {@link CheckStatus#UNVERIFIED} y no impide que corran los demás.
 *
 * <p>La excepción va completa al log y nunca al resultado, porque su mensaje puede
 * llevar datos que no son para el usuario. La duración de cada control se registra
 * en el log con nivel {@code debug}.</p>
 *
 * @author Jorge Enciso
 */
public final class CheckRunner {

    private static final Logger LOGGER = LogManager.getLogger(CheckRunner.class);

    private CheckRunner() {
    }

    /**
     * Ejecuta una lista de controles.
     *
     * @param <C> tipo del contexto.
     * @param checks controles, en el orden en que se ejecutan.
     * @param context datos para la revisión.
     * @param failureMessage texto para el usuario, no vacío, del resultado de un control que
     * falla.
     * @return los resultados de todos los controles, en el mismo orden.
     */
    public static <C> List<CheckResult> run(List<? extends ICheck<? super C>> checks, C context,
            String failureMessage) {
        List<CheckResult> results = new ArrayList<>();
        for (ICheck<? super C> check : checks) {
            results.addAll(run(check, context, failureMessage));
        }
        return results;
    }

    /**
     * Ejecuta un control.
     *
     * @param <C> tipo del contexto.
     * @param check control.
     * @param context datos para la revisión.
     * @param failureMessage texto para el usuario, no vacío, si el control falla.
     * @return los resultados del control o, si lanza una excepción o devuelve una
     * lista nula o con nulos, un único resultado {@link CheckStatus#UNVERIFIED}.
     */
    public static <C> List<CheckResult> run(ICheck<? super C> check, C context, String failureMessage) {
        long start = System.nanoTime();
        try {
            return List.copyOf(check.run(context));
        } catch (Exception ex) {
            LOGGER.error("El control {} no se pudo ejecutar", check.getCode(), ex);
            return List.of(CheckResult.of(check.getCode(), CheckStatus.UNVERIFIED, failureMessage));
        } finally {
            LOGGER.debug("Control {}: {} ms", check.getCode(), (System.nanoTime() - start) / 1_000_000);
        }
    }
}
