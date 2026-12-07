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
package org.javabeanstack.sifen.api.entrada;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Estado de carga de un <i>builder</i> de la entrada neutra (plan JBSENT, Fase 2): convierte lo que recibe cada
 * método (normalizaciones N2, N3, N5 y N6; rango de D27) y lleva los <b>valores no admitidos</b> (D26), con el
 * nombre del dato como clave y el valor original como texto, en orden de carga.
 *
 * <p>Cada dato tiene tres estados: no cargado, cargado con un valor admitido o cargado con un valor no admitido. La
 * última llamada gana: un valor admitido o un {@code null} quitan el valor no admitido anterior del mismo dato, y uno
 * no admitido reemplaza al anterior. Ningún método lanza (D43). No es parte del contrato (package-private) y no es
 * seguro entre hilos, igual que los <i>builders</i>.</p>
 */
final class Carga {
    /** Cota de dígitos enteros y de decimales de los importes y las cantidades (DA9). */
    static final int MAX_DIGITOS = 18;
    /** Primer año que cabe en el formato de fecha del MT (AAAA, F 10 y F 19; DA16). */
    static final int ANIO_MINIMO = 1;
    /** Último año que cabe en el formato de fecha del MT (AAAA; DA16). */
    static final int ANIO_MAXIMO = 9999;

    private final LinkedHashMap<String, String> noAdmitidos = new LinkedHashMap<>();

    /**
     * Copia los valores no admitidos de un objeto ya construido (para derivar otro con su <i>builder</i>).
     *
     * @param origen los valores no admitidos del objeto.
     */
    void copiar(Map<String, String> origen) {
        if (origen != null) {
            noAdmitidos.putAll(origen);
        }
    }

    /**
     * Marca el dato como admitido o no cargado: quita su valor no admitido, si había uno.
     *
     * @param clave el nombre del dato.
     */
    void admitido(String clave) {
        noAdmitidos.remove(clave);
    }

    /**
     * Registra un valor no admitido (D26).
     *
     * @param clave el nombre del dato.
     * @param original el valor que se cargó.
     */
    void noAdmitido(String clave, Object original) {
        noAdmitidos.remove(clave);
        noAdmitidos.put(clave, String.valueOf(original));
    }

    /**
     * Dice si el dato quedó con un valor no admitido: entonces no recibe valor por omisión (E1-23).
     *
     * @param clave el nombre del dato.
     * @return {@code true} si el dato tiene un valor no admitido.
     */
    boolean esNoAdmitido(String clave) {
        return noAdmitidos.containsKey(clave);
    }

    /**
     * Los valores no admitidos, en una copia inmodificable.
     *
     * @return la copia, en orden de carga.
     */
    Map<String, String> mapa() {
        return Valores.mapa(noAdmitidos);
    }

    /**
     * Un enum cargado por su firma: siempre admitido.
     *
     * @param <E> el enum.
     * @param clave el nombre del dato.
     * @param valor el valor; {@code null} es «no cargado».
     * @return el valor.
     */
    <E extends Enum<E>> E enumerado(String clave, E valor) {
        admitido(clave);
        return valor;
    }

    /**
     * Un código numérico del MT (N2): lo busca por {@code getVal()}.
     *
     * @param <E> el enum.
     * @param clave el nombre del dato.
     * @param valores las constantes del enum.
     * @param codigo el código; {@code null} es «no cargado».
     * @param val cómo se lee el código de una constante.
     * @return la constante, o {@code null} si no se cargó o si el código no existe (valor no admitido).
     */
    <E extends Enum<E>> E codigo(String clave, E[] valores, Integer codigo, ToIntFunction<E> val) {
        if (codigo == null) {
            admitido(clave);
            return null;
        }
        for (E e : valores) {
            if (val.applyAsInt(e) == codigo.intValue()) {
                admitido(clave);
                return e;
            }
        }
        noAdmitido(clave, codigo);
        return null;
    }

    /**
     * Un código alfabético del MT (N2): lo busca por {@code name()}, con {@code trim()} y sin distinguir mayúsculas.
     *
     * @param <E> el enum.
     * @param clave el nombre del dato.
     * @param valores las constantes del enum.
     * @param codigo el código; {@code null} o vacío es «no cargado».
     * @return la constante, o {@code null} si no se cargó o si el código no existe (valor no admitido).
     */
    <E extends Enum<E>> E codigo(String clave, E[] valores, String codigo) {
        String t = Valores.texto(codigo);
        if (t == null) {
            admitido(clave);
            return null;
        }
        for (E e : valores) {
            if (e.name().equalsIgnoreCase(t)) {
                admitido(clave);
                return e;
            }
        }
        noAdmitido(clave, codigo);
        return null;
    }

    /**
     * Un número que no es un importe y va a un setter {@code short} de {@code Tg*} (D27).
     *
     * @param clave el nombre del dato.
     * @param valor el número; {@code null} es «no cargado».
     * @return el número, o {@code null} si no se cargó o no cabe en un {@code short} (valor no admitido).
     */
    Integer corto(String clave, Integer valor) {
        if (valor != null && (valor < Short.MIN_VALUE || valor > Short.MAX_VALUE)) {
            noAdmitido(clave, valor);
            return null;
        }
        admitido(clave);
        return valor;
    }

    /**
     * Un número que no es un importe y va a un setter {@code int}, {@code long}, {@code String} o
     * {@code BigInteger} de {@code Tg*}: cabe siempre (D27).
     *
     * @param <T> {@code Integer} o {@code Long}.
     * @param clave el nombre del dato.
     * @param valor el número; {@code null} es «no cargado».
     * @return el número.
     */
    <T extends Number> T entero(String clave, T valor) {
        admitido(clave);
        return valor;
    }

    /**
     * Un importe o una cantidad con la firma {@code BigDecimal} (D14).
     *
     * @param clave el nombre del dato.
     * @param valor el importe; {@code null} es «no cargado».
     * @return el importe, con su escala, o {@code null} si queda fuera de la cota (DA9).
     */
    BigDecimal importe(String clave, BigDecimal valor) {
        if (fueraDeCota(valor)) {
            noAdmitido(clave, valor);
            return null;
        }
        admitido(clave);
        return valor;
    }

    /**
     * Un importe o una cantidad con el atajo {@code long} (N5): sin decimales.
     *
     * @param clave el nombre del dato.
     * @param valor el importe.
     * @return el importe, o {@code null} si tiene 19 dígitos (fuera de la cota, DA9).
     */
    BigDecimal importe(String clave, long valor) {
        return importe(clave, BigDecimal.valueOf(valor));
    }

    /**
     * Un importe o una cantidad con el atajo {@code String} (N5): {@code new BigDecimal(texto.trim())}. Un texto que
     * no es un número (coma, más de un punto, letras) no lanza: es un valor no admitido (D43).
     *
     * @param clave el nombre del dato.
     * @param valor el texto; {@code null} o vacío es «no cargado».
     * @return el importe, o {@code null} si no se cargó, no es un número o queda fuera de la cota (DA9).
     */
    BigDecimal importe(String clave, String valor) {
        String t = Valores.texto(valor);
        if (t == null) {
            admitido(clave);
            return null;
        }
        BigDecimal b;
        try {
            b = new BigDecimal(t);
        } catch (RuntimeException e) {
            noAdmitido(clave, valor);
            return null;
        }
        if (fueraDeCota(b)) {
            noAdmitido(clave, valor);
            return null;
        }
        admitido(clave);
        return b;
    }

    /**
     * Cota de todo importe y cantidad de la entrada (DA9, que precisa DA3; I3-01, M3-04, M2-11): un importe con más de
     * {@value #MAX_DIGITOS} dígitos enteros o más de {@value #MAX_DIGITOS} decimales no se carga: queda como valor no
     * admitido. El formato más ancho del manual técnico es N 1-15p(0-8): solo se rechaza lo que nunca validaría; de 16 a
     * 18 dígitos enteros lo sigue informando la validación. Un cero con más de {@value #MAX_DIGITOS} decimales
     * ({@code "0E-2000000000"}) también queda fuera (M2-11): no tiene cifras significativas, pero su escala no cabe en
     * ningún dato y no se podría escribir ni mostrar.
     *
     * <p>Se mide antes de cualquier otra operación sobre el valor: los enteros con {@code precision() - scale()} y los
     * decimales con la escala después de {@code stripTrailingZeros()}, que no expande el número. Así un exponente
     * enorme ({@code "1E+100000000"}) no deja el hilo calculando, ni acá ni en la validación ni en el armado. El valor
     * admitido no cambia: conserva su escala tal como se cargó (D14). No es una normalización (D12): el valor se acepta
     * o se rechaza. El original rechazado se guarda con {@code toString()} (o el texto tal como llegó), nunca con
     * {@code toPlainString()}, que sí lo expandiría.</p>
     *
     * @param valor el importe; {@code null} cumple.
     * @return {@code true} si queda fuera de la cota.
     */
    static boolean fueraDeCota(BigDecimal valor) {
        if (valor == null) {
            return false;
        }
        long escala = valor.scale();
        if ((long) valor.precision() - escala > MAX_DIGITOS) {
            return true;
        }
        if (escala <= MAX_DIGITOS) {
            return false;
        }
        return valor.signum() == 0 || valor.stripTrailingZeros().scale() > MAX_DIGITOS;
    }

    /**
     * Un GTIN como texto (N6): pasa a número si son solo dígitos y cabe en un {@code long}.
     *
     * @param clave el nombre del dato.
     * @param valor el texto; {@code null} o vacío es «no cargado».
     * @return el número, o {@code null} si no se cargó o no es admitido.
     */
    Long gtin(String clave, String valor) {
        String t = Valores.texto(valor);
        if (t == null) {
            admitido(clave);
            return null;
        }
        if (Valores.soloDigitos(t)) {
            try {
                Long l = Long.valueOf(t);
                admitido(clave);
                return l;
            } catch (RuntimeException e) {
                // más dígitos de los que caben en un long: valor no admitido
            }
        }
        noAdmitido(clave, valor);
        return null;
    }

    /**
     * La cota de fechas de DA16, en un solo lugar: el año tiene que caber en el formato AAAA del MT (de 1 a 9999). Se
     * mira sobre la fecha ya normalizada (después de N3: llevarla a la hora de Asunción puede cambiar el año).
     *
     * @param anio el año de la fecha ya normalizada.
     * @return {@code true} si el año cabe en el formato del MT.
     */
    static boolean anioAdmitido(int anio) {
        return anio >= ANIO_MINIMO && anio <= ANIO_MAXIMO;
    }

    /**
     * Aplica la cota de DA16 a una fecha ya normalizada: si el año no cabe, la fecha no se carga y el valor original
     * queda como no admitido (D26).
     *
     * @param <T> el tipo de la fecha normalizada.
     * @param clave el nombre del dato.
     * @param original lo que se pasó, antes de N3 (se guarda su {@code toString()}).
     * @param normalizada la fecha ya normalizada.
     * @param anio el año de la fecha normalizada.
     * @return la fecha, o {@code null} si el año no cabe.
     */
    private <T> T cotaDeFecha(String clave, Object original, T normalizada, int anio) {
        if (!anioAdmitido(anio)) {
            noAdmitido(clave, original);
            return null;
        }
        admitido(clave);
        return normalizada;
    }

    /**
     * Una fecha sin hora: se carga tal cual, con la cota de DA16. Una fecha con año fuera de 1 a 9999 no se carga:
     * queda como valor no admitido.
     *
     * @param clave el nombre del dato.
     * @param valor la fecha; {@code null} es «no cargado».
     * @return la fecha, o {@code null} si no se cargó o su año no cabe en el formato del MT (valor no admitido).
     */
    LocalDate fecha(String clave, LocalDate valor) {
        if (valor == null) {
            admitido(clave);
            return null;
        }
        return cotaDeFecha(clave, valor, valor, valor.getYear());
    }

    /**
     * Una fecha con hora local (N3): se toma como hora de Asunción y se le quitan las fracciones de segundo (D37). Una
     * fecha con año fuera de 1 a 9999 no se carga: queda como valor no admitido (DA16).
     *
     * @param clave el nombre del dato.
     * @param valor la fecha; {@code null} es «no cargado».
     * @return la fecha normalizada, o {@code null} si no se cargó o su año no cabe (valor no admitido).
     */
    LocalDateTime fecha(String clave, LocalDateTime valor) {
        if (valor == null) {
            admitido(clave);
            return null;
        }
        LocalDateTime l = valor.truncatedTo(ChronoUnit.SECONDS);
        return cotaDeFecha(clave, valor, l, l.getYear());
    }

    /**
     * Una fecha con zona (N3): pasa a la hora de Asunción, sin fracciones de segundo. Una fecha con año fuera de 1 a
     * 9999, ya en la hora de Asunción, no se carga: queda como valor no admitido (DA16).
     *
     * @param clave el nombre del dato.
     * @param valor la fecha; {@code null} es «no cargado».
     * @return la fecha normalizada, o {@code null} si no se cargó, no se puede convertir o su año no cabe (valor no
     *         admitido).
     */
    LocalDateTime fecha(String clave, ZonedDateTime valor) {
        if (valor == null) {
            admitido(clave);
            return null;
        }
        LocalDateTime l;
        try {
            l = valor.withZoneSameInstant(Valores.ASUNCION).toLocalDateTime().truncatedTo(ChronoUnit.SECONDS);
        } catch (RuntimeException e) {
            noAdmitido(clave, valor);
            return null;
        }
        return cotaDeFecha(clave, valor, l, l.getYear());
    }

    /**
     * Un instante (N3): pasa a la hora de Asunción, sin fracciones de segundo. Un instante con año fuera de 1 a 9999, ya
     * en la hora de Asunción, no se carga: queda como valor no admitido (DA16).
     *
     * @param clave el nombre del dato.
     * @param valor el instante; {@code null} es «no cargado».
     * @return la fecha normalizada, o {@code null} si no se cargó, no se puede convertir o su año no cabe (valor no
     *         admitido).
     */
    LocalDateTime fecha(String clave, Instant valor) {
        if (valor == null) {
            admitido(clave);
            return null;
        }
        LocalDateTime l;
        try {
            l = LocalDateTime.ofInstant(valor, Valores.ASUNCION).truncatedTo(ChronoUnit.SECONDS);
        } catch (RuntimeException e) {
            noAdmitido(clave, valor);
            return null;
        }
        return cotaDeFecha(clave, valor, l, l.getYear());
    }
}
