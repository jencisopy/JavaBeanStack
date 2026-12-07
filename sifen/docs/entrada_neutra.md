# `jbs-sifen` — Entrada neutra (`api.extended`)

Este documento es la referencia técnica de la **entrada neutra** de `jbs-sifen`: el paquete
`org.javabeanstack.sifen.api.extended`, que arma una factura, una autofactura, una nota de crédito o de débito
o una nota de remisión con tipos inmutables y *builders*, sin tocar el grafo `Tg*`, y la convierte al
`DocumentoElectronico` de siempre. Dice qué carga cada método, qué es obligatorio, qué valores pone la librería
y cómo se traducen las rutas de los errores. La API existe desde la versión **2.2.0** y es **provisional**
(`@Provisional`): puede cambiar dentro de `2.x`, con aviso en las notas de la versión. El uso general de la
librería está en el [`README.md`](../README.md) del módulo y los ejemplos paso a paso en la
[guía de uso](guia_de_uso.md).

## Para qué sirve y cómo leerlo

Describe los tipos del paquete método por método y las reglas con que se convierten al `DocumentoElectronico`.
Quien usa la librería encuentra acá qué carga cada método y qué es obligatorio; quien la mantiene, qué hace
cada parte.

Orden del documento:

1. **Reglas comunes**: lo que vale para todos los tipos.
2. **Interfaz completa**: cada tipo con sus métodos, el campo del manual técnico (MT) y la obligatoriedad.
3. **Valores que fija cada fábrica** y **valores por omisión**.
4. **Normalizaciones** y **valores no admitidos** (códigos desconocidos y números fuera de rango).
5. **Conversor**: reglas de estructura por tipo de documento.
6. **`toDocument`, `validate` y las funciones de ayuda**.
7. **Tabla de rutas de `pathOf`**.
8. **Tabla campo por campo**: cada setter de `Tg*` con su destino y su regla de obligatoriedad.
9. **Gestor de eventos de la entrada**: el objeto opcional que ajusta, dentro de `build()`, un conjunto acotado
   de datos opcionales.
10. **Contrato de firmas** y **comportamientos a tener en cuenta**.

Abreviaturas: FE factura, AFE autofactura, NC nota de crédito, ND nota de débito, NR nota de remisión, MT manual
técnico de SIFEN. Las reglas (`JBS-D-07`, `E605`…) son las del catálogo de validación de la librería (las que
aplica `ISifenClient.validateDE`): la entrada no las repite, solo dice cuál respalda cada «obligatorio».

## Reglas comunes

### Forma de los tipos

- Clases `public final`, con constructor privado, sin setters. Todo lo público lleva `@Provisional`, anotado
  en el tipo de primer nivel (los *builders* anidados lo heredan para la foto de firmas).
- Dos formas de crear un objeto, y solo dos:
  - **Fábrica con *builder***, cuando el tipo tiene datos opcionales: una fábrica estática recibe lo
    indispensable y devuelve `Builder`; los métodos del *builder* devuelven el mismo *builder*; `build()`
    devuelve el objeto.
  - **Fábrica directa** (`create(...)` devuelve el objeto), cuando todos los datos caben en la fábrica:
    `ActividadEconomica`, `Ubicacion`, `PagoCheque`, `Cuota` y `DocumentoAsociado`.
- **Un dato, un método**: en un *builder*, la última llamada gana. Los métodos de lista (`item`, `items`,
  `documentoAsociado`, `actividad`, `cuota`, `cuotas`, `entrega`, `vehiculo`) acumulan en el orden de llamada.
  Un elemento `null` en un método de lista se ignora.
- **`null` es «no cargado»** en todo parámetro, igual que no llamar al método. Las únicas excepciones son
  errores de uso y están en «Excepciones».
- **`build()` no valida ni lanza por contenido**: una entrada incompleta se construye y lo que falta lo
  informa la validación. Un *builder* se puede reusar: cada `build()` da un objeto independiente.
- Los objetos construidos son inmutables y se comparten entre hilos; los *builders* no son seguros entre
  hilos. Las listas se copian con `List.copyOf`.
- **Getters: devuelven lo que va a ir al XML**. Lo que se cargó, ya normalizado (ver «Normalizaciones»)
  y, si no se cargó, su **valor por omisión**, que pone `build()` (ver «Valores por omisión»): `getMoneda()`
  de un pago sin moneda devuelve, en la entrada ya construida, la moneda de la operación. Un dato sin cargar y
  sin valor por omisión devuelve `null` (o lista vacía).
- **Lo que calcula la librería no está en los getters**: los totales, el IVA, el CDC, el QR, las
  descripciones, la fecha de firma que pone `sign` y el monto del pago de `contadoEfectivo()`. No son valores
  por omisión: salen del pipeline.
- `equals` y `hashCode` por valor, sobre todos los datos tal como quedan después de `build()` (lo cargado y
  los valores por omisión); los `BigDecimal` se comparan con `equals` (la escala cuenta, porque cambia el
  XML). Dos entradas armadas igual pero sin `codigoSeguridad(...)` son distintas: cada `build()` genera el
  suyo. `toString` sin datos de personas: ver la tabla.
- El conversor lee la entrada **solo por sus getters públicos**: todo dato que llega al XML tiene getter.

| Tipo | Qué muestra `toString` |
|---|---|
| `Comprobante` | Tipo de documento, establecimiento, punto y número, fecha de emisión, moneda y cantidad de ítems |
| `Emisor`, `Receptor`, `Vendedor`, `Transportista` | Solo el nombre del tipo y la naturaleza (`Receptor[contribuyente]`) |
| `Item` | Código, cantidad, precio unitario y afectación del IVA |
| `Pago` | Tipo, moneda y monto. `PagoTarjeta`: la denominación. `PagoCheque`: nada |
| `Credito`, `Cuota` | Condición, cantidad de cuotas, montos y vencimientos |
| `DocumentoAsociado` | La forma (electrónico, impreso o constancia) y, si es electrónico, el CDC |
| `Transporte`, `Local`, `Vehiculo` | Modalidad; departamento y ciudad; tipo y marca |
| `Ubicacion`, `ActividadEconomica` | Todos sus datos (no son de personas) |
| `ComprobanteValidado`, `ErrorComprobante` | Cantidad de errores y de avisos; ruta y mensaje |

### Excepciones

**Ninguna excepción cruda sale de la entrada.** Hay dos clases de problema y se tratan distinto:

- **Dato del documento** (un valor que falta, que está mal o que no se puede cargar): **nunca lanza**. Ni los
  *builders*, ni `build()`, ni `toDocument`, ni `validate`. Queda como valor no admitido o lo informa la
  validación, siempre con un mensaje para el usuario.
- **Error de uso del programador** (un argumento sin el cual el método no puede hacer nada): lanza, con un
  mensaje en español que dice **qué método y qué parámetro, qué llegó, cuál es la causa y cómo corregirlo**.
  El mensaje no incluye datos de personas (RUC, documento, nombre, dirección, teléfono, correo).

Lista cerrada de lo que la entrada puede lanzar:

| Dónde | Cuándo | Qué lanza | Mensaje |
|---|---|---|---|
| `Comprobante.notaCredito(factura, cdc)` y `notaDebito(factura, cdc)` | `factura` es `null` | `IllegalArgumentException` | «Comprobante.notaCredito: el parámetro "factura" es nulo. Pase el Comprobante de la factura que se corrige; si no la tiene, use Comprobante.notaCredito() sin parámetros y cargue el emisor, el receptor y el documento asociado.» (ídem con `notaDebito`) |
| `Item.create(base)` | `base` es `null` | `IllegalArgumentException` | «Item.create: el parámetro "base" es nulo. Pase el ítem del que se parte, o use Item.create(codigo, descripcion) para uno nuevo.» |
| `ComprobanteValidado.create(comprobante, documento, validacion)` | Alguno es `null` | `IllegalArgumentException` | «ComprobanteValidado.create: el parámetro "{nombre}" es nulo. Este método lo llama ISifenClient.validate; para validar un comprobante use validate(comprobante).» |
| `PoliticaComprobante.Builder.campo(ruta)` y `campoSoloVaciado(ruta)` | La ruta es nula, vacía, no existe, tiene índice o está fuera del techo | `IllegalArgumentException` | Ver «La política», en «Gestor de eventos de la entrada» |
| `ISifenClient.toDocument(comprobante)` y `validate(comprobante)` | `comprobante` es `null` | `SifenException` con el código existente `JBS-VAL-01`, como `sign(null)` | «No se recibió el documento a validar (documento electrónico o evento).» |
| `ISifenClient.toDocument(comprobante)` y `validate(comprobante)` | Una falla interna no prevista del conversor | `SifenException` con el código existente `JBS-INT-00`, con la causa y el id de correlación | «Ocurrió un error interno en la librería de SIFEN.» |

Por qué `IllegalArgumentException` y no `SifenException` en las tres primeras y en la de la política: las
fábricas y los *builders* no declaran excepciones comprobadas (obligarían a un `try` en cada línea del armado),
y la entrada no agrega códigos de error nuevos al contrato de errores de la librería. `IllegalArgumentException` es la excepción de Java para «el argumento no sirve», no necesita
código y lleva el mensaje completo.

Todo lo demás **no lanza**:

- Un texto que no es un número en un importe (`cantidad("1.000,50")`), un código desconocido, un número fuera
  de rango: valores no admitidos.
- Una colección nula o con elementos nulos (`items(null)`, `contado((Pago[]) null)`): «no cargado»; los
  elementos nulos se ignoran.
- `pathOf(null)`: devuelve `null`.
- Las cuotas generadas que no se pueden calcular (cantidad menor que 1, una fecha fuera de rango): no se
  genera ninguna.
- El total de `contadoEfectivo()` que no se puede calcular: el pago queda sin monto.
- Una fecha que no se puede pasar a la hora de Asunción, o con el año fuera de 1 a 9999: valor no admitido.

Dentro de la implementación, toda operación que puede fallar (`new BigDecimal`, conversión de fechas,
división, *cast*) va protegida: la excepción del JDK se atrapa ahí mismo y se convierte en valor no admitido.
El conversor entero corre dentro de un `try` que traduce cualquier `RuntimeException` no prevista a
`JBS-INT-00`.

Dos excepciones del JDK quedan **fuera del alcance de la librería**, porque ocurren en el código de quien
llama y no dentro de un método de la entrada; el javadoc y la guía las advierten:

- pasar un `Long` o un `Integer` nulo a un atajo `long` (`cantidad(entidad.getCantidad())`): Java lanza
  `NullPointerException` al desempaquetar, antes de entrar al método;
- modificar una lista que devolvió un getter (`comprobante.getItems().add(...)`): la lista es inmodificable y
  Java lanza `UnsupportedOperationException`.

### Idioma

Un dato del documento va en español; una acción o un patrón de Java, en inglés; solo ASCII. Verbos en inglés,
lista cerrada: `build`, `create`, `toDocument`, `validate`, los prefijos `get`/`is` y `pathOf`, más los tres
del gestor de eventos, `beforeBuild`, `set` y `clear`. Por eso:
derivar un ítem es `Item.create(Item)` y no `toBuilder()`; crear el resultado de la validación es
`ComprobanteValidado.create(...)`. Las siglas van como una palabra, igual que `getCdc()`: `getDv()`, `getNcm()`,
`getGtin()`. El nombre del paquete, `api.extended`, va en inglés, como la mecánica; su contenido sigue en español.

### Códigos del MT

Todo método que recibe un enum de `core.types` tiene dos firmas: la del enum y la del código del MT.

| Enum | Código primitivo | Cómo se busca |
|---|---|---|
| `CMondT`, `PaisType`, `TcCondNeg` | `String` | Por `name()`, con `trim()` y sin distinguir mayúsculas (`"pyg"` es `PYG`) |
| Todos los demás (numéricos) | `Integer` | Por `getVal()` |

- La firma `Integer` acepta un `int` (por *autoboxing*) y el `Integer` nulo de una entidad.
- Un `null` literal no compila por ambigüedad entre las firmas (`moneda(null)`); una variable tipada nula sí
  compila y significa «no cargado». Lo advierte el javadoc de cada sobrecarga.
- Un código que no existe en la tabla es un **valor no admitido** (ver más abajo): no frena el `build()`.

### Números que no son importes

Todo número que no es un importe ni una cantidad se recibe como **`Integer`**: acepta `int` y `null`. Vale
para el timbrado, el número de casa, el distrito, la ciudad, los kilómetros, la cantidad de cuotas, la partida
arancelaria, el NCM, los últimos dígitos de la tarjeta, el DV y el sistema de facturación. Excepciones: el
GTIN (`long` o `String`), el número de la constancia (`Long`) y el código de autorización de la tarjeta
(`Integer` o `Long`, porque puede tener 10 dígitos).

**El rango lo controla `build()`**, no el conversor: si el número no cabe en el tipo del setter de `Tg*`
(columna «Tipo en `Tg*`» de «Límites»), `build()` lo deja como **valor no admitido** y el getter devuelve
`null`. El conversor solo cambia de tipo (`Integer` a `short`, `int`, `String` o `BigInteger`) valores que ya
caben: nunca trunca ni hace un *cast* que cambie el valor.

### Importes y cantidades

Firma principal con `BigDecimal` y dos atajos: `String` (`"2.5"`) y `long` (`2`). Cada método recibe **un
solo importe**, así que no hay combinaciones.

- `String`: se convierte con `new BigDecimal(texto.trim())`. Un texto que no es un número (una coma, más de
  un punto, letras) **no lanza**: es un valor no admitido, con el texto original, y `validate` lo
  informa. **`"100.000"` es cien**, con tres decimales: el javadoc y la guía lo advierten.
- `long`: `BigDecimal.valueOf(valor)`, sin decimales.
- `null` en las firmas `BigDecimal` y `String` es «no cargado».
- La escala se conserva tal como se cargó: `"10.00"` no es lo mismo que `"10"` en el XML.
- **Cota**: un importe o una cantidad con más de 18 dígitos enteros, o con más de 18 decimales significativos
  (el cero con más de 18 decimales también), es un valor no admitido, por cualquiera de las tres firmas. Así un
  importe con un exponente enorme nunca llega al cálculo ni al armado.
- Los importes se escriben en el XML sin exponente (`toPlainString()`); aun así conviene cargarlos como texto
  plano o con un `BigDecimal` sin escala negativa, nunca con `stripTrailingZeros()`.

### Advertencias que llevan el javadoc y la guía

| Caso | Qué pasa | Qué se hace |
|---|---|---|
| `null` literal en un método con varias firmas (`moneda(null)`) | No compila, por ambigüedad | No llamar al método, o pasar una variable tipada |
| Reutilizar objetos leídos de una entrada en otra (`factura.items(remision.getItems())`) | Los getters devuelven también los valores por omisión, así que viajan como si se hubieran cargado: la relevancia de la mercadería de una remisión llega a la factura, donde JBS-E-75 la prohíbe | Armar los ítems de nuevo, o derivarlos con `Item.create(item)` desde el ítem original del integrador, no desde `getItems()` de otra entrada. `validate` lo informa si pasa |
| `"100.000"` en un importe | Es cien, con tres decimales | Sin separador de miles; para enteros, el atajo `long` |
| `"1.000,50"` o `"abc"` en un importe | No lanza: queda como valor no admitido y `validate` lo informa | Punto decimal y sin separador de miles |
| Qué puede lanzar la entrada | Solo lo de la tabla de «Excepciones»: un argumento nulo en `notaCredito(factura, …)`, `notaDebito(factura, …)`, `Item.create(base)` y `ComprobanteValidado.create(…)` (`IllegalArgumentException` con el parámetro, la causa y la corrección), una ruta que no sirve en `PoliticaComprobante.Builder.campo(…)` o `campoSoloVaciado(…)` (`IllegalArgumentException`), y `toDocument(null)` o `validate(null)` (`JBS-VAL-01`) | Los datos del documento nunca lanzan: se leen en `validate` |
| Modificar la lista de un getter (`getItems().add(...)`) | `UnsupportedOperationException` de Java: la lista es inmodificable | Armar otra entrada con el *builder* |
| Un `Long` o `Integer` nulo en un atajo `long` (`cantidad(entidad.getCantidad())`, `gtin(entidad.getGtin())`) | `NullPointerException` al llamar, por el *unboxing* | Usar la firma `BigDecimal` o `String`, que admiten `null` |
| Una variable `short` en una firma `Integer` | No compila | Declararla `int` o `Integer` |
| Un literal `int` en una firma `Long` (`constancia(tipo, 123, control)`) | No compila | Escribir `123L` |
| `toDocument` y después `sign`, sin `validate` | Un valor no admitido en un dato opcional sale sin ese dato | Usar `validate`, o mirar `getValoresNoAdmitidos()` |
| Volver a hacer `build()` sin `codigoSeguridad(...)` | Cada `build()` genera otro `dCodSeg`, y con él otro CDC. Convertir varias veces la misma entrada no lo cambia | Guardar la entrada, o fijar el código si se la vuelve a armar |
| Un getter devuelve un valor que no se cargó | Es el valor por omisión, que pone `build()`: lo que va a ir al XML | Cargar el dato para cambiarlo |
| `Item`, `Pago` o `Credito` leídos de la entrada no son el objeto que se pasó | `Comprobante.build()` guarda instancias nuevas cuando completa un valor que depende del documento; el objeto original no cambia | Leer siempre desde la entrada (`comprobante.getItems()`) |
| `contadoEfectivo()` y completar después el documento por `Tg*` (otro ítem, la comisión) | El monto del pago quedó calculado antes: no se actualiza | Cargar todo por la entrada, o corregir `dMonTiPag` a mano |
| Un error del pago de `contadoEfectivo()` | Sale con la ruta `pagos[0].monto`, aunque `getPagos()` está vacía | Es el pago que armó la librería |
| Un dato de otro tipo de documento (el indicador de presencia en una nota, el motivo de traslado en una factura) | Se carga igual y crea su grupo; la validación lo informa como **aviso** (E010a, E300a, E400a) o como error (E500a) | Revisar también `getAvisos()`, no solo `isValida()` |

## Interfaz completa

En las tablas, **Campo MT** es el campo que carga el método y **Obligatorio** dice en qué documentos y con qué
regla. «Omisión» remite a «Valores por omisión». Las firmas con `(A | B)` son sobrecargas distintas.

### `Comprobante`

El documento. Tiene *builder* y una fábrica por tipo de documento.

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Builder factura()` | `iTiDE` = 1, crea `gCamFE` | — | |
| `static Builder autofactura()` | `iTiDE` = 4, crea `gCamAE` | — | |
| `static Builder notaCredito()` | `iTiDE` = 5, crea `gCamNCDE` | — | |
| `static Builder notaDebito()` | `iTiDE` = 6, crea `gCamNCDE` | — | |
| `static Builder notaRemision()` | `iTiDE` = 7, crea `gCamNRE` | — | |
| `static Builder notaCredito(Comprobante factura, String cdc)` | Ver «Nota desde la factura» | — | `factura` nula: `IllegalArgumentException` (ver «Excepciones») |
| `static Builder notaDebito(Comprobante factura, String cdc)` | Ver «Nota desde la factura» | — | Ídem |
| `static String pathOf(String ruta)` | — | — | Ver «Tabla de rutas» |

**`Comprobante.Builder`**

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `timbrado(Integer numero, LocalDate inicioVigencia)` | `dNumTim`, `dFeIniT` | Sí · JBS-C-04, JBS-C-13 | |
| `numero(String establecimiento, String punto, String numero)` | `dEst`, `dPunExp`, `dNumDoc` | Sí · JBS-C-06, -08, -10 | Ceros a la izquierda |
| `numero(Integer establecimiento, Integer punto, Integer numero)` | Ídem | Ídem | Ceros a la izquierda |
| `serie(String serie)` | `dSerieNum` | No | |
| `fechaEmision(LocalDateTime \| ZonedDateTime \| Instant fecha)` | `dFeEmiDE` | Sí · JBS-D-02 | Tres firmas; ver «Normalizaciones» |
| `tipoEmision(TTipEmi \| Integer tipo)` | `iTipEmi` | Omisión: `NORMAL` | |
| `codigoSeguridad(String codigo)` | `dCodSeg` | Omisión: al azar | Fijarlo para repetir el mismo CDC |
| `infoEmisor(String texto)` | `dInfoEmi` | No | |
| `infoFisco(String texto)` | `dInfoFisc` | NR · JBS-B-06 | |
| `fechaFirma(LocalDateTime \| ZonedDateTime \| Instant fecha)` | `dFecFirma` | Omisión: la pone `sign` | Tres firmas |
| `sistemaFacturacion(Integer codigo)` | `dSisFact` | Omisión: 1 | |
| `tipoTransaccion(TTipTra \| Integer tipo)` | `iTipTra` | FE, AFE · D011 | |
| `tipoImpuesto(TTImp \| Integer tipo)` | `iTImp` | Omisión: `IVA` | |
| `moneda(CMondT \| String moneda)` | `cMoneOpe` | Salvo NR · JBS-D-04 | |
| `tipoCambio(BigDecimal \| String \| long cambio)` | `dTiCam`; fija `dCondTiCam` = 1 | Moneda distinta de PYG con cambio global · D017, D018 | Tres firmas |
| `tipoCambioPorItem()` | `dCondTiCam` = 2 | Moneda distinta de PYG con cambio por ítem · D017 | El cambio va en cada `Item` |
| `condicionAnticipo(TiCondAnt \| Integer condicion)` | `iCondAnt` | No | |
| `emisor(Emisor emisor)` | `gEmis` | Sí · JBS-D-06 | |
| `receptor(Receptor receptor)` | `gDatRec` | Sí · JBS-D-39 | |
| `indicadorPresencia(TiIndPres \| Integer indicador)` | `iIndPres` | FE · JBS-E-02 | |
| `descripcionPresencia(String texto)` | `dDesIndPres` | Con el código 9 · E012 | |
| `fechaEmisionRemision(LocalDate fecha)` | `dFecEmNR` (en la FE) | No | Fecha futura del traslado, cuando la remisión se emite después |
| `motivo(TiMotEmi \| Integer motivo)` | `iMotEmi` | NC, ND · JBS-E-25 | |
| `item(Item item)` | `gCamItem[]` | Sí, de 1 a 999 · JBS-E-57 | Acumula |
| `items(Collection<Item> items)` | `gCamItem[]` | Ídem | Acumula todos; para la nota total |
| `contado(Pago... pagos)` | `iCondOpe` = 1, `gPaConEIni[]` | FE, AFE · E600, E605 | Reemplaza la condición anterior |
| `contado(Collection<Pago> pagos)` | Ídem | Ídem | |
| `contadoEfectivo()` | `iCondOpe` = 1 y un pago en efectivo por el total | — | Ver «Contado en efectivo» |
| `credito(Credito credito, Pago... pagosEntregaInicial)` | `iCondOpe` = 2, `gPagCred`, `gPaConEIni[]` | FE · E640; pagos si hay entrega inicial · E605a | |
| `credito(Credito credito, Collection<Pago> pagosEntregaInicial)` | Ídem | Ídem | |
| `documentoAsociado(DocumentoAsociado documento)` | `gCamDEAsoc[]` | AFE, NC, ND · H001 | Acumula |
| `redondeoSedeco(boolean redondea)` | `TgTotSub.setRedondeo` | Omisión: `true` | |
| `comision(BigDecimal \| String \| long monto)` | `dComi` | No | Tres firmas |
| `motivoTraslado(TiMotivTras \| Integer motivo)` | `iMotEmiNR` | NR · JBS-E-26 | |
| `descripcionMotivoTraslado(String texto)` | `dDesMotEmiNR` | Con el código 99 · E502 | |
| `responsableEmision(TiRespEmiNR \| Integer responsable)` | `iRespEmiNR` | NR · JBS-E-27 | |
| `kilometros(Integer kilometros)` | `dKmR` | NR · JBS-E-28 | |
| `fechaFactura(LocalDate fecha)` | `dFecEm` (en la NR) | Motivo 1 sin documento asociado · E506a | Fecha estimada de la factura |
| `transporte(Transporte transporte)` | `gTransp` | NR · E900 | Opcional en la FE |
| `vendedor(Vendedor vendedor)` | `gCamAE` | AFE · E300 | |
| `Comprobante build()` | — | — | Normaliza, pone los valores por omisión y resuelve las cuotas generadas |

**Getters de `Comprobante`**: `getTipoDocumento()` (`TTiDE`), `getNumeroTimbrado()` (`Integer`),
`getInicioTimbrado()`, `getEstablecimiento()`, `getPunto()`, `getNumero()`, `getSerie()`, `getFechaEmision()`
(`LocalDateTime`), `getTipoEmision()`, `getCodigoSeguridad()`, `getInfoEmisor()`, `getInfoFisco()`,
`getFechaFirma()` (`LocalDateTime`), `getSistemaFacturacion()` (`Integer`), `getTipoTransaccion()`,
`getTipoImpuesto()`, `getMoneda()`, `getTipoCambio()`, `isTipoCambioPorItem()`, `getCondicionAnticipo()`,
`getEmisor()`, `getReceptor()`, `getIndicadorPresencia()`, `getDescripcionPresencia()`,
`getFechaEmisionRemision()`, `getMotivo()`, `getItems()`, `isContado()`, `isContadoEfectivo()`, `isCredito()`,
`getPagos()`, `getCredito()`, `getDocumentosAsociados()`, `getRedondeoSedeco()` (`Boolean`; `true` por omisión,
`null` en la remisión), `getComision()`, `getMotivoTraslado()`, `getDescripcionMotivoTraslado()`, `getResponsableEmision()`,
`getKilometros()` (`Integer`), `getFechaFactura()`, `getTransporte()`, `getVendedor()` y
`getValoresNoAdmitidos()` (`Map<String, String>`, con los de todos sus objetos y la ruta completa).

`isContado()` es verdadero después de `contado(...)` o `contadoEfectivo()`; `isCredito()`, después de
`credito(...)`; los dos son falsos si no se cargó la condición. Con `contadoEfectivo()`, `getPagos()` está
vacía: el pago lo arma el conversor, con un monto que calcula la librería.

### `Emisor` y `ActividadEconomica`

Se arma una vez por empresa y se comparte entre documentos e hilos.

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Emisor.Builder create()` | `gEmis` | — | |
| `ruc(String ruc)` | `dRucEm` | Sí · JBS-D-07 | Sin DV ni guion; no se parte |
| `dv(Integer dv)` | `dDVEmi` | Omisión: calculado | Ver «DV» |
| `tipoContribuyente(TiTipCont \| Integer tipo)` | `iTipCont` | Sí · JBS-D-10 | |
| `tipoRegimen(TTipReg \| Integer regimen)` | `cTipReg` | No | |
| `razonSocial(String nombre)` | `dNomEmi` | Sí · JBS-D-11 | En pruebas, la leyenda de D105 |
| `nombreFantasia(String nombre)` | `dNomFanEmi` | No | |
| `direccion(String direccion)` | `dDirEmi` | Sí · JBS-D-15 | |
| `numeroCasa(Integer numero)` | `dNumCas` | No · JBS-D-17 | Sin número, la librería escribe 0 |
| `complementoDireccion(String uno, String dos)` | `dCompDir1`, `dCompDir2` | No | |
| `ubicacion(Ubicacion ubicacion)` | `cDepEmi`, `cDisEmi`, `dDesDisEmi`, `cCiuEmi`, `dDesCiuEmi` | Sí · JBS-D-20, -23, -24 | |
| `telefono(String telefono)` | `dTelEmi` | Sí · JBS-D-26 | |
| `email(String email)` | `dEmailE` | Sí · JBS-D-28 | |
| `sucursal(String nombre)` | `dDenSuc` | No | |
| `actividad(ActividadEconomica actividad)` | `gActEco[]` | Sí, de 1 a 9 · JBS-D-31 | Acumula |
| `actividad(String codigo, String descripcion)` | `cActEco`, `dDesActEco` | Ídem | Atajo de la anterior |
| `Emisor build()` | — | — | |
| `static ActividadEconomica ActividadEconomica.create(String codigo, String descripcion)` | `cActEco`, `dDesActEco` | Sí · JBS-D-32, -33 | |

Getters de `Emisor`: `getRuc()`, `getDv()` (`Integer`; el cargado o el calculado), `getTipoContribuyente()`,
`getTipoRegimen()`, `getRazonSocial()`, `getNombreFantasia()`, `getDireccion()`, `getNumeroCasa()`
(`Integer`), `getComplementoDireccion1()`, `getComplementoDireccion2()`, `getUbicacion()`, `getTelefono()`,
`getEmail()`, `getSucursal()`, `getActividades()` y `getValoresNoAdmitidos()`. De `ActividadEconomica`:
`getCodigo()` y `getDescripcion()`.

### `Receptor`

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Builder contribuyente(String ruc, TiTipCont \| Integer tipo, String razonSocial)` | `iNatRec` = 1, `dRucRec`, `iTiContRec`, `dNomRec` | D205, D206, JBS-D-45 | Dos firmas |
| `static Builder noContribuyente(TiTipDocRec \| Integer tipoDocumento, String numero, String nombre)` | `iNatRec` = 2, `iTipIDRec`, `dNumIDRec`, `dNomRec` | D208, D210, JBS-D-45 | Dos firmas; `numero` nulo vale en B2F |
| `static Builder innominado()` | Ver «Valores que fija cada fábrica» | — | |
| `dv(Integer dv)` | `dDVRec` | Omisión: calculado | Solo en el contribuyente |
| `tipoOperacion(TiTiOpe \| Integer tipo)` | `iTiOpe` | Sí · JBS-D-41 | `innominado()` fija B2C |
| `pais(PaisType \| String pais)` | `cPaisRec` | Omisión: `PRY` en el contribuyente y el innominado · JBS-D-42 | |
| `descripcionTipoDocumento(String texto)` | `dDTipIDRec` | Con el código 9 · D209a | |
| `nombreFantasia(String nombre)` | `dNomFanRec` | No | |
| `direccion(String direccion)` | `dDirRec` | NR o B2F · D213 | |
| `numeroCasa(Integer numero)` | `dNumCasRec` | No · D218 | Sin número, la librería escribe 0 |
| `ubicacion(Ubicacion ubicacion)` | `cDepRec`, `cDisRec`, `dDesDisRec`, `cCiuRec`, `dDesCiuRec` | Aviso con dirección · JBS-D-49 | |
| `telefono(String telefono)` | `dTelRec` | No | |
| `celular(String celular)` | `dCelRec` | No | |
| `email(String email)` | `dEmailRec` | No | |
| `codigoCliente(String codigo)` | `dCodCliente` | No | |
| `Receptor build()` | — | — | |

Getters: `isContribuyente()`, `getRuc()`, `getDv()` (`Integer`), `getTipoContribuyente()`,
`getTipoDocumento()`, `getDescripcionTipoDocumento()`, `getNumeroDocumento()`, `getRazonSocial()` (el nombre,
en el no contribuyente), `getNombreFantasia()`, `getTipoOperacion()`, `getPais()`, `getDireccion()`,
`getNumeroCasa()` (`Integer`), `getUbicacion()`, `getTelefono()`, `getCelular()`, `getEmail()`,
`getCodigoCliente()` y `getValoresNoAdmitidos()`.

### `Ubicacion`

Departamento, distrito y ciudad con sus descripciones, que da la aplicación (la librería no tiene la tabla
de la DNIT). La descripción del departamento la deriva la librería del código.

| Método | Campo MT | Nota |
|---|---|---|
| `static Ubicacion create(TDepartamento \| Integer departamento, Integer ciudad, String descripcionCiudad)` | `cDep*`, `cCiu*`, `dDesCiu*` | Dos firmas; sin distrito |
| `static Ubicacion create(TDepartamento \| Integer departamento, Integer distrito, String descripcionDistrito, Integer ciudad, String descripcionCiudad)` | Más `cDis*`, `dDesDis*` | Dos firmas |

Getters: `getDepartamento()`, `getDistrito()` (`Integer`), `getDescripcionDistrito()`, `getCiudad()`
(`Integer`), `getDescripcionCiudad()` y `getValoresNoAdmitidos()`.

### `Item`

Cuatro grupos del MT en uno: `gCamItem`, `gValorItem`, `gValorRestaItem` y `gCamIVA`.

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Builder create(String codigo, String descripcion)` | `dCodInt`, `dDesProSer` | Sí · JBS-E-58, JBS-E-68 | En pruebas, la leyenda de JBS-E-70 en el primer ítem |
| `static Builder create(Item base)` | — | — | *Builder* con todos los datos de `base`, para cambiar alguno (así se deriva un ítem, en lugar de un `toBuilder()`); `base` nulo: `IllegalArgumentException` |
| `unidadMedida(TcUniMed \| Integer unidad)` | `cUniMed` | Omisión: `UNI` | |
| `cantidad(BigDecimal \| String \| long cantidad)` | `dCantProSer` | Sí · JBS-E-72 | |
| `precioUnitario(BigDecimal \| String \| long precio)` | `dPUniProSer` | Salvo NR · E720, JBS-E-80 | Con IVA incluido; sin precio no hay `gValorItem` |
| `tipoCambio(BigDecimal \| String \| long cambio)` | `dTiCamIt` | Con cambio por ítem · E725 | |
| `afectacionIva(TiAfecIVA \| Integer afectacion)` | `iAfecIVA` | FE, NC, ND · E730, JBS-E-89 | |
| `tasaIva(BigDecimal \| String \| long tasa)` | `dTasaIVA` | Con `gCamIVA` · JBS-E-91 | 0, 5 o 10, sin decimales (JBS-E-92) |
| `proporcionIva(BigDecimal \| String \| long proporcion)` | `dPropIVA` | Omisión: 100 con afectación 1 · JBS-E-90 | |
| `iva10()` | `iAfecIVA` = 1, `dTasaIVA` = 10, `dPropIVA` = 100 | — | Atajo |
| `iva5()` | `iAfecIVA` = 1, `dTasaIVA` = 5, `dPropIVA` = 100 | — | Atajo |
| `exento()` | `iAfecIVA` = 3, `dTasaIVA` = 0, `dPropIVA` = 0 | — | Atajo (E733a, E734) |
| `exonerado()` | `iAfecIVA` = 2, `dTasaIVA` = 0, `dPropIVA` = 0 | — | Atajo (E733a, E734) |
| `descuento(BigDecimal \| String \| long monto)` | `dDescItem` | Omisión: 0 | Por unidad |
| `descuentoGlobal(BigDecimal \| String \| long monto)` | `dDescGloItem` | Omisión: 0 | Por unidad |
| `anticipo(BigDecimal \| String \| long monto)` | `dAntPreUniIt` | No | Por unidad |
| `anticipoGlobal(BigDecimal \| String \| long monto)` | `dAntGloPreUniIt` | No | Por unidad |
| `cdcAnticipo(String cdc)` | `dCDCAnticipo` | Con anticipo · JBS-E-78 | |
| `partidaArancelaria(Integer partida)` | `dParAranc` | No | |
| `ncm(Integer codigo)` | `dNCM` | No | |
| `gtin(long \| String codigo)` | `dGtin` | No | `String`: solo dígitos |
| `gtinPaquete(long \| String codigo)` | `dGtinPq` | No | Ídem |
| `paisOrigen(PaisType \| String pais)` | `cPaisOrig` | No | |
| `info(String texto)` | `dInfItem` | No | |
| `relevanciaMercaderia(TcRelMerc \| Integer relevancia)` | `cRelMerc` | Omisión en la remisión: 1 · E715 | 1 tolerancia de quiebra, 2 tolerancia de merma; solo en la remisión (JBS-E-75) |
| `cantidadQuiebraMerma(BigDecimal \| String \| long cantidad)` | `dCanQuiMer` | Omisión en la remisión: 0 · E717 | Sin tolerancia, 0 |
| `porcentajeQuiebraMerma(BigDecimal \| String \| long porcentaje)` | `dPorQuiMer` | Omisión en la remisión: 0 · E717 | De 0 a 100 |
| `Item build()` | — | — | |

Los atajos del IVA escriben los tres datos con `BigDecimal` sin decimales (`10`, `5`, `100`, `0`); una
llamada posterior a `afectacionIva`, `tasaIva` o `proporcionIva` cambia solo ese dato. El gravado parcial se
carga con los tres métodos: `afectacionIva(4).tasaIva(5).proporcionIva(30)`.

En la **remisión** cada ítem lleva la relevancia de la mercadería y la cantidad o el porcentaje de quiebra o
merma (E715, E717). Si el integrador **no carga ninguno de los tres**, `Comprobante.build()` pone el valor por
omisión «sin tolerancia» (ver «Valores por omisión») y `comprobante.getItems()` lo muestra; si carga alguno, van
solo los que cargó y lo que falte lo informa la validación.

Getters: `getCodigo()`, `getDescripcion()`, `getUnidadMedida()`, `getCantidad()`, `getPrecioUnitario()`,
`getTipoCambio()`, `getAfectacionIva()`, `getTasaIva()`, `getProporcionIva()`, `getDescuento()`,
`getDescuentoGlobal()`, `getAnticipo()`, `getAnticipoGlobal()`, `getCdcAnticipo()`,
`getPartidaArancelaria()` (`Integer`), `getNcm()` (`Integer`), `getGtin()` (`Long`), `getGtinPaquete()`
(`Long`), `getPaisOrigen()`, `getInfo()`, `getRelevanciaMercaderia()`, `getCantidadQuiebraMerma()`,
`getPorcentajeQuiebraMerma()` y `getValoresNoAdmitidos()`.

### `Pago`, `PagoTarjeta` y `PagoCheque`

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Pago.Builder create(TiTiPago \| Integer tipo)` | `iTiPago` | Sí · JBS-E-31 | Dos firmas |
| `monto(BigDecimal \| String \| long monto)` | `dMonTiPag` | Sí · JBS-E-32 | |
| `descripcion(String texto)` | `dDesTiPag` | Con el código 99 · E607 | |
| `moneda(CMondT \| String moneda)` | `cMoneTiPag` | Omisión: la de la operación | |
| `tipoCambio(BigDecimal \| String \| long cambio)` | `dTiCamTiPag` | Moneda del pago distinta de PYG · E611 | |
| `tarjeta(PagoTarjeta tarjeta)` | `gPagTarCD` | Tipos de pago 3 y 4 · E620 | |
| `cheque(PagoCheque cheque)` | `gPagCheq` | Tipo de pago 2 · E630 | |
| `Pago build()` | — | — | |
| `static PagoTarjeta.Builder create(TiDenTarj denominacion, TiForProPa formaProcesamiento)` | `iDenTarj`, `iForProPa` | Sí · JBS-E-36, JBS-E-40 | |
| `static PagoTarjeta.Builder create(Integer denominacion, Integer formaProcesamiento)` | Ídem | Ídem | |
| `descripcionDenominacion(String texto)` | `dDesDenTarj` | Con el código 99 · E622 | |
| `procesadora(String razonSocial, String ruc)` | `dRSProTar`, `dRUCProTar` | No | |
| `dvProcesadora(Integer dv)` | `dDVProTar` | Omisión: calculado | |
| `codigoAutorizacion(Integer \| Long codigo)` | `dCodAuOpe` | No | Dos firmas; de 6 a 10 dígitos (JBS-E-41) |
| `titular(String nombre)` | `dNomTit` | No | |
| `ultimosDigitos(Integer digitos)` | `dNumTarj` | No | Un «0123» sale como 123 (JBS-E-43) |
| `PagoTarjeta build()` | — | — | |
| `static PagoCheque PagoCheque.create(String numero, String banco)` | `dNumCheq`, `dBcoEmi` | Sí · JBS-E-44, JBS-E-45 | |

Getters de `Pago`: `getTipo()`, `getDescripcion()`, `getMonto()` (el que se cargó; `null` si falta),
`getMoneda()`, `getTipoCambio()`, `getTarjeta()`, `getCheque()` y `getValoresNoAdmitidos()`. De
`PagoTarjeta`: `getDenominacion()`, `getDescripcionDenominacion()`, `getFormaProcesamiento()`,
`getRazonSocialProcesadora()`, `getRucProcesadora()`, `getDvProcesadora()` (`Integer`),
`getCodigoAutorizacion()` (`Long`), `getTitular()`, `getUltimosDigitos()` (`Integer`) y
`getValoresNoAdmitidos()`. De `PagoCheque`: `getNumero()` y `getBanco()`.

### `Credito` y `Cuota`

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Credito.Builder aPlazo(String plazo)` | `iCondCred` = 1, `dPlazoCre` | E643 | Texto libre: «30 días» |
| `static Credito.Builder enCuotas()` | `iCondCred` = 2 | — | Las cuotas se cargan con `cuota(...)` |
| `static Credito.Builder enCuotas(Integer cantidad, BigDecimal \| String \| long total, LocalDate primerVencimiento, Period periodicidad)` | `iCondCred` = 2, `gCuotas[]` | — | Tres firmas; `cantidad` dice cuántas se generan; ver «Cuotas generadas» |
| `cuota(Cuota cuota)` | `gCuotas[]` | En cuotas · E650 | Acumula |
| `cuotas(Collection<Cuota> cuotas)` | `gCuotas[]` | Ídem | Acumula todas |
| `cantidadCuotas(Integer cantidad)` | `dCuotas` | Omisión: las cuotas de la lista final · E644 | Solo cambia `dCuotas`: no cambia cuántas se generan |
| `monedaCuotas(CMondT \| String moneda)` | `cMoneCuo` de todas las cuotas | Omisión: la de la operación | Una sola moneda por crédito |
| `entregaInicial(BigDecimal \| String \| long monto)` | `dMonEnt` | No | Sus pagos van en `credito(credito, pagos)` |
| `Credito build()` | — | — | |
| `static Cuota Cuota.create(BigDecimal \| String \| long monto, LocalDate vencimiento)` | `dMonCuota`, `dVencCuo` | Sí · JBS-E-54 | Tres firmas |

Getters de `Credito`: `isEnCuotas()`, `getPlazo()`, `getCantidadCuotas()` (`Integer`),
`getMonedaCuotas()`, `getEntregaInicial()`, `getCuotas()`, `isCuotasGeneradas()` y `getValoresNoAdmitidos()`.
De `Cuota`: `getMonto()` y `getVencimiento()`.

### `DocumentoAsociado`

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static DocumentoAsociado electronico(String cdc)` | `iTipDocAso` = 1, `dCdCDERef` | H004 | |
| `static DocumentoAsociado impreso(String timbrado, String establecimiento, String punto, String numero, TiTIpoDoc \| Integer tipo, LocalDate fecha)` | `iTipDocAso` = 2, `dNTimDI`, `dEstDocAso`, `dPExpDocAso`, `dNumDocAso`, `iTipoDocAso`, `dFecEmiDI` | H005 a H011 | Dos firmas; ceros a la izquierda |
| `static DocumentoAsociado impreso(String timbrado, Integer establecimiento, Integer punto, Integer numero, TiTIpoDoc \| Integer tipo, LocalDate fecha)` | Ídem | Ídem | Dos firmas; ceros a la izquierda |
| `static DocumentoAsociado constancia(TdTipCons \| Integer tipo)` | `iTipDocAso` = 3, `iTipCons` | AFE · H002, H014 | Dos firmas |
| `static DocumentoAsociado constancia(TdTipCons \| Integer tipo, Long numero, String control)` | Más `dNumCons`, `dNumControl` | Microproductores · H016, H017 | Dos firmas |

Getters: `isElectronico()`, `isImpreso()`, `isConstancia()`, `getCdc()`, `getTimbrado()`,
`getEstablecimiento()`, `getPunto()`, `getNumero()`, `getTipoDocumentoImpreso()`, `getFecha()`,
`getTipoConstancia()`, `getNumeroConstancia()` (`Long`), `getNumeroControl()` y `getValoresNoAdmitidos()`.

### `Transporte`, `Local`, `Vehiculo` y `Transportista`

El mismo `Transporte` sirve a la remisión y a la factura.

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Transporte.Builder create(TiModTrans modalidad, TiRespFlete responsableFlete)` | `iModTrans`, `iRespFlete` | Sí · JBS-E-147, JBS-E-148 | |
| `static Transporte.Builder create(Integer modalidad, Integer responsableFlete)` | Ídem | Ídem | |
| `tipo(TiTTrans \| Integer tipo)` | `iTipTrans` | NR · E901 | |
| `condicionNegociacion(TcCondNeg \| String condicion)` | `cCondNeg` | No | Incoterm |
| `numeroManifiesto(String numero)` | `dNuManif` | No | |
| `numeroDespacho(String numero)` | `dNuDespImp` | Motivo de traslado 5 · JBS-E-150 | |
| `traslado(LocalDate inicio, LocalDate fin)` | `dIniTras`, `dFinTras` | NR · E909, E910 | |
| `paisDestino(PaisType \| String pais)` | `cPaisDest` | No | |
| `salida(Local local)` | `gCamSal` | NR · E920 | |
| `entrega(Local local)` | `gCamEnt[]` | NR, de 1 a 99 · E940 | Acumula |
| `vehiculo(Vehiculo vehiculo)` | `gVehTras[]` | NR · E960; hasta 4 · JBS-E-172 | Acumula |
| `transportista(Transportista transportista)` | `gCamTrans` | NR · E980 | |
| `Transporte build()` | — | — | |
| `static Local.Builder create(String direccion, Ubicacion ubicacion)` | `dDirLoc*`, `cDep*`, `cCiu*`, `dDesCiu*` | Sí · JBS-E-152, -156, -159, -160 (salida); -162, -166, -169, -170 (entrega) | |
| `numeroCasa(Integer numero)` | `dNumCasSal`, `dNumCasEnt` | No | Hasta 32767 (ver «Límites») |
| `complementoDireccion(String uno, String dos)` | `dComp1*`, `dComp2*` | No | |
| `telefono(String telefono)` | `dTelSal`, `dTelEnt` | No | |
| `Local build()` | — | — | |
| `static Vehiculo.Builder create(String tipo, String marca)` | `dTiVehTras`, `dMarVeh` | Sí · JBS-E-173, JBS-E-174 | |
| `matricula(String matricula)` | `dNroMatVeh` | Tipo de identificación 2 · E965 | |
| `identificacion(String identificacion)` | `dNroIDVeh` | Tipo de identificación 1 · E963 | Número de chasis |
| `tipoIdentificacion(Integer tipo)` | `dTipIdenVeh` | Omisión: se deduce | Ver «Valores por omisión» |
| `datosAdicionales(String datos)` | `dAdicVeh` | No | |
| `numeroVuelo(String numero)` | `dNroVuelo` | Transporte aéreo · E966 | |
| `Vehiculo build()` | — | — | |
| `static Transportista.Builder contribuyente(String ruc, String nombre)` | `iNatTrans` = 1, `dRucTrans`, `dNomTrans` | E983, JBS-E-181 | |
| `static Transportista.Builder noContribuyente(TiTipDoc \| Integer tipoDocumento, String numero, String nombre)` | `iNatTrans` = 2, `iTipIDTrans`, `dNumIDTrans`, `dNomTrans` | E985, E987, JBS-E-181 | Dos firmas |
| `dv(Integer dv)` | `dDVTrans` | Omisión: calculado | Solo en el contribuyente |
| `nacionalidad(PaisType \| String pais)` | `cNacTrans` | No | |
| `domicilioFiscal(String domicilio)` | `dDomFisc` | Sí · JBS-E-186 | |
| `chofer(String numeroDocumento, String nombre, String direccion)` | `dNumIDChof`, `dNomChof`, `dDirChof` | Sí · JBS-E-184, -185, -187 | |
| `agente(String nombre, String ruc, String direccion)` | `dNombAg`, `dRucAg`, `dDirAge` | No; con agente, la dirección · JBS-E-191 | |
| `dvAgente(Integer dv)` | `dDVAg` | Omisión: calculado | |
| `Transportista build()` | — | — | |

Getters de `Transporte`: `getModalidad()`, `getResponsableFlete()`, `getTipo()`,
`getCondicionNegociacion()`, `getNumeroManifiesto()`, `getNumeroDespacho()`, `getInicioTraslado()`,
`getFinTraslado()`, `getPaisDestino()`, `getSalida()`, `getEntregas()`, `getVehiculos()`,
`getTransportista()` y `getValoresNoAdmitidos()`. De `Local`: `getDireccion()`, `getNumeroCasa()`
(`Integer`), `getComplementoDireccion1()`, `getComplementoDireccion2()`, `getUbicacion()`, `getTelefono()` y
`getValoresNoAdmitidos()`. De `Vehiculo`: `getTipo()`, `getMarca()`, `getMatricula()`,
`getIdentificacion()`, `getTipoIdentificacion()` (`Integer`; el cargado o el deducido),
`getDatosAdicionales()`, `getNumeroVuelo()` y `getValoresNoAdmitidos()`. De `Transportista`:
`isContribuyente()`, `getRuc()`, `getDv()` (`Integer`), `getTipoDocumento()`, `getNumeroDocumento()`,
`getNombre()`, `getNacionalidad()`, `getDomicilioFiscal()`, `getDocumentoChofer()`, `getNombreChofer()`,
`getDireccionChofer()`, `getNombreAgente()`, `getRucAgente()`, `getDvAgente()` (`Integer`),
`getDireccionAgente()` y `getValoresNoAdmitidos()`.

### `Vendedor`

El vendedor de la autofactura y el lugar de la transacción.

| Método | Campo MT | Obligatorio | Nota |
|---|---|---|---|
| `static Builder noContribuyente(TiTipDoc \| Integer tipoDocumento, String numero, String nombre)` | `iNatVen` = 1, `iTipIDVen`, `dNumIDVen`, `dNomVen` | AFE · JBS-E-12, -14, -15 | Dos firmas |
| `static Builder extranjero(TiTipDoc \| Integer tipoDocumento, String numero, String nombre)` | `iNatVen` = 2, ídem | Ídem | Dos firmas |
| `direccion(String direccion)` | `dDirVen` | AFE · JBS-E-16 | |
| `numeroCasa(Integer numero)` | `dNumCasVen` | No · JBS-E-17 | Sin número, la librería escribe 0 |
| `ubicacion(Ubicacion ubicacion)` | `cDepVen`, `cDisVen`, `dDesDisVen`, `cCiuVen`, `dDesCiuVen` | AFE · JBS-E-18, JBS-E-20, E315 | |
| `lugarTransaccion(String direccion, Ubicacion ubicacion)` | `dDirProv`, `cDepProv`, `cDisProv`, `dDesDisProv`, `cCiuProv`, `dDesCiuProv` | AFE · JBS-E-21, -22, -24, E322 | |
| `Vendedor build()` | — | — | |

Getters: `isExtranjero()`, `getTipoDocumento()`, `getNumeroDocumento()`, `getNombre()`, `getDireccion()`,
`getNumeroCasa()` (`Integer`), `getUbicacion()`, `getDireccionTransaccion()`, `getUbicacionTransaccion()` y
`getValoresNoAdmitidos()`.

### `ComprobanteValidado` y `ErrorComprobante`

| Método | Qué devuelve |
|---|---|
| `static ComprobanteValidado create(Comprobante comprobante, DocumentoElectronico documento, ValidationResult validacion)` | El resultado. Lo llama `ISifenClient.validate`; es público porque el cliente está en otro paquete. Con un argumento nulo, `IllegalArgumentException` (ver «Excepciones») |
| `DocumentoElectronico getDocumento()` | El documento convertido, listo para `sign` si `isValida()` |
| `List<ErrorComprobante> getErrores()` | Los errores de `DEValidator` (severidad `ERROR`), en su orden, y después los valores no admitidos, en el orden de la entrada |
| `List<ErrorComprobante> getAvisos()` | Los avisos de `DEValidator` (severidad `WARNING`) |
| `ValidationResult getValidacion()` | El resultado de `DEValidator` tal cual, sin los valores no admitidos |
| `boolean isValida()` | `getErrores()` vacía |
| `String ErrorComprobante.getRuta()` | La ruta de la entrada (`items[0].cantidad`); la del MT si no tiene equivalente |
| `String ErrorComprobante.getMensaje()` | El mensaje para el usuario, en español |
| `ValidationError ErrorComprobante.getError()` | El error de `DEValidator`, con su código y la ruta del MT; `null` en un valor no admitido |
| `boolean ErrorComprobante.isValorNoAdmitido()` | Si es un código desconocido o un número fuera de rango |
| `String ErrorComprobante.getValor()` | El valor original de un valor no admitido (hasta 40 caracteres); `null` en los demás |

### Métodos nuevos de `ISifenClient`

```java
@Provisional
default DocumentoElectronico toDocument(Comprobante comprobante) throws SifenException

@Provisional
default ComprobanteValidado validate(Comprobante comprobante) throws SifenException
```

Los dos son `default`, para no romper a quien implementa la interfaz. No son sobrecargas de `validateDE`
(`validateDE(null)` dejaría de compilar). Detalle en «`toDocument` y `validate`».

## Valores que fija cada fábrica

Cotejados con el MT y con el catálogo de reglas. La fábrica fija lo que tiene **una sola respuesta correcta**
para ese caso.

| Fábrica | Qué fija | Fuente |
|---|---|---|
| `Comprobante.factura()`, `autofactura()`, `notaCredito()`, `notaDebito()`, `notaRemision()` | `iTiDE` = 1, 4, 5, 6 o 7, y el grupo propio | JBS-C-02, JBS-C-03; E010, E300, E400, E500 |
| `Receptor.contribuyente(...)` | `iNatRec` = 1 | JBS-D-40, D205, D206 |
| `Receptor.noContribuyente(...)` | `iNatRec` = 2 | JBS-D-40, D208 |
| `Receptor.innominado()` | `iNatRec` = 2, `iTipIDRec` = 5, `dNumIDRec` = «0», `dNomRec` = «Sin Nombre», `iTiOpe` = 2 (B2C) y `cPaisRec` = `PRY` | D208f (el innominado es B2C), D203 (fuera de B2F, Paraguay), JBS-D-44, JBS-D-46 |
| `Transportista.contribuyente(...)` / `noContribuyente(...)` | `iNatTrans` = 1 / 2 | JBS-E-180, E983, E985 |
| `Vendedor.noContribuyente(...)` / `extranjero(...)` | `iNatVen` = 1 / 2 | JBS-E-10 (`TiNatVen`) |
| `DocumentoAsociado.electronico(...)` / `impreso(...)` / `constancia(...)` | `iTipDocAso` = 1 / 2 / 3 | H002, H002a, JBS-H-01 |
| `Credito.aPlazo(...)` / `enCuotas(...)` | `iCondCred` = 1 / 2 | JBS-E-46, E643, E644 |
| `Vehiculo` (en su `build()`) | `dTipIdenVeh` = 2 si tiene matrícula; si no, 1 si tiene identificación; si no tiene ninguna, sin cargar. `tipoIdentificacion(...)` lo cambia | JBS-E-175, E963, E965 (`TdTipIdenVeh`) |

**Los dos caminos al innominado.** `Receptor.noContribuyente(TiTipDocRec.INNOMINADO, numero, nombre)` (o con
el código 5) completa lo mismo que `innominado()` **en lo que venga nulo**: número «0», nombre «Sin Nombre»,
B2C y `PRY`. Con `numero` y `nombre` nulos, los dos caminos dan objetos iguales (`equals`) y el mismo XML. Si
se pasa otro número u otro nombre, se conserva tal cual y lo informa la validación (JBS-D-44, JBS-D-46). En
los dos caminos, `tipoOperacion(...)` y `pais(...)` se pueden cambiar; un valor que no corresponde lo informan
D208f y D203.

**La autofactura.** El receptor es el propio emisor y lo carga la aplicación con `Receptor.contribuyente(...)`;
la entrada no lo copia del emisor, porque son dos grupos distintos del MT con datos distintos. La constancia va con `DocumentoAsociado.constancia(...)`.

## Valores por omisión

Lista cerrada. **Los pone `build()`**, después de las normalizaciones, cuando el dato no se cargó; **el getter
los devuelve** y cada uno tiene un test que lo fija. El conversor no pone ninguno: copia lo que dicen
los getters. Ninguno esconde una regla de negocio, salvo uno, declarado: en la remisión sin datos de
mercadería se asume «sin tolerancia».

**Un valor no admitido no recibe valor por omisión**: si el dato se cargó con un valor
que no se admite (`unidadMedida(9999)`, `tipoImpuesto(9)`, `moneda("XYZ")` en un pago, un DV fuera de rango),
`build()` no lo completa. El getter devuelve `null`, el original queda en `getValoresNoAdmitidos()` y
`validate` lo informa: no se firma con `UNI` o `IVA` en lugar de lo que se pidió. El valor por omisión aplica
solo cuando el dato no se cargó.

Hay dos lugares, según lo que hace falta saber para resolverlo:

- **El `build()` del propio tipo**, cuando alcanza con sus datos.
- **`Comprobante.build()`**, cuando depende del documento (el tipo de documento o la moneda de la operación). En
  ese caso la entrada guarda **instancias nuevas** de `Item`, `Pago` o `Credito` con el valor puesto; el
  objeto que armó el integrador queda como estaba y se puede reusar en otro documento. `comprobante.getItems()`,
  `getPagos()` y `getCredito()` devuelven las instancias resueltas.

| Dato | Valor | Dónde se resuelve | Getter que lo muestra | Excepción |
|---|---|---|---|---|
| `dDVEmi`, `dDVRec`, `dDVTrans`, `dDVProTar`, `dDVAg` | `SifenUtil.generateDv` sobre el RUC | `build()` de `Emisor`, `Receptor`, `Transportista` y `PagoTarjeta` | `getDv()`, `getDvProcesadora()`, `getDvAgente()` | Un DV cargado pasa tal cual; si el RUC no son solo dígitos, queda `null` |
| `cPaisRec` | `PRY` en el contribuyente (y en el innominado, por su fábrica) | `Receptor.build()` | `getPais()` | — |
| `cUniMed` | `UNI` | `Item.build()` | `getUnidadMedida()` | — |
| `dDescItem`, `dDescGloItem` | 0 (`BigDecimal.ZERO`), solo si el ítem tiene precio unitario | `Item.build()` | `getDescuento()`, `getDescuentoGlobal()` | — |
| `dPropIVA` | 100 con `iAfecIVA` = 1 y sin proporción | `Item.build()` | `getProporcionIva()` | — |
| `dTipIdenVeh` | 2 con matrícula; si no, 1 con identificación | `Vehiculo.build()` | `getTipoIdentificacion()` | Con `tipoIdentificacion(...)` va lo cargado; sin matrícula ni identificación, `null` |
| `dSisFact` | 1 | `Comprobante.build()` | `getSistemaFacturacion()` | — |
| `iTipEmi` | `NORMAL` | `Comprobante.build()` | `getTipoEmision()` | — |
| `iTImp` | `IVA` | `Comprobante.build()` | `getTipoImpuesto()` | En la remisión no se aplica: queda `null` |
| Redondeo | `true`, el de la librería | `Comprobante.build()` | `getRedondeoSedeco()` | En la remisión no se aplica: queda `null` |
| `dCodSeg` | Uno al azar: de 1 a 999.999.999, con ceros a la izquierda hasta 9 dígitos, con `SecureRandom` | `Comprobante.build()` | `getCodigoSeguridad()` | Con `codigoSeguridad(...)` va lo cargado |
| `cMoneTiPag` | La moneda de la operación | `Comprobante.build()` (instancias nuevas de `Pago`) | `comprobante.getPagos().get(i).getMoneda()` | Sin moneda de la operación, `null` |
| `cMoneCuo` | La moneda de la operación | `Comprobante.build()` (instancia nueva de `Credito`) | `comprobante.getCredito().getMonedaCuotas()` | Ídem |
| `dCuotas` | La cantidad de cuotas de la lista final (cargadas y generadas), si hay alguna | `Comprobante.build()` (la misma instancia nueva de `Credito`) | `comprobante.getCredito().getCantidadCuotas()` | Con `cantidadCuotas(...)` va lo cargado |
| `cRelMerc`, `dCanQuiMer`, `dPorQuiMer` | **Solo en la remisión** y solo si el ítem no trae ninguno de los tres: 1 (tolerancia de quiebra), 0 y 0 (`BigDecimal.ZERO`) | `Comprobante.build()` (instancias nuevas de `Item`) | `comprobante.getItems().get(i).getRelevanciaMercaderia()`, `getCantidadQuiebraMerma()`, `getPorcentajeQuiebraMerma()` | Si el ítem trae alguno de los tres, no se completa nada: va lo cargado y lo que falte lo informan E715 y E717. Fuera de la remisión no se aplica (JBS-E-75 los prohíbe) |

**No son valores por omisión**, y por eso no están en los getters:

| Qué | Quién lo pone |
|---|---|
| `gTotSub` (`new TgTotSub()`) y los demás grupos | El conversor, según las reglas de estructura |
| `dFecFirma` | `sign`, si no se cargó con `fechaFirma(...)` |
| Totales, IVA, CDC, `dDVId`, QR y descripciones | El pipeline |
| El monto del pago de `contadoEfectivo()` | `ComprobanteCashPayment`, con el calculador de la librería |

**El código de seguridad.** Se genera una vez, en `Comprobante.build()`, y queda en la entrada: `toDocument`
da el mismo `dCodSeg`, y con él el mismo CDC, todas las veces que se convierta esa entrada. Así
`validate(comprobante)` y un `toDocument(comprobante)` posterior hablan del mismo documento. Consecuencia: dos
`build()` del mismo *builder* sin `codigoSeguridad(...)` dan entradas con códigos distintos (y `equals`
falso). Quien necesita repetir el CDC entre dos `build()` (un reintento que vuelve a armar la entrada) lo fija
con `codigoSeguridad(...)`, como hacen los casos de prueba.

**Por qué esos tres valores para la remisión.** El catálogo exige la relevancia en toda remisión (E715)
y, con ella, la cantidad o el porcentaje (E717). La combinación 1, 0 y 0 quiere decir «sin tolerancia»: con
cero, quiebra y merma son lo mismo. Es la que usan los casos de la librería que validan: la remisión base de
DE-57 a DE-60 (`CasosFase12`) y el recorrido de `BetaJourneySimulatorTest`. El armado escribe el dato que
viene (`TgCamItemXml`), así que con los dos en cero el XML es el de esos candidatos, byte a byte. Se completa
todo o nada porque elegir «quiebra» cuando el integrador ya cargó una cantidad sería adivinar un dato del
negocio.

**El caso de prueba DE-23.** DE-23 es una remisión armada sin relevancia, que no valida (E715, conocido). Por
la entrada, `Comprobante.build()` la completa con el valor por omisión y el XML dejaría de ser el de referencia
(*golden*) de ese caso. El caso de DE-23 de los tests, entonces, vacía los tres datos por `Tg*` sobre lo que devuelve `toDocument`
(`setcRelMerc(null)`, `setdCanQuiMer(null)`, `setdPorQuiMer(null)` en cada ítem) y lo anota en la lista de
diferencias admitidas. No se toca el golden ni se agrega API para apagar el valor por omisión.

### DV

El RUC se carga **sin DV ni guion**. El DV va aparte y es opcional: `dv(Integer)` en `Emisor`, `Receptor` y
`Transportista`; `dvProcesadora(Integer)` en `PagoTarjeta`; `dvAgente(Integer)` en `Transportista`. Si no se
carga, lo calcula el `build()` del tipo y el getter lo devuelve. Un DV cargado no se corrige: si está mal, lo informa la validación (D102,
D207, E984, E624, JBS-E-190). Un RUC con guion («80654321-3», el receptor ficticio de `CasosDePrueba`) no se parte: pasa tal cual y lo informa la
validación (JBS-D-08, JBS-D-43).

## Normalizaciones en `build()`

Lista cerrada de seis. Cada una tiene una sola respuesta correcta y no pierde datos; el getter devuelve el valor
ya normalizado.

| N.º | Normalización | Campos | Qué hace | Qué no hace |
|---|---|---|---|---|
| N1 | Ceros a la izquierda | `numero(...)` de `Comprobante` (`dEst` a 3, `dPunExp` a 3, `dNumDoc` a 7), `DocumentoAsociado.impreso(...)` (`dEstDocAso` a 3, `dPExpDocAso` a 3, `dNumDocAso` a 7) y `PagoCheque.create(...)` (`dNumCheq` a 8, que `Tg*` completa igual) | Completa con ceros si todos los caracteres son dígitos y el largo es menor; la firma `Integer` convierte y completa | No recorta un número más largo; no toca un texto con otro carácter (`"001A"`); un `Integer` negativo pasa como texto con su signo |
| N2 | Códigos primitivos | Todas las sobrecargas `String` e `Integer` de un enum | Convierte al enum, con `trim()` y sin distinguir mayúsculas en los alfabéticos | No adivina: el que no existe es un valor no admitido |
| N3 | Fechas con hora | `fechaEmision`, `fechaFirma` | `ZonedDateTime` e `Instant` pasan a la hora de `America/Asuncion` (una constante propia del paquete, `ZoneId.of("America/Asuncion")`, para no depender de `core.validation`); en las tres firmas se quitan las fracciones de segundo | No supone otra zona para un `LocalDateTime`: se toma como hora de Asunción |
| N4 | Textos | Todos los `String`, salvo los importes | `trim()`; un texto vacío después del `trim()` es «no cargado» | No trunca, no cambia mayúsculas, no quita puntos ni guiones |
| N5 | Importes | Atajos `String` y `long` | `new BigDecimal(texto.trim())` y `BigDecimal.valueOf(valor)` | No acepta coma ni separador de miles: el texto que no es un número es un valor no admitido, no lanza |
| N6 | GTIN como texto | `gtin(String)`, `gtinPaquete(String)` | Convierte a número si son solo dígitos | El que tiene otro carácter es un valor no admitido |

Las fracciones de segundo se quitan también del `LocalDateTime`: el formato del MT no las lleva, así
que no se pierde nada que llegue al XML.

## Valores no admitidos

Un **valor no admitido** es un dato que la entrada recibió y que no se puede cargar en `Tg*`:

- un **código desconocido** en una sobrecarga `String` o `Integer` (`moneda("XYZ")`, `unidadMedida(9999)`);
- un **número fuera del rango** del setter de `Tg*` (un distrito o un número de casa de un local mayor que
  32767, por ejemplo);
- un **GTIN con caracteres que no son dígitos**;
- un **texto que no es un número** en el atajo `String` de un importe o una cantidad (`"1.000,50"`);
- una **fecha que no se puede convertir** a la hora de Asunción, o una fecha (`LocalDate`, `LocalDateTime`,
  `ZonedDateTime` o `Instant`) con el **año fuera de 1 a 9999**, que el formato del MT no admite;
- un **importe o una cantidad fuera de la cota**: más de 18 dígitos enteros o más de 18 decimales
  significativos (ver «Importes y cantidades»);
- en `Credito.enCuotas(cantidad, total, …)`, una **cantidad mayor que 999** (ver «Cuotas generadas»).

Qué pasa con él:

1. **`build()` no lanza.** El getter del dato devuelve `null` y el valor original queda en
   `getValoresNoAdmitidos()` del objeto: un `Map<String, String>` inmodificable, en orden de carga, con el
   nombre del dato como clave (`unidadMedida`) y el valor original como texto. `Comprobante.getValoresNoAdmitidos()`
   reúne los de todos sus objetos con la ruta completa (`items[2].unidadMedida`,
   `receptor.ubicacion.distrito`, `pagos[0].tarjeta.denominacion`).
2. **`toDocument` no lanza y no lo carga**: el campo queda sin cargar en `Tg*`, como si no se hubiera
   llamado al método. Es una conversión literal, que no decide ni corrige nada; su javadoc advierte que quien use `toDocument` con
   `validateDE` o `sign` en lugar de `validate` debe mirar antes `comprobante.getValoresNoAdmitidos()`.
3. **`validate` lo informa siempre como error**, también en un dato opcional: un `ErrorComprobante` por cada
   valor, con `isValorNoAdmitido()` verdadero, la ruta de la entrada, el valor original y el mensaje «El valor
   «{valor}» no se puede cargar en este dato: no es un código de la tabla del manual técnico, no es un número
   válido o está fuera del rango admitido.». `isValida()` es falso.
4. **Sin código de error nuevo** (la entrada no agrega códigos al contrato de errores): ese `ErrorComprobante` no lleva `ValidationError` (`getError()` es `null`),
   porque no viene de una regla del catálogo. Si el dato era obligatorio, `DEValidator` informa además su
   regla de «falta» (por ejemplo JBS-D-04), con su código: son dos errores sobre el mismo dato.

Participan del `equals` y del `hashCode`. En el `toString` aparecen solo las claves.

### Límites del tipo de `Tg*`

| Dato | Tipo en `Tg*` | Largo del MT | Consecuencia |
|---|---|---|---|
| Número de casa de la salida y de la entrega | `short` | Hasta 6 dígitos | Un número mayor que 32767 es un valor no admitido: el setter de `Tg*` es `short` y hoy no lo puede llevar, aunque el MT admita hasta 6 dígitos. Es una limitación conocida del modelo `Tg*`, no de la entrada |
| Distrito, cantidad de cuotas, partida arancelaria, últimos dígitos, DV | `short` | Hasta 4 dígitos | Sin límite práctico; el control de rango existe igual |
| Ciudad, NCM, kilómetros, timbrado, número de casa del receptor y del vendedor | `int` | Hasta 8 dígitos | Caben siempre en un `Integer` |
| Código de autorización de la tarjeta | `long` | De 6 a 10 dígitos | Cabe siempre: por eso tiene la firma `Long` |

## Conversor (`internal.facade.ComprobanteConverter`)

Arma el grafo `Tg*` con los setters públicos, leyendo la entrada por sus getters. No calcula, no valida y
**no pone valores por omisión**: ya vienen en los getters. Usa la tabla campo por campo y estas
**reglas de estructura**:

| N.º | Regla |
|---|---|
| S1 | Siempre crea `gOpeDE`, `gTimb`, `gDatGralOpe` y `gDtipDE` (con la lista de ítems, aunque esté vacía) |
| S2 | Crea el grupo propio del tipo de documento, aunque no tenga datos: `gCamFE` (1), `gCamAE` (4), `gCamNCDE` (5 y 6), `gCamNRE` (7) |
| S3 | `gOpeCom`: siempre, salvo en la remisión. En la remisión solo si se cargó tipo de transacción, tipo de impuesto, moneda, tipo de cambio o condición de anticipo (y entonces lo informa D010a); el valor por omisión de `iTImp` no se aplica |
| S4 | `gTotSub`: `new TgTotSub()`, salvo en la remisión. En la remisión solo si se cargó la comisión o el redondeo (lo informa F001a). El redondeo se pasa con `TgTotSub.setRedondeo` si `getRedondeoSedeco()` no es `null` (con el valor por omisión `true` da el mismo XML que `new TgTotSub()`); en la remisión no hay valor por omisión, así que solo va si se llamó a `redondeoSedeco(...)` |
| S5 | `gCamCond`: solo si se llamó a `contado(...)`, `contadoEfectivo()` o `credito(...)`, en cualquier tipo de documento (fuera de FE y AFE lo informa E600a) |
| S6 | `gPagCred`: solo con `credito(...)`. `gPaConEIni[]`: los pagos del contado o los de la entrega inicial; lista vacía si no hay |
| S7 | Por ítem: `gValorItem` y `gValorRestaItem` solo si hay precio unitario; `gCamIVA` solo si hay afectación, tasa o proporción |
| S8 | `gEmis` y `gDatRec`: solo si se cargaron; `gActEco[]`, lista vacía si no hay actividades |
| S9 | `gTransp`: solo si se cargó `transporte(...)`, en cualquier tipo. `gCamSal`, `gCamTrans`: solo si se cargaron; `gCamEnt[]` y `gVehTras[]`: listas con lo cargado. `Local` va a `gCamSal` o a `gCamEnt` según entró por `salida(...)` o por `entrega(...)` |
| S10 | `gCamAE`: sus datos salen de `vendedor(...)`; sin vendedor queda vacío |
| S11 | `gCamDEAsoc[]`: lista con lo cargado; sin documentos asociados, lista vacía (la autofactura la necesita para no lanzar al armar) |
| S12 | `dCondTiCam`: 1 con `tipoCambio(...)`, 2 con `tipoCambioPorItem()`; sin ninguno, sin cargar |
| S13 | Un dato que no corresponde al tipo de documento se carga igual y lo informa `DEValidator`. Si es de otro grupo propio (el indicador de presencia fuera de la factura, el vendedor fuera de la autofactura, el motivo fuera de las notas, los datos del traslado fuera de la remisión), ese grupo se crea en cuanto uno de sus getters no es `null`; la validación lo informa como aviso (E010a, E300a, E400a) o como error (E500a) |
| S14 | El orden de los setters no importa: los setters de `Tg*` no dependen unos de otros; el de las listas es el de carga |
| S15 | El conversor copia cada getter que no es `null` a su setter, sin decidir nada: los valores por omisión, incluidos los de la relevancia de la mercadería en la remisión, ya los puso `build()` |

Con `contadoEfectivo()`, el conversor crea el pago sin monto y otro paso lo completa (ver más abajo).

## `toDocument` y `validate`

**`toDocument(comprobante)`**. Devuelve un `DocumentoElectronico` nuevo en cada llamada, nunca `null`, sin validar
ni firmar; se puede completar con setters `Tg*`. Con `comprobante` nulo lanza lo mismo que `sign(null)`: la
excepción de validación con `JBS-VAL-01`. No lanza por contenido; una falla interna no prevista sale como
`SifenException` con `JBS-INT-00`, nunca como una excepción del JDK (ver «Excepciones»). Implementación: el método `default` delega
en `internal.facade.ComprobanteFacade.toDocument(comprobante)`, que llama a `ComprobanteConverter` y, con
`contadoEfectivo()`, a `ComprobanteCashPayment`. El `dCodSeg` es el de la entrada (`getCodigoSeguridad()`): convertir dos veces la misma entrada da el mismo
CDC. Lo que cambia el CDC es volver a hacer `build()` sin `codigoSeguridad(...)`: el javadoc lo advierte.

**`validate(comprobante)`**. Es exactamente:

```java
DocumentoElectronico documento = toDocument(comprobante);
return ComprobanteValidado.create(comprobante, documento, validateDE(documento));
```

`ComprobanteValidado.create` traduce cada `ValidationError` con `Comprobante.pathOf(error.getPath())` y agrega los
valores no admitidos de `comprobante.getValoresNoAdmitidos()`. No decide ni corrige nada. `sign` vuelve a validar
como siempre.

### Nota desde la factura

`Comprobante.notaCredito(factura, cdc)` y `notaDebito(factura, cdc)` devuelven un *builder* de nota con esto ya
cargado:

| Se copia de la factura | No se copia |
|---|---|
| Emisor y receptor (los mismos objetos) | Timbrado, numeración, serie y fecha de emisión |
| Tipo de impuesto | Tipo de transacción, indicador de presencia |
| Moneda | Condición de pago, pagos y crédito |
| Tipo de cambio global o la marca de cambio por ítem | Ítems |
| | Motivo, textos de información, código de seguridad, fecha de firma |
| | Comisión, redondeo, transporte y documentos asociados de la factura |

Y agrega `DocumentoAsociado.electronico(cdc)`. El CDC lo da la aplicación (de `SignedDocument.getCdc()`); si
es nulo, el documento asociado queda sin CDC y lo informa H004. Todo se puede cambiar después. Si el tipo de
impuesto, la moneda o el tipo de cambio de la factura eran valores no admitidos, la nota los hereda como
valores no admitidos, con el mismo valor original.

- **Nota total**: `Comprobante.notaCredito(factura, cdc).items(factura.getItems())`.
- **Nota parcial**: `.item(Item.create(factura.getItems().get(0)).cantidad(1).build())`.

### Contado en efectivo

`contadoEfectivo()` marca la entrada; `getPagos()` queda vacía e `isContadoEfectivo()` es verdadero.

1. El conversor crea `gCamCond` con `iCondOpe` = 1 y un `TgPaConEIni` con `iTiPago` = 1 (efectivo),
   `cMoneTiPag` = la moneda de la operación y, si la moneda no es PYG y el cambio es global, `dTiCamTiPag` =
   `dTiCam`. Sin monto.
2. `internal.facade.ComprobanteCashPayment` calcula el total y lo pone en `dMonTiPag`:

```java
if (items == null || items.isEmpty()) {
    return; // sin ítems no hay operación que sumar: el pago queda sin monto
}
try {
    DEAmounts importes = DECalculator.compute(documento);
    if (importes.totals() != null && importes.totals().dTotGralOpe() != null) {
        pago.setdMonTiPag(importes.totals().dTotGralOpe());
    }
} catch (RuntimeException e) {
    // documento incompleto o que no se puede calcular: el pago queda sin monto
}
```

`DECalculator.compute` no modifica el documento ni escribe XML, y usa los mismos calculadores que el armado
(`ItemCalculator`, `VatCalculator`, `TotalsCalculator`), así que el total es el del XML, con el redondeo y la
comisión. **`toDocument` no lanza nunca por este paso**: es una conversión, y lo que no se puede calcular lo
informa la validación.

- **Sin ítems** no se calcula nada: el pago queda sin monto y lo informa JBS-E-32. Es la única condición
  propia: un documento con ítems que suman cero lleva el pago en cero, y eso lo informa JBS-E-33.
- Se atrapa **toda `RuntimeException`** del cálculo, no una lista: el calculador lanza
  `NullPointerException`, `ArithmeticException` y también `FieldRuleException` (por ejemplo, con descuento
  global y base cero). El pago queda sin monto y lo informa JBS-E-32, junto con la regla del dato que falta.
- En la **remisión**, el calculador no devuelve totales (`totals()` es `null`): el pago queda sin monto. Una
  remisión no lleva condición de pago, y lo informa E600a.
- Con cambio por ítem no hay un cambio único para el pago: `dTiCamTiPag` queda sin cargar y lo informa E611;
  en ese caso se usa `contado(Pago)`.

### Cuotas generadas

`Credito.enCuotas(cantidad, total, primerVencimiento, periodicidad)` guarda los cuatro datos; `Credito` no
conoce la moneda de la operación. `Comprobante.build()` los resuelve y deja en la entrada un `Credito` nuevo con
las cuotas ya calculadas:

- **Moneda de las cuotas**: la de `monedaCuotas(...)` o, si no se cargó, la de la operación.
- **Decimales**: los de **esa** moneda: 0 si es PYG; 2 en cualquier otra (o si no hay ninguna de las dos).
  Una operación en PYG con cuotas en USD reparte con 2 decimales.
- **Monto**: `total / cantidad` truncado a esos decimales (`RoundingMode.DOWN`); la última cuota es `total`
  menos la suma de las anteriores. 100.000 PYG en 3: 33.333, 33.333 y 33.334. 100 USD en 3: 33,33, 33,33 y
  33,34.
- **Vencimiento** de la cuota `i` (desde 0): `primerVencimiento.plus(periodicidad.multipliedBy(i))`. Mensual
  desde el 31/01: 31/01, 28/02 (o 29/02) y 31/03.

**Una sola regla para `dCuotas`**: es lo que se cargó con `cantidadCuotas(n)`; si no se llamó, es el tamaño de
la lista final de cuotas; si la lista está vacía, queda sin cargar (lo informa E644).

- La `cantidad` de `enCuotas(cantidad, …)` dice **cuántas cuotas se generan** y nada más: no fija `dCuotas`.
- `cantidadCuotas(n)` sobre un crédito generado **no cambia cuántas se generan**: solo declara `dCuotas`. Si
  no coincide con la lista, lo informa JBS-E-49.
- Las cuotas agregadas con `cuota(...)` a un crédito generado van después de las generadas y cuentan en
  `dCuotas`: `enCuotas(3, …)` más una cuota a mano da `dCuotas` = 4.

Si falta el total, el primer vencimiento o la periodicidad, la cantidad es nula o menor que 1, o una fecha
queda fuera de rango (un vencimiento con el año fuera de 1 a 9999), no se genera ninguna cuota y no se lanza
nada: lo informan E644 y E650. Un total que no es un número o que está fuera de la cota, y un primer
vencimiento con el año fuera de 1 a 9999, quedan además como **valor no admitido** bajo la clave
`credito.cuotas` (si son los dos, con los dos valores originales separados por «; »).

**Tope de la cantidad**: una `cantidad` mayor que 999 (el máximo de `dCuotas`, JBS-E-48)
no genera ninguna cuota y queda como **valor no admitido** en `credito.cantidadCuotas`: `validate` lo
informa y nunca se intenta crear una lista enorme, que terminaría en `OutOfMemoryError` y rompería la regla de
que un dato del documento nunca lanza. En ese caso `dCuotas` tampoco recibe valor por omisión.

Antes del `build()` de `Comprobante`, un `Credito` creado con `enCuotas(cantidad, total, …)` tiene
`isCuotasGeneradas()` verdadero y `getCuotas()` solo con las cargadas a mano; `comprobante.getCredito().getCuotas()`
devuelve la lista final. `getCantidadCuotas()` devuelve lo cargado con `cantidadCuotas(n)`; si no se cargó,
`null` en el `Credito` suelto y el tamaño de la lista final en `comprobante.getCredito()`. Los
cuatro datos de la generación no tienen getter, pero entran en `equals` y `hashCode` de `Credito` (antes y
después de resolver). Implementación: un método de paquete `Credito conCuotasGeneradas(CMondT monedaOperacion)`.

## Tabla de rutas de `pathOf`

`Comprobante.pathOf(ruta)` traduce una ruta del MT (la de `ValidationError.getPath()`) a la de la entrada. Reglas:

- Los índices se conservan: `gDtipDE.gCamItem[2].dCantProSer` es `items[2].cantidad`.
- Se busca el prefijo más largo de la tabla; lo que sigue se traduce con la tabla del objeto.
- Una ruta sin equivalente (un campo calculado, una descripción derivada, un grupo excluido) se devuelve
  igual. `null` devuelve `null`. Nunca lanza.
- La ruta de un grupo que en la entrada es un objeto se traduce al objeto (`gDatGralOpe.gEmis` es `emisor`).
- **`[]` sin índice** (así entrega la ruta `ValidationRule.getPath()`): en medio de la ruta se conserva
  (`gDtipDE.gCamItem[].dCantProSer` es `items[].cantidad`); al final, la ruta nombra la lista entera y se
  traduce sin corchetes (`gDtipDE.gCamItem[]` y `gDtipDE.gCamItem` son `items`).

**Listas**

| Ruta del MT | Ruta de la entrada |
|---|---|
| `gDtipDE.gCamItem[]` | `items` |
| `gDtipDE.gCamCond.gPaConEIni[]` | `pagos` |
| `gCamDEAsoc[]` | `documentosAsociados` |
| `gDatGralOpe.gEmis.gActEco[]` | `emisor.actividades` |
| `gDtipDE.gCamCond.gPagCred.gCuotas[]` | `credito.cuotas` |
| `gDtipDE.gTransp.gCamEnt[]` | `transporte.entregas` |
| `gDtipDE.gTransp.gVehTras[]` | `transporte.vehiculos` |

**Raíz y datos sueltos**

| Ruta del MT | Ruta de la entrada |
|---|---|
| `dFecFirma` | `fechaFirma` |
| `dSisFact` | `sistemaFacturacion` |
| `gOpeDE.iTipEmi` | `tipoEmision` |
| `gOpeDE.dCodSeg` | `codigoSeguridad` |
| `gOpeDE.dInfoEmi` | `infoEmisor` |
| `gOpeDE.dInfoFisc` | `infoFisco` |
| `gTimb.iTiDE` | `tipoDocumento` |
| `gTimb.dNumTim` | `numeroTimbrado` |
| `gTimb.dEst` | `establecimiento` |
| `gTimb.dPunExp` | `punto` |
| `gTimb.dNumDoc` | `numero` |
| `gTimb.dSerieNum` | `serie` |
| `gTimb.dFeIniT` | `inicioTimbrado` |
| `gDatGralOpe.dFeEmiDE` | `fechaEmision` |
| `gDatGralOpe.gOpeCom.iTipTra` | `tipoTransaccion` |
| `gDatGralOpe.gOpeCom.iTImp` | `tipoImpuesto` |
| `gDatGralOpe.gOpeCom.cMoneOpe` | `moneda` |
| `gDatGralOpe.gOpeCom.dCondTiCam` | `tipoCambio` |
| `gDatGralOpe.gOpeCom.dTiCam` | `tipoCambio` |
| `gDatGralOpe.gOpeCom.iCondAnt` | `condicionAnticipo` |
| `gDtipDE.gCamFE.iIndPres` | `indicadorPresencia` |
| `gDtipDE.gCamFE.dDesIndPres` | `descripcionPresencia` |
| `gDtipDE.gCamFE.dFecEmNR` | `fechaEmisionRemision` |
| `gDtipDE.gCamNCDE.iMotEmi` | `motivo` |
| `gDtipDE.gCamNRE.iMotEmiNR` | `motivoTraslado` |
| `gDtipDE.gCamNRE.dDesMotEmiNR` | `descripcionMotivoTraslado` |
| `gDtipDE.gCamNRE.iRespEmiNR` | `responsableEmision` |
| `gDtipDE.gCamNRE.dKmR` | `kilometros` |
| `gDtipDE.gCamNRE.dFecEm` | `fechaFactura` |
| `gDtipDE.gCamCond` y `gDtipDE.gCamCond.iCondOpe` | `condicion` |
| `gTotSub.dComi` | `comision` |

**Objetos** (prefijo del MT y prefijo de la entrada)

| Prefijo del MT | Prefijo de la entrada | Tabla del objeto |
|---|---|---|
| `gDatGralOpe.gEmis` | `emisor` | Emisor |
| `gDatGralOpe.gEmis.gActEco[i]` | `emisor.actividades[i]` | `cActEco` es `codigo`; `dDesActEco`, `descripcion` |
| `gDatGralOpe.gDatRec` | `receptor` | Receptor |
| `gDtipDE.gCamAE` | `vendedor` | Vendedor |
| `gDtipDE.gCamItem[i]` | `items[i]` | Ítem |
| `gDtipDE.gCamCond.gPaConEIni[i]` | `pagos[i]` | Pago |
| `gDtipDE.gCamCond.gPagCred` | `credito` | Crédito |
| `gDtipDE.gCamCond.gPagCred.gCuotas[i]` | `credito.cuotas[i]` | `dMonCuota` es `monto`; `dVencCuo`, `vencimiento`; `cMoneCuo` es `credito.monedaCuotas` (sin índice) |
| `gDtipDE.gTransp` | `transporte` | Transporte |
| `gDtipDE.gTransp.gCamSal` | `transporte.salida` | Local |
| `gDtipDE.gTransp.gCamEnt[i]` | `transporte.entregas[i]` | Local |
| `gDtipDE.gTransp.gVehTras[i]` | `transporte.vehiculos[i]` | Vehículo |
| `gDtipDE.gTransp.gCamTrans` | `transporte.transportista` | Transportista |
| `gCamDEAsoc[i]` | `documentosAsociados[i]` | Documento asociado |

**Tabla de cada objeto** (campo del MT y nombre en la entrada)

| Objeto | Campos |
|---|---|
| Emisor | `dRucEm` `ruc` · `dDVEmi` `dv` · `iTipCont` `tipoContribuyente` · `cTipReg` `tipoRegimen` · `dNomEmi` `razonSocial` · `dNomFanEmi` `nombreFantasia` · `dDirEmi` `direccion` · `dNumCas` `numeroCasa` · `dCompDir1` `complementoDireccion1` · `dCompDir2` `complementoDireccion2` · `cDepEmi` `ubicacion.departamento` · `cDisEmi` `ubicacion.distrito` · `dDesDisEmi` `ubicacion.descripcionDistrito` · `cCiuEmi` `ubicacion.ciudad` · `dDesCiuEmi` `ubicacion.descripcionCiudad` · `dTelEmi` `telefono` · `dEmailE` `email` · `dDenSuc` `sucursal` · `gActEco` `actividades` |
| Receptor | `iNatRec` (el propio `receptor`) · `iTiOpe` `tipoOperacion` · `cPaisRec` `pais` · `iTiContRec` `tipoContribuyente` · `dRucRec` `ruc` · `dDVRec` `dv` · `iTipIDRec` `tipoDocumento` · `dDTipIDRec` `descripcionTipoDocumento` · `dNumIDRec` `numeroDocumento` · `dNomRec` `razonSocial` · `dNomFanRec` `nombreFantasia` · `dDirRec` `direccion` · `dNumCasRec` `numeroCasa` · `cDepRec` `ubicacion.departamento` · `cDisRec` `ubicacion.distrito` · `dDesDisRec` `ubicacion.descripcionDistrito` · `cCiuRec` `ubicacion.ciudad` · `dDesCiuRec` `ubicacion.descripcionCiudad` · `dTelRec` `telefono` · `dCelRec` `celular` · `dEmailRec` `email` · `dCodCliente` `codigoCliente` |
| Vendedor | `iNatVen` (el propio `vendedor`) · `iTipIDVen` `tipoDocumento` · `dNumIDVen` `numeroDocumento` · `dNomVen` `nombre` · `dDirVen` `direccion` · `dNumCasVen` `numeroCasa` · `cDepVen` `ubicacion.departamento` · `cDisVen` `ubicacion.distrito` · `dDesDisVen` `ubicacion.descripcionDistrito` · `cCiuVen` `ubicacion.ciudad` · `dDesCiuVen` `ubicacion.descripcionCiudad` · `dDirProv` `direccionTransaccion` · `cDepProv` `ubicacionTransaccion.departamento` · `cDisProv` `ubicacionTransaccion.distrito` · `dDesDisProv` `ubicacionTransaccion.descripcionDistrito` · `cCiuProv` `ubicacionTransaccion.ciudad` · `dDesCiuProv` `ubicacionTransaccion.descripcionCiudad` |
| Ítem | `dCodInt` `codigo` · `dDesProSer` `descripcion` · `cUniMed` `unidadMedida` · `dCantProSer` `cantidad` · `dParAranc` `partidaArancelaria` · `dNCM` `ncm` · `dGtin` `gtin` · `dGtinPq` `gtinPaquete` · `cPaisOrig` `paisOrigen` · `dInfItem` `info` · `cRelMerc` `relevanciaMercaderia` · `dCanQuiMer` `cantidadQuiebraMerma` · `dPorQuiMer` `porcentajeQuiebraMerma` · `dCDCAnticipo` `cdcAnticipo` · `gValorItem` y `gValorItem.dPUniProSer` `precioUnitario` · `gValorItem.dTiCamIt` `tipoCambio` · `gValorItem.gValorRestaItem.dDescItem` `descuento` · `gValorItem.gValorRestaItem.dDescGloItem` `descuentoGlobal` · `gValorItem.gValorRestaItem.dAntPreUniIt` `anticipo` · `gValorItem.gValorRestaItem.dAntGloPreUniIt` `anticipoGlobal` · `gCamIVA` y `gCamIVA.iAfecIVA` `afectacionIva` · `gCamIVA.dTasaIVA` `tasaIva` · `gCamIVA.dPropIVA` `proporcionIva` |
| Pago | `iTiPago` `tipo` · `dDesTiPag` `descripcion` · `dMonTiPag` `monto` · `cMoneTiPag` `moneda` · `dTiCamTiPag` `tipoCambio` · `gPagTarCD` `tarjeta` · `gPagTarCD.iDenTarj` `tarjeta.denominacion` · `gPagTarCD.dDesDenTarj` `tarjeta.descripcionDenominacion` · `gPagTarCD.dRSProTar` `tarjeta.razonSocialProcesadora` · `gPagTarCD.dRUCProTar` `tarjeta.rucProcesadora` · `gPagTarCD.dDVProTar` `tarjeta.dvProcesadora` · `gPagTarCD.iForProPa` `tarjeta.formaProcesamiento` · `gPagTarCD.dCodAuOpe` `tarjeta.codigoAutorizacion` · `gPagTarCD.dNomTit` `tarjeta.titular` · `gPagTarCD.dNumTarj` `tarjeta.ultimosDigitos` · `gPagCheq` `cheque` · `gPagCheq.dNumCheq` `cheque.numero` · `gPagCheq.dBcoEmi` `cheque.banco` |
| Crédito | `iCondCred` (el propio `credito`) · `dPlazoCre` `plazo` · `dCuotas` `cantidadCuotas` · `dMonEnt` `entregaInicial` · `gCuotas` `cuotas` |
| Transporte | `iTipTrans` `tipo` · `iModTrans` `modalidad` · `iRespFlete` `responsableFlete` · `cCondNeg` `condicionNegociacion` · `dNuManif` `numeroManifiesto` · `dNuDespImp` `numeroDespacho` · `dIniTras` `inicioTraslado` · `dFinTras` `finTraslado` · `cPaisDest` `paisDestino` · `gCamEnt` `entregas` · `gVehTras` `vehiculos` |
| Local (salida, con sufijo `Sal`; entrega, con `Ent`) | `dDirLocSal` `direccion` · `dNumCasSal` `numeroCasa` · `dComp1Sal` `complementoDireccion1` · `dComp2Sal` `complementoDireccion2` · `cDepSal` `ubicacion.departamento` · `cDisSal` `ubicacion.distrito` · `dDesDisSal` `ubicacion.descripcionDistrito` · `cCiuSal` `ubicacion.ciudad` · `dDesCiuSal` `ubicacion.descripcionCiudad` · `dTelSal` `telefono` |
| Vehículo | `dTiVehTras` `tipo` · `dMarVeh` `marca` · `dTipIdenVeh` `tipoIdentificacion` · `dNroIDVeh` `identificacion` · `dAdicVeh` `datosAdicionales` · `dNroMatVeh` `matricula` · `dNroVuelo` `numeroVuelo` |
| Transportista | `iNatTrans` (el propio `transportista`) · `dNomTrans` `nombre` · `dRucTrans` `ruc` · `dDVTrans` `dv` · `iTipIDTrans` `tipoDocumento` · `dNumIDTrans` `numeroDocumento` · `cNacTrans` `nacionalidad` · `dDomFisc` `domicilioFiscal` · `dNumIDChof` `documentoChofer` · `dNomChof` `nombreChofer` · `dDirChof` `direccionChofer` · `dNombAg` `nombreAgente` · `dRucAg` `rucAgente` · `dDVAg` `dvAgente` · `dDirAge` `direccionAgente` |
| Documento asociado | `iTipDocAso` (el propio documento) · `dCdCDERef` `cdc` · `dNTimDI` `timbrado` · `dEstDocAso` `establecimiento` · `dPExpDocAso` `punto` · `dNumDocAso` `numero` · `iTipoDocAso` `tipoDocumentoImpreso` · `dFecEmiDI` `fecha` · `iTipCons` `tipoConstancia` · `dNumCons` `numeroConstancia` · `dNumControl` `numeroControl` |

**Sin traducción: lista cerrada.** `pathOf` devuelve la misma ruta. Son las **78** rutas de las reglas del
catálogo (grupos A a F y H) que no están en las tablas de arriba: envoltorios, descripciones que deriva la
librería, importes calculados y datos excluidos. El test de rutas (`RutasDelCatalogoTest`, con la lista en
`RutasSinTraduccion`) lleva esta lista tal cual y falla si una ruta de una regla no está ni traducida ni acá:

- `rDE.dVerFor` · `Id` · `dDVId` · `gOpeDE`
- `gOpeDE.dDesTipEmi` · `gTimb` · `gTimb.dDesTiDE` · `gDatGralOpe`
- `gDatGralOpe.gOpeCom` · `gDatGralOpe.gOpeCom.dDesTipTra` · `gDatGralOpe.gOpeCom.dDesTImp` · `gDatGralOpe.gOpeCom.dDesMoneOpe`
- `gDatGralOpe.gOpeCom.dDesCondAnt` · `gDatGralOpe.gEmis.dDesDepEmi` · `gDatGralOpe.gDatRec.dDesPaisRe` · `gDatGralOpe.gDatRec.dDesDepRec`
- `gDtipDE` · `gDtipDE.gCamFE` · `gDtipDE.gCamAE.dDesNatVen` · `gDtipDE.gCamAE.dDTipIDVen`
- `gDtipDE.gCamAE.dDesDepVen` · `gDtipDE.gCamAE.dDesDepProv` · `gDtipDE.gCamNCDE` · `gDtipDE.gCamNCDE.dDesMotEmi`
- `gDtipDE.gCamNRE` · `gDtipDE.gCamNRE.dDesRespEmiNR` · `gDtipDE.gCamCond.dDCondOpe` · `gDtipDE.gCamCond.gPaConEIni[].dDMoneTiPag`
- `gDtipDE.gCamCond.gPagCred.dDCondCred` · `gDtipDE.gCamCond.gPagCred.gCuotas[].dDMoneCuo` · `gDtipDE.gCamItem[].dDncpG` · `gDtipDE.gCamItem[].dDncpE`
- `gDtipDE.gCamItem[].dDesUniMed` · `gDtipDE.gCamItem[].dDesPaisOrig` · `gDtipDE.gCamItem[].dDesRelMerc` · `gDtipDE.gCamItem[].gValorItem.dTotBruOpeItem`
- `gDtipDE.gCamItem[].gValorItem.gValorRestaItem.dPorcDesIt` · `gDtipDE.gCamItem[].gValorItem.gValorRestaItem.dTotOpeItem` · `gDtipDE.gCamItem[].gValorItem.gValorRestaItem.dTotOpeGs` · `gDtipDE.gCamItem[].gCamIVA.dDesAfecIVA`
- `gDtipDE.gCamItem[].gCamIVA.dBasGravIVA` · `gDtipDE.gCamItem[].gCamIVA.dLiqIVAItem` · `gDtipDE.gCamItem[].gCamIVA.dBasExe` · `gDtipDE.gTransp.dDesTipTrans`
- `gDtipDE.gTransp.dDesModTrans` · `gDtipDE.gTransp.dDesPaisDest` · `gDtipDE.gTransp.gCamSal.dDesDepSal` · `gDtipDE.gTransp.gCamEnt[].dDesDepEnt`
- `gDtipDE.gTransp.gCamTrans.dDTipIDTrans` · `gDtipDE.gTransp.gCamTrans.dDesNacTrans` · `gTotSub` · `gTotSub.dSubExe`
- `gTotSub.dSubExo` · `gTotSub.dSub5` · `gTotSub.dSub10` · `gTotSub.dTotOpe`
- `gTotSub.dTotDesc` · `gTotSub.dTotDescGlotem` · `gTotSub.dTotAntItem` · `gTotSub.dTotAnt`
- `gTotSub.dPorcDescTotal` · `gTotSub.dDescTotal` · `gTotSub.dAnticipo` · `gTotSub.dRedon`
- `gTotSub.dTotGralOpe` · `gTotSub.dIVA5` · `gTotSub.dIVA10` · `gTotSub.dTotIVA`
- `gTotSub.dBaseGrav5` · `gTotSub.dBaseGrav10` · `gTotSub.dTBasGraIVA` · `gTotSub.dTotalGs`
- `gCamDEAsoc[].dDesTipDocAso` · `gCamDEAsoc[].dDTipoDocAso` · `gCamDEAsoc[].dNumComRet` · `gCamDEAsoc[].dNumResCF`
- `gCamDEAsoc[].dDesTipCons` · `gCamDEAsoc[].dRucFus`

Y todo lo que empieza con uno de estos **7 prefijos** de grupos excluidos: `gDtipDE.gCamFE.gCompPub`,
`gDtipDE.gCamEsp`, `gCamGen`, `gDatGralOpe.gEmis.gRespDE`, `gDatGralOpe.gOpeCom.gOblAfe`,
`gDtipDE.gCamItem[].gRasMerc` y `gDtipDE.gCamItem[].gVehNuevo`.

**Cuenta de rutas.** El catálogo compilado tiene **363** rutas distintas en los grupos A a H: **211** con
traducción, **78** en la lista cerrada y **74** bajo los 7 prefijos (211 + 78 + 74 = 363). Contando solo las
reglas que rigen hoy (`ValidationRule.isInForceOn`) son **360** y **71**: la diferencia son tres rutas de
`gDtipDE.gCamItem[].gRasMerc` (`dNomImp`, `dDirImp` y `dNumFir`), que solo usan las reglas JBS-E-99, JBS-E-100
y JBS-E-101, de baja desde la NT 010 pero todavía en el catálogo. `RutasDelCatalogoTest` cuenta el catálogo
entero. Las tres caen bajo un prefijo excluido: no cambian la traducción de `pathOf` ni la lista cerrada.

## Tabla campo por campo

Cada setter público de los 29 grupos del alcance y de la raíz, con su destino: todos los `public void set…` de
los 29 archivos de `core/fields/request/de/` y de `core/beans/DocumentoElectronico.java`, **249** en total (216
de entrada, 14 de estructura, 5 calculados y 14 excluidos).

- **Entrada**: lo carga un método de la entrada.
- **Estructura**: lo crea el conversor según las reglas S1 a S15.
- **Calculado**: lo calcula el pipeline; la entrada no lo tiene.
- **Excluido**: fuera de alcance; se completa con `Tg*` sobre lo que devuelve `toDocument`.

La columna **Obligatorio · regla** es el cotejo con el catálogo: en qué caso el dato es obligatorio y qué
regla lo informa. «La cubre el valor por omisión» quiere decir que la regla existe pero la entrada nunca la
dispara. El test de cobertura de setters (`CoberturaSettersTest`) toma de acá su lista de «Estructura», «Calculado» y
«Excluido».

#### `TdDatGralOpe` (4)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdFeEmiDE(LocalDateTime)` | Entrada | `Comprobante.Builder.fechaEmision(...)` | Todos · JBS-D-02 |
| `setgOpeCom(TgOpeCom)` | Estructura | Lo crea el conversor; en la remisión, solo si se cargó alguno de sus datos | Salvo NR · D010, D010a |
| `setgEmis(TgEmis)` | Entrada | `Comprobante.Builder.emisor(Emisor)` | Todos · JBS-D-06 |
| `setgDatRec(TgDatRec)` | Entrada | `Comprobante.Builder.receptor(Receptor)` | Todos · JBS-D-39 |

#### `TgActEco` (2)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setcActEco(String)` | Entrada | `ActividadEconomica.create(codigo, descripcion)` | Sí · JBS-D-32 |
| `setdDesActEco(String)` | Entrada | `ActividadEconomica.create(codigo, descripcion)` | Sí · JBS-D-33 |

#### `TgCamCond` (3)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiCondOpe(TiCondOpe)` | Entrada | Lo fija `contado(...)` o `contadoEfectivo()` (1) o `credito(...)` (2) | FE, AFE · JBS-E-29, E600 |
| `setgPagCred(TgPagCred)` | Entrada | `Comprobante.Builder.credito(Credito, ...)` | Crédito · E640 |
| `setgPaConEIniList(List<TgPaConEIni>)` | Entrada | `contado(Pago...)`, `contadoEfectivo()` o los pagos de `credito(Credito, Pago...)` | Contado · E605; crédito con entrega inicial · E605a |

#### `TgCamDEAsoc` (14)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiTipDocAso(TiTipDocAso)` | Entrada | Lo fija la fábrica: `electronico` (1), `impreso` (2), `constancia` (3) | Sí · JBS-H-01 |
| `setdCdCDERef(String)` | Entrada | `DocumentoAsociado.electronico(cdc)` | Electrónico · H004 |
| `setdNTimDI(String)` | Entrada | `DocumentoAsociado.impreso(timbrado, ...)` | Impreso · H005 |
| `setdEstDocAso(String)` | Entrada | `DocumentoAsociado.impreso(..., establecimiento, ...)` | Impreso · H006 |
| `setdPExpDocAso(String)` | Entrada | `DocumentoAsociado.impreso(..., punto, ...)` | Impreso · H007 |
| `setdNumDocAso(String)` | Entrada | `DocumentoAsociado.impreso(..., numero, ...)` | Impreso · H008 |
| `setiTipoDocAso(TiTIpoDoc)` | Entrada | `DocumentoAsociado.impreso(..., tipo, fecha)` | Impreso · H009 |
| `setdFecEmiDI(LocalDate)` | Entrada | `DocumentoAsociado.impreso(..., tipo, fecha)` | Impreso · H011 |
| `setdNumComRet(String)` | Excluido | Retención: fuera de alcance; por `Tg*` | Con un pago por retención (tipo 10) · JBS-H-07; se carga por `Tg*` |
| `setdNumResCF(String)` | Excluido | Crédito fiscal: fuera de alcance; por `Tg*` | Con venta de crédito fiscal (`iTipTra` 12) · H013; se carga por `Tg*` |
| `setiTipCons(TdTipCons)` | Entrada | `DocumentoAsociado.constancia(tipo)` | Constancia · H014 |
| `setdNumCons(BigInteger)` | Entrada | `DocumentoAsociado.constancia(tipo, numero, control)` | Constancia de microproductores · H016 |
| `setdNumControl(String)` | Entrada | `DocumentoAsociado.constancia(tipo, numero, control)` | Constancia de microproductores · H017 |
| `setdRucFus(String)` | Excluido | RUC de la sociedad fusionada (H018), caso poco frecuente; por `Tg*` | — |

#### `TgCamFE` (4)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiIndPres(TiIndPres)` | Entrada | `Comprobante.Builder.indicadorPresencia(...)` | FE · JBS-E-02 |
| `setdDesIndPres(String)` | Entrada | `Comprobante.Builder.descripcionPresencia(String)` | Con el código 9 · E012 |
| `setdFecEmNR(LocalDate)` | Entrada | `Comprobante.Builder.fechaEmisionRemision(LocalDate)` | No |
| `setgCompPub(TgCompPub)` | Excluido | Compra pública: fuera de alcance; por `Tg*` | — |

#### `TgCamItem` (20)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdCodInt(String)` | Entrada | `Item.create(codigo, descripcion)` | Sí · JBS-E-58 |
| `setdParAranc(short)` | Entrada | `Item.Builder.partidaArancelaria(Integer)` | No |
| `setdNCM(int)` | Entrada | `Item.Builder.ncm(Integer)` | No |
| `setdDncpG(String)` | Excluido | Compra pública: fuera de alcance; por `Tg*` | — |
| `setdDncpE(String)` | Excluido | Compra pública: fuera de alcance; por `Tg*` | — |
| `setdGtin(long)` | Entrada | `Item.Builder.gtin(...)` | No |
| `setdGtinPq(long)` | Entrada | `Item.Builder.gtinPaquete(...)` | No |
| `setdDesProSer(String)` | Entrada | `Item.create(codigo, descripcion)` | Sí · JBS-E-68 |
| `setcUniMed(TcUniMed)` | Entrada | `Item.Builder.unidadMedida(...)`; por omisión, `UNI` | Sí · JBS-E-71 (la cubre el valor por omisión) |
| `setdCantProSer(BigDecimal)` | Entrada | `Item.Builder.cantidad(...)` | Sí · JBS-E-72 |
| `setcPaisOrig(PaisType)` | Entrada | `Item.Builder.paisOrigen(...)` | No |
| `setdInfItem(String)` | Entrada | `Item.Builder.info(String)` | No |
| `setcRelMerc(TcRelMerc)` | Entrada | `Item.Builder.relevanciaMercaderia(...)`; por omisión en la remisión, 1 si no se cargó ninguno de los tres datos | NR · E715 (la cubre el valor por omisión) |
| `setdCanQuiMer(BigDecimal)` | Entrada | `Item.Builder.cantidadQuiebraMerma(...)`; por omisión en la remisión, 0 si no se cargó ninguno de los tres datos | NR: la cantidad o el porcentaje · E717 (la cubre el valor por omisión) |
| `setdPorQuiMer(BigDecimal)` | Entrada | `Item.Builder.porcentajeQuiebraMerma(...)`; por omisión en la remisión, 0 si no se cargó ninguno de los tres datos | NR: la cantidad o el porcentaje · E717 (la cubre el valor por omisión) |
| `setdCDCAnticipo(String)` | Entrada | `Item.Builder.cdcAnticipo(String)` | Con anticipo · JBS-E-78 |
| `setgValorItem(TgValorItem)` | Estructura | Lo crea el conversor si el ítem tiene precio unitario | Salvo NR · E720 |
| `setgCamIVA(TgCamIVA)` | Estructura | Lo crea el conversor si el ítem tiene afectación, tasa o proporción | FE, NC, ND · E730 |
| `setgRasMerc(TgRasMerc)` | Excluido | Rastreo de mercaderías: fuera de alcance; por `Tg*` | — |
| `setgVehNuevo(TgVehNuevo)` | Excluido | Vehículos nuevos: fuera de alcance; por `Tg*` | — |

#### `TgCamIVA` (6)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiAfecIVA(TiAfecIVA)` | Entrada | `Item.Builder.afectacionIva(...)` o los atajos `iva10()`, `iva5()`, `exento()`, `exonerado()` | Con `gCamIVA` · JBS-E-89 |
| `setdPropIVA(BigDecimal)` | Entrada | `Item.Builder.proporcionIva(...)` o los atajos; por omisión, 100 con afectación 1 | Con `gCamIVA` · JBS-E-90 |
| `setdTasaIVA(BigDecimal)` | Entrada | `Item.Builder.tasaIva(...)` o los atajos | Con `gCamIVA` · JBS-E-91 |
| `setdBasGravIVA(BigDecimal)` | Calculado | Lo calcula el pipeline | — |
| `setdLiqIVAItem(BigDecimal)` | Calculado | Lo calcula el pipeline | — |
| `setdBasExe(BigDecimal)` | Calculado | Lo calcula el pipeline | — |

#### `TgCamNCDE` (1)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiMotEmi(TiMotEmi)` | Entrada | `Comprobante.Builder.motivo(...)` | NC, ND · JBS-E-25 |

#### `TgCuotas` (3)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setcMoneCuo(CMondT)` | Entrada | `Credito.Builder.monedaCuotas(...)`; por omisión, la moneda de la operación | Sí · JBS-E-52 (la cubre el valor por omisión) |
| `setdMonCuota(BigDecimal)` | Entrada | `Cuota.create(monto, vencimiento)` o `Credito.enCuotas(cantidad, total, ...)` | Sí · JBS-E-54 |
| `setdVencCuo(LocalDate)` | Entrada | `Cuota.create(monto, vencimiento)` o `Credito.enCuotas(..., primerVencimiento, periodicidad)` | No |

#### `TgDatRec` (22)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiNatRec(TiNatRec)` | Entrada | Lo fija la fábrica: `contribuyente` (1), `noContribuyente` e `innominado` (2) | Sí · JBS-D-40 |
| `setiTiOpe(TiTiOpe)` | Entrada | `Receptor.Builder.tipoOperacion(...)`; `innominado()` fija B2C | Sí · JBS-D-41 |
| `setcPaisRec(PaisType)` | Entrada | `Receptor.Builder.pais(...)`; por omisión, `PRY` en el contribuyente y en el innominado | Sí · JBS-D-42 |
| `setiTiContRec(TiTipCont)` | Entrada | `Receptor.contribuyente(ruc, tipo, razonSocial)` | Contribuyente · D205 |
| `setdRucRec(String)` | Entrada | `Receptor.contribuyente(ruc, tipo, razonSocial)` | Contribuyente · D206 |
| `setdDVRec(short)` | Entrada | `Receptor.Builder.dv(Integer)`; por omisión, calculado | Contribuyente · D207 |
| `setiTipIDRec(TiTipDocRec)` | Entrada | `Receptor.noContribuyente(tipoDocumento, numero, nombre)`; `innominado()` fija 5 | No contribuyente · D208, D208g |
| `setdDTipIDRec(String)` | Entrada | `Receptor.Builder.descripcionTipoDocumento(String)` | Con el código 9 · D209a |
| `setdNumIDRec(String)` | Entrada | `Receptor.noContribuyente(tipoDocumento, numero, nombre)`; `innominado()` fija «0» | No contribuyente, salvo B2F e innominado · D210 |
| `setdNomRec(String)` | Entrada | `razonSocial` o `nombre` de la fábrica; `innominado()` fija «Sin Nombre» | Sí · JBS-D-45 |
| `setdNomFanRec(String)` | Entrada | `Receptor.Builder.nombreFantasia(String)` | No |
| `setdDirRec(String)` | Entrada | `Receptor.Builder.direccion(String)` | NR o B2F · D213 |
| `setdNumCasRec(int)` | Entrada | `Receptor.Builder.numeroCasa(Integer)`; sin número, la librería escribe 0 | No · D218 |
| `setcDepRec(TDepartamento)` | Entrada | `Receptor.Builder.ubicacion(Ubicacion)` | Aviso con dirección · JBS-D-49 |
| `setcDisRec(short)` | Entrada | `Receptor.Builder.ubicacion(Ubicacion)` | No |
| `setdDesDisRec(String)` | Entrada | `Receptor.Builder.ubicacion(Ubicacion)` | Con distrito · JBS-D-52 |
| `setcCiuRec(int)` | Entrada | `Receptor.Builder.ubicacion(Ubicacion)` | No · JBS-D-53 |
| `setdDesCiuRec(String)` | Entrada | `Receptor.Builder.ubicacion(Ubicacion)` | Con ciudad · JBS-D-55 |
| `setdTelRec(String)` | Entrada | `Receptor.Builder.telefono(String)` | No |
| `setdCelRec(String)` | Entrada | `Receptor.Builder.celular(String)` | No |
| `setdEmailRec(String)` | Entrada | `Receptor.Builder.email(String)` | No |
| `setdCodCliente(String)` | Entrada | `Receptor.Builder.codigoCliente(String)` | No |

#### `TgDtipDE` (8)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setgCamFE(TgCamFE)` | Estructura | Lo crea la fábrica `Comprobante.factura()` | FE · E010 |
| `setgCamAE(TgCamAE)` | Estructura | Lo crea la fábrica `Comprobante.autofactura()`; se llena con `vendedor(Vendedor)` | AFE · E300 |
| `setgCamNCDE(TgCamNCDE)` | Estructura | Lo crean las fábricas `Comprobante.notaCredito(...)` y `notaDebito(...)` | NC, ND · E400 |
| `setgCamNRE(TgCamNRE)` | Estructura | Lo crea la fábrica `Comprobante.notaRemision()` | NR · E500 |
| `setgCamCond(TgCamCond)` | Estructura | Lo crea el conversor si se llamó a `contado(...)`, `contadoEfectivo()` o `credito(...)` | FE, AFE · E600 |
| `setgCamItemList(List<TgCamItem>)` | Entrada | `Comprobante.Builder.item(Item)` e `items(Collection)` | Todos · JBS-E-57 |
| `setgCamEsp(TgCamEsp)` | Excluido | Grupos sectoriales: fuera de alcance; por `Tg*` | — |
| `setgTransp(TgTransp)` | Entrada | `Comprobante.Builder.transporte(Transporte)` | NR · E900 |

#### `TgEmis` (20)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdRucEm(String)` | Entrada | `Emisor.Builder.ruc(String)` | Sí · JBS-D-07 |
| `setdDVEmi(String)` | Entrada | `Emisor.Builder.dv(Integer)`; por omisión, calculado | Sí · JBS-D-09 (la cubre el valor por omisión) |
| `setiTipCont(TiTipCont)` | Entrada | `Emisor.Builder.tipoContribuyente(...)` | Sí · JBS-D-10 |
| `setcTipReg(TTipReg)` | Entrada | `Emisor.Builder.tipoRegimen(...)` | No |
| `setdNomEmi(String)` | Entrada | `Emisor.Builder.razonSocial(String)` | Sí · JBS-D-11 |
| `setdNomFanEmi(String)` | Entrada | `Emisor.Builder.nombreFantasia(String)` | No |
| `setdDirEmi(String)` | Entrada | `Emisor.Builder.direccion(String)` | Sí · JBS-D-15 |
| `setdNumCas(String)` | Entrada | `Emisor.Builder.numeroCasa(Integer)`; sin número, la librería escribe 0 | No · JBS-D-17 |
| `setdCompDir1(String)` | Entrada | `Emisor.Builder.complementoDireccion(uno, dos)` | No |
| `setdCompDir2(String)` | Entrada | `Emisor.Builder.complementoDireccion(uno, dos)` | No |
| `setcDepEmi(TDepartamento)` | Entrada | `Emisor.Builder.ubicacion(Ubicacion)` | Sí · JBS-D-20 |
| `setcDisEmi(short)` | Entrada | `Emisor.Builder.ubicacion(Ubicacion)` | No |
| `setdDesDisEmi(String)` | Entrada | `Emisor.Builder.ubicacion(Ubicacion)` | Con distrito · D114 |
| `setcCiuEmi(int)` | Entrada | `Emisor.Builder.ubicacion(Ubicacion)` | Sí · JBS-D-23 |
| `setdDesCiuEmi(String)` | Entrada | `Emisor.Builder.ubicacion(Ubicacion)` | Sí · JBS-D-24 |
| `setdTelEmi(String)` | Entrada | `Emisor.Builder.telefono(String)` | Sí · JBS-D-26 |
| `setdEmailE(String)` | Entrada | `Emisor.Builder.email(String)` | Sí · JBS-D-28 |
| `setdDenSuc(String)` | Entrada | `Emisor.Builder.sucursal(String)` | No |
| `setgActEcoList(List<TgActEco>)` | Entrada | `Emisor.Builder.actividad(...)` | Sí, de 1 a 9 · JBS-D-31 |
| `setgRespDE(TgRespDE)` | Excluido | Responsable de la generación: fuera de alcance; por `Tg*` | — |

#### `TgOpeCom` (7)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiTipTra(TTipTra)` | Entrada | `Comprobante.Builder.tipoTransaccion(...)` | FE, AFE · D011 |
| `setiTImp(TTImp)` | Entrada | `Comprobante.Builder.tipoImpuesto(...)`; por omisión, `IVA` | Salvo NR · D013 (la cubre el valor por omisión) |
| `setcMoneOpe(CMondT)` | Entrada | `Comprobante.Builder.moneda(...)` | Salvo NR · JBS-D-04 |
| `setdCondTiCam(TdCondTiCam)` | Entrada | Lo fija `tipoCambio(...)` (1, global) o `tipoCambioPorItem()` (2) | Moneda distinta de PYG · D017 |
| `setdTiCam(BigDecimal)` | Entrada | `Comprobante.Builder.tipoCambio(...)` | Cambio global · D018 |
| `setiCondAnt(TiCondAnt)` | Entrada | `Comprobante.Builder.condicionAnticipo(...)` | No |
| `setgOblAfeList(List<TgOblAfe>)` | Excluido | Obligaciones afectadas: fuera de alcance; por `Tg*` | — |

#### `TgOpeDE` (4)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiTipEmi(TTipEmi)` | Entrada | `Comprobante.Builder.tipoEmision(...)`; por omisión, `NORMAL` | Sí · JBS-B-02 (la cubre el valor por omisión) |
| `setdCodSeg(String)` | Entrada | `Comprobante.Builder.codigoSeguridad(String)`; por omisión, uno al azar | Sí · JBS-B-03 (la cubre el valor por omisión) |
| `setdInfoEmi(String)` | Entrada | `Comprobante.Builder.infoEmisor(String)` | No |
| `setdInfoFisc(String)` | Entrada | `Comprobante.Builder.infoFisco(String)` | NR · JBS-B-06 |

#### `TgPaConEIni` (7)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiTiPago(TiTiPago)` | Entrada | `Pago.create(tipo)` | Sí · JBS-E-31 |
| `setdDesTiPag(String)` | Entrada | `Pago.Builder.descripcion(String)` | Con el código 99 · E607 |
| `setdMonTiPag(BigDecimal)` | Entrada | `Pago.Builder.monto(...)`; con `contadoEfectivo()`, el total que calcula la librería | Sí · JBS-E-32 |
| `setcMoneTiPag(CMondT)` | Entrada | `Pago.Builder.moneda(...)`; por omisión, la moneda de la operación | Sí · JBS-E-34 (la cubre el valor por omisión) |
| `setdTiCamTiPag(BigDecimal)` | Entrada | `Pago.Builder.tipoCambio(...)` | Moneda del pago distinta de PYG · E611 |
| `setgPagTarCD(TgPagTarCD)` | Entrada | `Pago.Builder.tarjeta(PagoTarjeta)` | Tipos de pago 3 y 4 · E620 |
| `setgPagCheq(TgPagCheq)` | Entrada | `Pago.Builder.cheque(PagoCheque)` | Tipo de pago 2 · E630 |

#### `TgPagCheq` (2)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdNumCheq(String)` | Entrada | `PagoCheque.create(numero, banco)` | Sí · JBS-E-44 |
| `setdBcoEmi(String)` | Entrada | `PagoCheque.create(numero, banco)` | Sí · JBS-E-45 |

#### `TgPagCred` (5)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiCondCred(TiCondCred)` | Entrada | Lo fija la fábrica: `Credito.aPlazo(...)` (1) o `Credito.enCuotas(...)` (2) | Sí · JBS-E-46 |
| `setdPlazoCre(String)` | Entrada | `Credito.aPlazo(plazo)` | A plazo · E643 |
| `setdCuotas(short)` | Entrada | `Credito.Builder.cantidadCuotas(Integer)`; por omisión, la cantidad de cuotas de la lista final (cargadas y generadas) | En cuotas · E644 (la cubre el valor por omisión) |
| `setdMonEnt(BigDecimal)` | Entrada | `Credito.Builder.entregaInicial(...)` | No |
| `setgCuotasList(List<TgCuotas>)` | Entrada | `Credito.Builder.cuota(Cuota)`, `cuotas(Collection)` o las generadas por `Credito.enCuotas(cantidad, total, ...)` | En cuotas · E650 |

#### `TgPagTarCD` (10)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiDenTarj(TiDenTarj)` | Entrada | `PagoTarjeta.create(denominacion, formaProcesamiento)` | Sí · JBS-E-36 |
| `setdDesDenTarj(String)` | Entrada | `PagoTarjeta.Builder.descripcionDenominacion(String)` | Con el código 99 · E622 |
| `setdRSProTar(String)` | Entrada | `PagoTarjeta.Builder.procesadora(razonSocial, ruc)` | No |
| `setdRUCProTar(String)` | Entrada | `PagoTarjeta.Builder.procesadora(razonSocial, ruc)` | No |
| `setdDVProTar(short)` | Entrada | `PagoTarjeta.Builder.dvProcesadora(Integer)`; por omisión, calculado | Con RUC · JBS-E-39 (la cubre el valor por omisión) |
| `setiForProPa(TiForProPa)` | Entrada | `PagoTarjeta.create(denominacion, formaProcesamiento)` | Sí · JBS-E-40 |
| `setdCodAuOpe(int)` | Entrada | `PagoTarjeta.Builder.codigoAutorizacion(Integer \| Long)`; el conversor usa la firma `long` | No |
| `setdCodAuOpe(long)` | Entrada | `PagoTarjeta.Builder.codigoAutorizacion(Integer \| Long)`; el conversor usa la firma `long` | No |
| `setdNomTit(String)` | Entrada | `PagoTarjeta.Builder.titular(String)` | No |
| `setdNumTarj(short)` | Entrada | `PagoTarjeta.Builder.ultimosDigitos(Integer)` | No |

#### `TgTimb` (7)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiTiDE(TTiDE)` | Entrada | Lo fija la fábrica de `Comprobante` | Sí · JBS-C-02 |
| `setdNumTim(int)` | Entrada | `Comprobante.Builder.timbrado(numero, inicioVigencia)` | Sí · JBS-C-04 |
| `setdEst(String)` | Entrada | `Comprobante.Builder.numero(establecimiento, punto, numero)` | Sí · JBS-C-06 |
| `setdPunExp(String)` | Entrada | `Comprobante.Builder.numero(establecimiento, punto, numero)` | Sí · JBS-C-08 |
| `setdNumDoc(String)` | Entrada | `Comprobante.Builder.numero(establecimiento, punto, numero)` | Sí · JBS-C-10 |
| `setdSerieNum(String)` | Entrada | `Comprobante.Builder.serie(String)` | No |
| `setdFeIniT(LocalDate)` | Entrada | `Comprobante.Builder.timbrado(numero, inicioVigencia)` | Sí · JBS-C-13 |

#### `TgTotSub` (2)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setRedondeo(Boolean)` | Entrada | `Comprobante.Builder.redondeoSedeco(boolean)` | No |
| `setdComi(BigDecimal)` | Entrada | `Comprobante.Builder.comision(...)` | No |

#### `TgValorItem` (3)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdPUniProSer(BigDecimal)` | Entrada | `Item.Builder.precioUnitario(...)` | Salvo NR · JBS-E-80 |
| `setdTiCamIt(BigDecimal)` | Entrada | `Item.Builder.tipoCambio(...)` | Cambio por ítem · E725 |
| `setgValorRestaItem(TgValorRestaItem)` | Estructura | Lo crea el conversor junto con `gValorItem` | — |

#### `TgValorRestaItem` (4)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdDescItem(BigDecimal)` | Entrada | `Item.Builder.descuento(...)`; por omisión, 0 | Sí · JBS-E-83 (la cubre el valor por omisión) |
| `setdDescGloItem(BigDecimal)` | Entrada | `Item.Builder.descuentoGlobal(...)`; por omisión, 0 | Sí · JBS-E-85 (la cubre el valor por omisión) |
| `setdAntPreUniIt(BigDecimal)` | Entrada | `Item.Builder.anticipo(...)` | No |
| `setdAntGloPreUniIt(BigDecimal)` | Entrada | `Item.Builder.anticipoGlobal(...)` | No |

#### `TgCamNRE` (5)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiMotEmiNR(TiMotivTras)` | Entrada | `Comprobante.Builder.motivoTraslado(...)` | NR · JBS-E-26 |
| `setiRespEmiNR(TiRespEmiNR)` | Entrada | `Comprobante.Builder.responsableEmision(...)` | NR · JBS-E-27 |
| `setdKmR(int)` | Entrada | `Comprobante.Builder.kilometros(Integer)` | NR · JBS-E-28 |
| `setdFecEm(LocalDate)` | Entrada | `Comprobante.Builder.fechaFactura(LocalDate)` | Motivo 1 sin documento asociado · E506a |
| `setdDesMotEmiNR(String)` | Entrada | `Comprobante.Builder.descripcionMotivoTraslado(String)` | Con el código 99 · E502 |

#### `TgTransp` (13)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiTipTrans(TiTTrans)` | Entrada | `Transporte.Builder.tipo(...)` | NR · E901 |
| `setiModTrans(TiModTrans)` | Entrada | `Transporte.create(modalidad, responsableFlete)` | Sí · JBS-E-147 |
| `setiRespFlete(TiRespFlete)` | Entrada | `Transporte.create(modalidad, responsableFlete)` | Sí · JBS-E-148 |
| `setcCondNeg(TcCondNeg)` | Entrada | `Transporte.Builder.condicionNegociacion(...)` | No |
| `setdNuManif(String)` | Entrada | `Transporte.Builder.numeroManifiesto(String)` | No |
| `setdNuDespImp(String)` | Entrada | `Transporte.Builder.numeroDespacho(String)` | Motivo de traslado 5 · JBS-E-150 |
| `setdIniTras(LocalDate)` | Entrada | `Transporte.Builder.traslado(inicio, fin)` | NR · E909 |
| `setdFinTras(LocalDate)` | Entrada | `Transporte.Builder.traslado(inicio, fin)` | Con inicio · E910 |
| `setcPaisDest(PaisType)` | Entrada | `Transporte.Builder.paisDestino(...)` | No |
| `setgCamSal(TgCamSal)` | Entrada | `Transporte.Builder.salida(Local)` | NR · E920 |
| `setgCamEntList(List<TgCamEnt>)` | Entrada | `Transporte.Builder.entrega(Local)` | NR · E940 |
| `setgVehTrasList(List<TgVehTras>)` | Entrada | `Transporte.Builder.vehiculo(Vehiculo)` | NR · E960 |
| `setgCamTrans(TgCamTrans)` | Entrada | `Transporte.Builder.transportista(Transportista)` | NR · E980 |

#### `TgCamSal` (10)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdDirLocSal(String)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-152 |
| `setdNumCasSal(short)` | Entrada | `Local.Builder.numeroCasa(Integer)`; sin número, la librería escribe 0 | No |
| `setdComp1Sal(String)` | Entrada | `Local.Builder.complementoDireccion(uno, dos)` | No |
| `setdComp2Sal(String)` | Entrada | `Local.Builder.complementoDireccion(uno, dos)` | No |
| `setcDepSal(TDepartamento)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-156 |
| `setcDisSal(short)` | Entrada | `Local.create(direccion, ubicacion)` | No |
| `setdDesDisSal(String)` | Entrada | `Local.create(direccion, ubicacion)` | Con distrito · E928 |
| `setcCiuSal(int)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-159 |
| `setdDesCiuSal(String)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-160 |
| `setdTelSal(String)` | Entrada | `Local.Builder.telefono(String)` | No |

#### `TgCamEnt` (10)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdDirLocEnt(String)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-162 |
| `setdNumCasEnt(short)` | Entrada | `Local.Builder.numeroCasa(Integer)`; sin número, la librería escribe 0 | No |
| `setdComp1Ent(String)` | Entrada | `Local.Builder.complementoDireccion(uno, dos)` | No |
| `setdComp2Ent(String)` | Entrada | `Local.Builder.complementoDireccion(uno, dos)` | No |
| `setcDepEnt(TDepartamento)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-166 |
| `setcDisEnt(short)` | Entrada | `Local.create(direccion, ubicacion)` | No |
| `setdDesDisEnt(String)` | Entrada | `Local.create(direccion, ubicacion)` | Con distrito · E948 |
| `setcCiuEnt(int)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-169 |
| `setdDesCiuEnt(String)` | Entrada | `Local.create(direccion, ubicacion)` | Sí · JBS-E-170 |
| `setdTelEnt(String)` | Entrada | `Local.Builder.telefono(String)` | No |

#### `TgVehTras` (7)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setdTiVehTras(String)` | Entrada | `Vehiculo.create(tipo, marca)` | Sí · JBS-E-173 |
| `setdMarVeh(String)` | Entrada | `Vehiculo.create(tipo, marca)` | Sí · JBS-E-174 |
| `setdTipIdenVeh(short)` | Entrada | Se deduce: 2 con matrícula, 1 con identificación; `Vehiculo.Builder.tipoIdentificacion(Integer)` lo cambia | Sí · JBS-E-175 |
| `setdNroIDVeh(String)` | Entrada | `Vehiculo.Builder.identificacion(String)` | Tipo de identificación 1 · E963 |
| `setdAdicVeh(String)` | Entrada | `Vehiculo.Builder.datosAdicionales(String)` | No |
| `setdNroMatVeh(String)` | Entrada | `Vehiculo.Builder.matricula(String)` | Tipo de identificación 2 · E965 |
| `setdNroVuelo(String)` | Entrada | `Vehiculo.Builder.numeroVuelo(String)` | Transporte aéreo · E966 |

#### `TgCamTrans` (15)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiNatTrans(TiNatRec)` | Entrada | Lo fija la fábrica: `Transportista.contribuyente` (1) o `noContribuyente` (2) | Sí · JBS-E-180 |
| `setdNomTrans(String)` | Entrada | `nombre` de la fábrica de `Transportista` | Sí · JBS-E-181 |
| `setdRucTrans(String)` | Entrada | `Transportista.contribuyente(ruc, nombre)` | Contribuyente · E983 |
| `setdDVTrans(short)` | Entrada | `Transportista.Builder.dv(Integer)`; por omisión, calculado | Contribuyente · E984 |
| `setiTipIDTrans(TiTipDoc)` | Entrada | `Transportista.noContribuyente(tipoDocumento, numero, nombre)` | No contribuyente · E985 |
| `setdNumIDTrans(String)` | Entrada | `Transportista.noContribuyente(tipoDocumento, numero, nombre)` | No contribuyente · E987 |
| `setcNacTrans(PaisType)` | Entrada | `Transportista.Builder.nacionalidad(...)` | No |
| `setdNumIDChof(String)` | Entrada | `Transportista.Builder.chofer(numeroDocumento, nombre, direccion)` | Sí · JBS-E-184 |
| `setdNomChof(String)` | Entrada | `Transportista.Builder.chofer(numeroDocumento, nombre, direccion)` | Sí · JBS-E-185 |
| `setdDomFisc(String)` | Entrada | `Transportista.Builder.domicilioFiscal(String)` | Sí · JBS-E-186 |
| `setdDirChof(String)` | Entrada | `Transportista.Builder.chofer(numeroDocumento, nombre, direccion)` | Sí · JBS-E-187 |
| `setdNombAg(String)` | Entrada | `Transportista.Builder.agente(nombre, ruc, direccion)` | No |
| `setdRucAg(String)` | Entrada | `Transportista.Builder.agente(nombre, ruc, direccion)` | No |
| `setdDVAg(short)` | Entrada | `Transportista.Builder.dvAgente(Integer)`; por omisión, calculado | Con RUC del agente · JBS-E-190 |
| `setdDirAge(String)` | Entrada | `Transportista.Builder.agente(nombre, ruc, direccion)` | Con agente · JBS-E-191 |

#### `TgCamAE` (17)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setiNatVen(TiNatVen)` | Entrada | Lo fija la fábrica: `Vendedor.noContribuyente` (1) o `extranjero` (2) | AFE · JBS-E-10 |
| `setiTipIDVen(TiTipDoc)` | Entrada | `tipoDocumento` de la fábrica de `Vendedor` | AFE · JBS-E-12 |
| `setdNumIDVen(String)` | Entrada | `numero` de la fábrica de `Vendedor` | AFE · JBS-E-14 |
| `setdNomVen(String)` | Entrada | `nombre` de la fábrica de `Vendedor` | AFE · JBS-E-15 |
| `setdDirVen(String)` | Entrada | `Vendedor.Builder.direccion(String)` | AFE · JBS-E-16 |
| `setdNumCasVen(int)` | Entrada | `Vendedor.Builder.numeroCasa(Integer)`; sin número, la librería escribe 0 | No · JBS-E-17 |
| `setcDepVen(TDepartamento)` | Entrada | `Vendedor.Builder.ubicacion(Ubicacion)` | AFE · JBS-E-18 |
| `setcDisVen(short)` | Entrada | `Vendedor.Builder.ubicacion(Ubicacion)` | No |
| `setdDesDisVen(String)` | Entrada | `Vendedor.Builder.ubicacion(Ubicacion)` | Con distrito · E313b |
| `setcCiuVen(int)` | Entrada | `Vendedor.Builder.ubicacion(Ubicacion)` | AFE · JBS-E-20 |
| `setdDesCiuVen(String)` | Entrada | `Vendedor.Builder.ubicacion(Ubicacion)` | AFE · E315 |
| `setdDirProv(String)` | Entrada | `Vendedor.Builder.lugarTransaccion(direccion, ubicacion)` | AFE · JBS-E-21 |
| `setcDepProv(TDepartamento)` | Entrada | `Vendedor.Builder.lugarTransaccion(direccion, ubicacion)` | AFE · JBS-E-22 |
| `setcDisProv(short)` | Entrada | `Vendedor.Builder.lugarTransaccion(direccion, ubicacion)` | No |
| `setcCiuProv(int)` | Entrada | `Vendedor.Builder.lugarTransaccion(direccion, ubicacion)` | AFE · JBS-E-24 |
| `setdDesCiuProv(String)` | Entrada | `Vendedor.Builder.lugarTransaccion(direccion, ubicacion)` | AFE · E322 |
| `setdDesDisProv(String)` | Entrada | `Vendedor.Builder.lugarTransaccion(direccion, ubicacion)` | Con distrito · E320 |

#### `DocumentoElectronico` (14)

| Setter | Destino | Cómo se carga | Obligatorio · regla |
|---|---|---|---|
| `setupDE(GenerationCtx, …)` | Excluido | No es un setter: arma el XML (no forma parte del contrato de firmas públicas) | — |
| `setupDE(GenerationCtx, …)` | Excluido | No es un setter: arma el XML (no forma parte del contrato de firmas públicas) | — |
| `setId(String)` | Calculado | CDC: lo calcula el pipeline | — |
| `setdFecFirma(LocalDateTime)` | Entrada | `Comprobante.Builder.fechaFirma(...)`; por omisión, la pone `sign` | Sí · JBS-A-03 (la cubre `sign`) |
| `setdSisFact(short)` | Entrada | `Comprobante.Builder.sistemaFacturacion(Integer)`; por omisión, 1 | Sí · JBS-A-04 (la cubre el valor por omisión) |
| `setgOpeDE(TgOpeDE)` | Estructura | Lo crea siempre el conversor | Sí · JBS-B-01 |
| `setgTimb(TgTimb)` | Estructura | Lo crea siempre el conversor | Sí · JBS-C-01 |
| `setgDatGralOpe(TdDatGralOpe)` | Estructura | Lo crea siempre el conversor | Sí · JBS-D-01 |
| `setgDtipDE(TgDtipDE)` | Estructura | Lo crea siempre el conversor | Sí · JBS-E-01 |
| `setgTotSub(TgTotSub)` | Estructura | `new TgTotSub()`; en la remisión, solo si se cargó la comisión o el redondeo | Salvo NR · F001, F001a |
| `setRedondeo(Boolean)` | Entrada | El mismo dato que `TgTotSub.setRedondeo`: `Comprobante.Builder.redondeoSedeco(boolean)`; el conversor usa el setter de `TgTotSub` | No |
| `setgCamGen(TgCamGen)` | Excluido | Campos generales y de la carga: fuera de alcance; por `Tg*` (así se completa DE-34) | — |
| `setgCamDEAsocList(List<TgCamDEAsoc>)` | Entrada | `Comprobante.Builder.documentoAsociado(DocumentoAsociado)` | AFE, NC, ND · H001 |
| `setEnlaceQR(String)` | Calculado | QR: lo calcula el pipeline | — |

## Gestor de eventos de la entrada

Es un agregado opcional a lo básico: lo de las secciones anteriores no cambia, y sin gestor `build()` hace
exactamente lo mismo. Como el resto del paquete, es provisional (`@Provisional`) desde la 2.2.0.

### Qué es

Un objeto **opcional y externo** que el integrador asigna al *builder* de `Comprobante`. La librería lo llama
**una vez**, dentro de `build()`, con un solo evento: **`beforeBuild`**. El gestor lee la entrada completa, ya
normalizada, y puede **asignar, modificar o vaciar** un conjunto acotado de datos opcionales. Es el
equivalente, como clase aparte, de los `onSetter` de los modelos de JavaBeanStack.

No valida ni repite reglas de `DEValidator`: decide con su propia lógica, en Java. La validación corre
después, sobre lo que quedó. Sin gestor, nada cambia.

El techo y la política acotan lo que **la API deja escribir**: protegen de errores, no de código hostil. El
gestor corre en el mismo proceso y con los mismos permisos que la aplicación; un gestor que use reflexión
puede saltearlos, y la librería no lo puede impedir.

### Interfaz

```java
@Provisional
public interface IGestorComprobante {
    void beforeBuild(VistaComprobante vista);

    static IGestorComprobante flexible() { … }  // el gestor de ejemplo; siempre la misma instancia
}

@Provisional
public final class VistaComprobante {            // la crea la librería; no tiene constructor público
    Comprobante getComprobante();                    // el comprobante completo, tal como se cargó (solo lectura)
    Object      get(String ruta);                // el valor actual de un campo del techo, con lo ya escrito
    boolean     isPermitido(String ruta);        // si un set(ruta, valor) se aplicaría ahora
    void        set(String ruta, String valor);
    void        clear(String ruta);
}

@Provisional
public final class PoliticaComprobante {         // inmutable
    static PoliticaComprobante todoElTecho();    // la que rige si no se asigna ninguna
    static Builder create();                     // empieza vacía: no permite nada
    static List<String> getTecho();              // las rutas del techo, en su orden
    Set<String> getCampos();                     // las rutas nombradas con campo(...)
    Set<String> getCamposSoloVaciado();          // las rutas nombradas con campoSoloVaciado(...)
    final class Builder {
        Builder campo(String ruta);              // permite todo lo que el techo deja hacer con esa ruta
        Builder campoSoloVaciado(String ruta);   // permite solo vaciar
        PoliticaComprobante build();
    }
}

@Provisional
public final class Ajuste {
    String          getRuta();
    ResultadoAjuste getResultado();
    Object          getValorAnterior();
    Object          getValorNuevo();
    String          getMotivo();                 // por qué se ignoró o falló; null en los demás
}

@Provisional
public enum ResultadoAjuste { ASIGNADO, MODIFICADO, VACIADO, IGNORADO_NO_PERMITIDO, GESTOR_FALLIDO }
```

En lo que ya existe se agregan cuatro métodos:

| Método | Qué hace |
|---|---|
| `Comprobante.Builder.gestor(IGestorComprobante gestor)` | Asigna el gestor. `null` es «sin gestor» |
| `Comprobante.Builder.politica(PoliticaComprobante politica)` | Asigna la política. `null` o sin llamar: `PoliticaComprobante.todoElTecho()`. Sin gestor no tiene efecto |
| `List<Ajuste> Comprobante.getAjustes()` | Lo que hizo el gestor; lista inmodificable, vacía sin gestor o si no tocó nada |
| `List<Ajuste> ComprobanteValidado.getAjustes()` | Los mismos, junto al resultado de la validación |

No hay gestor ni política globales: serían estado estático mutable. `Comprobante.notaCredito(factura, cdc)` y
`notaDebito(factura, cdc)` **no copian** el gestor ni la política (copian solo los datos de la tabla de «Nota
desde la factura»); el receptor que copian es el de la factura ya construida, es decir, como lo dejó su gestor.

**Nombres.** Los tipos y los datos, en español. Las acciones, en inglés: `beforeBuild`, `set` y `clear`
se suman a la lista cerrada de verbos de «Idioma». `get(ruta)` e `isPermitido(ruta)` usan los prefijos que ya
están en la lista.

**Contratos de valor.** `getTecho()`, `getCampos()` y `getCamposSoloVaciado()` devuelven colecciones
inmodificables, en el orden del techo. `PoliticaComprobante` y `Ajuste` tienen `equals` y `hashCode` por valor
(`Ajuste`, por sus cinco datos). El `toString` de `PoliticaComprobante` lista sus rutas; el de `Ajuste`, solo la
ruta y el resultado. `PoliticaComprobante.todoElTecho()` devuelve una instancia nueva en cada llamada, igual por
`equals` a las demás.

### Qué ruta existe

Las rutas son las de la entrada. Una ruta **existe** si es una de estas, y la regla sale de `Rutas`, sin otra
tabla:

- una ruta de salida de la tabla de `pathOf` (`receptor.telefono`, `items[0].cantidad`);
- una ruta del techo;
- un prefijo de objeto de cualquiera de las anteriores (`receptor`, `receptor.ubicacion`,
  `transporte.entregas[0]`).

`receptor.ubicacion` es la **única ruta de objeto del techo**: `pathOf` nombra sus partes
(`receptor.ubicacion.ciudad`), no el objeto. Se vacía entera.

Índices de lista:

| Dónde | Forma | Si no |
|---|---|---|
| En la política y en `getTecho()` | Solo `[]`: `transporte.entregas[].telefono` | Con un índice, `IllegalArgumentException` |
| En la vista (`get`, `set`, `clear`, `isPermitido`) | Índice decimal desde 0, sin ceros a la izquierda: `transporte.entregas[0].telefono` | `[]` o `[01]`: «La ruta no existe»; un índice fuera de rango **en una ruta del techo**: «El objeto no está cargado» |

Esta tabla manda sobre la lista de arriba: `transporte.entregas[].telefono` es una ruta del techo, pero **en
la vista, con `[]`, no existe** (M1). Un índice fuera de rango en una ruta que no es del techo
(`items[99].cantidad`) da M2, «fuera del techo», por el orden de los motivos: M3 solo se llega a evaluar en
las rutas del techo.

### Cómo se lee

- `vista.getComprobante()` devuelve la entrada **ya construida con lo que cargó el integrador**: normalizada (N1 a
  N6), con los valores por omisión y con sus valores no admitidos. El gestor lee por los getters de
  siempre y recibe **objetos completos**: `vista.getComprobante().getReceptor().getUbicacion()`,
  `getTipoDocumento()`, `getItems()`, `getValoresNoAdmitidos()`. Es de solo lectura y no cambia con lo que el
  gestor escribe.
- `vista.get(ruta)` devuelve el valor de un campo del techo **tal como va quedando**, con lo que el gestor ya
  escribió en este evento. Una ruta que no es del techo, o nula, devuelve `null`.
- `vista.isPermitido(ruta)` es verdadero si **un `set(ruta, valor)` con un texto no vacío se aplicaría
  ahora**: la ruta es del techo y admite asignar, la política la tiene como `campo`, el objeto está cargado y
  el campo no tiene un valor no admitido. Para vaciar no hay consulta: se llama a `clear` y, si no se puede,
  queda anotado.

### Cómo se escribe

- `set(ruta, valor)` deja el valor en el campo; `clear(ruta)` lo deja sin cargar.
- Lo que escribe el gestor **primero se normaliza** como una carga (`trim()`), y **después** se controla el
  permiso.
- **«Vaciar» se define por su efecto, después de normalizar**: `clear(ruta)`, `set(ruta, null)` y `set(ruta,
  "   ")` son lo mismo, y los tres pasan por los controles de vaciado (la política de solo vaciado los
  permite; la excepción de la remisión los rechaza).
- **Nunca lanza.** Una escritura que no se puede hacer se **ignora y se anota** como
  `IGNORADO_NO_PERMITIDO`, con su motivo. Los motivos son una lista cerrada; se evalúan en este orden y vale
  el primero que se cumple. `getMotivo()` devuelve **el texto literal** de la tabla: no lleva la ruta ni
  ningún valor.

| N.º | Texto de `getMotivo()` | Cuándo |
|---|---|---|
| M1 | «La ruta no existe.» | No es una ruta de la entrada, o es nula |
| M2 | «La ruta está fuera del techo: la librería no deja modificar este dato.» | Existe, pero no es del techo (un importe, el RUC, una fecha…) |
| M3 | «El objeto no está cargado.» | `receptor.telefono` sin receptor, `transporte.salida.telefono` sin transporte, un índice fuera de rango |
| M4 | «El campo tiene un valor no admitido: no se puede vaciar ni reemplazar.» | El campo, o una de sus partes, tiene un valor no admitido; ver «Valores no admitidos» |
| M5 | «Este campo solo se puede vaciar.» | Un `set` con valor en una ruta que el techo deja solo vaciar |
| M6 | «La política no permite modificar este campo.» | Es del techo y la política del documento no la incluye |
| M7 | «La política solo permite vaciar este campo.» | Un `set` con valor en un `campoSoloVaciado` |
| M8 | «No se puede vaciar en este documento (remisión u operación con el exterior).» | La excepción de la tabla del techo |

- La vista se **cierra** cuando `beforeBuild` termina, por la vía que sea. Las escrituras posteriores se
  ignoran, sin anotar.

### El techo

Lista **fija en la librería**; ninguna política la amplía. Son datos opcionales que **no entran en el CDC ni
en ningún cálculo**. Las rutas con «Todo» son además datos que SIFEN no coteja contra sus tablas ni contra el
RUC; las de «Solo vaciar» sí tienen ese control del lado de SIFEN, y por eso un gestor puede quitarlas pero no
inventarlas.

| N.º | Ruta | Tipo | Campo MT | Qué se puede | Nota |
|---|---|---|---|---|---|
| 1 | `infoEmisor` | `String` | `dInfoEmi` | Todo | |
| 2 | `emisor.nombreFantasia` | `String` | `dNomFanEmi` | Solo vaciar | MT, D106: «debe corresponder a lo declarado en el RUC» |
| 3 | `emisor.complementoDireccion1` | `String` | `dCompDir1` | Todo | |
| 4 | `emisor.complementoDireccion2` | `String` | `dCompDir2` | Todo | |
| 5 | `emisor.sucursal` | `String` | `dDenSuc` | Todo | Denominación interna del emisor |
| 6 | `receptor.nombreFantasia` | `String` | `dNomFanRec` | Todo | |
| 7 | `receptor.direccion` | `String` | `dDirRec` | Todo | No se puede vaciar en la remisión ni en B2F: es obligatoria (D213) |
| 8 | `receptor.numeroCasa` | `Integer` | `dNumCasRec` | Solo vaciar | MT, D218: en el contribuyente «debe corresponder a lo declarado en el RUC». No se vacía en la remisión ni en B2F, para no dejar la dirección a medias. Vaciado, el XML lleva 0 («sin número») |
| 9 | `receptor.ubicacion` | `Ubicacion`, el objeto completo | `cDepRec`, `cDisRec`, `dDesDisRec`, `cCiuRec`, `dDesCiuRec` | Solo vaciar | SIFEN coteja la relación entre departamento, distrito y ciudad (1328) y las descripciones (1326, 1329). No se vacía en la remisión ni en B2F, para no dejar la dirección a medias |
| 10 | `receptor.telefono` | `String` | `dTelRec` | Todo | |
| 11 | `receptor.celular` | `String` | `dCelRec` | Todo | |
| 12 | `receptor.email` | `String` | `dEmailRec` | Todo | |
| 13 | `receptor.codigoCliente` | `String` | `dCodCliente` | Todo | |
| 14 | `transporte.salida.telefono` | `String` | `dTelSal` | Todo | |
| 15 | `transporte.entregas[].telefono` | `String` | `dTelEnt` | Todo | |

Como las tres rutas que no son texto son de solo vaciar, la vista tiene un solo `set`, el de `String`.

**Fuera del techo, siempre**: el tipo de documento, el timbrado, la numeración, las fechas, la moneda y los
cambios, los importes y las cantidades, todo lo de los ítems, los pagos y el crédito, los RUC, los DV y los
documentos de identidad, los nombres y razones sociales, el tipo de operación, el país, los códigos del MT,
los documentos asociados, el vendedor, el transportista, los vehículos y la información de interés del Fisco.
Tampoco entran los datos obligatorios del emisor (dirección, número de casa, teléfono, correo).

**Invariante del techo**: ningún campo del techo tiene valor por omisión de la entrada ni alimenta uno.
Por eso el orden entre el gestor y los valores por omisión no cambia el resultado, y lo que el gestor vacía
queda vacío en los getters. Un campo que rompa este invariante no puede entrar al techo.

### La política

`PoliticaComprobante` elige, **dentro del techo**, qué puede escribir el gestor en un documento.

- Sin política, o con `todoElTecho()`: las 15 rutas, cada una con lo que el techo deja hacer.
- `PoliticaComprobante.create()` empieza vacía. `campo(ruta)` permite todo lo que el techo deja hacer con esa ruta
  (en una de «Solo vaciar», vaciar); `campoSoloVaciado(ruta)` permite vaciar y nada más. Si una ruta se nombra
  de las dos formas, gana la última.
- `getCampos()` y `getCamposSoloVaciado()` devuelven las rutas **tal como se declararon**: después de
  `campo("receptor.numeroCasa")`, esa ruta está en `getCampos()`, aunque el techo solo deje vaciarla. En
  `todoElTecho()`, las 15 están en `getCampos()` y `getCamposSoloVaciado()` está vacío. Lo que de verdad se
  puede hacer sale de cruzar la política con el techo.
- Una política vale para cualquier tipo de documento; las excepciones por documento son del techo. Es
  inmutable, se arma una vez y se comparte entre hilos.
- **Una ruta nula, vacía, que no existe, con índice o fuera del techo, al armar la política, es un error de
  uso**: lanza `IllegalArgumentException` con el mensaje «PoliticaComprobante.{método}: la ruta "{ruta}" no
  es un campo que un gestor pueda modificar. Los campos permitidos son los de PoliticaComprobante.getTecho():
  {lista}.», donde `{método}` es `campo` o `campoSoloVaciado`, el que se llamó. Es la única excepción de todo
  el gestor de eventos: es configuración que escribe el programador, no un dato del documento, y conviene que
  falle al arrancar y no en silencio en cada factura.
- La política se arma por código; hoy no hay un lector desde XML.

```java
PoliticaComprobante soloLimpieza = PoliticaComprobante.create()
        .campoSoloVaciado("receptor.telefono")
        .campoSoloVaciado("receptor.celular")
        .campoSoloVaciado("receptor.direccion")
        .campo("receptor.numeroCasa")
        .campo("receptor.ubicacion")
        .build();
```

### Orden dentro de `build()`

1. **Entrada del paso 1**: normalizaciones (N1 a N6) y valores por omisión, igual que sin gestor. Es
   un `Comprobante` completo; el que el gestor lee con `vista.getComprobante()`.
2. **`beforeBuild`**, si hay gestor. La vista junta lo que el gestor escribe; todavía no cambia nada.
3. **Cierre**: al volver de `beforeBuild`, la vista se cierra y la librería **copia lo escrito** a una
   estructura propia, en una sola operación (las escrituras de la vista están sincronizadas con ese cierre).
   Una escritura tardía, de un hilo que el gestor haya dejado, no entra ni rompe nada.
4. **Aplicación**: por cada ruta escrita, la librería compara el valor de antes con el que quedó. Si cambió,
   arma instancias nuevas de los objetos tocados (`Receptor`, `Emisor`, `Transporte` y `Local`), con métodos
   de paquete `con…`. Los objetos que cargó el integrador no cambian. Un objeto rearmado **conserva todo lo
   demás tal cual**: sus otros valores no admitidos y sus valores por omisión ya resueltos (el DV, el país);
   nada se vuelve a calcular.
5. **Entrada final**: se arma desde la del paso 1 con un constructor de copia. Copia sin recalcular el
   **código de seguridad**, los ítems, los pagos y el crédito ya resueltos; lleva los objetos rearmados y los
   ajustes; y **vuelve a reunir** `getValoresNoAdmitidos()`. El gestor no cambia el CDC.

Si el gestor no escribe nada que cambie un valor, la entrada final tiene los mismos datos que la del paso 1.

### Los ajustes

La librería los arma sola, comparando **antes y después**; el gestor no los declara.

| Resultado | Cuándo | `getValorAnterior()` | `getValorNuevo()` | `getMotivo()` |
|---|---|---|---|---|
| `ASIGNADO` | El campo estaba sin cargar y quedó con valor | `null` | El valor | `null` |
| `MODIFICADO` | Tenía un valor y quedó con otro | El de antes | El nuevo | `null` |
| `VACIADO` | Tenía un valor y quedó sin cargar | El de antes | `null` | `null` |
| `IGNORADO_NO_PERMITIDO` | El gestor quiso escribir y no se pudo | El del campo en el momento del primer intento, con lo ya escrito (el de `vista.get`) | El que se quiso poner; `null` si era un vaciado | El texto de M1 a M8 |
| `GESTOR_FALLIDO` | El gestor lanzó una excepción | `null` | `null` | «El gestor lanzó una excepción: {clase}.», con el nombre completo de la clase de la excepción y sin su mensaje |

- **Un ajuste por ruta para lo aplicado**, con el efecto neto: varias escrituras sobre la misma ruta dan un
  solo ajuste, y si al final el valor es el de antes, ninguno.
- **Un ajuste por ruta y motivo para lo ignorado**: el mismo intento repetido se anota una vez, con el valor
  anterior del primer intento y el último valor que se quiso poner.
- **Orden**: las rutas, por su primera escritura; dentro de una ruta, primero el ajuste aplicado, si lo hay, y
  después sus ignorados, en el orden en que ocurrieron.
- **Con `GESTOR_FALLIDO` queda ese único ajuste**: se descartan los cambios y también los ignorados anotados
  hasta ese momento. `getRuta()` es `null`.
- El `toString` no muestra valores ni motivo: solo la ruta y el resultado, porque los campos del techo son
  datos de personas.
- **Los ajustes, el gestor y la política no entran en `equals` ni en `hashCode`** de `Comprobante`: dos entradas
  con los mismos datos son iguales, haya pasado o no un gestor. Tampoco aparecen en su `toString`.

### Valores no admitidos

Un campo del techo con un valor no admitido, suyo o de una parte (por ejemplo `receptor.ubicacion` cuando
`receptor.ubicacion.departamento` trae un código desconocido), **no se puede vaciar ni reemplazar**: la
escritura se ignora y se anota (M4). El valor original sigue en `getValoresNoAdmitidos()` y `validate` lo
informa. El gestor no sirve para esconder un dato mal cargado.

### Excepciones

| Dónde | Cuándo | Qué pasa |
|---|---|---|
| `VistaComprobante.set` y `clear` | Cualquier escritura que no se puede hacer | No lanza: se ignora y se anota |
| `VistaComprobante.get`, `isPermitido` | Ruta nula o que no existe | No lanza: `null` y `false` |
| `PoliticaComprobante.Builder.campo` y `campoSoloVaciado` | Ruta que no sirve | `IllegalArgumentException`, con el mensaje de «La política» |
| `IGestorComprobante.beforeBuild` | **El gestor lanza** | `build()` no lanza. Ver abajo |
| `Comprobante.Builder.gestor(null)`, `politica(null)` | — | No lanza: sin gestor, o todo el techo |

**Si el gestor lanza.** La librería atrapa **`Exception`** (toda excepción, también una comprobada que el
gestor haya lanzado sin declarar); un `Error` de la JVM no se atrapa. Entonces:

1. se **descarta todo** lo que el gestor había escrito: no se aplica nada a medias y la entrada final tiene
   los datos de la del paso 1;
2. queda un único ajuste `GESTOR_FALLIDO`;
3. se escribe una línea en el log, con nivel **`WARN`**, solo con **la clase del gestor y la clase de la
   excepción**. El mensaje y la traza de la excepción van con nivel `DEBUG`: pueden traer el teléfono o la
   dirección que el gestor estaba procesando.

Si la excepción es un `InterruptedException`, se atrapa igual, pero el hilo conserva la marca de interrupción
(`Thread.currentThread().interrupt()`).

Un gestor no debe llamar a `build()` de un *builder* que lo tenga asignado: es una recursión sin fin y termina
en un `StackOverflowError`, que no se atrapa. El javadoc lo advierte.

### Contrato del gestor

- **Sin estado**: no guarda nada entre llamadas; todo lo que necesita lo lee de la vista.
- **Seguro entre hilos**: una misma instancia se comparte entre todos los documentos y todos los hilos.
- **Determinista**: la misma entrada da los mismos ajustes. No usa la hora, el azar ni datos de afuera.
- **Sin efectos laterales**: no escribe en bases ni en archivos, no llama a servicios, no lanza hilos, no
  guarda la vista ni arma otras entradas con él mismo como gestor.
- **Rápido**: corre dentro de cada `build()`.

La librería no puede imponerlo; lo dice el javadoc y lo comprueba un test de contrato sobre `flexible()` y
sobre los gestores de ejemplo de los tests.

### El gestor de ejemplo: `IGestorComprobante.flexible()`

Devuelve siempre la misma instancia de una clase de paquete, `GestorFlexible`. Hace dos cosas, las dos sobre
el receptor:

| N.º | Qué mira | Qué hace | Cuándo no actúa |
|---|---|---|---|
| F1 | `receptor.telefono` y `receptor.celular` con algún carácter que no es un dígito ASCII (`0` a `9`), un espacio (U+0020), `+`, `-`, `(` o `)` | `clear` del campo | — |
| F2 | El receptor tiene dirección y no tiene ciudad (sin ubicación, o con la ubicación sin ciudad) | `clear` de `receptor.direccion`, `receptor.numeroCasa` y `receptor.ubicacion` | **Todo o nada**: actúa solo si las tres rutas se pueden vaciar. No actúa en la remisión ni en B2F (la dirección es obligatoria), si la ubicación tiene un valor no admitido, ni si la política no deja vaciar alguna de las tres: vaciar solo una parte dejaría la dirección a medias |

Ninguna de las dos copia una regla del catálogo: JBS-D-56 y JBS-D-57 miran el largo del teléfono, no sus
caracteres, y JBS-D-49 es un aviso sobre el departamento.

**Lo que F2 descarta.** Desde la NT 003 el MT ya no obliga a informar la ciudad junto con la dirección (se
dieron de baja D219 · 1324 y D223 · 1327). F2 es más estricta que SIFEN: un receptor con dirección,
departamento y distrito, pero sin ciudad, **pierde la dirección entera**, aunque SIFEN la habría aceptado. Es
una elección de limpieza, no una exigencia; quedan los ajustes para verlo: uno `VACIADO` por cada una de las
tres rutas que tenía valor (un número de casa o una ubicación que no estaban cargados no dejan ajuste, porque
vaciarlos no cambia nada).

`GestorFlexible` es de paquete y consulta el permiso de vaciado por dentro; la API pública no tiene esa
consulta. Cuando F2 no actúa por la política, no deja ningún ajuste.

Un integrador que quiere otra cosa escribe su propio gestor; puede llamar a
`IGestorComprobante.flexible().beforeBuild(vista)` desde el suyo y seguir.

```java
Comprobante factura = Comprobante.factura()
        // … la carga de siempre …
        .gestor(IGestorComprobante.flexible())
        .build();
for (Ajuste a : factura.getAjustes()) {
    registro.info(a.getRuta() + ": " + a.getResultado());
}
```

### Cómo está implementado

- Tipos en `api.extended`: `IGestorComprobante`, `VistaComprobante`, `PoliticaComprobante` (con su `Builder`),
  `Ajuste` y `ResultadoAjuste`; todos `@Provisional`. `GestorFlexible` es una clase de paquete.
- `Comprobante`: dos campos en el `Builder`. `build()` arma la entrada del paso 1 con el constructor de siempre,
  que no conoce al gestor; si hay gestor, sigue con los pasos 2 a 5 y devuelve la final, armada con un
  constructor de copia privado. Los campos siguen siendo `final`.
- El techo es una tabla de paquete en el código (`Techo`: ruta, qué se puede, excepción): la única fuente para
  `getTecho()`, la vista y la política. El test del techo trae la lista de las 15 rutas **escrita en el
  test**, igual a la de este documento.
- El conjunto de rutas que existen sale de `Rutas`, con un método de paquete; no hay otra tabla.
- El conversor y `ComprobanteCashPayment` no saben del gestor: leen los getters de la entrada final.
- Sin dependencias nuevas; el log, con log4j, como el resto del módulo.

## Contrato de firmas

Todo tipo público de primer nivel de `api.extended` lleva `@Provisional`, y con él sus *builders* anidados: sus
firmas están en la foto provisional, `src/test/resources/contract/api_v1_provisional.txt`, y ninguna en la
estable, `api_v1.txt`. `ApiSignaturesTest` compara las firmas públicas con esas fotos en cada build:

- `api.extended` está entre los paquetes que se fotografían enteros (cabecera y todos los miembros públicos y
  protegidos; las clases anidadas públicas, como los *builders*, se suman solas);
- `todoApiExtendedEsProvisional` falla si un tipo público del paquete no tiene `@Provisional`;
- los dos métodos de `ISifenClient` (`toDocument` y `validate`) llevan `@Provisional` en el método y son
  `default`, como exige `losMetodosNuevosDeLasInterfacesSonDefault`;
- `ningunaFirmaDelContratoNombraInternal` vale también acá: ninguna firma de `api.extended` nombra
  `internal.*` (el conversor y los pasos de `internal.facade` se llaman desde el cuerpo de los métodos, no
  desde la firma).

Las clases de paquete (`GestorFlexible`, `Techo`, `Rutas`, `Carga`, `Valores`) no están en la foto.

## Comportamientos a tener en cuenta

Comportamientos de la implementación que se ven desde la API y que conviene conocer:

- **Cota de los importes y las cantidades**: un importe o una cantidad con más de 18 dígitos enteros o más de
  18 decimales significativos es un valor no admitido, también por la firma `BigDecimal` (ver «Importes y
  cantidades»).
- **Fechas fuera del formato del MT**: una fecha con el año fuera de 1 a 9999 es un valor no admitido, en
  cualquiera de los tipos de fecha; en las cuotas generadas, un vencimiento así hace que no se genere ninguna.
- **Datos de otro tipo de documento**: se cargan igual y crean su grupo; la validación lo informa como aviso
  (E010a, E300a, E400a) o como error (E500a). Hay que mirar `getAvisos()`, no solo `isValida()`.
- **Importes sin exponente**: el armado escribe los importes con `toPlainString()`, así que un `BigDecimal` con
  escala negativa ya no sale con exponente; aun así conviene cargarlos sin `stripTrailingZeros()`.
- **`PoliticaComprobante.todoElTecho()`** devuelve una instancia nueva en cada llamada, igual por `equals` a las demás.
- **Mensaje de una política mal armada**: es el texto literal de «La política», con el método que se llamó, la
  ruta recibida y la lista de las 15 rutas del techo.
- **`isPermitido` después del cierre**: una vez que `beforeBuild` terminó, `vista.isPermitido(ruta)` devuelve
  `false` para cualquier ruta, y las escrituras se ignoran sin anotar.
- **Valor nuevo de un ajuste ignorado**: va ya normalizado (`trim()`; un texto vacío queda `null`, es decir,
  un vaciado).
- **Vaciar un campo que ya está vacío** pasa igual por los controles: no deja ajuste si se puede, pero si no se
  puede (por ejemplo, M8 en una remisión) deja un `IGNORADO_NO_PERMITIDO`.
- **`IGestorComprobante.flexible()`** lee los valores con `vista.get`, así que ve lo que otro gestor escribió antes
  de llamarlo.
- **Los ajustes no entran en `equals`** de `ComprobanteValidado`, igual que en `Comprobante`.
- **Un `Ajuste` puede tener la ruta `null`** también fuera de `GESTOR_FALLIDO`: si el gestor escribió en una ruta
  nula, queda un `IGNORADO_NO_PERMITIDO` con motivo M1 y `getRuta()` nulo.

## Referencias

- [`README.md`](../README.md) del módulo: estado de la API, uso general del cliente, validación previa y la
  tabla de «Cambios de comportamiento» de cada versión.
- [Guía de uso](guia_de_uso.md): ejemplos de armado con la entrada neutra.
- [Ejemplos ejecutables](../src/test/java/org/javabeanstack/sifen/ejemplos/) (corren contra el simulador en
  cada build).
- Javadoc del paquete `org.javabeanstack.sifen.api.extended` y de `ISifenClient.toDocument` y `validate`.
