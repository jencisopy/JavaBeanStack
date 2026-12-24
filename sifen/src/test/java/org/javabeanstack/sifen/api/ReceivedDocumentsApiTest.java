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

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Foto de la API pública de las clases para documentos recibidos, que todavía no están en la lista de
 * {@code ApiSignaturesTest}. Dentro de {@code 2.x} solo se agregan líneas. Cuando esas clases se sumen a aquella
 * lista, esta prueba sobra.
 *
 * @author Jorge Enciso
 */
public class ReceivedDocumentsApiTest {

    private static final List<String> CDC_PARTS = List.of(
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.getCdc()",
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.getEstablishment()",
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.getIssuePoint()",
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.getIssuerDv()",
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.getIssuerRuc()",
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.getNumber()",
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.getSecurityCode()",
            "public java.lang.String org.javabeanstack.sifen.api.CdcParts.toString()",
            "public java.time.LocalDate org.javabeanstack.sifen.api.CdcParts.getIssueDate()",
            "public org.javabeanstack.sifen.core.types.TTiDE org.javabeanstack.sifen.api.CdcParts.getDocumentType()",
            "public org.javabeanstack.sifen.core.types.TTipEmi org.javabeanstack.sifen.api.CdcParts.getEmissionType()",
            "public org.javabeanstack.sifen.core.types.TiTipCont org.javabeanstack.sifen.api.CdcParts.getTaxpayerType()",
            "public static java.lang.String org.javabeanstack.sifen.api.CdcParts.clean(java.lang.String)",
            "public static java.util.Optional<org.javabeanstack.sifen.api.CdcParts> org.javabeanstack.sifen.api.CdcParts.parse(java.lang.String)",
            "type public final class implements java.io.Serializable");

    private static final List<String> RECEIVER_EVENT_RULES = List.of(
            "public boolean org.javabeanstack.sifen.api.ReceiverEventRules$Assessment.estimated()",
            "public boolean org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus.cancelled()",
            "public boolean org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus.knownApproved()",
            "public boolean org.javabeanstack.sifen.api.ReceiverEventRules$Finding.estimated()",
            "public int org.javabeanstack.sifen.api.ReceiverEventRules$Assessment.daysLeft()",
            "public java.lang.String org.javabeanstack.sifen.api.ReceiverEventRules$Finding.sifenCode()",
            "public java.time.LocalDate org.javabeanstack.sifen.api.ReceiverEventRules$Assessment.deadline()",
            "public java.time.LocalDate org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus.approvalDate()",
            "public java.time.LocalDate org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus.issueDate()",
            "public java.time.LocalDate org.javabeanstack.sifen.api.ReceiverEventRules$Finding.since()",
            "public java.util.List<org.javabeanstack.sifen.api.ReceiverEventRules$Finding> org.javabeanstack.sifen.api.ReceiverEventRules$Assessment.findings()",
            "public org.javabeanstack.sifen.api.ReceiverEventRules$Assessment(org.javabeanstack.sifen.api.ReceiverEventRules$EventKind,java.time.LocalDate,int,boolean,java.util.List<org.javabeanstack.sifen.api.ReceiverEventRules$Finding>)",
            "public org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus(java.time.LocalDate,java.time.LocalDate,boolean,boolean)",
            "public org.javabeanstack.sifen.api.ReceiverEventRules$EventKind org.javabeanstack.sifen.api.ReceiverEventRules$Assessment.kind()",
            "public org.javabeanstack.sifen.api.ReceiverEventRules$Finding(org.javabeanstack.sifen.api.ReceiverEventRules$Reason,org.javabeanstack.sifen.api.ReceiverEventRules$Severity,java.lang.String,java.time.LocalDate,boolean)",
            "public org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Finding.reason()",
            "public org.javabeanstack.sifen.api.ReceiverEventRules$Severity org.javabeanstack.sifen.api.ReceiverEventRules$Assessment.severity()",
            "public org.javabeanstack.sifen.api.ReceiverEventRules$Severity org.javabeanstack.sifen.api.ReceiverEventRules$Finding.severity()",
            "public static final enum org.javabeanstack.sifen.api.ReceiverEventRules$EventKind",
            "public static final enum org.javabeanstack.sifen.api.ReceiverEventRules$Reason",
            "public static final enum org.javabeanstack.sifen.api.ReceiverEventRules$Severity",
            "public static final int org.javabeanstack.sifen.api.ReceiverEventRules.REGISTRATION_DAYS",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$EventKind org.javabeanstack.sifen.api.ReceiverEventRules$EventKind.DISAVOWAL",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$EventKind org.javabeanstack.sifen.api.ReceiverEventRules$EventKind.NONCONFORMITY",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$EventKind org.javabeanstack.sifen.api.ReceiverEventRules$EventKind.PARTIAL_CONFORMITY",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$EventKind org.javabeanstack.sifen.api.ReceiverEventRules$EventKind.RECEPTION_NOTICE",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$EventKind org.javabeanstack.sifen.api.ReceiverEventRules$EventKind.TOTAL_CONFORMITY",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.ALREADY_REGISTERED",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.CANCELLED",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.ISSUE_DATE_EXPIRED",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.NOT_KNOWN_APPROVED",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.PARTIAL_AFTER_TOTAL",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.PRIOR_DISAVOWAL",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.REGISTRATION_EXPIRED",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Severity org.javabeanstack.sifen.api.ReceiverEventRules$Severity.ALLOWED",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Severity org.javabeanstack.sifen.api.ReceiverEventRules$Severity.BLOCKED",
            "public static final org.javabeanstack.sifen.api.ReceiverEventRules$Severity org.javabeanstack.sifen.api.ReceiverEventRules$Severity.WARNING",
            "public static final record org.javabeanstack.sifen.api.ReceiverEventRules$Assessment",
            "public static final record org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus",
            "public static final record org.javabeanstack.sifen.api.ReceiverEventRules$Finding",
            "public static java.util.List<org.javabeanstack.sifen.api.ReceiverEventRules$Assessment> org.javabeanstack.sifen.api.ReceiverEventRules.evaluate(org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus,java.util.Collection<org.javabeanstack.sifen.api.ReceiverEventRules$EventKind>,java.time.LocalDate)",
            "public static org.javabeanstack.sifen.api.ReceiverEventRules$Assessment org.javabeanstack.sifen.api.ReceiverEventRules.evaluate(org.javabeanstack.sifen.api.ReceiverEventRules$EventKind,org.javabeanstack.sifen.api.ReceiverEventRules$DocumentStatus,java.util.Collection<org.javabeanstack.sifen.api.ReceiverEventRules$EventKind>,java.time.LocalDate)",
            "public static org.javabeanstack.sifen.api.ReceiverEventRules$EventKind org.javabeanstack.sifen.api.ReceiverEventRules$EventKind.valueOf(java.lang.String)",
            "public static org.javabeanstack.sifen.api.ReceiverEventRules$EventKind[] org.javabeanstack.sifen.api.ReceiverEventRules$EventKind.values()",
            "public static org.javabeanstack.sifen.api.ReceiverEventRules$Reason org.javabeanstack.sifen.api.ReceiverEventRules$Reason.valueOf(java.lang.String)",
            "public static org.javabeanstack.sifen.api.ReceiverEventRules$Reason[] org.javabeanstack.sifen.api.ReceiverEventRules$Reason.values()",
            "public static org.javabeanstack.sifen.api.ReceiverEventRules$Severity org.javabeanstack.sifen.api.ReceiverEventRules$Severity.valueOf(java.lang.String)",
            "public static org.javabeanstack.sifen.api.ReceiverEventRules$Severity[] org.javabeanstack.sifen.api.ReceiverEventRules$Severity.values()",
            "type public final class implements ",
            "type public static final class implements ",
            "type public static final class implements java.io.Serializable");

    @Test
    public void laApiPublicaDeCdcPartsEsLaFijada() {
        Assertions.assertEquals(new TreeSet<>(CDC_PARTS), firmas(CdcParts.class));
    }

    @Test
    public void laApiPublicaDeReceiverEventRulesEsLaFijada() {
        Set<String> actual = new TreeSet<>(firmas(ReceiverEventRules.class));
        for (Class<?> c : ReceiverEventRules.class.getDeclaredClasses()) {
            actual.addAll(firmas(c));
        }
        // Los que tiene todo record
        actual.removeIf(f -> f.endsWith(".equals(java.lang.Object)") || f.endsWith(".hashCode()") || f.endsWith(".toString()"));
        Assertions.assertEquals(new TreeSet<>(RECEIVER_EVENT_RULES), actual);
    }

    /** Todo lo público o protegido que declara la clase, con sus genéricos y excepciones. */
    private static Set<String> firmas(Class<?> c) {
        Stream<String> miembros = Stream.of(c.getDeclaredMethods(), c.getDeclaredConstructors(), c.getDeclaredFields(),
                c.getDeclaredClasses()).flatMap(Arrays::stream).map(m -> switch (m) {
                    case java.lang.reflect.Executable e when visible(e.getModifiers()) && !e.isSynthetic() -> e.toGenericString();
                    case java.lang.reflect.Field f when visible(f.getModifiers()) -> f.toGenericString();
                    case Class<?> k when visible(k.getModifiers()) -> k.toGenericString();
                    default -> "";
                }).filter(s -> !s.isEmpty());
        String tipo = "type " + Modifier.toString(c.getModifiers()) + " class implements "
                + Arrays.stream(c.getInterfaces()).map(Class::getName).sorted().collect(Collectors.joining(", "));
        return Stream.concat(miembros, Stream.of(tipo)).collect(Collectors.toCollection(TreeSet::new));
    }

    private static boolean visible(int m) {
        return Modifier.isPublic(m) || Modifier.isProtected(m);
    }
}
