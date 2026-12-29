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

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Datos obligatorios y combinaciones admitidas de un resultado.
 *
 * @author Jorge Enciso
 */
public class CheckResultTest {

    @ParameterizedTest
    @EnumSource(value = CheckStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "ISSUE")
    @DisplayName("Los estados que no son ISSUE van sin severidad")
    public void withoutSeverity(CheckStatus status) {
        CheckResult result = CheckResult.of("A-01", status, "Texto");
        assertEquals(status, result.status());
        assertNull(result.severity());
        assertEquals(CheckResult.NO_ITEM, result.itemKey());
        assertThrows(IllegalArgumentException.class,
                () -> new CheckResult("A-01", null, status, CheckSeverity.MINOR, "Texto", null));
    }

    @Test
    @DisplayName("ISSUE exige severidad y conserva ítem y detalle")
    public void issue() {
        CheckResult result = CheckResult.issue("A-01", "item", CheckSeverity.CRITICAL, "Texto", "Detalle");
        assertEquals(new CheckResult("A-01", "item", CheckStatus.ISSUE, CheckSeverity.CRITICAL, "Texto", "Detalle"),
                result);
        assertThrows(IllegalArgumentException.class, () -> CheckResult.of("A-01", CheckStatus.ISSUE, "Texto"));
        assertThrows(IllegalArgumentException.class, () -> CheckResult.issue("A-01", null, null, "Texto", null));
    }

    @Test
    @DisplayName("Sin clave de ítem queda la clave fija")
    public void noItem() {
        assertEquals("-", CheckResult.issue("A-01", null, CheckSeverity.MINOR, "Texto", null).itemKey());
        assertEquals("-", CheckResult.issue("A-01", " ", CheckSeverity.MINOR, "Texto", null).itemKey());
    }

    @Test
    @DisplayName("Código, estado y mensaje son obligatorios")
    public void required() {
        assertThrows(IllegalArgumentException.class, () -> CheckResult.of(null, CheckStatus.OK, "Texto"));
        assertThrows(IllegalArgumentException.class, () -> CheckResult.of(" ", CheckStatus.OK, "Texto"));
        assertThrows(IllegalArgumentException.class, () -> CheckResult.of("A-01", null, "Texto"));
        assertThrows(IllegalArgumentException.class, () -> CheckResult.of("A-01", CheckStatus.OK, null));
        assertThrows(IllegalArgumentException.class, () -> CheckResult.of("A-01", CheckStatus.OK, " "));
    }
}
