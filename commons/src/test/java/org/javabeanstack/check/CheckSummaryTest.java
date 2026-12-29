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

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Contadores por estado y por severidad.
 *
 * @author Jorge Enciso
 */
public class CheckSummaryTest {

    private static CheckResult issue(CheckSeverity severity) {
        return CheckResult.issue("A-01", null, severity, "Texto", null);
    }

    @Test
    @DisplayName("Cuenta por estado y por severidad")
    public void counts() {
        CheckSummary summary = new CheckSummary(List.of(
                issue(CheckSeverity.CRITICAL),
                issue(CheckSeverity.IMPORTANT), issue(CheckSeverity.IMPORTANT),
                issue(CheckSeverity.MINOR), issue(CheckSeverity.MINOR), issue(CheckSeverity.MINOR),
                CheckResult.of("A-02", CheckStatus.OK, "Texto"),
                CheckResult.of("A-03", CheckStatus.OK, "Texto"),
                CheckResult.of("A-04", CheckStatus.UNVERIFIED, "Texto")));

        assertEquals(6, summary.count(CheckStatus.ISSUE));
        assertEquals(2, summary.count(CheckStatus.OK));
        assertEquals(1, summary.count(CheckStatus.UNVERIFIED));
        assertEquals(0, summary.count(CheckStatus.MANUAL));
        assertEquals(1, summary.count(CheckSeverity.CRITICAL));
        assertEquals(2, summary.count(CheckSeverity.IMPORTANT));
        assertEquals(3, summary.count(CheckSeverity.MINOR));
    }

    @Test
    @DisplayName("Lo que no es ISSUE no suma por severidad")
    public void onlyIssuesHaveSeverity() {
        CheckSummary summary = new CheckSummary(List.of(
                CheckResult.of("A-01", CheckStatus.MANUAL, "Texto"),
                CheckResult.of("A-02", CheckStatus.NOT_APPLICABLE, "Texto"),
                CheckResult.of("A-03", CheckStatus.UNVERIFIED, "Texto")));

        assertEquals(1, summary.count(CheckStatus.MANUAL));
        assertEquals(1, summary.count(CheckStatus.NOT_APPLICABLE));
        for (CheckSeverity severity : CheckSeverity.values()) {
            assertEquals(0, summary.count(severity));
        }
    }

    @Test
    @DisplayName("Sin resultados todo es cero")
    public void empty() {
        CheckSummary summary = new CheckSummary(List.of());
        for (CheckStatus status : CheckStatus.values()) {
            assertEquals(0, summary.count(status));
        }
        for (CheckSeverity severity : CheckSeverity.values()) {
            assertEquals(0, summary.count(severity));
        }
    }
}
