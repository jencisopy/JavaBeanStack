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

import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Plazos y máximos de los eventos del receptor (Nota Técnica 019): qué se puede registrar hoy sobre un documento
 * recibido, y hasta cuándo.
 *
 * <p>Son funciones puras: no consultan a SIFEN, no leen el reloj y no validan los datos del evento (fechas de
 * recepción, motivo, receptor), que son de {@code ISifenClient.validateEvents}. Trabajan con lo que la aplicación
 * sabe del documento y con los eventos <b>aprobados</b> que ella misma registró; SIFEN puede tener otros.</p>
 *
 * <p>Lo seguro sale como {@link Severity#BLOCKED} y lo que no se puede saber, como {@link Severity#WARNING}.</p>
 *
 * <p><b>Desde cuándo se cuentan los {@value #REGISTRATION_DAYS} días.</b></p>
 * <ul>
 * <li>Conformidad y disconformidad: desde la aprobación (4157, 4206). Si no se conoce, el plazo se estima desde la
 * emisión y, vencido, solo advierte.</li>
 * <li>Desconocimiento: desde la emisión (4253) y desde la aprobación (4263); vale el que vence primero, que es el de
 * la emisión. No depende de conocer la aprobación, así que nunca es estimado y, vencido, bloquea.</li>
 * <li>Notificación: también tiene los dos (4103, 4114), pero SIFEN la aprueba con observación: solo advierte, y el
 * plazo que se informa es el de la aprobación.</li>
 * </ul>
 *
 * <p>Los plazos son en días corridos y el último día vale. La aplicación pasa las fechas y el día de hoy en la hora
 * de Paraguay.</p>
 *
 * <p><b>Reglas que la NT 019 quitó.</b> El plazo de 15 días para corregir una conformidad con una disconformidad, o al
 * revés (4152, 4202), no existe más y no se controla. El aviso por un desconocimiento previo (4156, 4205) tampoco es
 * ya de la norma: se conserva como advertencia, {@link Reason#PRIOR_DISAVOWAL}, por decisión del usuario, porque son
 * dos respuestas que se contradicen.</p>
 */
public final class ReceiverEventRules {
    /** Días para registrar un evento. */
    public static final int REGISTRATION_DAYS = 45;

    private ReceiverEventRules() {
    }

    /** Evento del receptor. La conformidad total y la parcial tienen reglas distintas. */
    public enum EventKind {
        /** Notificación de recepción. */
        RECEPTION_NOTICE("4101", "4115", "4114", "4103", null),
        /** Conformidad total. */
        TOTAL_CONFORMITY("4150", "4155", "4157", "4157", "4156"),
        /** Conformidad parcial. */
        PARTIAL_CONFORMITY("4150", "4155", "4157", "4157", "4156"),
        /** Disconformidad. */
        NONCONFORMITY("4200", "4204", "4206", "4206", "4205"),
        /** Desconocimiento. */
        DISAVOWAL("4251", "4264", "4263", "4253", null);

        private final String registered;
        private final String cancelled;
        private final String expiredSinceApproval;
        private final String expiredSinceIssue;
        private final String afterDisavowal;

        EventKind(String registered, String cancelled, String expiredSinceApproval, String expiredSinceIssue,
                String afterDisavowal) {
            this.registered = registered;
            this.cancelled = cancelled;
            this.expiredSinceApproval = expiredSinceApproval;
            this.expiredSinceIssue = expiredSinceIssue;
            this.afterDisavowal = afterDisavowal;
        }
    }

    /** Qué hacer con el evento, de menor a mayor. */
    public enum Severity {
        /** Se puede registrar. */
        ALLOWED,
        /** Se puede registrar, pero conviene confirmarlo antes. */
        WARNING,
        /** SIFEN lo rechazaría. */
        BLOCKED
    }

    /** Por qué un evento no se puede registrar o pide confirmación. */
    public enum Reason {
        /** Ya hay uno aprobado de esa naturaleza y SIFEN no admite otro. */
        ALREADY_REGISTERED,
        /** Ya hay una conformidad total: la parcial va antes. */
        PARTIAL_AFTER_TOTAL,
        /** El documento está cancelado. */
        CANCELLED,
        /**
         * Pasaron más de {@link ReceiverEventRules#REGISTRATION_DAYS} días desde la aprobación o, si no se conoce,
         * desde la emisión ({@link Finding#estimated()}).
         */
        REGISTRATION_EXPIRED,
        /**
         * Pasaron más de {@link ReceiverEventRules#REGISTRATION_DAYS} días desde la emisión, que es un plazo propio de
         * la notificación (4103) y del desconocimiento (4253).
         */
        ISSUE_DATE_EXPIRED,
        /** La empresa ya desconoció el documento. No es una regla vigente de SIFEN. */
        PRIOR_DISAVOWAL,
        /** No consta que SIFEN haya aprobado el documento. */
        NOT_KNOWN_APPROVED
    }

    /**
     * Lo que se sabe del documento.
     *
     * @param issueDate día de emisión; obligatorio.
     * @param approvalDate día en que SIFEN lo aprobó, o {@code null} si no se conoce.
     * @param knownApproved si consta que SIFEN lo aprobó.
     * @param cancelled si se sabe que está cancelado.
     */
    public record DocumentStatus(LocalDate issueDate, LocalDate approvalDate, boolean knownApproved,
            boolean cancelled) implements Serializable {

        public DocumentStatus {
            Objects.requireNonNull(issueDate, "issueDate");
        }
    }

    /**
     * Un motivo para no registrar el evento, o para confirmarlo antes.
     *
     * @param reason motivo.
     * @param severity {@link Severity#WARNING} o {@link Severity#BLOCKED}.
     * @param sifenCode código con que SIFEN informa esa regla, o {@code null} si no tiene.
     * @param since día desde el que se contó el plazo; {@code null} si el motivo no es un plazo.
     * @param estimated si {@code since} no es la fecha que usa SIFEN.
     */
    public record Finding(Reason reason, Severity severity, String sifenCode, LocalDate since, boolean estimated)
            implements Serializable {
    }

    /**
     * Resultado de un evento.
     *
     * @param kind evento.
     * @param deadline último día para registrarlo.
     * @param daysLeft días que faltan: 0 si vence hoy, negativo si venció.
     * @param estimated si {@code deadline} no es seguro: se contó desde la emisión porque no se conoce la aprobación.
     * @param findings motivos, primero los que bloquean; vacía si se puede registrar.
     */
    public record Assessment(EventKind kind, LocalDate deadline, int daysLeft, boolean estimated,
            List<Finding> findings) implements Serializable {

        public Assessment {
            findings = List.copyOf(findings);
        }

        /** {@return la severidad más alta de los motivos} */
        public Severity severity() {
            return findings.stream().map(Finding::severity).max(Severity::compareTo).orElse(Severity.ALLOWED);
        }
    }

    /**
     * Evalúa todos los eventos.
     *
     * @param document lo que se sabe del documento.
     * @param priorEvents eventos del receptor que SIFEN ya aprobó, en cualquier orden.
     * @param today día de hoy.
     * @return un resultado por cada {@link EventKind}, en su orden.
     */
    public static List<Assessment> evaluate(DocumentStatus document, Collection<EventKind> priorEvents, LocalDate today) {
        return Arrays.stream(EventKind.values()).map(k -> evaluate(k, document, priorEvents, today)).toList();
    }

    /**
     * Evalúa un evento.
     *
     * @param kind evento que se quiere registrar.
     * @param document lo que se sabe del documento.
     * @param priorEvents eventos del receptor que SIFEN ya aprobó, en cualquier orden.
     * @param today día de hoy.
     * @return el resultado.
     */
    public static Assessment evaluate(EventKind kind, DocumentStatus document, Collection<EventKind> priorEvents,
            LocalDate today) {
        List<Finding> findings = new ArrayList<>();
        if (priorEvents.contains(kind)) {
            findings.add(new Finding(Reason.ALREADY_REGISTERED, Severity.BLOCKED, kind.registered, null, false));
        } else if (kind == EventKind.PARTIAL_CONFORMITY && priorEvents.contains(EventKind.TOTAL_CONFORMITY)) {
            findings.add(new Finding(Reason.PARTIAL_AFTER_TOTAL, Severity.BLOCKED, kind.registered, null, false));
        }
        if (document.cancelled()) {
            findings.add(new Finding(Reason.CANCELLED, Severity.BLOCKED, kind.cancelled, null, false));
        }

        LocalDate issue = document.issueDate();
        LocalDate approval = document.approvalDate();
        boolean disavowal = kind == EventKind.DISAVOWAL;
        // El desconocimiento tiene los dos plazos: vale el que vence primero
        boolean sinceIssue = approval == null || disavowal && !approval.isBefore(issue);
        boolean estimated = approval == null && !disavowal;
        LocalDate base = sinceIssue ? issue : approval;
        LocalDate deadline = base.plusDays(REGISTRATION_DAYS);
        if (today.isAfter(deadline)) {
            // La notificación fuera de plazo SIFEN la registra igual, con observación
            findings.add(new Finding(sinceIssue && disavowal ? Reason.ISSUE_DATE_EXPIRED : Reason.REGISTRATION_EXPIRED,
                    estimated || kind == EventKind.RECEPTION_NOTICE ? Severity.WARNING : Severity.BLOCKED,
                    sinceIssue ? kind.expiredSinceIssue : kind.expiredSinceApproval, base, estimated));
        } else if (kind == EventKind.RECEPTION_NOTICE && today.isAfter(issue.plusDays(REGISTRATION_DAYS))) {
            findings.add(new Finding(Reason.ISSUE_DATE_EXPIRED, Severity.WARNING, kind.expiredSinceIssue, issue, false));
        }

        if (kind.afterDisavowal != null) {
            if (priorEvents.contains(EventKind.DISAVOWAL)) {
                findings.add(new Finding(Reason.PRIOR_DISAVOWAL, Severity.WARNING, kind.afterDisavowal, null, false));
            }
            if (!document.knownApproved()) {
                findings.add(new Finding(Reason.NOT_KNOWN_APPROVED, Severity.WARNING, null, null, false));
            }
        }
        findings.sort((a, b) -> b.severity().compareTo(a.severity()));
        return new Assessment(kind, deadline, (int) ChronoUnit.DAYS.between(today, deadline), estimated, findings);
    }
}
