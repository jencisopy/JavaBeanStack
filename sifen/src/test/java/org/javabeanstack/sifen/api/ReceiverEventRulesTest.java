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
package org.javabeanstack.sifen.api;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.javabeanstack.sifen.api.ReceiverEventRules.Assessment;
import org.javabeanstack.sifen.api.ReceiverEventRules.DocumentStatus;
import org.javabeanstack.sifen.api.ReceiverEventRules.EventKind;
import org.javabeanstack.sifen.api.ReceiverEventRules.Severity;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * {@link ReceiverEventRules}: una prueba por celda de la tabla «Reglas del receptor» (plan SIFEVT, §4.1, CA4-01 y
 * CA4-02), en la parte que es norma de SIFEN. Las fechas se dan como días antes de hoy.
 */
public class ReceiverEventRulesTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 24);

    private static LocalDate hace(int dias) {
        return HOY.minusDays(dias);
    }

    /** Emitido y aprobado hace esos días. */
    private static DocumentStatus aprobado(int dias) {
        return new DocumentStatus(hace(dias), hace(dias), true, false);
    }

    /** Emitido hace esos días, aprobado sin que se sepa cuándo. */
    private static DocumentStatus sinFecha(int dias) {
        return new DocumentStatus(hace(dias), null, true, false);
    }

    /** Eventos ya aprobados, separados por un espacio. */
    private static List<EventKind> previos(String texto) {
        return texto == null ? List.of() : Arrays.stream(texto.split(" ")).map(EventKind::valueOf).toList();
    }

    /** Los motivos como {@code REASON severidad código}. */
    private static String motivos(Assessment a) {
        return a.findings().stream().map(f -> f.reason() + " " + f.severity() + " " + f.sifenCode())
                .collect(Collectors.joining(", "));
    }

    private static String motivos(EventKind evento, DocumentStatus documento, String previos) {
        return motivos(ReceiverEventRules.evaluate(evento, documento, previos(previos), HOY));
    }

    // ------------------------------------------------------------------ permitido

    @ParameterizedTest
    @EnumSource(EventKind.class)
    @DisplayName("Un documento aprobado dentro del plazo y sin eventos admite los cinco")
    public void permitido(EventKind evento) {
        Assessment a = ReceiverEventRules.evaluate(evento, aprobado(10), List.of(), HOY);
        Assertions.assertEquals(List.of(), a.findings());
        Assertions.assertEquals(Severity.ALLOWED, a.severity());
        Assertions.assertEquals(evento, a.kind());
        Assertions.assertEquals(hace(10).plusDays(45), a.deadline());
        Assertions.assertEquals(35, a.daysLeft());
        Assertions.assertFalse(a.estimated());
    }

    // ------------------------------------------------------------------ máximos y secuencia

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "RECEPTION_NOTICE, RECEPTION_NOTICE, ALREADY_REGISTERED BLOCKED 4101",
        "TOTAL_CONFORMITY, TOTAL_CONFORMITY, ALREADY_REGISTERED BLOCKED 4150",
        "PARTIAL_CONFORMITY, PARTIAL_CONFORMITY, ALREADY_REGISTERED BLOCKED 4150",
        "PARTIAL_CONFORMITY, TOTAL_CONFORMITY, PARTIAL_AFTER_TOTAL BLOCKED 4150",
        "PARTIAL_CONFORMITY, PARTIAL_CONFORMITY TOTAL_CONFORMITY, ALREADY_REGISTERED BLOCKED 4150",
        "NONCONFORMITY, NONCONFORMITY, ALREADY_REGISTERED BLOCKED 4200",
        "DISAVOWAL, DISAVOWAL, ALREADY_REGISTERED BLOCKED 4251",
        //La parcial va antes que la total, y un evento de otra naturaleza no cuenta
        "TOTAL_CONFORMITY, PARTIAL_CONFORMITY, -",
        "TOTAL_CONFORMITY, RECEPTION_NOTICE, -",
        "NONCONFORMITY, RECEPTION_NOTICE TOTAL_CONFORMITY, -",
        "DISAVOWAL, TOTAL_CONFORMITY, -",
        "RECEPTION_NOTICE, DISAVOWAL, -"
    })
    @DisplayName("Máximo por naturaleza (4101, 4150, 4200, 4251), en cualquier orden; la parcial va antes que la total")
    public void maximos(EventKind evento, String previos, String esperado) {
        Assertions.assertEquals(esperado == null ? "" : esperado, motivos(evento, aprobado(10), previos));
    }

    @ParameterizedTest
    @CsvSource({"RECEPTION_NOTICE, 4115", "TOTAL_CONFORMITY, 4155", "PARTIAL_CONFORMITY, 4155", "NONCONFORMITY, 4204",
        "DISAVOWAL, 4264"})
    @DisplayName("Un documento cancelado no admite ninguno")
    public void cancelado(EventKind evento, String codigo) {
        Assertions.assertEquals("CANCELLED BLOCKED " + codigo,
                motivos(evento, new DocumentStatus(hace(11), hace(10), true, true), null));
    }

    // ------------------------------------------------------------------ 45 días

    @ParameterizedTest
    @CsvSource({
        "RECEPTION_NOTICE, REGISTRATION_EXPIRED WARNING 4114, REGISTRATION_EXPIRED WARNING 4103, true",
        "TOTAL_CONFORMITY, REGISTRATION_EXPIRED BLOCKED 4157, REGISTRATION_EXPIRED WARNING 4157, true",
        "PARTIAL_CONFORMITY, REGISTRATION_EXPIRED BLOCKED 4157, REGISTRATION_EXPIRED WARNING 4157, true",
        "NONCONFORMITY, REGISTRATION_EXPIRED BLOCKED 4206, REGISTRATION_EXPIRED WARNING 4206, true",
        "DISAVOWAL, ISSUE_DATE_EXPIRED BLOCKED 4253, ISSUE_DATE_EXPIRED BLOCKED 4253, false"
    })
    @DisplayName("CA4-02: a los 45 días vale y a los 46 no. Sin conocer la aprobación solo se advierte y es estimado, salvo el desconocimiento, que cuenta desde la emisión")
    public void plazoGeneral(EventKind evento, String conAprobacion, String sinAprobacion, boolean estimado) {
        for (boolean conocida : new boolean[]{true, false}) {
            Assessment ultimo = ReceiverEventRules.evaluate(evento, conocida ? aprobado(45) : sinFecha(45), List.of(), HOY);
            Assertions.assertEquals("", motivos(ultimo));
            Assertions.assertEquals(0, ultimo.daysLeft());
            Assertions.assertEquals(HOY, ultimo.deadline());
            Assertions.assertEquals(!conocida && estimado, ultimo.estimated(), "aunque no haya vencido");
            Assessment vencido = ReceiverEventRules.evaluate(evento, conocida ? aprobado(46) : sinFecha(46), List.of(), HOY);
            Assertions.assertEquals(conocida ? conAprobacion : sinAprobacion, motivos(vencido));
            Assertions.assertEquals(-1, vencido.daysLeft());
            Assertions.assertEquals(!conocida && estimado, vencido.estimated());
            Assertions.assertEquals(!conocida && estimado, vencido.findings().get(0).estimated());
            Assertions.assertEquals(hace(46), vencido.findings().get(0).since());
        }
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "RECEPTION_NOTICE, ISSUE_DATE_EXPIRED WARNING 4103, REGISTRATION_EXPIRED WARNING 4114, 0",
        "TOTAL_CONFORMITY, -, REGISTRATION_EXPIRED BLOCKED 4157, 0",
        "PARTIAL_CONFORMITY, -, REGISTRATION_EXPIRED BLOCKED 4157, 0",
        "NONCONFORMITY, -, REGISTRATION_EXPIRED BLOCKED 4206, 0",
        "DISAVOWAL, ISSUE_DATE_EXPIRED BLOCKED 4253, ISSUE_DATE_EXPIRED BLOCKED 4253, -1"
    })
    @DisplayName("Aprobado hace poco y emitido hace 46 días: el desconocimiento bloquea (4253), la notificación advierte (4103) y los demás siguen; vencidos los dos plazos, sale uno")
    public void plazoDesdeLaEmision(EventKind evento, String soloEmision, String losDos, int faltan) {
        Assertions.assertEquals("", motivos(evento, new DocumentStatus(hace(45), hace(10), true, false), null));
        Assessment a = ReceiverEventRules.evaluate(evento, new DocumentStatus(hace(46), hace(45), true, false), List.of(), HOY);
        Assertions.assertEquals(soloEmision == null ? "" : soloEmision, motivos(a));
        Assertions.assertEquals(faltan, a.daysLeft());
        Assertions.assertFalse(a.estimated());
        if (soloEmision != null) {
            Assertions.assertEquals(hace(46), a.findings().get(0).since());
            Assertions.assertFalse(a.findings().get(0).estimated());
        }
        Assertions.assertEquals(losDos, motivos(evento, new DocumentStatus(hace(60), hace(46), true, false), null));
    }

    @Test
    @DisplayName("El desconocimiento vence con el primero de sus dos plazos, aunque la aprobación figure antes que la emisión (4263)")
    public void desconocimientoElPrimero() {
        Assertions.assertEquals(hace(30).plusDays(45), ReceiverEventRules.evaluate(EventKind.DISAVOWAL,
                new DocumentStatus(hace(30), hace(5), true, false), List.of(), HOY).deadline());
        Assessment a = ReceiverEventRules.evaluate(EventKind.DISAVOWAL,
                new DocumentStatus(hace(45), hace(46), true, false), List.of(), HOY);
        Assertions.assertEquals("REGISTRATION_EXPIRED BLOCKED 4263", motivos(a));
        Assertions.assertEquals(hace(46), a.findings().get(0).since());
    }

    @ParameterizedTest
    @CsvSource({
        "TOTAL_CONFORMITY, NONCONFORMITY", "PARTIAL_CONFORMITY, NONCONFORMITY",
        "NONCONFORMITY, TOTAL_CONFORMITY", "NONCONFORMITY, PARTIAL_CONFORMITY"
    })
    @DisplayName("NT 019: corregir una conformidad con una disconformidad, o al revés, solo tiene los 45 días (sin 4152 ni 4202)")
    public void corregir(EventKind evento, String previo) {
        Assessment a = ReceiverEventRules.evaluate(evento, aprobado(45), previos(previo), HOY);
        Assertions.assertEquals("", motivos(a));
        Assertions.assertEquals(0, a.daysLeft());
        Assertions.assertEquals(Severity.BLOCKED, ReceiverEventRules.evaluate(evento, aprobado(46), previos(previo), HOY).severity());
    }

    // ------------------------------------------------------------------ advertencias

    @ParameterizedTest
    @CsvSource({"TOTAL_CONFORMITY, 4156", "PARTIAL_CONFORMITY, 4156", "NONCONFORMITY, 4205"})
    @DisplayName("Después de un desconocimiento, conformar o disconformar advierte y no bloquea (4156, 4205), aunque la NT 019 ya no lo observe")
    public void desconocimientoPrevio(EventKind evento, String codigo) {
        Assertions.assertEquals("PRIOR_DISAVOWAL WARNING " + codigo, motivos(evento, aprobado(10), "DISAVOWAL"));
        Assertions.assertEquals("PRIOR_DISAVOWAL WARNING " + codigo,
                motivos(evento, aprobado(10), "DISAVOWAL RECEPTION_NOTICE"));
    }

    @ParameterizedTest
    @EnumSource(EventKind.class)
    @DisplayName("Sin constancia de la aprobación, conformar o disconformar advierte; notificar y desconocer, no")
    public void noConstaAprobado(EventKind evento) {
        boolean advierte = evento != EventKind.RECEPTION_NOTICE && evento != EventKind.DISAVOWAL;
        Assertions.assertEquals(advierte ? "NOT_KNOWN_APPROVED WARNING null" : "",
                motivos(evento, new DocumentStatus(hace(10), null, false, false), null));
    }

    // ------------------------------------------------------------------ resultado

    @Test
    @DisplayName("Varios motivos: van todos, primero los que bloquean, y la severidad es la más alta")
    public void variosMotivos() {
        Assessment a = ReceiverEventRules.evaluate(EventKind.TOTAL_CONFORMITY,
                new DocumentStatus(hace(60), null, false, true), previos("DISAVOWAL"), HOY);
        Assertions.assertEquals("CANCELLED BLOCKED 4155, REGISTRATION_EXPIRED WARNING 4157, "
                + "PRIOR_DISAVOWAL WARNING 4156, NOT_KNOWN_APPROVED WARNING null", motivos(a));
        Assertions.assertEquals(Severity.BLOCKED, a.severity());
    }

    @Test
    @DisplayName("evaluate sin evento los trae a todos, en orden y con el mismo resultado que de a uno")
    public void todos() {
        List<EventKind> previos = previos("RECEPTION_NOTICE TOTAL_CONFORMITY");
        List<Assessment> r = ReceiverEventRules.evaluate(aprobado(10), previos, HOY);
        Assertions.assertEquals(List.of(EventKind.values()), r.stream().map(Assessment::kind).toList());
        r.forEach(a -> Assertions.assertEquals(a, ReceiverEventRules.evaluate(a.kind(), aprobado(10), previos, HOY)));
    }
}
