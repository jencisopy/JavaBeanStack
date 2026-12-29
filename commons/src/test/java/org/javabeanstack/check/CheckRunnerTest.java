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

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Ejecución de controles: orden, contexto y aislamiento de las fallas.
 *
 * @author Jorge Enciso
 */
public class CheckRunnerTest {

    private static final String FAILURE = "No se pudo verificar";

    private interface Body {
        List<CheckResult> run(String context) throws Exception;
    }

    private static ICheck<String> check(String code, Body body) {
        return new ICheck<>() {
            @Override
            public String getCode() {
                return code;
            }

            @Override
            public List<CheckResult> run(String context) throws Exception {
                return body.run(context);
            }
        };
    }

    private static ICheck<String> ok(String code) {
        return check(code, context -> List.of(CheckResult.of(code, CheckStatus.OK, context)));
    }

    private static void assertUnverified(String code, List<CheckResult> results) {
        assertEquals(List.of(new CheckResult(code, CheckResult.NO_ITEM, CheckStatus.UNVERIFIED, null, FAILURE, null)),
                results);
    }

    @Test
    @DisplayName("Un control que lanza queda UNVERIFIED y los demás corren, en orden")
    public void failureDoesNotStopTheRun() {
        List<CheckResult> results = CheckRunner.run(List.of(
                ok("A-01"),
                check("A-02", context -> {
                    throw new IllegalStateException("clave=secreta");
                }),
                check("A-03", context -> {
                    throw new IOException("clave=secreta");
                }),
                ok("A-04")), "contexto", FAILURE);

        assertEquals(List.of("A-01", "A-02", "A-03", "A-04"), results.stream().map(CheckResult::code).toList());
        assertEquals(CheckResult.of("A-01", CheckStatus.OK, "contexto"), results.get(0));
        assertUnverified("A-02", results.subList(1, 2));
        assertUnverified("A-03", results.subList(2, 3));
        assertEquals(CheckResult.of("A-04", CheckStatus.OK, "contexto"), results.get(3));
    }

    @Test
    @DisplayName("Una lista nula, con nulos o un resultado mal armado quedan UNVERIFIED")
    public void invalidResults() {
        assertUnverified("A-01", CheckRunner.run(check("A-01", context -> null), "", FAILURE));
        assertUnverified("A-01", CheckRunner.run(check("A-01", context -> Arrays.asList(
                CheckResult.of("A-01", CheckStatus.OK, "Texto"), null)), "", FAILURE));
        assertUnverified("A-01", CheckRunner.run(check("A-01", context -> List.of(
                CheckResult.of("A-01", CheckStatus.ISSUE, "Sin severidad"))), "", FAILURE));
    }

    @Test
    @DisplayName("Los cinco estados y los varios ítems de un control pasan sin cambios")
    public void resultsAreKept() {
        List<CheckResult> expected = List.of(
                CheckResult.of("A-01", CheckStatus.OK, "Texto"),
                CheckResult.issue("A-01", "item1", CheckSeverity.CRITICAL, "Texto", "Detalle"),
                CheckResult.issue("A-01", "item2", CheckSeverity.MINOR, "Texto", null),
                CheckResult.of("A-01", CheckStatus.NOT_APPLICABLE, "Texto"),
                CheckResult.of("A-01", CheckStatus.UNVERIFIED, "Motivo propio"),
                CheckResult.of("A-01", CheckStatus.MANUAL, "Texto"));
        assertEquals(expected, CheckRunner.run(check("A-01", context -> expected), "", FAILURE));
    }

    @Test
    @DisplayName("Sin controles, o sin nada que informar, no hay resultados")
    public void empty() {
        assertTrue(CheckRunner.run(List.<ICheck<String>>of(), "", FAILURE).isEmpty());
        assertTrue(CheckRunner.run(check("A-01", context -> List.of()), "", FAILURE).isEmpty());
    }
}
