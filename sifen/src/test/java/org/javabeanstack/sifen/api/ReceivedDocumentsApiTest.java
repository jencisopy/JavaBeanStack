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

    @Test
    public void laApiPublicaDeCdcPartsEsLaFijada() {
        Assertions.assertEquals(new TreeSet<>(CDC_PARTS), firmas(CdcParts.class));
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
