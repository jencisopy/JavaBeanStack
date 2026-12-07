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
package org.javabeanstack.sifen.test.extended;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.PoliticaComprobante;
import org.javabeanstack.sifen.api.extended.ResultadoAjuste;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * CA8-09: el techo y la política del gestor de eventos son los del diseño («El techo», «La política», D45).
 */
public class TechoPoliticaComprobanteTest {
    private static final String LISTA = String.join(", ", DatosGestor.TECHO);

    /** El techo son las 15 rutas escritas en el test, en ese orden, y no se puede modificar. */
    @Test
    public void elTechoEsElDelDisenoEnSuOrdenYNoSeModifica() {
        Assertions.assertEquals(15, DatosGestor.TECHO.size());
        Assertions.assertEquals(DatosGestor.TECHO, PoliticaComprobante.getTecho());
        List<String> techo = PoliticaComprobante.getTecho();
        Assertions.assertThrows(UnsupportedOperationException.class, () -> techo.add("receptor.ruc"));
        Assertions.assertThrows(UnsupportedOperationException.class, () -> techo.remove(0));
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> PoliticaComprobante.todoElTecho().getCampos().add("receptor.ruc"));
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> PoliticaComprobante.todoElTecho().getCamposSoloVaciado().add("receptor.ruc"));
    }

    /**
     * Ningún campo del techo tiene valor por omisión de la entrada (invariante del techo, R31): cargado, el gestor lo
     * vacía y el getter da {@code null}, con un ajuste {@code VACIADO}.
     */
    @Test
    public void ningunCampoDelTechoTieneValorPorOmision() {
        Map<String, Function<Comprobante, Object>> getters = DatosGestor.getters();
        Assertions.assertEquals(DatosGestor.TECHO, new ArrayList<>(getters.keySet()));
        for (String ruta : DatosGestor.TECHO) {
            String enLaVista = DatosGestor.enLaVista(ruta);
            Comprobante sin = DatosGestor.factura().build();
            Assertions.assertNotNull(getters.get(ruta).apply(sin), ruta + " está cargado en los datos");
            Comprobante e = DatosGestor.factura().gestor(v -> v.clear(enLaVista)).build();
            Assertions.assertNull(getters.get(ruta).apply(e), ruta);
            Assertions.assertEquals(1, e.getAjustes().size(), ruta);
            Assertions.assertEquals(ResultadoAjuste.VACIADO, e.getAjustes().get(0).getResultado(), ruta);
            Assertions.assertEquals(enLaVista, e.getAjustes().get(0).getRuta());
        }
    }

    static List<Object[]> rutasQueNoSirven() {
        return Arrays.asList(new Object[] {"receptor.ruc"}, new Object[] {"transporte.entregas[0].telefono"},
                new Object[] {null}, new Object[] {""}, new Object[] {"no.existe"}, new Object[] {"items[].cantidad"},
                new Object[] {" receptor.telefono"});
    }

    /** Una ruta fuera del techo, con índice, nula o vacía lanza {@code IllegalArgumentException} con el mensaje de D43. */
    @ParameterizedTest(name = "campo y campoSoloVaciado con \"{0}\" lanzan")
    @MethodSource("rutasQueNoSirven")
    public void unaRutaQueNoSirveLanzaConElMetodoLaRutaYLaLista(String ruta) {
        for (String metodo : List.of("campo", "campoSoloVaciado")) {
            PoliticaComprobante.Builder b = PoliticaComprobante.create();
            IllegalArgumentException x = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> {
                        if (metodo.equals("campo")) {
                            b.campo(ruta);
                        } else {
                            b.campoSoloVaciado(ruta);
                        }
                    });
            Assertions.assertEquals("PoliticaComprobante." + metodo + ": la ruta \"" + ruta + "\" no es un campo que un gestor "
                    + "pueda modificar. Los campos permitidos son los de PoliticaComprobante.getTecho(): " + LISTA + ".",
                    x.getMessage());
        }
    }

    /** {@code todoElTecho()} permite las 15 con lo que el techo deja: asignar en las 12, vaciar en las 15. */
    @Test
    public void todoElTechoPermiteLasQuinceConLoQueElTechoDeja() {
        PoliticaComprobante todo = PoliticaComprobante.todoElTecho();
        Assertions.assertEquals(todo, PoliticaComprobante.todoElTecho());
        Assertions.assertEquals(DatosGestor.TECHO, new ArrayList<>(todo.getCampos()));
        Assertions.assertTrue(todo.getCamposSoloVaciado().isEmpty());
        for (String ruta : DatosGestor.TECHO) {
            String enLaVista = DatosGestor.enLaVista(ruta);
            boolean[] permitido = new boolean[1];
            DatosGestor.factura().politica(todo).gestor(v -> permitido[0] = v.isPermitido(enLaVista)).build();
            Assertions.assertEquals(!DatosGestor.SOLO_VACIAR.contains(ruta), permitido[0], ruta);
            Comprobante e = DatosGestor.factura().politica(todo).gestor(v -> v.clear(enLaVista)).build();
            Assertions.assertEquals(ResultadoAjuste.VACIADO, e.getAjustes().get(0).getResultado(), ruta);
        }
        // sin política es lo mismo que todoElTecho()
        Comprobante sinPolitica = DatosGestor.factura().gestor(v -> v.set("receptor.email", "otro@example.com")).build();
        Assertions.assertEquals("otro@example.com", sinPolitica.getReceptor().getEmail());
        Comprobante politicaNula = DatosGestor.factura().politica(null).gestor(v -> v.set("receptor.email", "otro@example.com"))
                .build();
        Assertions.assertEquals("otro@example.com", politicaNula.getReceptor().getEmail());
    }

    /** {@code create().build()} no permite ninguna: ni asignar ni vaciar. */
    @Test
    public void unaPoliticaVaciaNoPermiteNinguna() {
        PoliticaComprobante vacia = PoliticaComprobante.create().build();
        Assertions.assertTrue(vacia.getCampos().isEmpty());
        Assertions.assertTrue(vacia.getCamposSoloVaciado().isEmpty());
        for (String ruta : DatosGestor.TECHO) {
            String enLaVista = DatosGestor.enLaVista(ruta);
            boolean[] permitido = {true};
            Comprobante e = DatosGestor.factura().politica(vacia).gestor(v -> {
                permitido[0] = v.isPermitido(enLaVista);
                v.clear(enLaVista);
            }).build();
            Assertions.assertFalse(permitido[0], ruta);
            Assertions.assertEquals(DatosGestor.factura().build(), e, ruta + ": no cambió nada");
            Ajuste a = e.getAjustes().get(0);
            Assertions.assertEquals(ResultadoAjuste.IGNORADO_NO_PERMITIDO, a.getResultado(), ruta);
            Assertions.assertEquals("La política no permite modificar este campo.", a.getMotivo(), ruta);
        }
    }

    /** {@code campoSoloVaciado} permite {@code clear} y no {@code set}. */
    @Test
    public void campoSoloVaciadoPermiteVaciarYNoAsignar() {
        PoliticaComprobante p = PoliticaComprobante.create().campoSoloVaciado("receptor.telefono").build();
        Comprobante vaciada = DatosGestor.factura().politica(p).gestor(v -> v.clear("receptor.telefono")).build();
        Assertions.assertNull(vaciada.getReceptor().getTelefono());
        Assertions.assertEquals(ResultadoAjuste.VACIADO, vaciada.getAjustes().get(0).getResultado());
        boolean[] permitido = {true};
        Comprobante asignada = DatosGestor.factura().politica(p).gestor(v -> {
            permitido[0] = v.isPermitido("receptor.telefono");
            v.set("receptor.telefono", "021 999999");
        }).build();
        Assertions.assertFalse(permitido[0]);
        Assertions.assertEquals("021 111111", asignada.getReceptor().getTelefono());
        Assertions.assertEquals("La política solo permite vaciar este campo.", asignada.getAjustes().get(0).getMotivo());
    }

    /** Las rutas se devuelven tal como se declararon, en el orden del techo; si se nombran dos veces, gana la última. */
    @Test
    public void lasRutasSeDevuelvenComoSeDeclararonYGanaLaUltima() {
        PoliticaComprobante p = PoliticaComprobante.create()
                .campo("receptor.ubicacion")
                .campoSoloVaciado("receptor.telefono")
                .campo("receptor.numeroCasa")
                .campo("infoEmisor")
                .campoSoloVaciado("infoEmisor")
                .build();
        Assertions.assertEquals(List.of("receptor.numeroCasa", "receptor.ubicacion"), new ArrayList<>(p.getCampos()));
        Assertions.assertEquals(List.of("infoEmisor", "receptor.telefono"), new ArrayList<>(p.getCamposSoloVaciado()));
        Assertions.assertEquals("PoliticaComprobante[campos=[receptor.numeroCasa, receptor.ubicacion], "
                + "camposSoloVaciado=[infoEmisor, receptor.telefono]]", p.toString());
    }

    /** {@code equals} y {@code hashCode} por valor. */
    @Test
    public void equalsYHashCodePorValor() {
        PoliticaComprobante a = PoliticaComprobante.create().campo("receptor.email").campoSoloVaciado("receptor.telefono").build();
        PoliticaComprobante b = PoliticaComprobante.create().campoSoloVaciado("receptor.telefono").campo("receptor.email").build();
        PoliticaComprobante c = PoliticaComprobante.create().campoSoloVaciado("receptor.email").campoSoloVaciado("receptor.telefono")
                .build();
        Assertions.assertNotSame(a, b);
        Assertions.assertEquals(a, b);
        Assertions.assertEquals(a.hashCode(), b.hashCode());
        Assertions.assertNotEquals(a, c);
        Assertions.assertNotEquals(a, null);
        Assertions.assertNotEquals(a, PoliticaComprobante.todoElTecho());
        PoliticaComprobante.Builder t = PoliticaComprobante.create();
        for (String ruta : DatosGestor.TECHO) {
            t.campo(ruta);
        }
        Assertions.assertEquals(PoliticaComprobante.todoElTecho(), t.build());
        Assertions.assertEquals(PoliticaComprobante.todoElTecho().hashCode(), t.build().hashCode());
    }
}
