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
package org.javabeanstack.sifen.internal.response;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.constantpool.MemberRefEntry;
import java.lang.classfile.constantpool.PoolEntry;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.core.fields.request.de.TgPagTarCD;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.javabeanstack.sifen.internal.xml.de.TgCamDEAsocXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamItemXml;
import org.javabeanstack.sifen.internal.xml.de.TgDatRecXml;
import org.javabeanstack.sifen.internal.xml.de.TgPagCheqXml;
import org.javabeanstack.sifen.internal.xml.de.TgPagTarCDXml;
import org.javabeanstack.sifen.internal.xml.de.TgTimbXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeInuXml;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * La prueba que fija el mecanismo de la carga cruda (plan JBSSIF, Fase 7, §7.2.4, I7-73; Q60 (a); ADR
 * {@code Jbs_sifen_arquitectura.md}, «I7-73 — Mecanismo de la carga cruda», «La prueba que fija el mecanismo»): las 11
 * filas de esa tabla. {@code internalRawOr} es protegido: se prueba a través de los 14 setters.
 *
 * <p>Sin esperas por tiempo: los casos de hilos se ordenan con cerrojos ({@link CountDownLatch}) y {@code join}. Los
 * {@link Timeout} de esos dos casos son solo un tope contra un bloqueo: no ordenan nada.</p>
 */
public class RawLoadMechanismTest {
    private static final String NS = Constants.SIFEN_NS_URI;
    private static final String IRAW_OR = "internalRawOr";
    private static final String IRAW_OR_DESC = "(Ljava/lang/Class;Ljava/lang/Object;)Ljava/lang/Object;";
    private static final String IRAW = "internalRaw";
    private static final String IRAW_DESC = "(Ljava/lang/Object;Ljava/lang/Runnable;)V";

    @FunctionalInterface
    interface Lector {
        void leer(SifenObjectBase g, Node hijo) throws SifenException;
    }

    /**
     * Uno de los 14 datos: el grupo, el elemento, el ancho del relleno (0 en {@code dCodAuOpe}) y lo que deja hoy el
     * setter a mano con {@code "5"}, con {@code null} y con {@code "1 2"}.
     */
    record Dato(String clase, String grupo, String campo, int ancho, Supplier<SifenObjectBase> crear, BiConsumer<SifenObjectBase, String> set,
            Function<SifenObjectBase, Object> get, Lector readChild, Object conCinco, Object conNull, Object conEspacio) {
        String nombre() {
            return clase + "." + campo;
        }
    }

    private static final List<Dato> DATOS = List.of(
            texto("TgTimb", "gTimb", "dEst", 3, TgTimb::new, (g, v) -> ((TgTimb) g).setdEst(v), g -> ((TgTimb) g).getdEst(),
                    (g, h) -> TgTimbXml.readChild((TgTimb) g, h), null),
            texto("TgTimb", "gTimb", "dPunExp", 3, TgTimb::new, (g, v) -> ((TgTimb) g).setdPunExp(v), g -> ((TgTimb) g).getdPunExp(),
                    (g, h) -> TgTimbXml.readChild((TgTimb) g, h), null),
            texto("TgTimb", "gTimb", "dNumDoc", 7, TgTimb::new, (g, v) -> ((TgTimb) g).setdNumDoc(v), g -> ((TgTimb) g).getdNumDoc(),
                    (g, h) -> TgTimbXml.readChild((TgTimb) g, h), null),
            texto("TgDatRec", "gDatRec", "dCodCliente", 3, TgDatRec::new, (g, v) -> ((TgDatRec) g).setdCodCliente(v),
                    g -> ((TgDatRec) g).getdCodCliente(), (g, h) -> TgDatRecXml.readChild((TgDatRec) g, h), null),
            texto("TgCamItem", "gCamItem", "dDncpG", 8, TgCamItem::new, (g, v) -> ((TgCamItem) g).setdDncpG(v), g -> ((TgCamItem) g).getdDncpG(),
                    (g, h) -> TgCamItemXml.readChild((TgCamItem) g, h), null),
            texto("TgCamDEAsoc", "gCamDEAsoc", "dEstDocAso", 3, TgCamDEAsoc::new, (g, v) -> ((TgCamDEAsoc) g).setdEstDocAso(v),
                    g -> ((TgCamDEAsoc) g).getdEstDocAso(), (g, h) -> TgCamDEAsocXml.readChild((TgCamDEAsoc) g, h), null),
            texto("TgCamDEAsoc", "gCamDEAsoc", "dPExpDocAso", 3, TgCamDEAsoc::new, (g, v) -> ((TgCamDEAsoc) g).setdPExpDocAso(v),
                    g -> ((TgCamDEAsoc) g).getdPExpDocAso(), (g, h) -> TgCamDEAsocXml.readChild((TgCamDEAsoc) g, h), null),
            texto("TgCamDEAsoc", "gCamDEAsoc", "dNumDocAso", 7, TgCamDEAsoc::new, (g, v) -> ((TgCamDEAsoc) g).setdNumDocAso(v),
                    g -> ((TgCamDEAsoc) g).getdNumDocAso(), (g, h) -> TgCamDEAsocXml.readChild((TgCamDEAsoc) g, h), null),
            texto("TgPagCheq", "gPagCheq", "dNumCheq", 8, TgPagCheq::new, (g, v) -> ((TgPagCheq) g).setdNumCheq(v),
                    g -> ((TgPagCheq) g).getdNumCheq(), (g, h) -> TgPagCheqXml.readChild((TgPagCheq) g, h), null),
            new Dato("TgPagTarCD", "gPagTarCD", "dCodAuOpe", 0, TgPagTarCD::new, (g, v) -> ((TgPagTarCD) g).setdCodAuOpe(Integer.parseInt(v)),
                    g -> ((TgPagTarCD) g).getdCodAuOpe(), (g, h) -> TgPagTarCDXml.readChild((TgPagTarCD) g, h), 5L, null, null),
            texto("TrGeVeInu", "rGeVeInu", "dEst", 3, TrGeVeInu::new, (g, v) -> ((TrGeVeInu) g).setdEst(v), g -> ((TrGeVeInu) g).getdEst(),
                    (g, h) -> TrGeVeInuXml.readChild((TrGeVeInu) g, h), null),
            texto("TrGeVeInu", "rGeVeInu", "dPunExp", 3, TrGeVeInu::new, (g, v) -> ((TrGeVeInu) g).setdPunExp(v),
                    g -> ((TrGeVeInu) g).getdPunExp(), (g, h) -> TrGeVeInuXml.readChild((TrGeVeInu) g, h), null),
            texto("TrGeVeInu", "rGeVeInu", "dNumIn", 7, TrGeVeInu::new, (g, v) -> ((TrGeVeInu) g).setdNumIn(v), g -> ((TrGeVeInu) g).getdNumIn(),
                    (g, h) -> TrGeVeInuXml.readChild((TrGeVeInu) g, h), null),
            texto("TrGeVeInu", "rGeVeInu", "dNumFin", 7, TrGeVeInu::new, (g, v) -> ((TrGeVeInu) g).setdNumFin(v),
                    g -> ((TrGeVeInu) g).getdNumFin(), (g, h) -> TrGeVeInuXml.readChild((TrGeVeInu) g, h), null));

    /**
     * Los literales de la línea base del setter a mano: «5» y «1 2» rellenados a su ancho; {@code nulo} con {@code null}.
     * Desde I7-280 (plan JBSSIF, ciclo 2 de E7-10/E7-11) los campos numéricos ({@code soloDigitos}) completan con ceros solo
     * un valor de dígitos: «1 2» queda tal cual (antes, «102» con los espacios cambiados por ceros). El código de cliente y
     * el número de cheque, alfanuméricos, siguen como antes.
     */
    private static Dato texto(String clase, String grupo, String campo, int ancho, Supplier<SifenObjectBase> crear,
            BiConsumer<SifenObjectBase, String> set, Function<SifenObjectBase, Object> get, Lector readChild, String nulo) {
        boolean soloDigitos = !campo.equals("dCodCliente") && !campo.equals("dNumCheq");
        return new Dato(clase, grupo, campo, ancho, crear, set, get, readChild, "0".repeat(ancho - 1) + "5", nulo,
                soloDigitos ? "1 2" : "0".repeat(ancho - 3) + "102");
    }

    private static String justo(int ancho) {
        StringBuilder b = new StringBuilder();
        for (int i = 1; i <= ancho; i++) {
            b.append((char) ('0' + i % 10));
        }
        return b.toString();
    }

    private static List<String> crudos(Dato d) {
        List<String> l = new ArrayList<>();
        l.add("12");
        l.add(justo(d.ancho()));
        l.add("1 2");
        l.add(null);
        return l;
    }

    /**
     * El setter a mano normaliza como en la línea base: «5», {@code null} y «1 2» (en {@code dCodAuOpe}, 5). Desde §7.8
     * (E3-06, I7-73) {@code null} queda {@code null} en los 13 textos; antes, {@code "null"} rellenado a su ancho.
     */
    private static void normaliza(Dato d, String cuando) {
        SifenObjectBase g = d.crear().get();
        normaliza(d, g, cuando);
    }

    private static void normaliza(Dato d, SifenObjectBase g, String cuando) {
        d.set().accept(g, "5");
        Assertions.assertEquals(d.conCinco(), d.get().apply(g), d.nombre() + " («5») " + cuando);
        if (d.ancho() > 0) {
            d.set().accept(g, null);
            Assertions.assertEquals(d.conNull(), d.get().apply(g), d.nombre() + " (null) " + cuando);
            d.set().accept(g, "1 2");
            Assertions.assertEquals(d.conEspacio(), d.get().apply(g), d.nombre() + " («1 2») " + cuando);
        }
    }

    // ================================================================== 1 y 2: los 14 reciben el valor crudo; fuera, se normaliza

    @Test
    public void theFourteenSettersReceiveTheRawValueByInternalRawAndByReadChild() throws Exception {
        Assertions.assertEquals(14, DATOS.size());
        Document doc = XmlSecurity.newDocumentBuilder().newDocument();
        for (Dato d : DATOS) {
            normaliza(d, "antes de cualquier carga");
            if (d.ancho() == 0) {
                // dCodAuOpe: un long mayor que 2147483647, que el setter int no admite
                TgPagTarCD g = new TgPagTarCD();
                g.internalRaw(9876543210L, () -> g.setdCodAuOpe(0));
                Assertions.assertEquals(9876543210L, g.getdCodAuOpe(), "internalRaw directo");
                normaliza(d, g, "después de internalRaw directo");
                TgPagTarCD x = new TgPagTarCD();
                TgPagTarCDXml.readChild(x, hoja(doc, "dCodAuOpe", "9876543210"));
                Assertions.assertEquals(9876543210L, x.getdCodAuOpe(), "readChild");
                normaliza(d, x, "después de readChild");
                continue;
            }
            for (String crudo : crudos(d)) {
                SifenObjectBase g = d.crear().get();
                g.internalRaw(crudo, () -> d.set().accept(g, "9"));
                Assertions.assertEquals(crudo, d.get().apply(g), d.nombre() + " internalRaw directo «" + crudo + "»");
                normaliza(d, g, "después de internalRaw directo «" + crudo + "»");
                SifenObjectBase x = d.crear().get();
                d.readChild().leer(x, hoja(doc, d.campo(), crudo));
                Assertions.assertEquals(crudo, d.get().apply(x), d.nombre() + " readChild «" + crudo + "»");
                normaliza(d, x, "después de readChild «" + crudo + "»");
            }
            normaliza(d, "en una instancia nueva, después de todas las cargas");
        }
    }

    @Test
    public void outsideALoadTheSetterNormalizesAsInTheBaseline() {
        // las dos líneas que nombra el ADR
        TgPagCheq c = new TgPagCheq();
        c.setdNumCheq(null);
        Assertions.assertNull(c.getdNumCheq(), "§7.8 (I7-73): antes, «0000null»");
        TgCamItem i = new TgCamItem();
        i.setdDncpG(null);
        Assertions.assertNull(i.getdDncpG());
        for (Dato d : DATOS) {
            SifenObjectBase g = d.crear().get();
            normaliza(d, g, "antes de la carga");
            g.internalRaw(d.ancho() == 0 ? (Object) 77L : "77", () -> d.set().accept(g, "1"));
            normaliza(d, g, "después de la carga");
        }
    }

    // ================================================================== 3: una sola entrega

    @Test
    public void thePendingValueIsDeliveredOnlyOnce() {
        TgTimb g = new TgTimb();
        g.internalRaw("12", () -> {
            g.setdEst("1");
            g.setdPunExp("1");
        });
        Assertions.assertEquals("12", g.getdEst(), "el primero, crudo");
        Assertions.assertEquals("001", g.getdPunExp(), "el segundo, normalizado");
        TrGeVeInu e = new TrGeVeInu();
        e.internalRaw(null, () -> {
            e.setdNumIn(null);
            e.setdNumFin("5");
        });
        Assertions.assertNull(e.getdNumIn(), "un nulo pendiente se entrega como null");
        // §7.8 (E3-06): el setter con null ya deja null; con «5» se ve que el segundo se normaliza (antes, null y «000null»)
        Assertions.assertEquals("0000005", e.getdNumFin(), "y una sola vez");
    }

    // ================================================================== 4: excepción antes y después del setter

    @Test
    public void anExceptionBeforeOrAfterTheSetterLeavesAndTheSetterNormalizesAgain() {
        for (Dato d : DATOS) {
            SifenObjectBase g = d.crear().get();
            d.set().accept(g, "5");
            Object previo = d.get().apply(g);
            IllegalStateException antes = new IllegalStateException("antes");
            Object crudo = d.ancho() == 0 ? (Object) 9876543210L : "12";
            IllegalStateException a = Assertions.assertThrows(IllegalStateException.class, () -> g.internalRaw(crudo, () -> {
                throw antes;
            }));
            Assertions.assertSame(antes, a, d.nombre() + ": sale la misma excepción");
            Assertions.assertEquals(previo, d.get().apply(g), d.nombre() + ": antes del setter el campo queda como estaba");
            normaliza(d, g, "después de una excepción antes del setter");

            SifenObjectBase h = d.crear().get();
            IllegalStateException despues = new IllegalStateException("después");
            IllegalStateException b = Assertions.assertThrows(IllegalStateException.class, () -> h.internalRaw(crudo, () -> {
                d.set().accept(h, "1");
                throw despues;
            }));
            Assertions.assertSame(despues, b, d.nombre() + ": sale la misma excepción");
            Assertions.assertEquals(crudo, d.get().apply(h), d.nombre() + ": el setter corrió antes de la excepción y asignó el crudo");
            normaliza(d, h, "después de una excepción después del setter");
        }
    }

    // ================================================================== 5: reentrada

    @Test
    public void aNestedLoadOnTheSameObjectKeepsTheOuterOne() {
        TgTimb g = new TgTimb();
        g.internalRaw("A1", () -> {
            g.internalRaw("B2", () -> g.setdPunExp("x"));
            g.setdEst("y");
        });
        Assertions.assertEquals("B2", g.getdPunExp(), "la de adentro entrega su valor");
        Assertions.assertEquals("A1", g.getdEst(), "al salir de la de adentro, la de afuera sigue valiendo");
        TgTimb h = new TgTimb();
        h.internalRaw("A1", () -> {
            h.setdEst("y");
            h.internalRaw("B2", () -> h.setdPunExp("x"));
            h.setdNumDoc("3");
        });
        Assertions.assertEquals("A1", h.getdEst());
        Assertions.assertEquals("B2", h.getdPunExp());
        Assertions.assertEquals("0000003", h.getdNumDoc(), "la de afuera ya se había entregado: normaliza");
        h.setdEst("5");
        Assertions.assertEquals("005", h.getdEst(), "cerradas las dos, normaliza");
    }

    // ================================================================== 6: otro hilo

    /**
     * El hilo A abre una carga sobre {@code g} y se detiene adentro, antes de su setter; el hilo B (el de la prueba)
     * llama al setter del mismo objeto: queda normalizado y no consume nada, porque después A recibe su valor crudo.
     */
    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS) // tope contra un bloqueo; el orden lo dan los cerrojos
    public void anotherThreadCallingTheSetterDuringALoadGetsTheNormalizedValue() throws Throwable {
        TgTimb g = new TgTimb();
        CountDownLatch abierta = new CountDownLatch(1);
        CountDownLatch hechoB = new CountDownLatch(1);
        AtomicReference<Throwable> errorA = new AtomicReference<>();
        Thread a = new Thread(() -> {
            try {
                g.internalRaw("12", () -> {
                    abierta.countDown();
                    esperar(hechoB);
                    g.setdEst("1");
                });
            } catch (Throwable t) {
                errorA.set(t);
            }
        }, "carga-cruda-A");
        a.start();
        abierta.await();
        g.setdEst("4");
        Assertions.assertEquals("004", g.getdEst(), "B, con la carga de A abierta: normalizado");
        g.setdPunExp("4");
        Assertions.assertEquals("004", g.getdPunExp());
        hechoB.countDown();
        a.join();
        if (errorA.get() != null) {
            throw errorA.get();
        }
        Assertions.assertEquals("12", g.getdEst(), "A recibe su valor: B no lo consumió");
        g.setdEst("5");
        Assertions.assertEquals("005", g.getdEst(), "cerrada la carga, normaliza");
    }

    /** Dos objetos cargados a la vez en dos hilos no comparten nada: cada uno recibe el valor de su carga. */
    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS) // tope contra un bloqueo; el orden lo dan los cerrojos
    public void twoObjectsLoadedAtTheSameTimeInTwoThreadsDoNotShare() throws Throwable {
        TgTimb g1 = new TgTimb();
        TgTimb g2 = new TgTimb();
        CountDownLatch abierta = new CountDownLatch(1);
        CountDownLatch hechoB = new CountDownLatch(1);
        AtomicReference<Throwable> errorA = new AtomicReference<>();
        Thread a = new Thread(() -> {
            try {
                g1.internalRaw("11", () -> {
                    abierta.countDown();
                    esperar(hechoB);
                    g1.setdEst("1");
                });
            } catch (Throwable t) {
                errorA.set(t);
            }
        }, "carga-cruda-A");
        a.start();
        abierta.await();
        g2.internalRaw("22", () -> g2.setdEst("2"));
        Assertions.assertEquals("22", g2.getdEst());
        g1.setdPunExp("9");
        Assertions.assertEquals("009", g1.getdPunExp(), "otro hilo sobre g1 con la carga de A abierta: normalizado");
        hechoB.countDown();
        a.join();
        if (errorA.get() != null) {
            throw errorA.get();
        }
        Assertions.assertEquals("11", g1.getdEst());
    }

    private static void esperar(CountDownLatch l) {
        try {
            l.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    // ================================================================== 7: tipo que no coincide

    @Test
    public void aPendingValueOfAnotherTypeIsNotDeliveredAndDoesNotThrow() {
        TgPagTarCD p = new TgPagTarCD();
        Assertions.assertDoesNotThrow(() -> p.internalRaw("x", () -> p.setdCodAuOpe(5)));
        Assertions.assertEquals(5L, p.getdCodAuOpe());
        TgTimb t = new TgTimb();
        Assertions.assertDoesNotThrow(() -> t.internalRaw(123L, () -> t.setdEst("1")));
        Assertions.assertEquals("001", t.getdEst());
        normaliza(DATOS.get(0), t, "después de una carga de otro tipo");
    }

    // ================================================================== 8: subclase sin super

    /** Una subclase de {@code TgTimb} que redefine {@code setdEst} sin llamar a {@code super}. */
    static final class TimbSinSuper extends TgTimb {
        int llamadas;

        @Override
        public void setdEst(String dEst) {
            llamadas++;
        }
    }

    @Test
    public void aSubclassThatDoesNotCallSuperDoesNotThrowAndDoesNotAffectOthers() throws Exception {
        TimbSinSuper s = new TimbSinSuper();
        Assertions.assertDoesNotThrow(() -> s.internalRaw("12", () -> s.setdEst("12")));
        Assertions.assertEquals(1, s.llamadas);
        Assertions.assertNull(s.getdEst(), "la redefinición no asigna");
        Assertions.assertDoesNotThrow(() -> TgTimbXml.readChild(s, hoja(XmlSecurity.newDocumentBuilder().newDocument(), "dEst", "12")));
        Assertions.assertEquals(2, s.llamadas);
        Assertions.assertNull(s.getdEst());
        s.setdPunExp("1");
        Assertions.assertEquals("001", s.getdPunExp(), "cerrada la carga, el valor que nadie consumió no queda pendiente");
        TgTimb otra = new TgTimb();
        otra.setdEst("1");
        Assertions.assertEquals("001", otra.getdEst(), "otra instancia no se ve afectada");
    }

    // ================================================================== 9: setter nulo

    @Test
    public void aNullSetterThrowsNullPointerExceptionBeforeOpeningTheLoad() {
        TgTimb g = new TgTimb();
        NullPointerException e = Assertions.assertThrows(NullPointerException.class, () -> g.internalRaw("12", null));
        Assertions.assertEquals("setter", e.getMessage());
        g.setdEst("1");
        Assertions.assertEquals("001", g.getdEst(), "no quedó ninguna carga abierta");
        for (Dato d : DATOS) {
            SifenObjectBase x = d.crear().get();
            Assertions.assertThrows(NullPointerException.class, () -> x.internalRaw(d.ancho() == 0 ? (Object) 1L : "1", null));
            normaliza(d, x, "después de internalRaw con setter nulo");
        }
    }

    // ================================================================== 10: quién usa el mecanismo, en el bytecode

    /**
     * En los {@code .class} de {@code src/main}: {@code internalRawOr} lo llaman solo los 14 setters de las 7 clases (14
     * llamadas, una por setter) e {@code internalRaw} solo clases de {@code internal.xml} (condiciones 2 y 3 de I7-73). La
     * cantidad de llamadas a {@code internalRaw} se informa y no se fija: el ADR deja envolverlas en un auxiliar.
     * Se buscan las invocaciones por nombre y descriptor (el dueño es la clase del modelo, no la base) y, además, toda
     * referencia del constant pool (una referencia a método no es una invocación).
     */
    @Test
    public void onlyTheFourteenSettersCallInternalRawOrAndOnlyInternalXmlCallsInternalRaw() throws Exception {
        Map<String, Integer> rawOr = new TreeMap<>();
        Map<String, Integer> raw = new TreeMap<>();
        Set<String> refRawOr = new TreeSet<>();
        Set<String> refRaw = new TreeSet<>();
        int clases = 0;
        for (Path f : clasesDeMain()) {
            ClassModel cm = ClassFile.of().parse(Files.readAllBytes(f));
            String clase = cm.thisClass().asInternalName().replace('/', '.');
            clases++;
            for (MethodModel m : cm.methods()) {
                if (m.code().isEmpty()) {
                    continue;
                }
                for (CodeElement e : m.code().get()) {
                    if (e instanceof InvokeInstruction i) {
                        String n = i.name().stringValue();
                        String t = i.type().stringValue();
                        if (IRAW_OR.equals(n) && IRAW_OR_DESC.equals(t)) {
                            rawOr.merge(clase + "." + m.methodName().stringValue(), 1, Integer::sum);
                        } else if (IRAW.equals(n) && IRAW_DESC.equals(t)) {
                            raw.merge(clase + "." + m.methodName().stringValue(), 1, Integer::sum);
                        }
                    }
                }
            }
            for (PoolEntry pe : cm.constantPool()) {
                if (pe instanceof MemberRefEntry r) {
                    if (IRAW_OR.equals(r.name().stringValue())) {
                        refRawOr.add(clase);
                    } else if (IRAW.equals(r.name().stringValue())) {
                        refRaw.add(clase);
                    }
                }
            }
        }
        Assertions.assertTrue(clases > 200, "clases de src/main leídas: " + clases);
        Map<String, Integer> esperado = new TreeMap<>();
        for (Dato d : DATOS) {
            String paquete = d.clase().startsWith("Tr") ? "event" : "de";
            esperado.put("org.javabeanstack.sifen.core.fields.request." + paquete + "." + d.clase() + ".set" + d.campo(), 1);
        }
        Assertions.assertEquals(esperado, rawOr, "internalRawOr: solo los 14 setters, una vez cada uno");
        Assertions.assertEquals(14, rawOr.values().stream().mapToInt(Integer::intValue).sum());
        Set<String> sieteClases = new TreeSet<>();
        for (String k : esperado.keySet()) {
            sieteClases.add(k.substring(0, k.lastIndexOf('.')));
        }
        Assertions.assertEquals(7, sieteClases.size());
        Assertions.assertEquals(sieteClases, refRawOr, "internalRawOr aparece en el constant pool solo de las 7 clases");
        Assertions.assertFalse(raw.isEmpty(), "internalRaw tiene llamadores");
        for (String k : raw.keySet()) {
            Assertions.assertTrue(k.startsWith("org.javabeanstack.sifen.internal.xml."), "internalRaw fuera de internal.xml: " + k);
        }
        for (String k : refRaw) {
            Assertions.assertTrue(k.startsWith("org.javabeanstack.sifen.internal.xml."), "referencia a internalRaw fuera de internal.xml: " + k);
        }
        // la cantidad de llamadas a internalRaw no se fija: el ADR deja envolverlas en un auxiliar de XmlIn; solo se informa
        System.out.println("RawLoadMechanismTest: " + clases + " clases; internalRawOr " + rawOr + "; internalRaw " + raw);
    }

    /** Los {@code .class} de {@code src/main} (la raíz de {@code SifenObjectBase}), sin entrar en carpetas de certificados. */
    private static List<Path> clasesDeMain() throws IOException, URISyntaxException {
        Path raiz = Paths.get(SifenObjectBase.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path dir = raiz.resolve("org/javabeanstack/sifen");
        List<Path> out = new ArrayList<>();
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes a) {
                String n = d.getFileName().toString();
                return n.equals("certificados") || n.equals("certificates") ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path f, BasicFileAttributes a) {
                if (f.getFileName().toString().endsWith(".class")) {
                    out.add(f);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        out.sort(null);
        return out;
    }

    // ================================================================== 11: la base no gana estáticos

    @Test
    public void theBaseDeclaresNoStaticFieldAndOnlyPrivateInstanceFields() {
        List<String> campos = new ArrayList<>();
        for (Field f : SifenObjectBase.class.getDeclaredFields()) {
            Assertions.assertFalse(Modifier.isStatic(f.getModifiers()), "campo estático en la base: " + f);
            Assertions.assertTrue(Modifier.isPrivate(f.getModifiers()), "campo de instancia no privado en la base: " + f);
            campos.add(f.getName());
        }
        campos.sort(null);
        // los nombres son «propuestos» en el ADR: se fija que sean dos (el de internal.calc/(r0) y el de la carga cruda)
        Assertions.assertEquals(2, campos.size(), "la base no gana otro campo por la carga cruda: " + campos);
        for (Class<?> c : SifenObjectBase.class.getDeclaredClasses()) {
            for (Field f : c.getDeclaredFields()) {
                Assertions.assertFalse(Modifier.isStatic(f.getModifiers()), "campo estático en " + c + ": " + f);
            }
        }
    }

    // ------------------------------------------------------------------ apoyo

    private static Node hoja(Document d, String nombre, String valor) {
        Element e = d.createElementNS(NS, nombre);
        if (valor != null && !valor.isEmpty()) {
            e.appendChild(d.createTextNode(valor));
        }
        return Objects.requireNonNull(e);
    }
}
