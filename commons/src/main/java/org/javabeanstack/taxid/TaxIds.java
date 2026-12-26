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
package org.javabeanstack.taxid;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validación y formateo local de identificadores fiscales por país y tipo.
 *
 * <p>Ningún método de validación, deducción o formateo lanza excepción por el
 * contenido de sus parámetros; {@link #compactExpression(String)} exige un
 * nombre o ruta de columna válido, y {@link #compactParameter(String)}, un nombre
 * de parámetro válido. Los códigos de país se aceptan en ISO 3166-1
 * alfa-2 o alfa-3, y las siglas de tipo sin distinguir mayúsculas; en ambos se
 * ignoran los espacios de los extremos.</p>
 *
 * @author Jorge Enciso
 */
public final class TaxIds {

    /** Largo máximo de la sigla de un tipo: el de las columnas que la guardan. */
    public static final int MAX_TYPE_LENGTH = 5;

    /** Separadores que se ignoran en la forma compacta, en Java y en consultas. */
    private static final String COMPACT_SEPARATORS = "-./ ";

    /** Identificador o ruta de columna válido en JPQL/SQL. */
    private static final Pattern COLUMN_PATH = Pattern.compile(
            "[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*");

    /** Nombre de parámetro válido en JPQL/SQL, sin los dos puntos. */
    private static final Pattern PARAMETER_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    /** Países con reglas. Para agregar uno se suma acá su clase de reglas. */
    private static final Map<String, CountryRules> COUNTRIES = byCountry(
            new ParaguayRules(),
            new BrazilRules(),
            new ArgentinaRules(),
            new ChileRules(),
            new UruguayRules(),
            new BoliviaRules(),
            new PeruRules(),
            new ChinaRules(),
            new UnitedStatesRules(),
            new ColombiaRules(),
            new EcuadorRules(),
            new MexicoRules(),
            new CostaRicaRules(),
            new SpainRules(),
            new PortugalRules(),
            new ItalyRules(),
            new GermanyRules(),
            new FranceRules(),
            new NetherlandsRules(),
            new BelgiumRules(),
            new LuxembourgRules(),
            new AustriaRules(),
            new IrelandRules(),
            new UnitedKingdomRules(),
            new SwitzerlandRules(),
            new DenmarkRules(),
            new SwedenRules(),
            new FinlandRules(),
            new NorwayRules(),
            new PolandRules(),
            new CzechiaRules(),
            new SlovakiaRules(),
            new HungaryRules(),
            new SloveniaRules(),
            new CroatiaRules(),
            new EstoniaRules(),
            new LatviaRules(),
            new LithuaniaRules(),
            new GreeceRules(),
            new CyprusRules(),
            new MaltaRules(),
            new RomaniaRules(),
            new BulgariaRules(),
            // TAXAFR — Tanda 1 (África y Oriente Medio)
            new SouthAfricaRules(),
            new NigeriaRules(),
            new KenyaRules(),
            new GhanaRules(),
            new MauritiusRules(),
            new UgandaRules(),
            new SeychellesRules(),
            new KuwaitRules(),
            new OmanRules(),
            // TAXAFR — Tanda 2
            new IcelandRules(),
            new LiechtensteinRules(),
            new UkraineRules(),
            new GeorgiaRules(),
            new AlbaniaRules(),
            new MoldovaRules(),
            new ArmeniaRules(),
            new AzerbaijanRules(),
            // TAXAFR — Tanda 3
            new AndorraRules(),
            new SanMarinoRules(),
            new SerbiaRules(),
            new BosniaHerzegovinaRules(),
            new JerseyRules(),
            new GuernseyRules(),
            new IsleOfManRules(),
            new GreenlandRules(),
            new MaldivesRules(),
            new NauruRules(),
            new CookIslandsRules(),
            new MarshallIslandsRules(),
            // TAXAME — Tanda 1
            new PanamaRules(),
            new CanadaRules(),
            new JamaicaRules(),
            new BarbadosRules(),
            new DominicanRepublicRules(),
            new TrinidadAndTobagoRules(),
            new PuertoRicoRules(),
            // TAXAME — Tanda 2
            new BelizeRules(),
            new ArubaRules(),
            new GrenadaRules(),
            new AnguillaRules(),
            new DominicaRules(),
            new SaintLuciaRules(),
            new TaiwanRules(),
            new VietnamRules(),
            // TAXASI — Asia y Oceanía
            new JapanRules(),
            new AustraliaRules(),
            new NewZealandRules(),
            new SouthKoreaRules(),
            new IndiaRules(),
            new SingaporeRules(),
            new IsraelRules(),
            new TurkeyRules(),
            new RussiaRules(),
            new IndonesiaRules(),
            new ThailandRules(),
            new HongKongRules(),
            new MalaysiaRules(),
            new SaudiArabiaRules(),
            new QatarRules(),
            new KazakhstanRules(),
            new PakistanRules());

    /** Código alfa-2 por código alfa-2 y alfa-3. */
    private static final Map<String, String> ISO_CODES = isoCodes();

    private TaxIds() {
    }

    /**
     * Devuelve los tipos de identificador fiscal de un país.
     *
     * @param countryCode código ISO del país.
     * @return tipos en el orden en que se ofrecen; vacía si el país no tiene
     * reglas.
     */
    public static List<TaxIdType> getTypes(String countryCode) {
        CountryRules rules = rulesOf(countryCode);
        return rules == null ? List.of() : rules.types();
    }

    /**
     * Indica si una sigla es más larga que la de cualquier tipo, sin contar los
     * espacios de los extremos: no puede ser de ningún país ni entra en la
     * columna.
     *
     * @param typeCode sigla del tipo; puede ser nula.
     * @return verdadero si supera {@link #MAX_TYPE_LENGTH}.
     */
    public static boolean isTypeTooLong(String typeCode) {
        return typeCode != null && typeCode.trim().length() > MAX_TYPE_LENGTH;
    }

    /**
     * Valida un identificador fiscal contra el tipo indicado.
     *
     * <p>Sin valor el resultado es {@link TaxIdCause#EMPTY} aunque también falte
     * el tipo: no hay nada que evaluar.</p>
     *
     * @param countryCode código ISO del país emisor.
     * @param typeCode sigla del tipo.
     * @param value identificador fiscal.
     * @return resultado de la validación, nunca nulo.
     */
    public static TaxIdResult validate(String countryCode, String typeCode, String value) {
        String country = toCountryCode(countryCode);
        CountryRules rules = rulesOf(countryCode);
        if (rules == null) {
            return notEvaluated(TaxIdStatus.UNSUPPORTED, country, value,
                    country == null ? TaxIdCause.COUNTRY_UNKNOWN : TaxIdCause.COUNTRY_UNSUPPORTED);
        }
        TaxIdRule rule = rules.find(typeCode);
        if (rule == null && !isEmpty(typeCode)) {
            return notEvaluated(TaxIdStatus.UNSUPPORTED, country, value, TaxIdCause.TYPE_UNKNOWN);
        }
        if (isEmpty(value)) {
            return notEvaluated(TaxIdStatus.UNDETERMINED, country, value, TaxIdCause.EMPTY);
        }
        if (rule == null) {
            return notEvaluated(TaxIdStatus.UNDETERMINED, country, value, TaxIdCause.TYPE_REQUIRED);
        }
        return rule.validate(value);
    }

    /**
     * Propone el tipo de un identificador fiscal que no lo tiene guardado. El
     * formato se evalúa sin exigir que el dígito verificador coincida.
     *
     * @param countryCode código ISO del país emisor.
     * @param value identificador fiscal.
     * @param hints datos del registro que ayudan a decidir; puede ser nulo.
     * @return tipo deducido y su criterio, o sin tipo si no hay uno solo posible.
     */
    public static TaxIdDeduction deduce(String countryCode, String value, TaxIdHints hints) {
        CountryRules rules = rulesOf(countryCode);
        if (rules == null || isEmpty(value)) {
            return new TaxIdDeduction(null, TaxIdDeductionSource.NONE, List.of());
        }
        return rules.deduce(value, hints);
    }

    /**
     * Devuelve la forma canónica de un identificador fiscal, para comparar.
     *
     * @param countryCode código ISO del país emisor.
     * @param typeCode sigla del tipo.
     * @param value identificador fiscal.
     * @return valor sin la puntuación que el tipo admite; si el país o el tipo no
     * tienen regla, recortado y con las letras ASCII en mayúsculas; cadena vacía si es
     * nulo.
     */
    public static String canonical(String countryCode, String typeCode, String value) {
        CountryRules rules = rulesOf(countryCode);
        TaxIdRule rule = rules == null ? null : rules.find(typeCode);
        return rule == null || value == null ? plain(value) : rule.normalize(value);
    }

    /**
     * Formatea un identificador para su presentación en campos de entrada según el
     * país y el tipo indicados, de manera idempotente y sin alterar valores
     * incompletos o con estructura incompatible.
     *
     * @param countryCode código ISO del país del registro (alfa-2 o alfa-3);
     * admite nulo o vacío.
     * @param typeCode sigla del tipo elegido (p. ej. {@code "RUC"}, {@code "CNPJ"});
     * admite nulo o vacío.
     * @param value texto ingresado por el usuario; si es nulo devuelve {@code null}.
     * @return texto formateado o recortado ({@code trim}), o {@code null} si
     * {@code value} es nulo.
     */
    public static String format(String countryCode, String typeCode, String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        CountryRules rules = rulesOf(countryCode);
        return rules == null ? trimmed : rules.formatEntry(typeCode, trimmed);
    }

    /**
     * Devuelve la forma compacta de un identificador para búsqueda o comparación
     * sin puntuación: quita exclusivamente {@code '-'}, {@code '.'}, {@code '/'} y
     * el espacio ({@code ' '}), y pasa las letras ASCII ({@code a-z}) a mayúsculas
     * sin depender del {@link Locale}. Las demás letras ({@code ñ}, {@code ç})
     * quedan como llegan: para comparar en una consulta, el resultado viaja en un
     * parámetro escrito con {@link #compactParameter(String)}.
     *
     * @param value identificador; si es nulo devuelve {@code null}.
     * @return texto sin los cuatro separadores y con letras ASCII en mayúsculas, o
     * {@code null} si {@code value} es nulo.
     */
    public static String compact(String value) {
        if (value == null) {
            return null;
        }
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (COMPACT_SEPARATORS.indexOf(c) < 0) {
                result.append(c);
            }
        }
        return TaxIdRule.toUpperAscii(result.toString());
    }

    /**
     * Devuelve la expresión JPQL/SQL estándar que quita de una columna los mismos
     * separadores que {@link #compact(String)} ({@code '-'}, {@code '.'},
     * {@code '/'} y {@code ' '}) y la pasa a mayúsculas con {@code upper}.
     *
     * <p>No siempre da el mismo texto que {@code compact}: {@code upper} es la
     * función de la base y también cambia las letras no ASCII ({@code ñ} a
     * {@code Ñ}). Por eso se compara siempre contra
     * {@link #compactParameter(String)}, que pasa el valor por la misma función:</p>
     *
     * <pre>{@code
     * compactExpression("o.taxid") + " = " + compactParameter("taxid")
     * }</pre>
     *
     * <p>con {@code compact(texto)} como valor del parámetro. Así dos escrituras que
     * solo difieren en separadores o mayúsculas coinciden aunque la base distinga
     * mayúsculas, para toda letra que su {@code upper} convierta. Se supone que esa
     * función lleva {@code a-z} a {@code A-Z}: no es así con una intercalación
     * turca, donde {@code i} pasa a {@code İ}.</p>
     *
     * @param column nombre o ruta de la columna (por ejemplo {@code "taxid"} u
     * {@code "o.taxid"}); se ignoran los espacios de los extremos.
     * @return expresión {@code upper(replace(replace(replace(replace(col, '-', ''), '.', ''), '/', ''), ' ', ''))}.
     * @throws IllegalArgumentException si {@code column} es nulo, vacío o contiene
     * caracteres fuera de un identificador o ruta de propiedad válido.
     */
    public static String compactExpression(String column) {
        String col = column == null ? "" : column.trim();
        if (!COLUMN_PATH.matcher(col).matches()) {
            throw new IllegalArgumentException("Invalid column: " + column);
        }
        String expression = col;
        for (int i = 0; i < COMPACT_SEPARATORS.length(); i++) {
            expression = "replace(" + expression + ", '" + COMPACT_SEPARATORS.charAt(i) + "', '')";
        }
        return "upper(" + expression + ")";
    }

    /**
     * Devuelve la expresión JPQL/SQL del parámetro que se compara con
     * {@link #compactExpression(String)}, para que los dos lados pasen por la misma
     * función de mayúsculas de la base. El valor del parámetro es el de
     * {@link #compact(String)}; con {@code like} puede llevar además comodines y
     * caracteres de escape.
     *
     * @param name nombre del parámetro, sin los dos puntos (por ejemplo
     * {@code "taxid"}); se ignoran los espacios de los extremos.
     * @return expresión {@code upper(:name)}.
     * @throws IllegalArgumentException si {@code name} es nulo, vacío o no es un
     * nombre de parámetro válido.
     */
    public static String compactParameter(String name) {
        String param = name == null ? "" : name.trim();
        if (!PARAMETER_NAME.matcher(param).matches()) {
            throw new IllegalArgumentException("Invalid parameter: " + name);
        }
        return "upper(:" + param + ")";
    }

    /**
     * Lleva un código de país a ISO 3166-1 alfa-2.
     *
     * @param code código alfa-2 o alfa-3.
     * @return código alfa-2, o nulo si no es un código ISO.
     */
    public static String toCountryCode(String code) {
        return code == null ? null : ISO_CODES.get(TaxIdRule.toUpperAscii(code.trim()));
    }

    private static CountryRules rulesOf(String countryCode) {
        String country = toCountryCode(countryCode);
        return country == null ? null : COUNTRIES.get(country);
    }

    private static TaxIdResult notEvaluated(TaxIdStatus status, String country, String value,
            TaxIdCause cause) {
        return new TaxIdResult(status, TaxIdLevel.NONE, country, null, plain(value),
                value == null ? "" : value.trim(), cause, null);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String plain(String value) {
        return value == null ? "" : TaxIdRule.toUpperAscii(value.trim());
    }

    private static Map<String, CountryRules> byCountry(CountryRules... countries) {
        Map<String, CountryRules> result = new HashMap<>();
        for (CountryRules rules : countries) {
            result.put(rules.country(), rules);
        }
        return Map.copyOf(result);
    }

    private static Map<String, String> isoCodes() {
        Map<String, String> result = new HashMap<>();
        for (String country : Locale.getISOCountries()) {
            result.put(country, country);
            result.put(Locale.of("", country).getISO3Country(), country);
        }
        return Map.copyOf(result);
    }
}
