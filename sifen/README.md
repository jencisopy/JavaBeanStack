# JavaBeanStack-Sifen (`jbs-sifen`)

Cliente de **SIFEN** (Sistema Integrado de Facturación Electrónica Nacional, DNIT, Paraguay):
armado, firma y envío de documentos electrónicos (DE) y eventos, consultas de RUC, DE y lote, y
validación de firma. El módulo **deriva de [RSHK jsifenlib](https://github.com/roshkadev/rshk-jsifenlib)**
(Roshka S.A. + Taxare S.A., licencia MIT): el aviso original está en
[`LICENSE-rshk-jsifenlib.md`](LICENSE-rshk-jsifenlib.md) y en el [`NOTICE`](../NOTICE) del
repositorio; el módulo se publica bajo la LGPL v3, como el resto de JavaBeanStack.

Documentación de uso, en [`docs/`](docs/):

- [`guia_de_uso.md`](docs/guia_de_uso.md): guía para integrar la librería en una aplicación (configuración,
  emisión en dos pasos, eventos, consultas, errores, simulador y entrada neutra con ejemplos verificados).
- [`entrada_neutra.md`](docs/entrada_neutra.md): referencia de la entrada neutra (`api.extended`, provisional) y
  de su gestor de eventos: interfaz, valores por omisión, normalizaciones, valores no admitidos y rutas.

## Estado

- **Versión:** `2.2.0` (Jakarta EE 11, Java 25). Paquetes `org.javabeanstack.sifen.*`; nombre de
  módulo (`Automatic-Module-Name`) `org.javabeanstack.sifen`.
- **API pública v1 estable**: la fachada `ISifenClient` y los tipos que usa (`org.javabeanstack.sifen.api`,
  `SifenConfig`, `SifenException`, `ValidationResult`). La foto de las firmas públicas está en
  [`src/test/resources/contract/api_v1.txt`](src/test/resources/contract/api_v1.txt) y un test la
  compara en cada build.
- **Compatibilidad**: dentro de `2.x` la API solo **agrega**; no se quita ni se cambia una firma. Lo
  marcado `@Provisional` (hoy `sendEvents`, `validateEvents`, el detalle de `ConnectionDiagnosis`, el
  registro de envíos `ISendRegistry`, la conciliación `SifenReconciler` y la entrada neutra
  `org.javabeanstack.sifen.api.extended` con `toDocument` y `validate`; ver
  [`api_v1_provisional.txt`](src/test/resources/contract/api_v1_provisional.txt)) sigue provisional en
  la `2.2.0` y **puede cambiar** dentro de `2.x`, con aviso en las notas de la versión: conviene usarlo
  aislado detrás de una clase propia. Se promueve a estable en una versión posterior.
- **Deprecado, se mantiene en `2.x`**: la fachada estática `Sifen`, los `Respuesta*` y
  `ValidezFirmaDigital`, heredados de `rshk-jsifenlib`. No se quitan ni cambian de firma dentro de `2.x`,
  no reciben operaciones nuevas y no están en la foto de firmas; se retiran en la `3.0`. No llevan la
  anotación `@Deprecated`: el reemplazo es `ISifenClient`. Los 11 tipos que aparecen en sus firmas
  mantienen sus firmas públicas en `2.x`: `TxProtDe` y `TxContenDE`, que además se retiran en la `3.0` con lo
  que los expone, y `TgResProc`, `TgResProcLote`, `TgResProcEVe`, `TxContRuc`, `TxContenEv`, `TrContEv`,
  `BaseResponse`, `SifenObjectBase` y `GenerationCtx`, de los que no se promete más (de `GenerationCtx`, en la
  `3.0` se retiran las sobrecargas de `Sifen` que lo reciben, no el tipo). El motor de validación (`DEValidator`, `EventValidator`, `ValidationContext`) no es API pública: se
  valida con `ISifenClient.validateDE` y `validateEvents`.

Qué ofrece:

- **Un cliente por empresa**: `SifenClient.create(config)` para un uso puntual, o un
  `SifenClientRegistry` de la aplicación que crea y guarda un `ISifenClient` por clave de empresa
  (`get(clave, proveedorDeConfiguracion)`, `invalidate(clave)`, `closeAll()`). El cliente es seguro
  entre hilos.
- **Emisión en dos pasos**: `sign(de)` valida, calcula el CDC, firma y arma el QR; la aplicación graba
  el XML firmado y recién después llama a `send(firmado)`. `readSigned(xml)` reconstruye el documento
  firmado desde lo grabado, sin volver a firmar.
- **Envío de resultado desconocido**: si un envío pudo haber llegado a SIFEN, la excepción lo dice
  (`isOutcomeUnknown()`) y se resuelve con `resolve(firmado)`, que consulta por CDC y envía **una** vez
  solo si SIFEN no lo tiene. Nunca se reenvía a ciegas.
- **Lote** (`sendBatch`, `queryBatch`), **eventos** (`cancel`, `invalidateNumbers`, `sendEvents`),
  **consultas** (`queryDE`, `queryRuc`) y **verificación de firma** de un XML recibido
  (`verifySignature`).
  La verificación comprueba la integridad del documento firmado y que el RUC del certificado coincide
  con el del emisor; **no** comprueba la confianza en el certificado (cadena, vigencia, revocación), así
  que un certificado autofirmado que declare el RUC del emisor da firma válida. Para decidir si un XML
  recibido de un tercero es auténtico no alcanza con ella: hay que confirmarlo consultándolo en SIFEN
  por su CDC (`queryDE`).
- **Conciliación** (provisional): `SifenReconciler` recorre una lista de documentos firmados con una
  pausa entre consultas y un tope por pasada, y dice por cada uno si SIFEN lo tiene igual (`MATCH`), no lo
  tiene aprobado (`NOT_FOUND`, «Sin aprobación en SIFEN (0420)»), lo tiene con otro digest
  (`DIGEST_MISMATCH`) o no se pudo determinar (`UNDETERMINED`: una falla de la consulta o un documento de
  otro ambiente nunca cuentan como ausentes). Solo consulta: no envía ni reenvía nada. La lista (p. ej.
  los emitidos en un rango de fechas) la arma la aplicación, y **deja afuera** los documentos de un lote
  todavía en proceso, los recién enviados y los rechazados: SIFEN también contesta 0420 por ellos, y
  resolverlos como ausentes arriesga un duplicado o el bloqueo del RUC. **Fijar siempre el tope**
  (`maxQueries`; por omisión `0`, sin tope): contra un SIFEN que no contesta, cada consulta espera el
  tiempo de lectura (60 s) y la pasada no corta sola tras varias fallas.
- **Entrada neutra** (provisional): el paquete `org.javabeanstack.sifen.api.extended` arma una factura, una
  autofactura, una nota de crédito o de débito o una nota de remisión con su transporte sin tocar el grafo `Tg*`,
  con tipos inmutables y *builders* (`Comprobante.factura()`, `Emisor.create()`, `Item.create(codigo, descripcion)`…).
  `toDocument(comprobante)` la convierte al `DocumentoElectronico` de siempre, que se firma y se envía como cualquier
  otro; `validate(comprobante)` convierte y valida en un paso y devuelve los errores con la ruta de la entrada
  (`items[0].cantidad`). `build()` no valida ni lanza por el contenido: pone los valores por omisión, que se leen en
  los getters, y un código que no existe, un número que no cabe, un importe que no es un número, un importe o una
  cantidad de más de 18 dígitos enteros o más de 18 decimales significativos (también por la firma `BigDecimal`) y una
  fecha con el año fuera de 1 a 9999 quedan como valores no admitidos, con la clave de su dato, que la validación
  informa. Es la única parte de la librería con los nombres de los datos en español; las acciones van en
  inglés (`build`, `create`, `toDocument`, `validate`, `get`/`is`, `pathOf`). Los ejemplos de
  `src/test/java/org/javabeanstack/sifen/ejemplos/` corren contra el simulador en cada build. Importes: cargarlos como
  texto plano o con `BigDecimal` sin escala negativa, nunca con `stripTrailingZeros()`; ver «Cambios de comportamiento».
- **Gestor de eventos de la entrada** (provisional): un objeto opcional que se asigna con
  `Comprobante.Builder.gestor(...)` y que `build()` llama una vez (`beforeBuild`), con la entrada ya normalizada. Lee
  todo y escribe solo los 15 campos opcionales del techo (`PoliticaComprobante.getTecho()`: contacto, dirección y
  ubicación del receptor, textos opcionales del emisor, teléfonos de los locales e información del emisor), acotados
  por una `PoliticaComprobante`. Tres de ellos solo se pueden vaciar, porque SIFEN los coteja contra el RUC o contra sus
  tablas: el nombre de fantasía del emisor y el número de casa y la ubicación del receptor. Lo que no puede escribir
  se ignora y queda anotado, sin lanzar. Cada cambio deja un `Ajuste` en `getAjustes()`, que conviene registrar.
  `IGestorComprobante.flexible()` vacía el teléfono o el celular del receptor con caracteres que no son de un teléfono y
  la dirección sin ciudad (salvo en la remisión y en B2F). Por omisión no hay gestor. Las acciones nuevas van en inglés: `beforeBuild`, `set` y `clear`.
- **Diagnóstico**: `validateConfig()`, `getCertificateInfo()` (titular, RUC, vigencia) y
  `checkConnection()` (proxy, DNS, TCP, TLS, cada servicio y una consulta real), sin enviar
  documentos.
- **Validación previa** del DE con mensajes en español (ver abajo).
- **Modelo de errores único**: toda falla sale como `SifenException`, con código estable
  (`JBS-<CAT>-<nn>` o el código de la regla), categoría, mensaje para el usuario, detalle técnico aparte
  e **id de correlación**, que también encabeza las líneas del log de esa operación. Un **rechazo de
  SIFEN no es una excepción**: vuelve en el resultado con estado `REJECTED` y sus mensajes.
- **Transporte sin reinicio**: cada cliente tiene su propio contexto TLS y su almacén de certificados;
  ante una falla de transporte o un cambio de certificado se rearman sin reiniciar la JVM. Tiempos de
  espera, proxy y reintentos se leen de la configuración en cada pedido.

## Uso rápido

```java
SifenConfig config = SifenConfig.load(Path.of("/ruta/sifen.properties"));
try (ISifenClient sifen = SifenClient.create(config)) {
    DocumentoElectronico de = ...;                 // armado por la aplicación
    SignedDocument firmado = sifen.sign(de);       // valida, calcula el CDC, firma y arma el QR
    guardar(firmado.getCdc(), firmado.getXml());   // la aplicación lo graba ANTES de enviar

    SendResult r = sifen.send(firmado);
    switch (r.getStatus()) {
        case APPROVED, APPROVED_WITH_OBSERVATION -> marcarAprobado(r.getCdc(), r.getAuthorizationProtocol());
        case REJECTED -> mostrarRechazo(r.getMessages());   // SifenMessage: getCode(), getText()
        default -> pendiente(r);
    }
} catch (SifenValidationException e) {
    mostrarErrores(e.getErrors());                 // todos juntos: ValidationError con getCode(), getPath(), getMessage()
} catch (SifenException e) {
    if (e.isOutcomeUnknown()) {
        marcarEnDuda();                            // pudo haber llegado a SIFEN: no reenviar
    }
    mostrar(e.getCode(), e.getUserMessage(), e.getCorrelationId());
}
```

Un documento que quedó en duda se resuelve más tarde desde el XML grabado, sin volver a firmar:
`SendResult r = sifen.resolve(sifen.readSigned(xmlGuardado));`

En una aplicación con varias empresas el cliente se toma de un `SifenClientRegistry` creado una vez
(en un bean `@ApplicationScoped` o `@Singleton`) y cerrado en su `@PreDestroy`:

```java
ISifenClient sifen = registry.get(claveEmpresa, () -> SifenConfig.load(propiedadesDeLaEmpresa));
registry.invalidate(claveEmpresa);   // al cambiar la configuración o el certificado de la empresa
```

## Validación previa

Está **activa por omisión** (`sifen.validacion_previa=true`). `sign`, `cancel`, `invalidateNumbers` y
`sendEvents` validan antes de firmar o enviar y, si algo falla, lanzan `SifenValidationException` con
**todos los errores juntos** (`getErrors()`), cada uno con su código, la ruta del campo y un mensaje en
español. `validateDE(de)` hace lo mismo sin firmar ni contactar a SIFEN y devuelve un
`ValidationResult` (`getErrors()`, `getWarnings()`, `isValid()`), útil para mostrar los problemas antes
de numerar el documento en firme. Con `sifen.validacion_previa=false` la librería no valida el contenido del
DE ni de los eventos y deja ese control a la aplicación; la configuración y el certificado se validan
igual.

## Configuración

`SifenConfig.load(...)` acepta un `Path`, un `File`, un `InputStream`, la ruta de un archivo o un
`Properties`. Claves principales:

| Clave | Por omisión | Descripción |
|---|---|---|
| `sifen.ambiente` | — (obligatoria) | `DEV` (pruebas) o `PROD` |
| `sifen.url_base` | la del ambiente | URL base de los servicios; tiene que ser `https` y coherente con el ambiente |
| `sifen.certificado_cliente.archivo` | — | Certificado PFX del emisor: ruta del archivo o su contenido en Base64 |
| `sifen.certificado_cliente.contrasena` | — | Contraseña del certificado |
| `sifen.certificado_cliente.tipo` | — | Tipo del certificado: `PFX` (el único admitido; hay que indicarlo) |
| `sifen.certificado_cliente.usar` | `true` | Usar el certificado en la conexión TLS; en `false` la autenticación la hace otro nivel (un proxy) |
| `sifen.csc.id` / `sifen.csc` | el CSC público de pruebas | Código de seguridad del contribuyente para el QR; en `PROD` el genérico no se admite |
| `sifen.validacion_previa` | `true` | Validación previa del DE y de los eventos |
| `sifen.validacion_reglas_desactivadas` | — | Códigos de regla a desactivar, separados por coma |
| `sifen.validacion_fecha_reglas` | hoy | Fecha de referencia de las reglas (`AAAA-MM-DD`): qué reglas rigen |
| `sifen.http.connect_timeout` | `15000` (15 s) | Tiempo de espera al conectar, en milisegundos |
| `sifen.http.read_timeout` | `60000` (60 s) | Tiempo de espera de la respuesta, en milisegundos (SIFEN tiene hasta un minuto para responder) |
| `sifen.proxy.host` / `sifen.proxy.port` | — | Proxy HTTP propio de la configuración (el puerto es obligatorio si hay servidor); sin él rige el proxy de la JVM |
| `sifen.proxy.user` / `sifen.proxy.pass` | — | Usuario y contraseña del proxy (la contraseña es obligatoria si hay usuario) |
| `sifen.reintentos.max` | `0` | Reintentos de una **consulta** ante una falla rápida de transporte (máximo 10); se recomiendan **3**. Una recepción (`send`) nunca se reintenta sola |
| `sifen.reintentos.backoff_ms` | `1000` | Espera antes del primer reintento, en milisegundos; se duplica en cada uno (máximo 60000) |
| `sifen.traza.activa` | apagada | Traza completa de pedido y respuesta. También como propiedad del sistema, en caliente; si la configuración la define, manda la configuración |
| `sifen.traza.carpeta` | — | Carpeta de la traza (un archivo por intercambio); sin ella la traza va al logger `org.javabeanstack.sifen.trace` |
| `sifen.traza.retencion_dias` | `7` | Días que se conservan los archivos de la traza; `0` = no se borran |

Un valor no admitido es un error de configuración: `validateConfig()` lo informa y
`SifenClient.create` no crea el cliente. Una clave `sifen.*` desconocida es solo un aviso. La traza escribe los
documentos completos, con datos de clientes: se enciende solo para diagnosticar.

## Despliegue en WildFly 41

- **SAAJ y log4j los da el servidor** (módulos `jakarta.xml.soap.api`, `com.sun.xml.messaging.saaj` y
  `org.apache.logging.log4j.api`). El WAR lleva **solo `jbs-sifen`**: no empaquetar `saaj-impl` ni
  `log4j-api` (declarar `log4j-api` como `provided` o excluirlo de la dependencia).
- **Proxy con autenticación `Basic` hacia `https`**: el JDK no envía la credencial en el `CONNECT` salvo
  que la JVM del servidor arranque con `-Djdk.http.auth.tunneling.disabledSchemes=` (vacío). Sin eso
  la conexión falla con `JBS-CONEX-11`.
- **Log**: en servidores con datos reales, el logger `org.javabeanstack.sifen` va en `INFO`. La traza
  (`org.javabeanstack.sifen.trace`) queda apagada salvo para diagnosticar.

## Simulador

El `-tests.jar` del módulo (clasificador `tests`) trae **solo** el paquete
`org.javabeanstack.sifen.simulator`: un servidor HTTPS local que contesta respuestas grabadas por
servicio y puede provocar fallas de transporte, para probar una aplicación **sin red ni certificado
real**. `SifenSimulator.start()` lo levanta y `config()` devuelve una `SifenConfig` lista para
`SifenClient.create`, con un certificado autofirmado de un emisor ficticio. Mientras está abierto apunta
`javax.net.ssl.trustStore*` a un almacén temporal (estado global de la JVM): las pruebas que lo usan no
deben correr en paralelo con otras que dependan del almacén de confianza.

```xml
<dependency>
    <groupId>org.javabeanstack</groupId>
    <artifactId>jbs-sifen</artifactId>
    <version>2.2.0</version>   <!-- la del jbs-bom importado; obligatoria: el BOM gestiona jbs-sifen sin clasificador -->
    <classifier>tests</classifier>
    <scope>test</scope>
</dependency>
```

La versión va explícita porque `dependencyManagement` distingue el clasificador: el BOM declara
`jbs-sifen` sin clasificador, y un `jbs-sifen:tests` sin versión no se resuelve.

## Dependencias

| Artefacto | Scope | Nota |
|---|---|---|
| `jakarta.xml.soap:jakarta.xml.soap-api` (SAAJ 3.0) | `provided` | La provee el servidor (WildFly: módulo `jakarta.xml.soap.api`) |
| `com.sun.xml.messaging.saaj:saaj-impl` | `test` | En el contenedor la da el servidor (`com.sun.xml.messaging.saaj`); fuera de contenedor declararla en `runtime`, **junto con la API** (ver abajo) |
| `org.apache.logging.log4j:log4j-api` | compile (del padre) | Logging del framework; en WildFly lo da el servidor |
| `jakarta.platform:jakarta.jakartaee-api` | `provided` (del padre) | API de Jakarta EE 11 |

Versiones y scopes en `jbs-bom`. No depende de otros módulos `jbs-*` ni de ninguna base de datos.

**Fuera de un contenedor** (un `main`, una herramienta) no alcanza con `saaj-impl` en `runtime`: el
`jbs-bom` gestiona `jakarta.xml.soap-api` como `provided`, ese alcance se aplica también cuando la API
llega por transitividad desde `saaj-impl`, y `provided` no entra en el classpath de ejecución (el
programa falla con `NoClassDefFoundError: jakarta/xml/soap/SOAPException`). Hay que declarar las dos,
con alcance explícito:

```xml
<dependency>
    <groupId>com.sun.xml.messaging.saaj</groupId>
    <artifactId>saaj-impl</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>jakarta.xml.soap</groupId>
    <artifactId>jakarta.xml.soap-api</artifactId>
    <scope>runtime</scope>   <!-- o compile; sin alcance explícito queda provided -->
</dependency>
```

## Tests

`mvn -pl sifen test` corre **sin red ni certificado real**: firma con el certificado autofirmado de
`src/test/resources/certificados/` y los tests de envío y consulta usan el simulador. Los tests que
pegan al ambiente de pruebas de SIFEN llevan `@Tag("sifen-live")` y el build los **excluye por
omisión**; se corren solo con el perfil `sifen-live` y la configuración indicada con
`-Djbs.sifen.test.env=<archivo>` (o la variable `JBS_SIFEN_TEST_ENV`), y solo contra el ambiente `DEV`
(ver `SifenTestEnv`):

```bash
mvn -pl sifen -am test -Psifen-live -Djbs.sifen.test.env=/ruta/a/sifen-test.env
```

En la fase `verify` el build abre los dos jars (el principal y el `-tests.jar`) y comprueba que lleven
los avisos de licencia (`LICENSE`, `NOTICE` y `LICENSE-rshk-jsifenlib.md`). Con `-Dmaven.test.skip=true`,
que no arma el `-tests.jar`, comprueba el principal.

## Cambios de comportamiento

Respecto de `rshk-jsifenlib`:

| Desde | Qué cambia | Quién lo nota |
|---|---|---|
| 2.2.0 | La NT 13 ya no se puede apagar: `dBasExe` se escribe siempre. `SifenConfig.setHabilitarNotaTecnica13` (deprecado) y la clave `sifen.habilitar_nota_tecnica_13` no tienen efecto (la clave se ignora con un aviso en el log al cargarla) | Quien la tenía en `false`: su XML pasa a llevar `dBasExe`, el formato que exige la NT 13 desde el 2023-05-21 |
| 2.2.0 | El evento de nominación escribe la ciudad del receptor como `dDesCiuRec`; antes `dDesCiuEnt` | Quien enviaba nominaciones con ciudad |
| 2.2.0 | El ítem exonerado (`iAfecIVA` = 2) escribe en `dDesAfecIVA` el texto del XSD vigente, «Exonerado (Art. 100 - Ley 6380/2019)»; antes, el del XSD de 2019, «Exonerado (Art. 83- Ley 125/91)», que SIFEN rechaza con 0160. Al leer un XML se toma solo el código, así que un DE con el texto viejo se sigue leyendo como exonerado, y `readSigned` lo conserva tal como se firmó | Quien emitía ítems exonerados: el DE pasa a ser aceptado |
| 2.2.0 | `gRasMerc` ya no escribe `dNomImp`, `dDirImp` ni `dNumFir` (eliminados por la NT 010; SIFEN los rechaza con 0160). Sus accesores en `TgRasMerc` quedan deprecados y sin efecto en el XML (guardan el valor y se leen de un XML anterior; se retiran en la `3.0`) y las reglas JBS-E-99..101 están de baja | Quien cargaba los datos del importador: el DE pasa a ser aceptado sin ellos |
| 2.2.0 | La dirección del receptor **ausente** (`dDirRec` nulo) ya no se escribe: en B2F y en la nota de remisión salía un `<dDirRec>` vacío, que el XSD rechaza. Una dirección `""` o de solo espacios no es «ausente»: con la validación previa apagada se sigue escribiendo. La validación previa sigue exigiendo la dirección con D213 | Quien enviaba con la validación previa apagada: sin dirección (`null`), SIFEN contesta 1318 en vez de 0160 (confirmado en SIFEN-test). Cuando no hay dirección, la aplicación carga `null`, no `""` |
| 2.2.0 | El XML del DE y de los eventos se arma desde el interior de la librería, leyendo el modelo por sus getters públicos. Al leer un XML, el modelo se carga por sus setters públicos. Los `setupSOAPElements` de los grupos `Tg*`, `Td*` y `Tr*`, que nunca fueron contrato, dejan de existir. Los de `DocumentoElectronico` y `EventosDE`, y `setupDE`, quedan deprecados. Para las clases de la librería el XML y lo leído son los mismos | Quien haya extendido `DocumentoElectronico`, `EventosDE` o un grupo del modelo: un getter redefinido pasa a salir en el XML; un setter redefinido pasa a recibir lo que se lee de un XML y lo que deja el armado; un `setupSOAPElements`, un `setupDE` o un `generateSignedXml` redefinido ya no se llama desde la librería, y el de un grupo, con `@Override`, deja de compilar. Heredar del modelo no tiene garantía: ver el contrato de API |
| 2.2.0 | Los avisos de la lectura del XML salen con la categoría de registro de `internal.xml` | Quien filtre el registro por una clase interna: tiene que filtrar por `org.javabeanstack.sifen` |
| 2.2.0 | Los registros de la firma y de su verificación salen con la categoría de registro de `internal.signature` | Quien filtre el registro por una clase interna: tiene que filtrar por `org.javabeanstack.sifen` |
| 2.2.0 | La caché de certificados de la validación y de la firma deja de ser una sola por proceso: hay una por objeto `SifenConfig`. Cada cliente tiene la suya | Quien arma una `SifenConfig` nueva en cada llamada, o valida con la que devuelve `getConfig()`, que es una copia nueva cada vez: el PKCS#12 se lee en cada una, y el aviso `JBS-CERT-15` deja de aparecer en ese uso. Con una configuración por empresa, o con `SifenClientRegistry`, los envíos no cambian. Al crear un cliente el PKCS#12 se lee una vez más que antes: una al validar la configuración recibida y otra en la primera operación, que usa la copia del cliente. Si el archivo cambia entre esos dos momentos, el cliente usa el nuevo sin el aviso `JBS-CERT-15`. `close()` suelta la caché del cliente; la de la configuración recibida se libera cuando la aplicación suelta ese objeto |
| 2.2.0 | Las respuestas de SIFEN se leen con el parser de la librería, con un tope de 64 MiB. El contenido de la consulta de un DE (`xContenDE`) se lee aparte, sin desescapar el resto de la respuesta. Código nuevo `JBS-RESP-09` para una respuesta que pasa el tope. SIFEN responde en UTF-8: una respuesta en una codificación que Java no conoce (por ejemplo, `ISO-10646-UCS-4`) da `JBS-RESP-03` en `SifenClient`, mientras la fachada heredada `Sifen` la lee | Quien consulta documentos grandes: la consulta de un DE con más de 100 000 referencias ya no falla con `JBS-CONEX-10`. Quien guarda la respuesta cruda de la consulta de un DE (`getRespuestaBruta()`, `getRawResponse()`): pasa a ser lo recibido, sin volver a serializar; si SIFEN mandó el DE escapado, queda escapado. `RespuestaRecepcionDE`, `RespuestaRecepcionEvento` y `RespuestaConsultaLoteDE` pasan a cargar `dCodRes` y `dMsgRes` cuando la respuesta los trae. Quien filtre el registro por una clase interna: tiene que filtrar por `org.javabeanstack.sifen` |
| 2.2.0 | La verificación de firma lee el emisor solo dentro del `DE` firmado (`gDatGralOpe`/`gEmis`), exige una sola firma hija de `rDE` con una sola referencia al `DE` y acepta RSA-SHA256, 384 y 512 con clave de 2048 bits o más. Un XML que no cumple da veredicto inválido (`JBS-FIRMA-07`, o el motivo de firma ilegible) | Quien verifica XML recibidos de terceros |
| 2.2.0 | Un XML firmado sin certificado en la firma da veredicto inválido `JBS-FIRMA-06`; antes, la falla `JBS-INT-00` | Quien distinguía falla de veredicto con `isFailure()` o con el código |
| 2.2.0 | El nombre y el número del titular se leen completos, también con punto, coma o acento; se acepta la firma con prefijo `ds:` | Quien mostraba o comparaba el nombre del primer sujeto |
| 2.2.0 | La consulta de un DE lee su contenido (`rDE`, `gCamFuFD` y, en los eventos, `rEve` y `rResEnviEventoDe`) también con espacios o saltos de línea entre sus elementos; antes fallaba con `NullPointerException` | Quien consulta documentos cuya respuesta viene con sangría |
| 2.2.0 | Un XML en texto con la marca de orden de bytes (U+FEFF) al principio se lee como sin ella: `new DocumentoElectronico(xml)`, `readSigned`, `verifySignature`, `Sifen.validarFirmaDEDesdeXml` y el envío de XML firmados; antes daba `JBS-XML-03`. `readSigned` guarda el XML sin la marca. Una U+FEFF en otro lugar sigue siendo un XML mal formado | Quien lee XML que un editor o un sistema guardó con la marca |
| 2.2.0 | Validación previa: el receptor innominado se rechaza (D208c) solo si el total **supera** los 7.000.000 Gs, también en las muestras médicas (NT 021 y NT 024); antes, desde 7.000.000 inclusive y salvo muestras médicas | Quien factura a innominados: 7.000.000 exactos pasan a aceptarse, como en SIFEN-test; una venta de muestras médicas por encima del umbral pasa a exigir la identificación del receptor |
| 2.2.0 | Validación previa: aviso nuevo `JBS-D-63` cuando un receptor del exterior (B2F) tiene tipo de documento y no tiene número. La NT 023 lo exige; la librería sigue escribiendo «0», que SIFEN-test aprueba | Quien emite a extranjeros sin el número del documento: el DE sigue saliendo, con el aviso |
| 2.2.0 | Validación previa: el domicilio fiscal del transportista (`dDomFisc`) y la dirección del chofer (`dDirChof`) pasan a ser obligatorios cuando la librería escribe `gCamTrans` (`JBS-E-186` y `JBS-E-187`, NT 010); antes solo se controlaba el largo y SIFEN respondía 0160 | Quien informa el transportista sin esos datos: el rechazo pasa a ser local, antes de firmar |
| 2.2.0 | Validación previa: el correo (`JBS-D-29`, `JBS-D-58`, `JBS-EVENTO-46`) sigue el patrón `tEmail` del XSD vigente. Se rechazan `#`, `$`, `%` y `'` en la parte local y un primer carácter que no sea letra ni dígito; se aceptan las etiquetas de dominio de un carácter (`a@b.co`). El largo sigue entre 3 y 80 caracteres | Quien carga correos con esos caracteres: el rechazo pasa a ser local; un correo con un dominio de una letra deja de rechazarse |
| 2.2.0 | Validación previa: el aviso `JBS-E-30` compara los pagos con el total en la moneda de la operación, sin convertir y con una tolerancia de 0,50, cuando todos los pagos están en esa moneda (distinta de PYG); en los demás casos, como antes, en guaraníes | Quien factura en moneda extranjera y cobra en la misma moneda: el aviso deja de salir por diferencias del tipo de cambio de los pagos |
| 2.2.0 | Validación previa: aviso nuevo `JBS-F-09` cuando una autofactura trae comisión (`dComi`), que no se informa en la autofactura y la librería no escribe | Quien carga la comisión en autofacturas: el dato no llega a SIFEN, ahora con el aviso |
| 2.2.0 | Validación previa: aviso nuevo `JBS-EVENTO-57` cuando la nominación trae la ciudad del receptor sin dirección: la librería solo la escribe junto con la dirección | Quien nomina con ciudad y sin dirección: el dato no llega a SIFEN, ahora con el aviso |
| 2.2.0 | Armado con la validación previa apagada: un dato obligatorio que falta (`dTiCam`, el monto de un pago o de una cuota, la cantidad o el precio de un ítem, un tipo de cambio, la condición de la operación sin pagos o sin crédito, una ciudad, el timbrado y otros) o un importe que no se puede calcular da una `SifenException` con el código de la regla que habría dado la validación previa y el mensaje `<ruta>: <mensaje de la regla>`, de categoría `DE_CONTENT`. Antes daba `JBS-INT-00` o armaba un XML con el texto `null` o con un `0` que SIFEN rechaza; un crédito sin entrega inicial con formas de pago ya no se arma (`E605b`, rechazo 1552) | Quien genera con la validación previa apagada: el error dice qué dato falta y dónde, y no sale un XML que SIFEN iba a rechazar. Con la validación activa no cambia nada |
| 2.2.0 | Armado con la validación previa apagada: un ítem sin `dDescItem` o sin `dDescGloItem` suma 0 a `dTotDesc` y `dTotDescGlotem`, como con «0» (el MT admite el descuento ausente). La validación previa los sigue pidiendo (`JBS-E-83`, `JBS-E-85`) | Quien genera sin validar y deja el descuento sin cargar: antes `JBS-INT-00`, ahora el XML |
| 2.2.0 | Los setters que completan con ceros (`dEst`, `dPunExp` y `dNumDoc` del timbrado y de la inutilización, `dNumIn`, `dNumFin`, `dCodCliente`, `dEstDocAso`, `dPExpDocAso`, `dNumDocAso` y `dNumCheq`) dejan `null` con `null`; antes guardaban `"null"` completado (`"000null"`, `"0000null"`) | Quien lee el getter después de cargar `null`. La validación previa informa que el dato falta (`JBS-C-06`…) en lugar de un formato inválido |
| 2.2.0 | Validación previa: el departamento y la ciudad del receptor dejan de ser obligatorios cuando hay dirección (la NT 003 lo borró; el XSD vigente los tiene opcionales). `JBS-D-49` pasa a aviso y `JBS-D-53` controla solo el largo de la ciudad. El XML no lleva `cDepRec` ni `dDesDepRec` sin departamento, ni `cCiuRec` ni `dDesCiuRec` con la ciudad en 0; antes el armado daba `JBS-INT-00` sin departamento y escribía la ciudad 0 | Quien emite a un receptor con dirección y sin departamento o ciudad: el DE sale, con el aviso |
| 2.2.0 | Nuevo y provisional: la entrada neutra `org.javabeanstack.sifen.api.extended` y los métodos `default` `ISifenClient.toDocument` y `validate`. Es un agregado: no cambia el armado con `Tg*` ni el XML de un `DocumentoElectronico`. | Nadie que no la use. Quien la use: puede cambiar dentro de `2.x`, con aviso en esta tabla. Un dato cargado en un tipo de documento que no le corresponde puede salir solo como aviso: hay que revisar `getAvisos()` |
| 2.2.0 | Nota de remisión con relevancia de mercadería (`cRelMerc`): se escribe solo la cantidad o el porcentaje de quiebra que se cargó (basta uno, `E717`); antes se escribían los dos y el que faltaba salía con el texto `null`, que el XSD rechaza | Quien informa solo uno de los dos: el XML pasa a validar contra el XSD |
| 2.2.0 | Los importes se escriben sin exponente (`toPlainString()`): un `BigDecimal` con escala negativa (`stripTrailingZeros()` sobre 1000, `new BigDecimal("1E+3")`) sale `1000`, uno menor que 0,000001 con más de 6 decimales (`0.00000001`) sale `0.00000001` y el cero con más de 6 decimales sale `0.00000000`; antes salían `1E+3`, `1E-8` y `0E-8`, que `xs:decimal` no admite. Los totales del enlace del QR (`dTotGralOpe`, `dTotIVA`) usan el mismo texto que su elemento. Con escala de 0 a 6 el texto no cambia | Quien carga importes con escala negativa o con 7 u 8 decimales: el XML pasa a cumplir el XSD |
| 2.2.0 | Validación previa con importes de exponente enorme (escala o cifras enteras de más de 1000, como `1E+100000000`): termina y da el error de formato del campo (no cubre todavía una mantisa enorme sin exponente, como un `BigDecimal` armado desde un entero de millones de cifras: queda pendiente); antes no terminaba (bloqueaba el hilo de `validateDE` y de `sign`) o se quedaba sin memoria al mostrar el valor. El cero con un exponente de más de 999 (`0E+100000000`) y `dPropIVA` fuera de ese tope dejan de cumplir el formato (`E733a`, `E733b`); las sumas que esos importes no permiten calcular (totales, pagos, cuotas, tolerancias, energía) no se juzgan, y el valor se muestra con exponente. `TgCamIVA.setdTasaIVA` deja un valor así sin normalizar (antes no volvía). Lo mismo con los enteros enormes (`dTotPesMerc`, `dTotVolMerc`, `dNumCons` con `2^400000000`): la regla de cifras responde sin convertirlos a texto y su valor no se muestra | Nadie con importes reales: con los largos del MT el único valor que cambia de resultado es el cero con exponente enorme |
| 2.2.0 | Un `gCamNRE` cargado en un DE que no es nota de remisión (no se escribe; `E500a`) ya no lleva su motivo al transporte: con el motivo 5 (importación) la factura escribía `dNuDespImp` en su `gTransp`. La validación previa informa solo `E500a`, sin pedir los datos del grupo (`JBS-E-26`, `JBS-E-27`, `JBS-E-28`, `E502`, `E506`, `E506a`) ni el despacho (`JBS-E-150`) | Quien arma una factura sin validar con un `gCamNRE` ajeno: el XML ya no lleva el despacho. Con la validación activa, menos mensajes |
| 2.2.0 | Validación previa: `dVencCuo`, `dFecEmNR` y `dVencMerc` con un año fuera de 1 a 9999 (`LocalDate.of(20262, 1, 15)`) dan su error de formato (`JBS-E-56`, `JBS-E-03`, `JBS-E-95`); antes no se evaluaban y el XML salía con signo (`+20262-01-15`). Las demás fechas todavía no tienen esta comprobación | Quien tipea mal el año de esas tres fechas: la validación lo frena antes de que SIFEN lo rechace |
| 2.2.0 | Los setters que completan con ceros un número de documento (`dEst`, `dPunExp`, `dNumDoc` del timbrado y de la inutilización, `dNumIn`, `dNumFin`, `dEstDocAso`, `dPExpDocAso`, `dNumDocAso`, `dDncpG`) lo hacen solo con un valor de dígitos: `-1` queda `-1` (antes `0-1`) y `1 2` queda `1 2` (antes `102`); la regla de formato lo informa. El código de cliente y el número de cheque, alfanuméricos, siguen como antes | Quien carga un número con signo, letras o espacios: el error muestra el valor que cargó. Quien cargaba números con espacios a la izquierda (` 1`) los recibe ahora como error de formato en vez de completados |
| 2.2.0 | Validación previa: `dTiCamIt` cargado sin tipo de cambio por ítem (por ejemplo, en una factura en guaraníes) avisa `E725a` (el dato no se envía); antes avisaba solo con el tipo de cambio global y en guaraníes se descartaba sin aviso | Quien carga el tipo de cambio del ítem donde no corresponde: se entera de que no llega al XML |
| 2.2.0 | Nuevo y provisional: el gestor de eventos de la entrada (`IGestorComprobante`, `VistaComprobante`, `PoliticaComprobante`, `Ajuste`, `ResultadoAjuste`; `Comprobante.Builder.gestor(...)` y `politica(...)`, `getAjustes()`). Es opcional: sin gestor, `build()` no cambia nada. Con uno, `build()` lo llama una vez (`beforeBuild`) y el gestor puede escribir solo los 15 campos opcionales del techo que deje la política; lo demás se ignora y queda anotado, y si el gestor lanza, `build()` no lanza y deja un ajuste `GESTOR_FALLIDO` | Nadie que no asigne un gestor. Quien lo asigne: conviene registrar `getAjustes()`; `IGestorComprobante.flexible()` quita la dirección del receptor que no tiene ciudad, aunque SIFEN la aceptaría |
| 2.3.0 | `checkConnection()` da la etapa `HTTP` por superada solo con un estado 200 o 202, como un pedido real; en la 2.2.0, con cualquiera que no fuera 407. Los demás fallan con el código del pedido: una redirección `JBS-CONEX-10`, 4xx `JBS-CONEX-08`, 5xx `JBS-CONEX-09`, y otro 2xx o una respuesta sin estado `JBS-RESP-02`. El texto de `JBS-CONEX-10` ya no afirma quién contestó ni nombra a un proxy, que puede no existir: los rechazos del proxy son `JBS-CONEX-02` y `JBS-CONEX-11` | Quien muestra el diagnóstico: una conexión que daba «OK» mientras los envíos fallaban ahora sale con fallas |
| 2.3.0 | Tres fallas de conexión cambian de código, en los pedidos y en `checkConnection()`. Sin ruta de red: `JBS-CONEX-03` (antes `JBS-CONEX-07`, como un corte). Sin ruta hasta el proxy: `JBS-CONEX-02` (antes `JBS-CONEX-07` en los pedidos). El proxy contesta un 5xx al abrir el túnel: `JBS-CONEX-09` con el estado HTTP (antes `JBS-CONEX-02`). En las tres el pedido no salió (`isOutcomeUnknown()` falso) | Quien decide por el código o por `getType()`: un `JBS-CONEX-09` ya no significa siempre que el documento pudo llegar, eso lo dice `isOutcomeUnknown()`. Con `sifen.reintentos.max` mayor que 0, una consulta frenada por un 5xx del túnel ahora se reintenta, y una sin ruta hasta el proxy ya no |
| 2.3.0 | `checkConnection()` prueba los seis servicios que usa la librería, y no solo la consulta de RUC: en lugar de la etapa `HTTP` hay una por servicio (`QUERY_DE`, `SEND`, `SEND_BATCH`, `EVENT`, `QUERY_BATCH`, `QUERY_RUC`; constantes de `ConnectionDiagnosis`), que falle una no corta las demás y una falla que puede ser pasajera tiene un segundo intento. `HTTP` queda para lo que no es de un servicio (el proxy, el certificado). Si falla solo `QUERY_RUC`, esa etapa es un aviso (`Step.isWarning()`, con `Step.isOk()` falso) y `isOk()` es verdadero; `hasWarnings()` lo dice. Cada espera de un servicio tiene un tope de 5 s | Quien busca la etapa `HTTP` por su nombre, o toma `isOk()` por «ninguna etapa falló»: con un aviso también es verdadero |
| 2.3.0 | `checkConnection()` termina con una consulta real, la de un CDC que no existe (etapa `PROCESSING`, solo si `QUERY_DE` salió bien): SIFEN puede publicar sus servicios y no estar procesando los pedidos. Con un `0160` o la respuesta de otro servicio, la etapa falla con el código nuevo `JBS-CONEX-12` (SIFEN no está procesando); con otra respuesta que no sea un resultado de la consulta (`0420`, `0421` o `0422`), con el código nuevo `JBS-CONEX-13`, que no afirma la causa. En los dos `isOk()` da falso. No envía ningún documento | Quien muestre las etapas por su nombre: hay una más. Quien enumere los códigos: `ErrorCode.JBS_CONEX_12` y `JBS_CONEX_13`, que ninguna operación lanza |
| 2.3.0 | La verificación de firma acepta una referencia sin la transformación *enveloped*, por ejemplo solo con la C14N exclusiva; en la 2.2.0 daba `JBS-FIRMA-07`. La firma va al lado del `DE`, no adentro, así que esa transformación no cambia lo que se verifica. Los demás controles siguen igual: tiene que haber al menos una transformación, con *enveloped* a lo sumo una vez y a lo sumo una C14N (exclusiva o 1.0, sin comentarios), y ninguna otra. Lo que la librería firma no cambia | Quien verifica XML recibidos de terceros: documentos íntegros que se rechazaban pasan a ser válidos |
| 2.3.0 | `TcUniMed` suma las 30 unidades de medida de la NT 023 (códigos 111 a 140: docena, caja, paquete, millar, kilogramo bruto y otras), al final del enum y sin tocar las anteriores. `_4A` y `U_JGO` son los nombres de las representaciones `4A` y `U(JGO)`, que no sirven como identificador | Quien lee un DE con una de esas unidades: `getcUniMed()` la da; antes daba `null`. Quien recorre `TcUniMed.values()` o tiene un `switch` sin `default` ve las nuevas |
