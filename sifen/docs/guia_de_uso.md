# `jbs-sifen` — Guía de uso

Guía para quien integra `jbs-sifen` en su aplicación. Cubre la configuración por empresa, el
certificado, el armado del documento (con el grafo `Tg*` o con la entrada neutra), la emisión y el envío, las
consultas, los eventos, el diagnóstico de la conexión, la conciliación con SIFEN, los errores, las pruebas con el
simulador y el despliegue en WildFly 41. Vale para `jbs-sifen` 2.2.0 (API pública v1). Lo marcado
`@Provisional` se puede usar, pero puede cambiar dentro de `2.x`.

## Para qué sirve

Explica cómo **usar** `jbs-sifen` desde una aplicación, con ejemplos que corren contra el simulador.

Esta guía **no repite la referencia de la API**. Qué devuelve cada operación y el significado exacto de
cada estado están en el javadoc de `ISifenClient` y de los tipos de `org.javabeanstack.sifen.api`; qué es
estable, qué es provisional y qué se mantiene por compatibilidad, en la sección «[Estado](../README.md#estado)»
del README, con la foto de las firmas públicas en `src/test/resources/contract/` (`api_v1.txt`,
`api_v1_provisional.txt` y `api_v1_maintained.txt`). Los códigos de error de la librería están en el enum
`ErrorCode` (`org.javabeanstack.sifen.core.exceptions`), con su mensaje y su acción sugerida en
`error_messages.properties`, y las reglas de validación, en `RuleCatalog` (`org.javabeanstack.sifen.core.validation`).
Quien viene del fork de Roshka tiene la tabla «[Cambios de comportamiento](../README.md#cambios-de-comportamiento)»
del README.

La aplicación usa **solo** la fachada `ISifenClient` y los tipos de la API pública. La fachada estática
`Sifen`, los `Respuesta*` y `ValidezFirmaDigital` están **deprecados y se mantienen en `2.x`**: no se
quitan ni cambian de firma dentro de `2.x`, no reciben operaciones nuevas, no entran en la foto de firmas
de la API y su interior puede cambiar; se retiran en la `3.0`. No llevan la anotación `@Deprecated`. Los
**11 tipos** que aparecen en sus firmas mantienen sus firmas públicas en `2.x`: `TxProtDe` y `TxContenDE`,
que además se retiran en la `3.0` con lo que los expone, y otros nueve de los que **no se promete más que eso**:
`TgResProc`, `TgResProcLote`, `TgResProcEVe`, `TxContRuc`, `TxContenEv`, `TrContEv`, las bases
`internal.response.BaseResponse` y `SifenObjectBase`, e `internal.ctx.GenerationCtx` (de este, en la `3.0` se
retiran las sobrecargas de `Sifen` que lo reciben, no el tipo); las firmas que se mantienen están en
`api_v1_maintained.txt`. Fuera de esos tres tipos de `internal.*`, lo que está en `internal.*` no tiene
ninguna garantía: puede cambiar en cualquier versión. Tampoco la tiene el motor de validación
(`DEValidator`, `EventValidator`, `ValidationContext`): se valida con `validateDE` y `validateEvents`.

Lo marcado **PROVISIONAL** (`@Provisional`) se usa, pero aislado detrás de una clase propia: **sigue
provisional en la 2.2.0** y puede cambiar dentro de `2.x`, con aviso en las notas de la versión. Se
promueve a estable en una versión posterior, con evidencia de uso.

## Dependencia

```xml
<!-- en dependencyManagement: el BOM de JavaBeanStack fija la versión -->
<dependency>
    <groupId>org.javabeanstack</groupId>
    <artifactId>jbs-bom</artifactId>
    <version>2.2.0</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>

<!-- en dependencies -->
<dependency>
    <groupId>org.javabeanstack</groupId>
    <artifactId>jbs-sifen</artifactId>
</dependency>
```

**Requisitos**: Java 25 y SAAJ 3.0 (`jakarta.xml.soap`, Jakarta EE 11). La línea Java 11 / Java EE 8
(`javax.*`) no tiene `jbs-sifen`: sigue con el fork `rshk-jsifenlib`.

En un servidor Jakarta EE, SAAJ y log4j los provee el servidor (ver
«[Despliegue en WildFly 41](#despliegue-en-wildfly-41)»). **Fuera de un contenedor** (un `main`, una
herramienta de línea de comandos) hay que declarar **las dos piezas de SAAJ**, la implementación y la
API, con alcance explícito:

```xml
<dependency>
    <groupId>com.sun.xml.messaging.saaj</groupId>
    <artifactId>saaj-impl</artifactId>          <!-- versión del jbs-bom -->
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>jakarta.xml.soap</groupId>
    <artifactId>jakarta.xml.soap-api</artifactId>   <!-- versión del jbs-bom; el alcance explícito es obligatorio -->
    <scope>runtime</scope>                      <!-- o compile -->
</dependency>
<dependency>
    <groupId>org.apache.logging.log4j</groupId>
    <artifactId>log4j-core</artifactId>         <!-- opcional: sin ella no se ve el log -->
    <scope>runtime</scope>
</dependency>
```

La API no se puede omitir: el BOM gestiona `jakarta.xml.soap-api` con alcance `provided`
—el que corresponde dentro del servidor— y ese alcance gestionado se aplica también cuando la API
llega por transitividad desde `saaj-impl`. Un `provided` no entra en el classpath de ejecución: sin la
declaración directa, el programa falla con `NoClassDefFoundError: jakarta/xml/soap/SOAPException`
en la primera operación. En los tests de Maven no se nota, porque `provided` sí está en el classpath
de test. Para los tests alcanza con `saaj-impl` en `test` (ver «[Pruebas con el simulador](#pruebas-con-el-simulador)»).

**Con un `jbs-bom` anterior a la 2.2.0** (una aplicación que sigue en la 2.1.0 de JavaBeanStack): ese BOM no
gestiona `jbs-sifen` ni SAAJ (la 2.1.0 sí gestiona `log4j-api` y `log4j-core`). `jbs-sifen` se
declara con una propiedad propia, separada de la versión del resto de JavaBeanStack
(`<version>${jbs.sifen.version}</version>`), y `jakarta.xml.soap-api` (3.0.2, `provided` en el
servidor) y, fuera del servidor, `saaj-impl` (3.0.6) llevan su versión explícita.

## Configuración

### Una `SifenConfig` por empresa

`SifenConfig` reúne todo lo de **una** empresa: el ambiente, el certificado, el CSC, los tiempos de
espera, el proxy, los reintentos y la traza. La forma estable de armarla es
`SifenConfig.load(...)`. Hay cinco variantes estáticas: `Properties`, `Path`, `File`, `InputStream`
y `String` (la ruta de un archivo). Las cinco validan la configuración y el certificado, y si algo
falla lanzan **la lista completa** (`SifenValidationException`).

```properties
# Empresa 1 (ejemplo de DEV)
sifen.ambiente=DEV
sifen.certificado_cliente.tipo=PFX
sifen.certificado_cliente.archivo=/ruta/a/certificados/empresa1.pfx
sifen.certificado_cliente.contrasena=********
sifen.csc.id=0001
sifen.csc=********************************
sifen.reintentos.max=3
```

| Clave | Por omisión | Comentario |
|---|---|---|
| `sifen.ambiente` | — (obligatoria con `load`) | `DEV` (SIFEN-test) o `PROD` |
| `sifen.url_base` | la del ambiente | Solo para apuntar al simulador o a un intermediario. Tiene que ser `https` (`JBS-CFG-04`), y si apunta a uno de los dos hosts de SIFEN, tiene que coincidir con el ambiente (`JBS-CFG-05`) |
| `sifen.certificado_cliente.tipo` | — | `PFX`, el único tipo admitido. Hay que indicarlo (`JBS-CERT-13`) |
| `sifen.certificado_cliente.archivo` | — | La ruta del `.pfx`/`.p12` **o** su contenido en Base64 |
| `sifen.certificado_cliente.contrasena` | — | Contraseña del PKCS#12 |
| `sifen.certificado_cliente.usar` | `true` | `false` solo si la autenticación TLS la hace otro componente, como un proxy. Con `false`, `JBS-CFG-12` es un **error** que impide crear el cliente, salvo que se lo desactive en `sifen.validacion_reglas_desactivadas` |
| `sifen.csc.id`, `sifen.csc` | el CSC genérico de pruebas | En `PROD` el genérico se rechaza (`JBS-CFG-08`) |
| `sifen.validacion_previa` | `true` | Ver «[Validación previa](#validación-previa)» |
| `sifen.validacion_reglas_desactivadas` | — | Códigos de regla separados por coma |
| `sifen.validacion_fecha_reglas` | hoy | `AAAA-MM-DD`: qué reglas rigen |
| `sifen.http.connect_timeout`, `sifen.http.read_timeout` | `15000`, `60000` | Milisegundos |
| `sifen.proxy.host`, `.port`, `.user`, `.pass` | — | Proxy propio de la empresa. Sin él rige el de la JVM |
| `sifen.reintentos.max`, `sifen.reintentos.backoff_ms` | `0`, `1000` | Solo para las consultas. **Recomendado: `sifen.reintentos.max=3`** |
| `sifen.traza.activa`, `.carpeta`, `.retencion_dias` | apagada, —, `7` | Traza de pedido y respuesta brutos. Lleva datos de clientes. Si la configuración de la empresa no define la clave, rige la propiedad del sistema del mismo nombre (`-Dsifen.traza.activa=true`); si la define, gana la configuración |

El README trae la misma lista, clave por clave, en «[Configuración](../README.md#configuración)»; el
getter de cada clave está en el javadoc de `SifenConfig`. Las claves son datos y no se renombran. Una clave `sifen.*` que la librería no conoce da el aviso `JBS-CFG-11` y no corta la carga.

> **Cuidado con `new SifenConfig()`.** El constructor vacío arma una configuración **de SIFEN-test**
> (`DEV`, `https://sifen-test.set.gov.py`, CSC genérico). Sirve para completarla con setters, pero
> una prueba que olvida `setBaseUrl(...)` o `sifen.url_base` sale a la red, contra el ambiente de
> pruebas real. Para las pruebas automáticas, usar la configuración del
> [simulador](#pruebas-con-el-simulador).

### El cliente: `SifenClient.create` y `SifenClientRegistry`

`ISifenClient` es el objeto de una empresa. Es **seguro entre hilos** y se comparte entre todos los
usuarios de esa empresa. Tiene su propia configuración (una **copia**: ver abajo), su contexto TLS y
su contador de pedidos. Lo único que comparten los clientes de un mismo `SifenClientRegistry` es el
**bloqueo de envíos en curso por CDC** y la **secuencia del `Id` de evento**: así, el cliente que
reemplaza a otro tras `invalidate` no transmite a la vez el mismo CDC que el viejo ni repite sus
`Id`. Un cliente creado sin registro tiene los suyos. Fuera de eso, solo se comparte la caché de
certificados, que se indexa por el propio material. Ninguna de las tres cosas mezcla datos de dos
empresas.

- **Un solo uso** (un `main`, un test, una herramienta): `SifenClient.create(config)`. Valida la
  configuración y el certificado y **copia** la configuración: cambiar después `config` no afecta
  al cliente. Se cierra con `close()` o con `try` con recursos.
- **Una aplicación con varias empresas**: un `SifenClientRegistry` creado **una vez**, en un bean
  `@ApplicationScoped` o `@Singleton`, que crea el cliente de cada clave la primera vez que se pide.

```java
@ApplicationScoped
public class SifenClients {
    private final SifenClientRegistry registry = new SifenClientRegistry();

    public ISifenClient forCompany(String companyId) throws SifenException {
        // El proveedor (IConfigSupplier) se llama UNA vez por clave: al crear el cliente o tras invalidate.
        return registry.get(companyId, () -> SifenConfig.load(companyProperties(companyId)));
    }

    public void configurationChanged(String companyId) {
        registry.invalidate(companyId);   // la próxima operación lee la configuración otra vez
    }

    @PreDestroy
    void shutdown() {
        registry.closeAll();
    }
}
```

- El cliente trabaja sobre la copia de la configuración que tomó al crearse (`getConfig()` devuelve
  otra copia). Un cambio de **configuración** (otro CSC, otro proxy, otro tiempo de espera) no le
  llega: exige `invalidate(clave)`, y la próxima operación llama otra vez al proveedor.
- El **certificado que cambia o desaparece en disco** se detecta en la siguiente operación, sin
  invalidar ni reiniciar (`JBS-CERT-15` lo informa y lo recarga; `JBS-CERT-01` si ya no está).
  Un certificado guardado **en Base64** en la configuración es parte de la configuración: al
  renovarlo, `invalidate(clave)`.
- `registry.keys()` lista las empresas que tienen cliente: sirve para una pantalla de diagnóstico.
- Con el jar en `WEB-INF/lib` de varios WAR, cada WAR tiene su registro. Es válido. El control
  contra el doble envío entre WAR o entre nodos lo da el estado en la base de la aplicación: la
  librería no lo puede garantizar fuera de su registro.
- `new SifenClientRegistry(ISendRegistry)` y `SifenClient.create(config, ISendRegistry)` agregan el
  registro de envíos de la aplicación. El cliente llama a `allowSend(cdc, operationId)` antes de
  transmitir cada DE (en `send`, en el reenvío de `resolve` y por cada CDC de `sendBatch`): `false`
  termina la operación con `JBS-ENT-13` sin contactar a SIFEN, y una excepción de la implementación
  sale como `JBS-INT-00`, sin marcar el pedido como enviado. Es el lugar para preguntar por la
  transición de estado en la base de la aplicación. La implementación tiene que ser segura entre
  hilos. Son **PROVISIONALES** (`@Provisional`): conviene usarlos aislados detrás de una clase propia.

## Certificado

- Es un **PKCS#12** (`.pfx`/`.p12`) emitido para el RUC del emisor. La librería usa el **mismo**
  certificado para el TLS mutuo con SIFEN y para firmar el DE.
- Se indica como **ruta** o como **contenido en Base64** en `sifen.certificado_cliente.archivo`. El
  Base64 permite guardarlo en la base de datos de la empresa y no depender del disco del servidor.
  La contraseña va en `sifen.certificado_cliente.contrasena`. `SifenConfig.toString()` muestra la
  contraseña y el CSC como `'****'`.
- **Antes de operar**: `sifen.validateConfig()` devuelve las reglas `JBS-CFG-*` y `JBS-CERT-*`,
  y además relee el certificado. `sifen.getCertificateInfo()` da el titular, los RUC, la vigencia
  (`getNotBefore()`, `getNotAfter()`) y `getDaysRemaining()`. Las dos sirven para la pantalla de
  configuración de la empresa y **no lanzan**: si el certificado no se pudo leer,
  `getCertificateInfo().isLoaded()` es falso y `getFailureCode()` trae el código del error (un `JBS-CERT-*`, o `JBS-INT-00` ante una falla interna).
- **Vencimiento**: `JBS-CERT-09` avisa cuántos días faltan; con `JBS-CERT-08` (vencido) no hay
  operación posible, **tampoco las consultas**. `JBS-CERT-10`: el certificado todavía no rige.
- **RUC del certificado ≠ RUC del emisor del DE**: lo rechaza `sign` (`JBS-CERT-11`). `validateDE`
  no evalúa esta regla.
- En pruebas **nunca** se usa el certificado real: el simulador trae uno autofirmado y desechable
  del emisor ficticio `80123456-5`.

## Operaciones

Todas las operaciones del cliente que contactan a SIFEN **bloquean** el hilo hasta la respuesta o
hasta que se agoten los tiempos de espera. Una llamada puede durar **más de 60 s**: cada intercambio
suma hasta 15 s de conexión y 60 s de lectura (los valores por omisión), un `send` que recibe 1001
hace dos intercambios (el envío y la consulta), y una consulta con reintentos repite el intercambio
con su espera. Por eso no se llaman dentro de una transacción de base abierta ni, para un proceso
masivo, en el hilo del usuario. Ninguna devuelve `null`. Lo único que lanzan es `SifenException`, y un
rechazo de SIFEN **no** es una excepción: vuelve en el resultado con `REJECTED`.

### Armar el documento: `DocumentoElectronico`

La aplicación arma un `DocumentoElectronico` con los grupos del MT (`Tg*`/`Td*`, nombres y accesores
del MT: `setdRucEm`, `setiTiDE`…) y los enums de `core.types`. La otra forma, sin tocar `Tg*`, es la entrada
neutra (provisional): ver «[Armar el documento con la entrada neutra](#armar-el-documento-con-la-entrada-neutra-apiextended-provisional)». El ejemplo de abajo es lo mínimo para una
**factura electrónica contado en guaraníes, con un ítem gravado al 10 % y un receptor contribuyente**,
con datos ficticios (el emisor `80123456-5` es el del certificado del simulador).

> **Esquema vigente** (2026-11-25): la librería escribe lo que pide el XSD publicado por la DNIT. Un ítem exonerado
> sale con «Exonerado (Art. 100 - Ley 6380/2019)». En el rastreo de mercadería (`TgRasMerc`) los datos del
> importador (`setdNomImp`, `setdDirImp`, `setdNumFir`) están deprecados y **no se envían** (los eliminó la NT 010).
> Una dirección del receptor **ausente** (`dDirRec` nulo) no se escribe. Una vacía o en blanco no es «ausente»:
> ver «Dirección del receptor», abajo.

**Dirección del receptor (`dDirRec`).** Cuando no hay dirección, la aplicación carga `null`,
no `""`:

| `dDirRec` | Con la validación previa activa | Con `sifen.validacion_previa=false` |
|---|---|---|
| `null` (ausente) | En una nota de remisión o en una operación B2F, error `D213`: la dirección es obligatoria. En los demás documentos se acepta | El elemento **no se escribe**. En una nota de remisión o en B2F, SIFEN contesta **1318** (confirmado en SIFEN-test con el caso ID-F06) |
| `""` (vacía) | La frena `JBS-D-48`; en una nota de remisión o en B2F, también `D213` | El elemento **se escribe vacío**. El XSD vigente no lo admite (largo mínimo 1): SIFEN lo rechazaría por esquema (0160) |
| Solo espacios | En una nota de remisión o en B2F la frena `D213`. En los demás documentos **no la frena ninguna regla local** | El elemento **se escribe en blanco**, que el XSD vigente tampoco admite |

| Lo carga la aplicación | Lo calcula la librería en `sign` |
|---|---|
| Timbrado, establecimiento, punto de expedición, número y fecha de inicio del timbrado (`TgTimb`) | El **CDC** (`Id`) y su dígito verificador (`dDVId`) |
| Fecha de emisión (`dFeEmiDE`), tipo de transacción, impuesto y moneda (`TgOpeCom`) | `dFecFirma` (hora de Asunción, al segundo) y `dCodSeg` (nueve dígitos al azar), **si no vienen cargados**: si vienen, se respetan. `dCodSeg` ya lo genera `new TgOpeDE()`, así que normalmente viene cargado desde el constructor y `sign` lo completa solo si la aplicación lo dejó vacío |
| Emisor y receptor **con su dígito verificador** (`dDVEmi`, `dDVRec`): la librería no calcula el DV de un RUC | El total de cada ítem (`dTotBruOpeItem`, `dTotOpeItem`) y su IVA (`dBasGravIVA`, `dLiqIVAItem`, `dBasExe`) |
| Por ítem: cantidad, precio unitario, afectación, proporción gravada y tasa de IVA (`TgCamIVA`); los descuentos en cero, no nulos | Los totales del documento (`TgTotSub`: subtotales, IVA, `dTotGralOpe`, redondeo en PYG) |
| La condición de la operación y las formas de pago (`TgCamCond`) | La firma, el QR (`dCarQR`) con el CSC de la configuración y el `rDE` completo |

- **Fechas en hora de Asunción**: los `LocalDateTime` del DE no llevan zona y SIFEN los lee como hora
  de Paraguay. Se arman con `LocalDateTime.now(ZoneId.of("America/Asuncion"))`, nunca con la hora del
  servidor sin zona si el servidor corre en otro huso.
- **En DEV** el nombre del emisor y la descripción del primer ítem llevan la leyenda del ambiente de
  pruebas (D105 la exige en `dNomEmi`; en el primer ítem es un aviso). En `PROD` esas leyendas se
  rechazan.
- **Ciclo `validateDE` → corregir**: `validateDE(de)` devuelve todos los errores juntos y cada
  `ValidationError.getPath()` es la ruta del campo (`gDtipDE.gCamCond`, con índices desde 0), que la
  pantalla usa para marcarlo. Se corrige y se vuelve a validar hasta que `isValid()` sea verdadero;
  recién entonces se numera en firme y se firma. El ejemplo deja afuera, a propósito, la condición de
  la operación para mostrar un error.
- **`dFecFirma` no hace falta para validar**: si el documento no la trae, `validateDE` valida como
  si fuera la hora actual de Asunción —la que le pondría `sign`— y **no** la carga en el documento, que
  sigue sin `dFecFirma` hasta que `sign` la complete. Si la aplicación la cargó, se valida la suya (`A004a`
  si está en el futuro, `A004b` si pasaron más de 72 h).
- Los totales que firma la librería se leen del documento firmado (`doc.getDocument().getgTotSub()`),
  no de las tablas de la venta. El ejemplo usa importes múltiplos de 50, así que el redondeo de los
  guaraníes no cambia el total.
- **La comisión es el único total que carga la aplicación**: `TgTotSub.setdComi(...)`, **con el IVA
  incluido** (ver «[Comisión](#comisión-dcomi)»).

<!-- ejemplo-verificado: ArmadoDEEjemplo.java -->
```java
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class ArmadoDEEjemplo {

    /** Toda fecha del DE va en hora de Asunción, sin zona: nunca la del servidor si corre en otro huso. */
    static final ZoneId ASUNCION = ZoneId.of("America/Asuncion");

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {   // sim.config(): DEV contra el simulador
            DocumentoElectronico de = facturaContado("0000001");   // sin dFecFirma: la completa sign

            // 1) Validar antes de numerar en firme. Acá falta, a propósito, la condición de la operación.
            de.getgDtipDE().setgCamCond(null);
            ValidationResult v = sifen.validateDE(de);                 // no firma, no contacta a SIFEN, no lanza
            for (ValidationError e : v.getErrors()) {
                System.out.println(e.getCode() + " en " + e.getPath());   // la ruta señala el campo a corregir
            }
            de.getgDtipDE().setgCamCond(contado(new BigDecimal("100000")));
            System.out.println("Válido: " + sifen.validateDE(de).isValid());

            // 2) Firmar: la librería completa dFecFirma (no se cargó) y calcula el CDC, los totales y el QR.
            SignedDocument doc = sifen.sign(de);
            // GRABAR doc.getXml() y los demás datos ANTES de enviar (ver «Emisión en dos pasos»)
            System.out.println("CDC de " + doc.getCdc().length() + " dígitos, dCodSeg de "
                    + de.getgOpeDE().getdCodSeg().length() + " dígitos");
            TgTotSub tot = doc.getDocument().getgTotSub();             // leído del XML firmado
            System.out.println("Total: " + tot.getdTotGralOpe() + ", IVA 10 %: " + tot.getdIVA10()
                    + ", base gravada: " + tot.getdBaseGrav10());
            System.out.println("QR: " + doc.getQRLink().startsWith(sim.config().getQRQueryUrl()));

            SendResult r = sifen.send(doc);
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }

    /** Factura electrónica contado en guaraníes, un ítem gravado al 10 %, receptor contribuyente. */
    static DocumentoElectronico facturaContado(String numero) {
        LocalDateTime ahora = LocalDateTime.now(ASUNCION).withNano(0);

        DocumentoElectronico de = new DocumentoElectronico();
        de.setdSisFact((short) 1);                                     // 1 = sistema del contribuyente
        // dFecFirma se deja vacía: la completa sign (validateDE la valida como la pondría sign). dCodSeg lo trae new TgOpeDE().

        TgOpeDE ope = new TgOpeDE();
        ope.setiTipEmi(TTipEmi.NORMAL);
        de.setgOpeDE(ope);

        TgTimb timb = new TgTimb();                                    // timbrado, establecimiento y número
        timb.setiTiDE(TTiDE.FACTURA_ELECTRONICA);
        timb.setdNumTim(12345678);
        timb.setdEst("001");
        timb.setdPunExp("001");
        timb.setdNumDoc(numero);
        timb.setdFeIniT(LocalDate.of(2026, 1, 2));
        de.setgTimb(timb);

        TdDatGralOpe gral = new TdDatGralOpe();
        gral.setdFeEmiDE(ahora);
        TgOpeCom com = new TgOpeCom();
        com.setiTipTra(TTipTra.VENTA_MERCADERIA);
        com.setiTImp(TTImp.IVA);
        com.setcMoneOpe(CMondT.PYG);
        gral.setgOpeCom(com);
        gral.setgEmis(emisor());
        gral.setgDatRec(receptor());
        de.setgDatGralOpe(gral);

        TgDtipDE dtip = new TgDtipDE();
        TgCamFE fe = new TgCamFE();
        fe.setiIndPres(TiIndPres.OPERACION_PRESENCIAL);
        dtip.setgCamFE(fe);
        List<TgCamItem> items = new ArrayList<>();
        // En DEV la descripción del primer ítem lleva la leyenda del ambiente de pruebas.
        items.add(item("ITEM-1", "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA",
                new BigDecimal("2"), new BigDecimal("50000")));
        dtip.setgCamItemList(items);
        dtip.setgCamCond(contado(new BigDecimal("100000")));
        de.setgDtipDE(dtip);

        de.setgTotSub(new TgTotSub());                                 // vacío: los totales los calcula la librería
        return de;
    }

    static TgEmis emisor() {
        TgEmis e = new TgEmis();
        e.setdRucEm("80123456");                                       // el RUC del certificado (si no, JBS-CERT-11)
        e.setdDVEmi("5");                                              // el DV lo carga la aplicación
        e.setiTipCont(TiTipCont.PERSONA_JURIDICA);
        e.setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");   // leyenda de DEV
        e.setdDirEmi("CALLE FICTICIA");
        e.setdNumCas("123");
        e.setcDepEmi(TDepartamento.CAPITAL);
        e.setcCiuEmi(1);
        e.setdDesCiuEmi("ASUNCION (DISTRITO)");
        e.setdTelEmi("0210000000");
        e.setdEmailE("facturacion@example.com");
        TgActEco act = new TgActEco();
        act.setcActEco("46900");
        act.setdDesActEco("VENTA AL POR MAYOR NO ESPECIALIZADA");
        List<TgActEco> acts = new ArrayList<>();
        acts.add(act);
        e.setgActEcoList(acts);
        return e;
    }

    static TgDatRec receptor() {
        TgDatRec r = new TgDatRec();
        r.setiNatRec(TiNatRec.CONTRIBUYENTE);
        r.setiTiOpe(TiTiOpe.B2B);
        r.setcPaisRec(PaisType.PRY);
        r.setiTiContRec(TiTipCont.PERSONA_JURIDICA);
        r.setdRucRec("80654321");                                      // RUC ficticio, sin DV
        r.setdDVRec((short) 3);
        r.setdNomRec("CLIENTE FICTICIO S.A.");
        r.setdDirRec("RUTA FICTICIA KM 1");
        r.setdNumCasRec(0);
        r.setcDepRec(TDepartamento.CAPITAL);
        r.setcCiuRec(1);
        r.setdDesCiuRec("ASUNCION (DISTRITO)");
        r.setdEmailRec("recepcion@example.com");
        return r;
    }

    static TgCamItem item(String codigo, String descripcion, BigDecimal cantidad, BigDecimal precioUnitario) {
        TgCamItem it = new TgCamItem();
        it.setdCodInt(codigo);
        it.setdDesProSer(descripcion);
        it.setcUniMed(TcUniMed.UNI);
        it.setdCantProSer(cantidad);
        TgValorItem valor = new TgValorItem();
        valor.setdPUniProSer(precioUnitario);                          // el total del ítem lo calcula la librería
        TgValorRestaItem resta = new TgValorRestaItem();
        resta.setdDescItem(BigDecimal.ZERO);                           // sin descuentos: en cero, no nulos
        resta.setdDescGloItem(BigDecimal.ZERO);
        valor.setgValorRestaItem(resta);
        it.setgValorItem(valor);
        TgCamIVA iva = new TgCamIVA();
        iva.setiAfecIVA(TiAfecIVA.GRAVADO);
        iva.setdPropIVA(new BigDecimal("100"));                        // 100 % gravado
        iva.setdTasaIVA(new BigDecimal("10"));                         // la base y el IVA del ítem los calcula la librería
        it.setgCamIVA(iva);
        return it;
    }

    static TgCamCond contado(BigDecimal monto) {
        TgCamCond cond = new TgCamCond();
        cond.setiCondOpe(TiCondOpe.CONTADO);
        TgPaConEIni pago = new TgPaConEIni();
        pago.setiTiPago(TiTiPago.EFECTIVO);
        pago.setdMonTiPag(monto);
        pago.setcMoneTiPag(CMondT.PYG);
        List<TgPaConEIni> pagos = new ArrayList<>();
        pagos.add(pago);
        cond.setgPaConEIniList(pagos);
        return cond;
    }
}
```

Salida esperada:

```text
E600 en gDtipDE.gCamCond
Válido: true
CDC de 44 dígitos, dCodSeg de 9 dígitos
Total: 100000, IVA 10 %: 9090.91, base gravada: 90909.09
QR: true
Envío: APPROVED (0260)
```

Verificado contra el simulador el 2026-11-25, como el ejemplo de `queryRuc` (ver
«[Ejemplo: `queryRuc` contra el simulador](#ejemplo-queryruc-contra-el-simulador)»). `facturaContado`
y sus auxiliares son los que usa también el ejemplo de conciliación.

### Armar el documento con la entrada neutra (`api.extended`, PROVISIONAL)

Otra forma de armar el documento, sin tocar el grafo `Tg*`: el paquete `org.javabeanstack.sifen.api.extended` trae
tipos inmutables con *builder* (`Comprobante`, `Emisor`, `Receptor`, `Item`, `Pago`, `Credito`, `Transporte`,
`Vendedor`…) para la **factura, la autofactura, las notas de crédito y de débito y la nota de remisión con su
transporte** (el transporte también entra en la factura). La entrada no reemplaza al modelo: `toDocument(comprobante)`
la convierte al `DocumentoElectronico` de siempre, que sigue por el mismo camino (`validateDE`, `sign`, grabar,
`send`). `validate(comprobante)` convierte y valida en un paso, y devuelve los errores con la ruta de la entrada
(`items[0].cantidad`), no la del MT. Todo el paquete es **PROVISIONAL** (`@Provisional`):
puede cambiar dentro de `2.x`, con aviso (ver «[Estado](../README.md#estado)» en el README). La interfaz
completa, método por método, con el campo del MT y la regla de cada dato, está en el
[diseño de la entrada neutra](entrada_neutra.md).

**Idioma.** Los datos van en español (`razonSocial`, `precioUnitario`, `getMoneda()`) y las acciones de Java en
inglés, de una lista cerrada: `build()`, `create(...)`, `toDocument`, `validate`, los prefijos `get`/`is` y `pathOf`,
y en el gestor de eventos `beforeBuild`, `set` y `clear`.
Es una excepción acotada a `api.extended`: el resto de la librería sigue en inglés.

Lo que conviene saber antes de los ejemplos:

- **`build()` no valida ni lanza por el contenido.** Normaliza (ceros a la izquierda en la numeración, códigos del MT,
  fechas llevadas a la hora de Asunción y sin fracciones de segundo, `trim()` de los textos, importes en texto, GTIN
  como texto) y pone los **valores por omisión**, que se ven en los getters: el DV que no se cargó, la moneda de un
  pago sin moneda, la proporción del IVA, la relevancia de la mercadería en la remisión. Lo que calcula la librería
  (totales, IVA, CDC, QR, fecha de firma) no está en los getters.
- **Importes con `BigDecimal`**, con dos atajos: `String` (`"2.5"`) y `long` (`2`). La escala se conserva tal como
  se cargó: `"10.00"` no es `"10"` en el XML.
- **Códigos**: cada método que recibe un enum de `core.types` tiene además una firma con el código del MT
  (`Integer`, o `String` en monedas y países). Un código que no existe, un número que no cabe, un importe en texto
  que no es un número, un importe o una cantidad de más de 18 dígitos enteros o más de 18 decimales significativos
  (también por la firma `BigDecimal`) y una fecha con el año fuera de 1 a 9999 **no lanzan**: son **valores no
  admitidos**. El getter devuelve `null`, el valor original queda en `getValoresNoAdmitidos()`, con la clave de su
  dato, y `validate` lo informa siempre como error.
- **`null` es «no cargado»**, igual que no llamar al método, y descarta lo cargado antes en ese dato. En un
  *builder* la última llamada gana; los métodos de lista (`item`, `documentoAsociado`, `cuota`, `entrega`…) acumulan.
- **Lo que la entrada no cubre** (compra pública, grupos sectoriales, `gCamGen`/`gCamCarg`, `gRespDE`, `gOblAfe`,
  `gRasMerc`, `gVehNuevo`, `dRucFus`) se completa con setters `Tg*` sobre lo que devuelve `toDocument`. Ver
  «[Advertencias](#advertencias-de-la-entrada-neutra)», más abajo: ese documento se valida con `validateDE`, no con
  `validate(comprobante)`.

Los ejemplos que siguen (ocho de lo básico y, en «Gestor de eventos de la entrada», tres del gestor) usan el simulador (sin red, sin SIFEN y sin el certificado real) y los datos ficticios
del emisor del certificado de prueba (`80123456`). **Cada bloque es, sin la cabecera de licencia, el texto de una
clase del módulo** (`sifen/src/test/java/org/javabeanstack/sifen/ejemplos/`), y `EjemplosEntradaNeutraTest` (los del gestor, `EjemplosGestorEntradaTest`) corre
cada `main` y compara su salida, línea por línea, con la «Salida esperada» de abajo. Los importes van con la firma
principal, `BigDecimal`. `FacturaEntradaEjemplo` define el emisor, el receptor y la factura base que reutilizan los
demás.

#### Factura

Factura contado en guaraníes, un ítem gravado al 10 %, receptor contribuyente: se arma, se valida, se firma y se
envía.

<!-- ejemplo-verificado: FacturaEntradaEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class FacturaEntradaEjemplo {

    /** Toda fecha del DE va en hora de Asunción. */
    static final ZoneId ASUNCION = ZoneId.of("America/Asuncion");
    /** En DEV la razón social del emisor lleva la leyenda del ambiente de pruebas. */
    static final String LEYENDA_EMISOR = "DE generado en ambiente de prueba - sin valor comercial ni fiscal";
    /** En DEV la descripción del primer ítem lleva la leyenda del ambiente de pruebas. */
    static final String LEYENDA_ITEM =
            "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA";

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {   // sim.config(): DEV contra el simulador
            Comprobante factura = factura("0000001")
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .build();                                  // normaliza y pone los valores por omisión; no valida
            System.out.println("DV calculado del emisor: " + factura.getEmisor().getDv());
            System.out.println("Moneda del pago (por omisión): " + factura.getPagos().get(0).getMoneda().name());

            ComprobanteValidado v = sifen.validate(factura);   // convierte y valida; no firma ni contacta a SIFEN
            System.out.println("Válida: " + v.isValida() + ", avisos: " + v.getAvisos().size());

            SignedDocument doc = sifen.sign(v.getDocumento()); // el mismo pipeline que con Tg*
            // GRABAR doc.getXml() y los demás datos ANTES de enviar (ver «Emisión en dos pasos»)
            System.out.println("CDC de " + doc.getCdc().length() + " dígitos");
            TgTotSub tot = doc.getDocument().getgTotSub();             // los totales los calcula la librería
            System.out.println("Total: " + tot.getdTotGralOpe() + ", IVA 10 %: " + tot.getdIVA10());

            SendResult r = sifen.send(doc);
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }

    /**
     * Factura contado en guaraníes con un ítem gravado al 10 %, sin la condición de la operación.
     * El código de seguridad no se carga: lo genera build().
     */
    static Comprobante.Builder factura(String numero) {
        return Comprobante.factura()
                .timbrado(12345678, LocalDate.of(2026, 1, 2))
                .numero("001", "001", numero)                  // también numero(1, 1, 1): completa los ceros
                .fechaEmision(ZonedDateTime.now(ASUNCION))     // cualquier zona: build() la lleva a hora de Asunción
                .tipoTransaccion(TTipTra.VENTA_MERCADERIA)
                .moneda(CMondT.PYG)
                .emisor(emisor())
                .receptor(receptor())
                .indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                .item(Item.create("ITEM-1", LEYENDA_ITEM)
                        .cantidad(new BigDecimal("2"))
                        .precioUnitario(new BigDecimal("50000"))
                        .iva10()                               // afectación gravada, tasa 10, proporción 100
                        .build());
    }

    /** El emisor: se arma una vez por empresa y se comparte entre documentos e hilos. */
    static Emisor emisor() {
        return Emisor.create()
                .ruc("80123456")                               // el RUC del certificado, sin DV
                .tipoContribuyente(TiTipCont.PERSONA_JURIDICA)
                .razonSocial(LEYENDA_EMISOR)
                .direccion("CALLE FICTICIA")
                .numeroCasa(123)
                .ubicacion(asuncion())
                .telefono("0210000000")
                .email("facturacion@example.com")
                .actividad("46900", "VENTA AL POR MAYOR NO ESPECIALIZADA")
                .build();                                      // sin dv(...): lo calcula build()
    }

    static Receptor receptor() {
        return Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                .tipoOperacion(TiTiOpe.B2B)
                .direccion("RUTA FICTICIA KM 1")
                .numeroCasa(0)
                .ubicacion(asuncion())
                .email("recepcion@example.com")
                .build();
    }

    static Ubicacion asuncion() {
        return Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)");
    }
}
```

Salida esperada:

```text
DV calculado del emisor: 5
Moneda del pago (por omisión): PYG
Válida: true, avisos: 0
CDC de 44 dígitos
Total: 100000, IVA 10 %: 9090.91
Envío: APPROVED (0260)
```

El DV del emisor y la moneda del pago no se cargaron: los puso `build()` y se leen en los getters. El código de
seguridad (`dCodSeg`) tampoco: lo genera `build()` (ver «[Advertencias](#advertencias-de-la-entrada-neutra)»).

#### Nota de remisión con transporte

La remisión no lleva moneda, condición de la operación ni totales. El transporte es un objeto propio con la salida,
las entregas, los vehículos y el transportista. Si el ítem no trae la relevancia de la mercadería, `build()` pone la
combinación «sin tolerancia» (tolerancia de quiebra, 0 y 0), que el getter muestra; si trae alguno de los tres
datos, no completa nada.

<!-- ejemplo-verificado: RemisionEntradaEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Transportista;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTTrans;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class RemisionEntradaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            LocalDate hoy = LocalDate.now(FacturaEntradaEjemplo.ASUNCION);

            Transporte transporte = Transporte.create(TiModTrans.TERRESTRE, TiRespFlete.EMISOR_FACTURA_ELECTRONICA)
                    .tipo(TiTTrans.PROPIO)
                    .traslado(hoy, hoy.plusDays(1))            // inicio y fin estimados del traslado
                    .salida(Local.create("CALLE FICTICIA", FacturaEntradaEjemplo.asuncion()).numeroCasa(123).build())
                    .entrega(Local.create("RUTA FICTICIA KM 1", FacturaEntradaEjemplo.asuncion()).numeroCasa(0).build())
                    .vehiculo(Vehiculo.create("CAMION", "TOYOTA").matricula("AAA000").build())
                    .transportista(Transportista.contribuyente("80123456", "EMPRESA FICTICIA S.A.")
                            .chofer("3456789", "CHOFER FICTICIO", "CALLE FICTICIA")   // documento, nombre y dirección
                            .domicilioFiscal("CALLE FICTICIA")
                            .build())
                    .build();

            Comprobante remision = Comprobante.notaRemision()  // sin moneda, sin condición y sin totales
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero("001", "001", "0000002")
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .infoFisco("Traslado de mercaderias de prueba")
                    .emisor(FacturaEntradaEjemplo.emisor())
                    .receptor(FacturaEntradaEjemplo.receptor())
                    .motivoTraslado(TiMotivTras.TRASLADO_POR_VENTAS)
                    .responsableEmision(TiRespEmiNR.EMISOR_FACTURA)
                    .kilometros(25)
                    .fechaFactura(hoy)                         // por ventas y sin documento asociado: la fecha de la factura
                    .transporte(transporte)
                    .item(Item.create("ITEM-1", FacturaEntradaEjemplo.LEYENDA_ITEM)
                            .cantidad(new BigDecimal("12"))    // en la remisión, sin precio ni IVA
                            .build())
                    .build();

            // Sin la relevancia de la mercadería, build() pone la de «sin tolerancia» en cada ítem de la remisión.
            Item item = remision.getItems().get(0);
            System.out.println("Relevancia: " + item.getRelevanciaMercaderia().name() + ", quiebra o merma: "
                    + item.getCantidadQuiebraMerma() + " / " + item.getPorcentajeQuiebraMerma());

            ComprobanteValidado v = sifen.validate(remision);
            System.out.println("Válida: " + v.isValida());
            SignedDocument doc = sifen.sign(v.getDocumento());
            SendResult r = sifen.send(doc);
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }
}
```

Salida esperada:

```text
Relevancia: TOLERANCIA_DE_QUIEBRA, quiebra o merma: 0 / 0
Válida: true
Envío: APPROVED (0260)
```

#### Autofactura

La autofactura lleva el vendedor (`Vendedor.noContribuyente(...)` o `Vendedor.extranjero(...)`) y el documento
asociado de tipo constancia. El receptor lo carga la aplicación: no se copia del emisor.

<!-- ejemplo-verificado: AutofacturaEntradaEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Vendedor;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class AutofacturaEntradaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // El receptor de la autofactura es el propio emisor: lo carga la aplicación, no se copia.
            Receptor receptor = Receptor.contribuyente("80123456", TiTipCont.PERSONA_JURIDICA, "EMPRESA FICTICIA S.A.")
                    .tipoOperacion(TiTiOpe.B2C)
                    .build();

            Comprobante autofactura = Comprobante.autofactura()
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero("001", "001", "0000003")
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .emisor(FacturaEntradaEjemplo.emisor())
                    .receptor(receptor)
                    .tipoTransaccion(TTipTra.COMPRA_PRODUCTOS)
                    .moneda(CMondT.PYG)
                    .vendedor(Vendedor.extranjero(TiTipDoc.PASAPORTE, "XK998877", "VENDEDOR EXTRANJERO FICTICIO")
                            .direccion("MERCADO FICTICIO DE ABASTO")
                            .numeroCasa(0)
                            .ubicacion(FacturaEntradaEjemplo.asuncion())
                            .lugarTransaccion("CAMINO FICTICIO", FacturaEntradaEjemplo.asuncion())
                            .build())
                    .item(Item.create("ITEM-1", FacturaEntradaEjemplo.LEYENDA_ITEM)
                            .cantidad(new BigDecimal("10"))
                            .precioUnitario(new BigDecimal("15000"))   // en la autofactura, sin IVA
                            .build())
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("150000")).build())
                    .documentoAsociado(DocumentoAsociado.constancia(TdTipCons.CONSTANCIA_NO_CONTRIBUYENTE))
                    .build();

            ComprobanteValidado v = sifen.validate(autofactura);
            System.out.println("Válida: " + v.isValida());
            SendResult r = sifen.send(sifen.sign(v.getDocumento()));
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }
}
```

Salida esperada:

```text
Válida: true
Envío: APPROVED (0260)
```

#### Nota de crédito desde la factura

`Comprobante.notaCredito(factura, cdc)` (y `notaDebito(factura, cdc)`) parte de la entrada de la factura y del CDC con
que se firmó (`SignedDocument.getCdc()`). Copia el emisor, el receptor, el tipo de impuesto, la moneda y el tipo de
cambio, y agrega el documento asociado con el CDC. **Nada más**: timbrado, numeración, fecha, motivo e ítems se
cargan. Si `factura` es `null` lanza `IllegalArgumentException`; si el CDC es nulo, el documento asociado queda sin
CDC y lo informa la validación (H004). Para derivar un ítem de la factura con otra cantidad se usa
`Item.create(item)`.

<!-- ejemplo-verificado: NotaDesdeFacturaEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class NotaDesdeFacturaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Comprobante factura = FacturaEntradaEjemplo.factura("0000004")
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .build();
            SignedDocument firmada = sifen.sign(sifen.toDocument(factura));
            // GRABAR firmada.getXml() y su CDC; la aplicación los guarda junto con la venta
            sifen.send(firmada);

            // La nota copia de la factura el emisor, el receptor, el tipo de impuesto, la moneda y el tipo de cambio,
            // y agrega el documento asociado con el CDC. Lo demás se carga.
            Comprobante nota = Comprobante.notaCredito(factura, firmada.getCdc())
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero("001", "001", "0000005")
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .motivo(TiMotEmi.DEVOLUCION)
                    .item(Item.create(factura.getItems().get(0))   // nota parcial: un ítem de la factura, otra cantidad
                            .cantidad(new BigDecimal("1"))
                            .build())
                    .build();
            // Nota total: Comprobante.notaCredito(factura, cdc).items(factura.getItems())
            System.out.println("Asociada al CDC de la factura: "
                    + nota.getDocumentosAsociados().get(0).getCdc().equals(firmada.getCdc()));
            System.out.println("Mismo emisor y receptor: " + (nota.getEmisor() == factura.getEmisor()
                    && nota.getReceptor() == factura.getReceptor()));

            ComprobanteValidado v = sifen.validate(nota);
            System.out.println("Válida: " + v.isValida());
            SendResult r = sifen.send(sifen.sign(v.getDocumento()));
            System.out.println("Envío: " + r.getStatus() + " (" + r.getResponseCode() + ")");
        }
    }
}
```

Salida esperada:

```text
Asociada al CDC de la factura: true
Mismo emisor y receptor: true
Válida: true
Envío: APPROVED (0260)
```

#### Contado en efectivo por el total: `contadoEfectivo()`

`contadoEfectivo()` marca la operación como contado con un solo pago en efectivo, por el total que calcula la
librería al convertir (con el redondeo y la comisión). `getPagos()` queda vacía: el pago lo arma `toDocument`.

<!-- ejemplo-verificado: ContadoEfectivoEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class ContadoEfectivoEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Comprobante factura = FacturaEntradaEjemplo.factura("0000006")
                    .contadoEfectivo()                         // un pago en efectivo por el total, que calcula la librería
                    .build();
            System.out.println("Contado en efectivo: " + factura.isContadoEfectivo()
                    + ", pagos cargados: " + factura.getPagos().size());

            DocumentoElectronico de = sifen.toDocument(factura);
            BigDecimal monto = de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).getdMonTiPag();
            System.out.println("Monto del pago: " + monto);

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
            SignedDocument doc = sifen.sign(v.getDocumento());
            System.out.println("Igual al total firmado: "
                    + (monto.compareTo(doc.getDocument().getgTotSub().getdTotGralOpe()) == 0));
        }
    }
}
```

Salida esperada:

```text
Contado en efectivo: true, pagos cargados: 0
Monto del pago: 100000
Válida: true
Igual al total firmado: true
```

- Si el total no se puede calcular (un ítem sin precio, una entrada sin ítems), el pago queda **sin monto** y lo
  informa la validación (JBS-E-32); `toDocument` no lanza. En la remisión no hay totales y lo informa E600a.
- Con tipo de cambio por ítem no hay un cambio único para el pago: se usa `contado(Pago)`.
- El error de ese pago sale con la ruta `pagos[0].monto`, aunque `getPagos()` esté vacía: es el pago que armó la
  librería.

#### Cuotas generadas

`Credito.enCuotas(cantidad, total, primerVencimiento, periodicidad)` reparte el total en cuotas iguales con los
decimales de la moneda de las cuotas (0 en guaraníes, 2 en las demás), truncadas, y deja el resto en la última; los
vencimientos se cuentan desde el primero (mensual desde el 31/01 da 31/01, 28/02 y 31/03). Las cuotas las resuelve
`Comprobante.build()`, porque dependen de la moneda: se leen en `comprobante.getCredito()`, no en el `Credito` suelto.

<!-- ejemplo-verificado: CuotasGeneradasEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Cuota;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class CuotasGeneradasEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // 3 cuotas por 100.000, la primera el 31/01 y después una por mes. build() las reparte con los
            // decimales de la moneda (0 en guaraníes) y deja el resto en la última.
            Credito credito = Credito.enCuotas(3, new BigDecimal("100000"), LocalDate.of(2027, 1, 31), Period.ofMonths(1))
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000007")
                    .credito(credito)                          // sin entrega inicial
                    .build();

            Credito resuelto = factura.getCredito();          // el del comprobante, ya con las cuotas
            System.out.println("Cuotas: " + resuelto.getCantidadCuotas());
            for (Cuota c : resuelto.getCuotas()) {
                System.out.println(c.getMonto() + " vence el " + c.getVencimiento());
            }

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
        }
    }
}
```

Salida esperada:

```text
Cuotas: 3
33333 vence el 2027-01-31
33333 vence el 2027-02-28
33334 vence el 2027-03-31
Válida: true
```

- `cantidadCuotas(n)` solo declara `dCuotas`; no cambia cuántas se generan. Las cuotas agregadas a mano con
  `cuota(...)` van después de las generadas.
- Si falta el total, el primer vencimiento o la periodicidad, la cantidad es menor que 1 o una fecha queda fuera de
  rango, no se genera ninguna cuota y lo informa la validación (E644, E650). Más de 999 cuotas es un valor no
  admitido.
- Un `Credito` ya leído de una entrada está resuelto para ese documento: reusado en otra entrada no regenera sus
  cuotas. Para otro documento se arma de nuevo.

#### Carga con los códigos del MT

Cuando los datos vienen de las tablas de la aplicación como códigos, no hace falta pasarlos a enums: cada método
tiene la firma del código. Un código que no existe no frena el `build()`: queda como valor no admitido.

<!-- ejemplo-verificado: CodigosPrimitivosEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class CodigosPrimitivosEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // Los códigos del MT tal como vienen de las tablas de la aplicación: Integer o String.
            Integer tipoTransaccion = 1;                       // venta de mercadería
            String moneda = "pyg";                             // por el nombre, sin distinguir mayúsculas
            Integer condicionAnticipo = null;                  // una variable nula es «no cargado»
            Integer unidadMedida = 77;                         // unidad
            Integer afectacionIva = 1;                         // gravado

            Comprobante.Builder b = Comprobante.factura()
                    .timbrado(12345678, LocalDate.of(2026, 1, 2))
                    .numero(1, 1, 8)                           // "001", "001", "0000008"
                    .fechaEmision(ZonedDateTime.now(FacturaEntradaEjemplo.ASUNCION))
                    .tipoTransaccion(tipoTransaccion)
                    .moneda(moneda)
                    .condicionAnticipo(condicionAnticipo)      // condicionAnticipo(null) no compila: es ambiguo
                    .emisor(FacturaEntradaEjemplo.emisor())
                    .receptor(Receptor.contribuyente("80654321", 2, "CLIENTE FICTICIO S.A.")   // 2: persona jurídica
                            .tipoOperacion(1)                  // B2B
                            .direccion("RUTA FICTICIA KM 1")
                            .numeroCasa(0)
                            .ubicacion(Ubicacion.create(1, 1, "ASUNCION (DISTRITO)"))   // departamento 1: capital
                            .build())
                    .indicadorPresencia(1)                     // operación presencial
                    .item(Item.create("ITEM-1", FacturaEntradaEjemplo.LEYENDA_ITEM)
                            .unidadMedida(unidadMedida)
                            .cantidad(new BigDecimal("2"))
                            .precioUnitario(new BigDecimal("50000"))
                            .afectacionIva(afectacionIva)
                            .tasaIva(new BigDecimal("10"))     // la proporción 100 la pone build() con la afectación 1
                            .build())
                    .contado(Pago.create(1).monto(new BigDecimal("100000")).build());   // 1: efectivo

            Comprobante factura = b.build();
            System.out.println("Tipo de transacción: " + factura.getTipoTransaccion().name()
                    + ", moneda: " + factura.getMoneda().name());
            System.out.println("Válida: " + sifen.validate(factura).isValida());

            // Un código que no existe no lanza: el getter devuelve null y el valor queda como no admitido.
            Comprobante conError = b.tipoTransaccion(99).build();  // en un builder la última llamada gana
            System.out.println("Tipo de transacción: " + conError.getTipoTransaccion()
                    + ", no admitidos: " + conError.getValoresNoAdmitidos());
            ComprobanteValidado v = sifen.validate(conError);
            for (ErrorComprobante e : v.getErrores()) {
                System.out.println(e.getRuta() + (e.isValorNoAdmitido() ? " (no admitido: " + e.getValor() + ")"
                        : " (" + e.getError().getCode() + ")") + ": " + e.getMensaje());
            }
        }
    }
}
```

Salida esperada:

```text
Tipo de transacción: VENTA_MERCADERIA, moneda: PYG
Válida: true
Tipo de transacción: null, no admitidos: {tipoTransaccion=99}
tipoTransaccion (D011): Falta el tipo de transacción.
tipoTransaccion (no admitido: 99): El valor «99» no se puede cargar en este dato: no es un código de la tabla del manual técnico, no es un número válido o está fuera del rango admitido.
```

Un dato obligatorio con un valor no admitido da **dos errores** sobre la misma ruta: el de la regla que dice que
falta (acá, D011) y el del valor no admitido, con el valor original. En un dato opcional, solo el segundo.

#### Validar con la ruta de la entrada: `validate`

`validate(comprobante)` es `toDocument` seguido de `validateDE`, con los errores traducidos a la ruta de la entrada y
con los valores no admitidos al final. No firma, no contacta a SIFEN y no lanza por el contenido. El documento
convertido está en `getDocumento()`, listo para `sign` si `isValida()`.

<!-- ejemplo-verificado: ValidacionEntradaEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class ValidacionEntradaEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Comprobante.Builder b = FacturaEntradaEjemplo.factura("0000009")
                    .indicadorPresencia(99)                    // no es un código de la tabla: valor no admitido
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto("100.000").build());   // "100.000" es cien

            // 1) Validar antes de numerar en firme: no firma, no contacta a SIFEN y no lanza por el contenido.
            ComprobanteValidado v = sifen.validate(b.build());
            System.out.println("Válida: " + v.isValida());
            for (ErrorComprobante e : v.getErrores()) {       // la ruta es la de la entrada
                String causa = e.isValorNoAdmitido() ? "no admitido: " + e.getValor() : e.getError().getCode();
                System.out.println("Error en " + e.getRuta() + " (" + causa + "): " + e.getMensaje());
            }
            for (ErrorComprobante a : v.getAvisos()) {        // los avisos no impiden firmar: hay que revisarlos
                System.out.println("Aviso en " + a.getRuta() + " (" + a.getError().getCode() + "): " + a.getMensaje());
            }

            // 2) Corregir y volver a validar; recién entonces se numera en firme y se firma.
            b.indicadorPresencia(TiIndPres.OPERACION_PRESENCIAL)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build());   // reemplaza
            v = sifen.validate(b.build());
            System.out.println("Válida: " + v.isValida() + ", avisos: " + v.getAvisos().size());
            SignedDocument doc = sifen.sign(v.getDocumento());
            System.out.println("Firmada: CDC de " + doc.getCdc().length() + " dígitos");
        }
    }
}
```

Salida esperada:

```text
Válida: false
Error en indicadorPresencia (JBS-E-02): Falta el indicador de presencia.
Error en indicadorPresencia (no admitido: 99): El valor «99» no se puede cargar en este dato: no es un código de la tabla del manual técnico, no es un número válido o está fuera del rango admitido.
Aviso en pagos (JBS-E-30): La suma de las formas de pago no coincide con el total a pagar.
Válida: true, avisos: 0
Firmada: CDC de 44 dígitos
```

- `getErrores()`: los errores de la validación (severidad `ERROR`), en su orden, y después un error por cada valor
  no admitido. `getAvisos()`: los avisos (`WARNING`), que no impiden firmar. `getValidacion()`: el
  `ValidationResult` de `validateDE`, tal cual.
- Cada `ErrorComprobante` trae `getRuta()` (la de la entrada; la del MT si el dato no tiene equivalente, como los
  totales), `getMensaje()`, `getError()` (el `ValidationError`, con el código; `null` en un valor no admitido),
  `isValorNoAdmitido()` y `getValor()` (el valor original, hasta 40 caracteres).
- `Comprobante.pathOf(ruta)` traduce cualquier ruta del MT a la de la entrada (`gDtipDE.gCamItem[2].dCantProSer` es
  `items[2].cantidad`); la tabla completa está en el [diseño](entrada_neutra.md).
- En el ejemplo, `"100.000"` cargó un pago de **cien** guaraníes: la validación lo deja pasar con el aviso JBS-E-30.
  Por eso hay que mirar los avisos.

#### Gestor de eventos de la entrada

Un **gestor de eventos** es un objeto opcional y externo que se asigna al *builder* con `gestor(...)`, al estilo de los
`onSetter` de los modelos de JavaBeanStack. `build()` lo llama **una vez**, con un solo evento, `beforeBuild`, sobre la
entrada ya normalizada y con sus valores por omisión. Sirve para limpiar o completar datos que llegan sucios de las
tablas de la aplicación sin tocar el armado. **Por omisión no hay ninguno**, y no hay uno global: sin gestor, `build()`
no cambia nada.

- **Lee todo**: `vista.getComprobante()` es la entrada completa, con objetos completos (el receptor con su ubicación, los
  ítems, los valores no admitidos). `vista.get(ruta)` da el valor actual de un campo del techo, con lo que el gestor ya
  escribió.
- **Escribe solo lo permitido**: `vista.set(ruta, texto)` y `vista.clear(ruta)` sobre los **15 campos del techo**
  (`PoliticaComprobante.getTecho()`), datos opcionales que no entran en el CDC ni en ningún cálculo: la información del
  emisor; el nombre de fantasía, los complementos de la dirección y la sucursal del emisor; el nombre de fantasía, la
  dirección, el número de casa, la ubicación, el teléfono, el celular, el correo y el código de cliente del receptor;
  y el teléfono de la salida y de cada entrega del transporte. Las rutas van con índice en la vista
  (`transporte.entregas[0].telefono`).
- **Tres campos solo se pueden vaciar**: el nombre de fantasía del emisor, el número de casa y la ubicación del
  receptor, porque SIFEN los coteja contra el RUC o contra sus tablas. Un gestor puede quitar un dato dudoso, pero no
  inventar uno que SIFEN vaya a rechazar.
- **En la remisión y en una operación con el exterior (B2F)** la dirección del receptor es obligatoria: no se vacía, ni
  su número de casa ni su ubicación.
- **Nada lanza**: lo que no se puede escribir (una ruta que no existe, un importe, el RUC, una fecha, un campo fuera de
  la política, un campo con un valor no admitido…) se ignora y queda anotado. Un gestor no sirve para esconder un valor
  no admitido: `validate` lo sigue informando.
- **Ajustes**: la librería compara antes y después y deja un `Ajuste` por campo en `comprobante.getAjustes()` (y en
  `ComprobanteValidado.getAjustes()`): `ASIGNADO`, `MODIFICADO`, `VACIADO`, `IGNORADO_NO_PERMITIDO` (con su motivo, un texto
  fijo sin valores) o `GESTOR_FALLIDO`. **Conviene registrarlos**: es lo que cambió el gestor. El `toString` de un ajuste
  solo muestra la ruta y el resultado, porque esos campos son datos de personas. Los ajustes no entran en `equals`.
- **La validación corre después**, sobre lo que quedó. El gestor no valida ni repite reglas.

**El gestor de la librería: `IGestorComprobante.flexible()`.** Vacía el teléfono y el celular del receptor si tienen un
carácter que no es de un teléfono (dígitos, espacio, `+`, `-`, `(` y `)`), y vacía la dirección, el número de casa y
la ubicación del receptor si hay dirección y no hay ciudad. Esta segunda regla es **más estricta que SIFEN**, que desde
la NT 003 acepta la dirección sin ciudad: es una elección de limpieza, y los tres ajustes lo dejan a la vista. Es todo
o nada: no actúa en la remisión ni en B2F, si la ubicación tiene un valor no admitido, ni si la política no deja vaciar
alguno de los tres.

<!-- ejemplo-verificado: GestorFlexibleEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class GestorFlexibleEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // Datos como llegan de una tabla: un teléfono que no es un teléfono y una dirección sin ciudad.
            Receptor receptor = Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                    .tipoOperacion(TiTiOpe.B2B)
                    .direccion("RUTA FICTICIA KM 1")
                    .numeroCasa(15)
                    .ubicacion(Ubicacion.create(TDepartamento.CAPITAL, 1, "ASUNCION (DISTRITO)", null, null))
                    .telefono("NO TIENE")
                    .celular("+595 (981) 123-456")
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000009")
                    .receptor(receptor)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .gestor(IGestorComprobante.flexible())     // sin gestor, build() no cambia nada
                    .build();

            for (Ajuste a : factura.getAjustes()) {           // lo que cambió el gestor: conviene registrarlo
                System.out.println(a.getRuta() + ": " + a.getResultado());
            }
            System.out.println("Celular: " + factura.getReceptor().getCelular());
            System.out.println("Dirección del receptor cargado: " + receptor.getDireccion());   // no cambia

            ComprobanteValidado v = sifen.validate(factura);   // valida lo que quedó
            System.out.println("Válida: " + v.isValida() + ", ajustes: " + v.getAjustes().size());
        }
    }
}
```

Salida esperada:

```text
receptor.telefono: VACIADO
receptor.direccion: VACIADO
receptor.numeroCasa: VACIADO
receptor.ubicacion: VACIADO
Celular: +595 (981) 123-456
Dirección del receptor cargado: RUTA FICTICIA KM 1
Válida: true, ajustes: 4
```

- El receptor que cargó la aplicación no cambia: la entrada lleva una instancia nueva, con los mismos DV, país y
  valores no admitidos. El código de seguridad es el mismo que sin gestor, así que el CDC no cambia.
- Un número de casa vaciado sale en el XML como `0`, que es «sin número»: es lo que escribe la librería siempre que no hay número de casa.

**Un gestor propio.** Se implementa `IGestorComprobante`. El contrato, que la librería no puede imponer: **sin estado**
(todo lo lee de la vista), **seguro entre hilos** (una instancia se comparte entre todos los documentos), **determinista**
(no usa la hora, el azar ni datos de afuera) y **sin efectos laterales** (no escribe en bases ni archivos, no llama a
servicios, no guarda la vista). Puede empezar llamando a `flexible()` y seguir.

<!-- ejemplo-verificado: GestorPropioEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;
import java.util.Locale;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.VistaComprobante;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class GestorPropioEjemplo {

    /** Sin estado: todo lo que necesita lo lee de la vista. Una instancia sirve para todos los documentos e hilos. */
    static final class GestorDeLaEmpresa implements IGestorComprobante {
        @Override
        public void beforeBuild(VistaComprobante vista) {
            IGestorComprobante.flexible().beforeBuild(vista);   // primero, la limpieza de la librería
            Receptor r = vista.getComprobante().getReceptor();     // el comprobante completo, solo para leer
            if (r != null && vista.get("receptor.codigoCliente") == null) {
                vista.set("receptor.codigoCliente", "RUC-" + r.getRuc());                // asigna
            }
            Object email = vista.get("receptor.email");        // el valor actual, con lo ya escrito
            if (email != null) {
                vista.set("receptor.email", email.toString().toLowerCase(Locale.ROOT));   // modifica
            }
            vista.set("receptor.razonSocial", "OTRO NOMBRE");  // fuera del techo: se ignora y se anota
        }
    }

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            Receptor receptor = Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                    .tipoOperacion(TiTiOpe.B2B)
                    .email("Recepcion@Example.COM")
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000010")
                    .receptor(receptor)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .gestor(new GestorDeLaEmpresa())
                    .build();

            for (Ajuste a : factura.getAjustes()) {
                System.out.println(a.getRuta() + ": " + a.getResultado()
                        + (a.getMotivo() == null ? "" : " (" + a.getMotivo() + ")"));
            }
            System.out.println("Código de cliente: " + factura.getReceptor().getCodigoCliente());
            System.out.println("Correo: " + factura.getReceptor().getEmail());
            System.out.println("Razón social: " + factura.getReceptor().getRazonSocial());

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
        }
    }
}
```

Salida esperada:

```text
receptor.codigoCliente: ASIGNADO
receptor.email: MODIFICADO
receptor.razonSocial: IGNORADO_NO_PERMITIDO (La ruta está fuera del techo: la librería no deja modificar este dato.)
Código de cliente: RUC-80654321
Correo: recepcion@example.com
Razón social: CLIENTE FICTICIO S.A.
Válida: true
```

- Varias escrituras sobre un campo dejan un solo ajuste, con el efecto neto; si al final el valor es el de antes, ninguno.
- Los ajustes van en el orden de la primera escritura de cada campo; en un campo, primero lo aplicado y después lo
  ignorado.
- **Si el gestor lanza** cualquier excepción, `build()` no lanza: se descarta todo lo que había escrito, la entrada
  queda como se cargó y queda un único ajuste `GESTOR_FALLIDO`, con la clase de la excepción y sin su mensaje. Al log va
  una línea en `WARN` con la clase del gestor y la de la excepción; el mensaje y la traza, en `DEBUG`, porque pueden
  traer datos de personas.
- Un gestor no debe llamar a `build()` de un *builder* que lo tenga asignado: es una recursión sin fin.

**La política: qué puede escribir el gestor en un documento.** `PoliticaComprobante` elige dentro del techo: `campo(ruta)`
permite todo lo que el techo deja hacer con esa ruta y `campoSoloVaciado(ruta)`, solo vaciar. Empieza vacía con
`create()`; sin política, o con `politica(null)`, rige `PoliticaComprobante.todoElTecho()`. Es inmutable: se arma una vez y
se comparte. Las rutas de la política van con `[]` en las listas (`transporte.entregas[].telefono`). Una ruta que no es
del techo al armarla es un **error de uso** y lanza `IllegalArgumentException` con el método, la ruta y la lista del
techo: conviene que falle al arrancar, no en silencio en cada documento.

<!-- ejemplo-verificado: PoliticaComprobanteEjemplo.java -->
```java
package org.javabeanstack.sifen.ejemplos;

import java.math.BigDecimal;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.PoliticaComprobante;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.simulator.SifenSimulator;

public class PoliticaComprobanteEjemplo {

    /** Solo limpieza: el gestor puede vaciar el contacto y la dirección del receptor, y nada más. Se arma una vez. */
    static final PoliticaComprobante SOLO_LIMPIEZA = PoliticaComprobante.create()
            .campoSoloVaciado("receptor.telefono")
            .campoSoloVaciado("receptor.celular")
            .campoSoloVaciado("receptor.direccion")
            .campo("receptor.numeroCasa")              // en el techo solo se vacía: campo(...) permite eso
            .campo("receptor.ubicacion")
            .build();

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            IGestorComprobante gestor = vista -> {
                IGestorComprobante.flexible().beforeBuild(vista);
                vista.set("receptor.email", "otro@example.com");   // la política no lo incluye
                vista.set("receptor.telefono", "021 000000");      // la política solo deja vaciarlo
            };
            Receptor receptor = Receptor.contribuyente("80654321", TiTipCont.PERSONA_JURIDICA, "CLIENTE FICTICIO S.A.")
                    .tipoOperacion(TiTiOpe.B2B)
                    .direccion("RUTA FICTICIA KM 1")                // sin ubicación: no hay ciudad
                    .telefono("S/N")
                    .email("recepcion@example.com")
                    .build();
            Comprobante factura = FacturaEntradaEjemplo.factura("0000011")
                    .receptor(receptor)
                    .contado(Pago.create(TiTiPago.EFECTIVO).monto(new BigDecimal("100000")).build())
                    .gestor(gestor)
                    .politica(SOLO_LIMPIEZA)                   // sin política rige todo el techo
                    .build();

            for (Ajuste a : factura.getAjustes()) {
                System.out.println(a.getRuta() + ": " + a.getResultado()
                        + (a.getMotivo() == null ? "" : " (" + a.getMotivo() + ")"));
            }
            System.out.println("Correo: " + factura.getReceptor().getEmail());

            try {
                PoliticaComprobante.create().campo("receptor.ruc");  // fuera del techo: error de uso, al armarla
            } catch (IllegalArgumentException x) {
                System.out.println("receptor.ruc en la política: " + x.getClass().getSimpleName());
            }

            ComprobanteValidado v = sifen.validate(factura);
            System.out.println("Válida: " + v.isValida());
        }
    }
}
```

Salida esperada:

```text
receptor.telefono: VACIADO
receptor.telefono: IGNORADO_NO_PERMITIDO (La política solo permite vaciar este campo.)
receptor.direccion: VACIADO
receptor.email: IGNORADO_NO_PERMITIDO (La política no permite modificar este campo.)
Correo: recepcion@example.com
receptor.ruc en la política: IllegalArgumentException
Válida: true
```

- `vista.isPermitido(ruta)` dice si un `set` con un texto se aplicaría ahora (con la política, el objeto cargado y sin
  valor no admitido). Para vaciar no hay consulta: se llama a `clear` y, si no se puede, queda anotado.
- `clear(ruta)`, `set(ruta, null)` y `set(ruta, "   ")` son lo mismo: un vaciado.
- Vaciar un campo que ya está vacío pasa igual por los controles: con una política que no lo permite, o en
  la remisión y en una operación con el exterior, deja un ajuste `IGNORADO_NO_PERMITIDO`; si el vaciado se
  puede, no deja ajuste, porque el campo no cambió.
- `Comprobante.notaCredito(factura, cdc)` y `notaDebito(factura, cdc)` no copian el gestor ni la política; copian el
  receptor de la factura ya construida, como lo dejó su gestor.
- El gestor y la política no están en el contrato estable: son PROVISIONALES, como todo `api.extended`. El lector de la
  política desde XML todavía no existe.

#### Advertencias de la entrada neutra

| Caso | Qué pasa | Qué se hace |
|---|---|---|
| El código de seguridad (`dCodSeg`) | Si no se carga `codigoSeguridad(...)`, **cada `build()` genera otro**, y con él otro CDC. Convertir varias veces la misma entrada no lo cambia | Guardar la entrada ya construida, o fijar el código si se la vuelve a armar |
| `null` literal en un método con varias firmas (`moneda(null)`, `indicadorPresencia(null)`) | No compila, por ambigüedad entre las firmas | No llamar al método, o pasar una variable tipada (`Integer codigo = null`) |
| `"100.000"` en un importe | Es **cien**, con tres decimales: el punto es el separador decimal | Sin separador de miles; para enteros, el atajo `long` o `new BigDecimal("100000")` |
| `"1.000,50"` o `"abc"` en un importe | No lanza: queda como valor no admitido y `validate` lo informa | Punto decimal y sin separador de miles |
| Un importe o una cantidad de más de 18 dígitos enteros o más de 18 decimales significativos, o una fecha con año fuera de 1 a 9999 | Valor no admitido, con la clave de su dato: no lanza, el getter devuelve `null` y `validate` lo informa como error. Vale también para la firma `BigDecimal`. Ningún dato del manual técnico admite tanto: el formato más ancho es N 1-15p(0-8) y las fechas van con el año en cuatro cifras (AAAA). Una fecha con hora se mide ya llevada a la hora de Asunción | Revisar el dato de origen: suele ser un error de tipeo (un vencimiento `20262`) o un importe mal escalado |
| Un dato de otro tipo de documento (un vendedor en una factura, el motivo de la nota en una factura, los datos de la factura en una nota) | La validación lo informa como **aviso** (E300a, E400a, E010a): la entrada queda válida y el dato **no sale en el XML** | **Revisar `getAvisos()`**, no solo `isValida()` |
| Un dato de la remisión en otro tipo de documento | Error E500a, solo: los campos de la remisión que faltan no se informan aparte, y el dato no se escribe en el XML (con transporte y el motivo de traslado 5, la factura tampoco lleva `dNuDespImp`) | Quitar el dato de la remisión, o emitir una remisión |
| Mezcla con `Tg*`: completar por setters `Tg*` lo que devolvió `toDocument` | `validate(comprobante)` vuelve a convertir la entrada y **no ve** lo agregado por `Tg*` | Validar ese mismo documento con `validateDE(documento)` y firmar ese documento |
| `contadoEfectivo()` y completar después por `Tg*` (otro ítem, la comisión) | El monto del pago quedó calculado al convertir: no se actualiza | Cargar todo por la entrada, o corregir `dMonTiPag` a mano |
| `toDocument` y después `sign`, sin `validate` | Un valor no admitido en un dato opcional sale sin ese dato | Usar `validate`, o mirar `getValoresNoAdmitidos()` |
| Un getter devuelve un valor que no se cargó | Es el valor por omisión que puso `build()`: lo que va a ir al XML | Cargar el dato para cambiarlo |
| Reutilizar objetos leídos de una entrada en otra (`factura.items(remision.getItems())`) | Los getters traen también los valores por omisión, que viajan como si se hubieran cargado: la relevancia de la mercadería de una remisión llega a la factura, donde la prohíbe JBS-E-75 | Armar los ítems de nuevo, o derivarlos con `Item.create(item)` desde el ítem original, no desde `getItems()` de otra entrada |
| `Item`, `Pago` o `Credito` leídos de la entrada no son el objeto que se pasó | `Comprobante.build()` guarda instancias nuevas cuando completa un valor que depende del documento; el original no cambia | Leer siempre desde la entrada (`comprobante.getItems()`) |
| Modificar la lista de un getter (`getItems().add(...)`) | `UnsupportedOperationException` de Java: la lista es inmodificable | Armar otra entrada con el *builder* |
| Un `Long` o un `Integer` nulo en un atajo `long` (`cantidad(entidad.getCantidad())`) | `NullPointerException` al llamar, por el *unboxing*, antes de entrar al método | Usar la firma `BigDecimal` o `String`, que admiten `null` |
| Una variable `short` en una firma `Integer`; un literal `int` en una firma `Long` (`constancia(tipo, 123, control)`) | No compila | Declararla `int` o `Integer`; escribir `123L` |
| Qué puede lanzar la entrada | Solo errores de uso: un argumento nulo en `notaCredito(factura, …)`, `notaDebito(factura, …)`, `Item.create(base)` y `ComprobanteValidado.create(…)` (`IllegalArgumentException` con el método, el parámetro, la causa y la corrección), y `toDocument(null)` o `validate(null)` (`SifenException` con `JBS-VAL-01`). Una falla interna no prevista del conversor sale como `JBS-INT-00` | Los datos del documento nunca lanzan: se leen en `validate` |
| Un gestor de eventos asignado y nadie mira los ajustes | Los cambios del gestor (un teléfono vaciado, una dirección quitada por `flexible()`) pasan sin que nadie los vea; un `GESTOR_FALLIDO` deja la entrada como se cargó | Registrar `getAjustes()` de cada entrada, o al menos los `IGNORADO_NO_PERMITIDO` y los `GESTOR_FALLIDO` |
| `flexible()` sobre un receptor con dirección, departamento y distrito, pero sin ciudad | Pierde la dirección entera (dirección, número de casa y ubicación), aunque SIFEN la habría aceptado desde la NT 003 | Si la dirección sin ciudad sirve, usar un gestor propio sin esa regla, o una política que no deje vaciar alguno de los tres (entonces esa regla de `flexible()` no actúa) |
| Una ruta que no es del techo en `PoliticaComprobante.Builder.campo(...)` o `campoSoloVaciado(...)` | `IllegalArgumentException`, al armar la política | Usar las rutas de `PoliticaComprobante.getTecho()`, con `[]` en las listas |

### Casos de facturación aprobados en SIFEN-test

Cómo se armaron **exportación, B2G, anticipo y nota de crédito parcial** en los documentos que SIFEN-test
**aprobó (0260)** en la batería de pruebas de la librería (2026-11-25). Cada caso parte del armado con `Tg*` de
«[Armar el documento: `DocumentoElectronico`](#armar-el-documento-documentoelectronico)»; acá va solo lo que cambia: el grupo y los campos del MT, y el accesor que los carga.

- Los fragmentos salen del catálogo de casos de la librería (`CasosFase12` y `CasosDePrueba`, en
  `sifen/src/test/java/org/javabeanstack/sifen/test/casos/`), que compila y corre en la suite. Usan datos
  ficticios. **No** llevan la marca de ejemplo verificado, porque no son programas completos.
- Lo que no figura acá no tiene un envío aprobado. Cada caso se cita por su número (DE-34, OP-30…), el mismo
  con que figura en ese catálogo.
- Son resultados del **ambiente de pruebas**. Producción puede validar más: cada caso dice lo que
  SIFEN-test no comprobó.

#### Exportación

El MT v150 reserva el tipo «Factura electrónica de exportación» (`iTiDE` 2) como «Futuro». La NT 007 manda
emitir una **factura electrónica común** (`iTiDE` 1) a un receptor del exterior, con los datos de la
exportación en `dInfoFisc`. Aprobados: bienes (caso DE-34) y servicios (caso DE-35).

| Grupo del MT | Campos | Qué se carga |
|---|---|---|
| B `gOpeDE` | B006 `dInfoFisc` | Texto libre con los datos de la NT 007, en su orden: tipo de operación, condición de negociación, país de destino, empresa fletera o exportador, agente de transporte, instrucciones de pago, conocimiento de embarque y manifiesto. Con flete fluvial, también la barcaza y el bien transportado |
| C `gTimb` | C002 `iTiDE` | 1, factura electrónica |
| D1 `gOpeCom` | D011 `iTipTra`; D015 `cMoneOpe`, D017 `dCondTiCam`, D018 `dTiCam` | Bienes: 1 (venta de mercadería). Servicios: 2 (prestación de servicios). Moneda extranjera (los dos casos, USD) con tipo de cambio global |
| D3 `gDatRec` | D201 `iNatRec`, D202 `iTiOpe`, D203 `cPaisRec`, D208 `iTipIDRec`, D209 `dDTipIDRec`, D210 `dNumIDRec`, D213 `dDirRec` | No contribuyente (2), operación **B2F** (4), el país de destino (distinto de PRY; si no, 1320), tipo de documento 9 «Otro» con la descripción «Identificación tributaria» y el número fiscal del comprador. La **dirección es obligatoria** (1318). Sin departamento ni ciudad |
| E7 `gCamCond` | `iCondOpe` y sus grupos | Bienes: crédito a plazo (`iCondCred` 1 con `dPlazoCre`). Servicios: contado por transferencia (`iTiPago` 5) en USD, con `dTiCamTiPag` |
| E8 `gCamItem` | E731 `iAfecIVA`; en bienes, `dNCM` y `cPaisOrig` | Exento (3), con proporción y tasa en 0. En bienes, el código NCM y el país de origen |
| E10 `gTransp` (solo bienes) | E903 `iModTrans`, E905 `iRespFlete`, E906 `cCondNeg`, E907 `dNuManif`, E909 y E910 (fechas), E911 `cPaisDest` | Modalidad (2, fluvial), responsable del flete, condición de negociación de la tabla de Incoterms (FOB), número de manifiesto, inicio y fin del traslado y país de destino |
| G1 `gCamCarg` (solo bienes) | unidad y total de peso y de volumen | Peso y volumen de la carga |

```java
// Receptor del exterior (D3)
TgDatRec rec = new TgDatRec();
rec.setiNatRec(TiNatRec.NO_CONTRIBUYENTE);
rec.setiTiOpe(TiTiOpe.B2F);
rec.setcPaisRec(PaisType.BRA);                        // el país de destino, nunca PRY
rec.setiTipIDRec(TiTipDocRec.OTRO);
rec.setdDTipIDRec("Identificación tributaria");
rec.setdNumIDRec("12345678000190");                   // número fiscal del comprador (ficticio)
rec.setdNomRec("IMPORTADORA FICTICIA LTDA");
rec.setdDirRec("RUA FICTICIA 100");                   // obligatoria en B2F
rec.setdNumCasRec(100);                               // sin departamento ni ciudad

// Datos de la NT 007 y moneda (B006, D1)
de.getgOpeDE().setdInfoFisc(ExportInfo.builder()       // desde la 2.3.0; antes, el texto se armaba a mano
        .operationType("Exportación").tradeTerm("FOB").destinationCountry("Brasil")
        .carrierOrExporter("TRANSPORTADORA FICTICIA S.A.").transportAgent("AGENTE FICTICIO S.A.")
        .paymentInstructions("Transferencia a 30 días").cargoManifest("MANIF-0001").build().toText());
TgOpeCom com = de.getgDatGralOpe().getgOpeCom();
com.setiTipTra(TTipTra.VENTA_MERCADERIA);             // servicios: PRESTACION_SERVICIOS
com.setcMoneOpe(CMondT.USD);
com.setdCondTiCam(TdCondTiCam.GLOBAL);
com.setdTiCam(new BigDecimal("7300.25"));

// Ítem exento, con NCM y país de origen (E8)
it.setcUniMed(TcUniMed.kg);
it.setdNCM(12019000);
it.setcPaisOrig(PaisType.PRY);
TgCamIVA iva = new TgCamIVA();
iva.setiAfecIVA(TiAfecIVA.EXENTO);
iva.setdPropIVA(BigDecimal.ZERO);
iva.setdTasaIVA(BigDecimal.ZERO);
it.setgCamIVA(iva);

// Crédito a plazo (E7)
TgCamCond cond = new TgCamCond();
cond.setiCondOpe(TiCondOpe.CREDITO);
TgPagCred cred = new TgPagCred();
cred.setiCondCred(TiCondCred.PLAZO);
cred.setdPlazoCre("30 dias");
cond.setgPagCred(cred);
de.getgDtipDE().setgCamCond(cond);

// Transporte y carga, solo en bienes (E10, G1)
TgTransp tr = new TgTransp();
tr.setiModTrans(TiModTrans.FLUVIAL);
tr.setiRespFlete(TiRespFlete.RECEPTOR_FACTURA_ELECTRONICA);
tr.setcCondNeg(TcCondNeg.FOB);
tr.setdNuManif("MANIF-0001");
tr.setdIniTras(LocalDate.of(2026, 11, 24));
tr.setdFinTras(LocalDate.of(2026, 12, 5));
tr.setcPaisDest(PaisType.BRA);
de.getgDtipDE().setgTransp(tr);
TgCamCarg carga = new TgCamCarg();
carga.setcUniMedTotPes(TcUniMed.kg);
carga.setdTotPesMerc(BigInteger.valueOf(25000));
carga.setcUniMedTotVol(TcUniMed.M3);
carga.setdTotVolMerc(BigInteger.valueOf(32));
TgCamGen gen = new TgCamGen();
gen.setgCamCarg(carga);
de.setgCamGen(gen);
```

**El texto de `dInfoFisc`** (desde la 2.3.0, provisional): lo arma `ExportInfo`
(`org.javabeanstack.sifen.api.extended`), para que cada aplicación no repita el orden ni los rótulos de la NT 007.
`toText()` escribe cada dato como «Rótulo: valor», en el orden de la nota, separados por punto y espacio y en **una
sola línea**; el dato que no se carga no sale. Lo que la nota no pide va al final, en «Otros»: `other(texto)` para el
texto libre y `other(rótulo, valor)`, que acumula. Los saltos de línea quedan en un espacio y los caracteres que el
XML no admite se quitan. SIFEN admite 3000 caracteres (`ExportInfo.MAX_LENGTH`): si el texto pasa, `toText()` lanza
`IllegalStateException`; `getLength()` dice cuánto mide sin lanzar, para avisarlo antes. La clase no decide qué datos
son obligatorios: SIFEN-test no controla el contenido, y exigirlos es de la aplicación.

- También aprobó la **nota de remisión por exportación** al mismo receptor (caso DE-59): motivo 3 en
  `iMotEmiNR`, con `cCondNeg` y `cPaisDest` en `gTransp` y la dirección del receptor.
- Sin la validación previa, SIFEN-test rechazó un receptor B2F con país Paraguay (1320) y uno sin
  dirección (1318). La validación previa los frena antes con `D203` y `D213`.
- **Lo que SIFEN-test no comprobó**: no le pidió nada al emisor (por ejemplo, estar registrado como
  exportador) ni cruzó el número fiscal del comprador. No hay un XML de exportación aprobado en producción
  para comparar.

#### Gobierno (B2G)

El receptor es un contribuyente (`iNatRec` 1, con RUC y dígito verificador) y la operación es B2G: D202
`iTiOpe` 3. Aprobaron las dos formas de informar la contratación:

| Forma | Grupo del MT | Campos |
|---|---|---|
| Con compras públicas (caso DE-15) | E1.1 `gCompPub`, dentro de `gCamFE`; y en cada ítem, E704 y E705 | E021 `dModCont` (A 2), E022 `dEntCont` (N 5), E023 `dAnoCont` (N 2), E024 `dSecCont` (N 7) y E025 `dFeCodCont`, que no puede ser posterior a la emisión (1402). Por ítem: `dDncpG` (A 8) y `dDncpE` (A 3-4) |
| Sin `gCompPub` (caso DE-33) | E9.5 `gGrupAdi`, dentro de `gCamEsp` | `dCodConDncp` (A 1-30, NT 020). Desde la NT 026, `gCompPub` y los dos códigos por ítem son opcionales |

```java
rec.setiTiOpe(TiTiOpe.B2G);                           // receptor contribuyente, con RUC y DV

// Con compras públicas
TgCompPub pub = new TgCompPub();
pub.setdModCont("CD");
pub.setdEntCont(12345);
pub.setdAnoCont((short) 26);
pub.setdSecCont("0000001");
pub.setdFeCodCont(LocalDate.of(2026, 1, 15));         // no posterior a dFeEmiDE
de.getgDtipDE().getgCamFE().setgCompPub(pub);
it.setdDncpG("12345678");                             // en cada ítem
it.setdDncpE("1234");

// Sin gCompPub: el código de contratación en gGrupAdi
TgGrupAdi adi = new TgGrupAdi();
adi.setdCodConDncp("DNCP-2026-000123");
TgCamEsp esp = new TgCamEsp();
esp.setgGrupAdi(adi);
de.getgDtipDE().setgCamEsp(esp);
```

- `dDncpG` se completa con ceros a la izquierda hasta 8; `dDncpE` **no** se completa: se carga con sus 3
  o 4 caracteres.
- No cargar `dCodConDncp` y `dSalAnt` en el mismo `gGrupAdi`: la librería los escribe en un orden
  distinto del XSD vigente. Ningún caso aprobado los lleva juntos.
- **Lo que SIFEN-test no comprobó**: los dos casos fueron con códigos de contratación ficticios y con un
  receptor que no es un organismo del Estado. El 0260 prueba la estructura; no prueba que SIFEN cruce los
  códigos con la DNCP ni el RUC con el registro de organismos.

#### Anticipo

Son dos documentos: la **factura de anticipo** y, después, la **factura final**, que lo aplica y la cita.
Aprobados: en guaraníes, anticipo por ítem con cantidad 2 y anticipo global (casos DE-30, DE-31 y DE-32);
en USD, anticipo por ítem con cantidad 1 y una nota de crédito sobre la factura final (casos DE-36, DE-37 y
DE-38).

| Documento | Grupo del MT | Campos |
|---|---|---|
| Factura de anticipo | D1 `gOpeCom` | D011 `iTipTra` 9 (anticipo). El resto, como una factura común: contado, y en moneda extranjera con su tipo de cambio |
| Factura final | D1 `gOpeCom` | D019 `iCondAnt`: 2 si el anticipo se aplica por ítem, 1 si es global |
| | E8 `gCamItem` | En el ítem, el anticipo **por unidad**: `dAntPreUniIt` (por ítem) o `dAntGloPreUniIt` (global, en cada ítem). Y E719 `dCDCAnticipo` con el CDC de la factura de anticipo; si falta, `JBS-E-78` |
| | H `gCamDEAsoc` | H002 `iTipDocAso` 1 (electrónico) y H004 `dCdCDERef` con el CDC de la factura de anticipo |
| | E7 `gCamCond` | El pago va por el **saldo**: el total de los ítems menos el anticipo |

```java
// 1) Factura de anticipo
com.setiTipTra(TTipTra.ANTICIPO);

// 2) Factura final: 2.500,00 con 1.000,00 de anticipo aplicado por ítem
com.setiCondAnt(TiCondAnt.ANTICIPO_POR_ITEM);
it.getgValorItem().getgValorRestaItem().setdAntPreUniIt(new BigDecimal("1000.00"));   // por unidad
it.setdCDCAnticipo(cdcAnticipo);                      // CDC de la factura de anticipo ya aprobada
TgCamDEAsoc asociado = new TgCamDEAsoc();
asociado.setiTipDocAso(TiTipDocAso.ELECTRONICO);
asociado.setdCdCDERef(cdcAnticipo);
List<TgCamDEAsoc> asociados = new ArrayList<>();
asociados.add(asociado);
de.setgCamDEAsocList(asociados);
// el pago (gPaConEIni) va por 1.500,00

// Anticipo global: ANTICIPO_GLOBAL y, en cada ítem, setdAntGloPreUniIt(...) y setdCDCAnticipo(...)
```

- La factura final va en la **misma moneda** que la de anticipo. Una final en guaraníes que aplicaba un
  anticipo en USD fue rechazada con **2438**; la validación previa no lo ve, porque no conoce el otro
  documento.
- La factura de anticipo tiene que estar **aprobada** antes de firmar la final: su CDC va en dos lugares.
- Sin envío aprobado: la final en USD con cantidad mayor que 1 (solo sin red) y el anticipo global en USD.

#### Nota de crédito parcial

Una nota de crédito que devuelve **parte** de una factura. Aprobaron dos notas sucesivas sobre una misma
factura de tres ítems, hasta completar su total (casos DE-39 y DE-39b sobre DE-09).

| Grupo del MT | Campos | Qué se carga |
|---|---|---|
| C `gTimb` | C002 `iTiDE` | 5, nota de crédito electrónica |
| D1 `gOpeCom` | impuesto y moneda | Sin tipo de transacción. La **misma moneda** que la factura (2438 si no) |
| D3 `gDatRec` | — | El **mismo receptor** que la factura (2441 si no) |
| E5 `gCamNCDE` | `iMotEmi` | El motivo: 2, devolución, en los dos casos aprobados |
| E8 `gCamItem` | — | **Solo los ítems que se devuelven**, con su cantidad, su precio y la misma afectación de IVA que en la factura |
| H `gCamDEAsoc` | H002 `iTipDocAso`, H004 `dCdCDERef` | 1 (electrónico) y el CDC de la factura |

La nota de crédito no lleva `gCamFE` ni condición de la operación (`gCamCond`).

```java
timb.setiTiDE(TTiDE.NOTA_DE_CREDITO_ELECTRONICA);
TgCamNCDE nc = new TgCamNCDE();
nc.setiMotEmi(TiMotEmi.DEVOLUCION);
de.getgDtipDE().setgCamNCDE(nc);
de.getgDtipDE().getgCamItemList().add(itemDevuelto);  // solo lo que se devuelve
TgCamDEAsoc asociado = new TgCamDEAsoc();
asociado.setiTipDocAso(TiTipDocAso.ELECTRONICO);
asociado.setdCdCDERef(cdcFactura);                    // CDC de la factura aprobada
List<TgCamDEAsoc> asociados = new ArrayList<>();
asociados.add(asociado);
de.setgCamDEAsocList(asociados);
```

- **SIFEN acumula las notas de una factura.** Con una factura de 245.000, aprobó una nota por 110.000 y
  otra por 135.000; la tercera, que ya superaba el total, fue rechazada con **2417**. La librería no conoce
  las notas anteriores y la validación previa la acepta: **el saldo lo controla la aplicación**.
- También aprobaron: una nota de crédito sobre una **factura impresa** (H002 `iTipDocAso` 2 con el timbrado,
  el establecimiento, el punto, el número, el tipo y la fecha del documento impreso; caso DE-40); una en
  **USD** sobre una factura con anticipo (caso DE-38); y una al receptor nominado sobre una factura
  innominada ya nominada (caso DE-41).
- Rechazadas, como se esperaba: una nota de crédito **innominada** (1331; la validación previa la frena con
  `D208e`) y una nota sobre una **factura cancelada** (2404; la validación previa no lo ve). Ver
  «[Eventos](#eventos-cancel-invalidatenumbers-y-sendevents)», el aviso de la cancelación de una factura
  con nota de crédito.
- **Lo que SIFEN-test no comprobó**: la nota sobre la factura impresa fue con un timbrado preimpreso
  ficticio, que no cruzó con Marangatú.

#### Comisión (`dComi`)

`dComi` (F025) es el único total que carga la aplicación, y se carga **con el IVA incluido**:

```java
de.getgTotSub().setdComi(new BigDecimal("110000"));   // comisión de 100.000 más su IVA del 10 %
```

- La librería calcula `dIVAComi` (F026) como `dComi` / 11, con dos decimales, lo suma a `dTotIVA` y suma
  `dComi` a `dTotGralOpe`. El **pago** va por ese total, con la comisión.
- Caso aprobado en SIFEN-test (DE-62): un ítem de 1.100.000 al 10 % y `dComi` 110000 dan `dIVAComi`
  10000.00, `dTotIVA` 110000.00 y `dTotGralOpe` 1210000. El 0260 confirma esos valores; no confirma la
  fórmula, porque F026 no tiene una validación propia en el MT.
- En guaraníes se carga sin decimales: `dTotGralOpe` hereda la escala de `dComi`.
- En una **autofactura** la comisión no se informa: la librería no la escribe en el XML y la validación previa da el aviso `JBS-F-09` («En la autofactura no se informa la comisión: el dato cargado no se envía a SIFEN»).

#### Lo que no tiene un envío aprobado

Para que no se tome por probado lo que no lo está (estado al 2026-11-26):

- **Sectores.** Aprobó el rastreo de mercadería (`gRasMerc`, sin los datos del importador). El **ciclo con
  contrato** de `gGrupAdi` no aprobó, por la falla de SIFEN-test del aviso del 0100 repetido (más abajo).
  **Vehículo nuevo, energía eléctrica, seguros y supermercado** se probaron solo sin red.
- **Cilindrada de un vehículo nuevo**. En el XSD publicado por la DNIT el patrón de `dCilin` está
  escrito `/d`, que al pie de la letra solo admite el texto «/d»: un vehículo con cilindrada no valida
  contra ese XSD. No se envió ninguno, así que no se sabe si SIFEN aplica el patrón. La otra errata conocida
  del XSD (`dEntCont`, en `gCompPub`) SIFEN-test no la aplicó: el caso con compras públicas aprobó.
- **Conformidad después de un desconocimiento**. SIFEN-test registró (0600) los eventos del
  receptor que se le enviaron: notificación de recepción, conformidad parcial y total, disconformidad y
  desconocimiento. También registró una conformidad enviada **después** de un desconocimiento de la misma
  factura, donde el MT prevé el rechazo 4156: la aplicación no cuenta con ese rechazo.
- **Documentos grandes**: ver «Tamaño del documento», abajo.

### Tamaño del documento: qué está probado

El MT publica un máximo de **1000 KB** para el mensaje de recepción (código 0200). En SIFEN-test el
límite práctico fue menor:

| Caso | Ítems | Tamaño del pedido | Resultado en SIFEN-test |
|---|---|---|---|
| DE-55 | 500 | 349 424 bytes (349 KB) | **0260**; `queryDE` devolvió el mismo documento |
| DE-56s | 500, con textos largos | 663 317 bytes (663 KB) | **0160** «XML Mal Formado» |
| DE-56 | 999 | 690 740 bytes (691 KB) | **0160** «XML Mal Formado», en dos envíos |

- **Probado: hasta 500 ítems y 349 KB.** Por encima de eso no hay ningún envío aprobado. El corte es por
  **bytes**, no por cantidad de ítems: con 500 ítems pasó el de 349 KB y no el de 663 KB.
- Ese 0160 **no es un error de esquema**: no nombra ningún elemento y no trae `dDigVal`, y los tres
  documentos validan contra el XSD vigente. Ante un 0160 sin detalle en un documento grande, mirar primero
  el tamaño.
- El límite de **producción** no se conoce. El de SIFEN-test está en algún punto entre 349 y 663 KB.
- Hoy la librería controla solo la cantidad de ítems (hasta 999; con 1000, `JBS-E-57`). **No** controla
  el tamaño. Como referencia sirve el largo en bytes de `doc.getXml()`; el pedido le agrega el
  sobre SOAP.
- **Previsto, todavía no implementado**: rechazo local por encima de 1000 KB y un **aviso** desde un umbral
  configurable, 350 KB por omisión.

### Emisión en dos pasos: `sign` → grabar → `send`

```java
SignedDocument doc = sifen.sign(de);   // valida, calcula el CDC, arma el rDE, firma una vez y arma el QR
// GRABAR doc.getXml(), getCdc(), getQRLink(), getDigestValue(), getSignatureDate() y confirmar la transacción
SendResult r = sifen.send(doc);        // transmite ESE XML, sin regenerarlo ni volver a firmar
// GRABAR el resultado: getStatus(), getAuthorizationProtocol(), getProcessingDate(), getMessages(), getOperationId()
```

- **Primero se graba, después se envía.** Si el envío falla, el XML firmado ya está guardado y se
  reenvía tal cual. Un documento que se envió, o que **pudo** haberse enviado, no se vuelve a firmar.
- `sign` completa `dFecFirma` y `dCodSeg` en el mismo `DocumentoElectronico` si no vienen cargados.
  `dCodSeg` ya lo genera `new TgOpeDE()`: `sign` lo completa solo si la aplicación lo dejó vacío.
  Un `DocumentoElectronico` no se comparte entre hilos.
- `send` rechaza localmente un segundo envío simultáneo del mismo CDC en el mismo cliente
  (`JBS-ENT-08`) y un documento firmado para el otro ambiente (`JBS-ENT-12`). Si SIFEN contesta
  «CDC duplicado» (1001), consulta el documento: con 0422 devuelve su estado
  (`isAlreadyRegistered()` verdadero); si la consulta **no** da 0422, termina con `SifenException`
  `JBS-RESP-08` e `isOutcomeUnknown()` verdadero, nunca como rechazado. En ese caso no se
  reenvía ni se refirma: el documento queda en «resultado desconocido» y se llama a `resolve` más
  tarde.
- `doc.getSubmissionDeadline()` es `dFecFirma` + 72 h: después de esa hora SIFEN igual aprueba,
  pero con observación por extemporaneidad (aviso `A004b`).
- `r.isDigestMismatch()` verdadero quiere decir que **SIFEN tiene otro XML para ese CDC**. Es una
  alerta, no un error.

Qué estado guarda la aplicación para cada resultado lo decide ella. El criterio está en esta sección y en
«[Errores](#errores)»: aprobado, rechazado (se corrige y se firma de nuevo) o resultado desconocido (se
resuelve con `resolve`, nunca con otro `send`).

### Volver a leer lo grabado y resolver un envío en duda: `readSigned` y `resolve`

```java
SignedDocument doc = sifen.readSigned(xmlGuardado);   // sin recalcular, sin redondear, sin firmar
SendResult r = sifen.resolve(doc);                    // consulta por CDC; con 0420 lo envía UNA vez
```

- `readSigned` reconstruye el `SignedDocument` desde el XML guardado. `getXml()` queda igual byte a
  byte. Comprueba que el XML esté bien formado, que tenga `DE`, firma y QR y que el CDC corresponda a
  sus datos (`JBS-XML-06`, `JBS-XML-07`).
- `resolve` es **la** forma de seguir con un envío de resultado desconocido (`isOutcomeUnknown()` o
  `UNRECOGNIZED`): consulta por CDC; con 0422 devuelve ese estado, con 0420 envía el mismo XML una
  vez, y con cualquier otra cosa el resultado sigue siendo desconocido. **Nunca** se llama otra vez a
  `send` para un documento en duda.
- **Cuándo llamar a `resolve`**. SIFEN contesta 0420 también por un documento que todavía está
  procesando, y `resolve` con 0420 **reenvía**: llamarlo demasiado pronto arriesga un duplicado. Por eso:
  - Tras un `send` síncrono de resultado desconocido, **no antes del tiempo de lectura configurado**
    (`sifen.http.read_timeout`, 60 s por omisión) contado desde ese envío. La librería no impone esa
    espera: la respeta la aplicación. El valor no está verificado contra SIFEN.
  - Un documento de un lote **`RECEIVED`** (0300) no se resuelve: se espera a `queryBatch`.
  - Tras un `sendBatch` de resultado desconocido (excepción con `isOutcomeUnknown()`) o
    `BatchStatus.UNRECOGNIZED`, esperar **al menos 10 minutos** y resolver cada documento.
  - Lo dispara el usuario desde la pantalla o un temporizador de la aplicación; la librería nunca lo
    llama sola.
- El **KuDE** se imprime desde el XML guardado: `readSigned(xml).getDocument()` (totales, ítems,
  fechas) y `getQRLink()`. Nunca se recalcula desde las tablas de la venta.
- Leer un DE, modificarlo y volver a firmarlo exige fijar antes el redondeo con
  `TgTotSub.setRedondeo(...)`.

> **Aviso: un 0100 que se repite no se reintenta indefinidamente.** En SIFEN-test, una factura con
> el ciclo de `gGrupAdi` (`dCiclo`, `dFecIniC`, `dFecFinC` y `dVencPag`) volvió `UNRECOGNIZED` con **0100**,
> `Error Inesperado en validaciones. [2055 - fechas-comparacion-vencimiento-pago](10100, Falla al evaluar)`,
> y `queryDE` dio después 0420. Reenviada con los mismos datos y otro número, pasó exactamente lo mismo.
> Es una falla interna de la validación 2055 de SIFEN-test, no un rechazo del documento, y ese caso (DE-67)
> quedó **sin aprobar**. Qué hacer:
>
> - El primer 0100 se trata como cualquier `UNRECOGNIZED` (ver «[Errores](#errores)»): no se refirma y se llama a `resolve` más tarde.
> - Si `resolve` reenvía (0420) y vuelve **el mismo 0100 con el mismo texto**, se corta ahí: la aplicación
>   fija un **tope de intentos** y no programa otro `resolve` automático.
> - El documento queda para que lo revise una persona. Cuando `queryDE` confirma 0420, pasadas las esperas
>   de arriba, el número se inutiliza. Así se cerró el caso en SIFEN-test, sin un tercer envío.
> - La librería no distingue este 0100 de uno pasajero: el tope lo pone la aplicación. Si la
>   falla existe también en producción no está verificado.

### Lote: `sendBatch` y `queryBatch`

```java
BatchSendResult b = sifen.sendBatch(documentos);   // hasta 50 SignedDocument del mismo tipo y del mismo RUC
// GRABAR b.getBatchNumber() y b.getCdcs(); con RECEIVED (0300), consultar a los 10 minutos
BatchQueryResult q = sifen.queryBatch(b.getBatchNumber());
if (q.getStatus() == BatchStatus.COMPLETED) {
    for (SendResult r : q.getResults()) { /* uno por CDC */ }
} else if (q.getStatus() == BatchStatus.IN_PROCESS) {
    // volver a consultar después de q.getSuggestedWait()
}
```

- El tipo, el emisor, la cantidad y los CDC repetidos se controlan localmente (`JBS-ENT-01`,
  `JBS-ENT-02`, `JBS-ENT-09`). No reenviar un CDC que está en un lote en proceso: SIFEN bloquea el
  RUC de 10 a 60 minutos.
- El temporizador que consulta los lotes pendientes es de la aplicación. Pasadas 48 h, el lote ya
  no se consulta: cada CDC se resuelve con `resolve`.

### Consultas: `queryDE` y `queryRuc`

- `queryDE(cdc)`: `APPROVED` con 0422 (con el `rDE` que tiene SIFEN y sus eventos en `getEvents()`)
  o `NOT_FOUND` con 0420; cualquier otro código vuelve como `UNRECOGNIZED`. 0420 quiere decir «no
  existe **o no está aprobado**»: un documento rechazado también da 0420, y uno que SIFEN todavía está
  procesando (un lote en proceso, un envío reciente), también.
- `queryRuc(ruc)` recibe el RUC **sin** dígito verificador. Un RUC inexistente **no** es una
  excepción: devuelve `isFound()` falso con 0500. El ejemplo completo, verificado, está en
  «[Pruebas con el simulador](#pruebas-con-el-simulador)».
- SIFEN-test contesta a veces `queryRuc` con **0160** «XML Mal Formado» ante un pedido correcto.
  Con `sifen.reintentos.max` mayor que 0, la librería repite la consulta. Agotados los
  reintentos, sale `SifenException` `JBS-RESP-02` con `getSifenResponseCode()` = `0160`. **No** quiere
  decir «RUC inexistente»: reintentar más tarde. Por eso se recomiendan 3 reintentos.
- **Consultas en ráfaga: dejar una pausa entre una consulta y la siguiente.** SIFEN-test cortó
  la conexión (`JBS-CONEX-07`, «Connection reset») cuando se le hicieron varios `queryDE` seguidos, del
  orden de tres en un segundo: en dos corridas falló la tercera en una y la cuarta en la otra. Las
  consultas que faltaban, repetidas con 30 s entre una y otra, pasaron; y también dieciséis eventos
  seguidos, con 15 s entre uno y otro. **La pausa mínima no está medida.** Qué hacer:
  - Un proceso que consulta muchos documentos (un barrido, una conciliación, la revisión de un lote) no
    los consulta en un bucle sin espera. `SifenReconciler` ya espera entre consultas (`pause`, 1 s por
    omisión).
  - Con `sifen.reintentos.max` mayor que 0, la librería repite sola una consulta cortada con
    `JBS-CONEX-07`, con su espera. Por omisión es 0: sin reintentos, el corte llega a la aplicación.
  - La librería todavía no tiene una pausa ni un reintento propios para este caso.

### Leer un CDC sin el XML: `CdcParts`

`CdcParts.parse(cdc)` separa las partes de un CDC. Sirve cuando se tiene solo el CDC de un documento, por
ejemplo el que se copió de un KuDE. Solo lee el texto: no consulta a SIFEN ni necesita un cliente o un
certificado, y **no** dice si el documento existe o está aprobado (para eso está `queryDE`).

```java
Optional<CdcParts> parts = CdcParts.parse("01801234565001001000000122026112310000000010");
if (parts.isEmpty()) {
    // el CDC está mal formado: pedirlo otra vez
} else {
    CdcParts p = parts.get();
    p.getDocumentType();     // TTiDE.FACTURA_ELECTRONICA
    p.getIssuerRuc();        // "80123456", sin dígito verificador
    p.getIssuerDv();         // "5"
    p.getEstablishment();    // "001"
    p.getIssuePoint();       // "001"
    p.getNumber();           // "0000001"
    p.getTaxpayerType();     // TiTipCont.PERSONA_JURIDICA
    p.getIssueDate();        // 2026-11-23
    p.getEmissionType();     // TTipEmi.NORMAL
    p.getSecurityCode();     // "000000001"
}
```

- **No lanza.** El resultado es vacío si el CDC es nulo, no tiene 44 dígitos, su dígito verificador no
  corresponde, el RUC son todos ceros, la fecha no existe en el calendario o el tipo de documento, de
  contribuyente o de emisión no es uno del MT.
- **`parse` no limpia el texto**: un CDC con espacios o guiones da vacío. Si lo copió o lo tecleó una persona,
  se limpia antes: `CdcParts.parse(CdcParts.clean(texto))`. `clean` quita espacios (también el espacio duro de
  los PDF), saltos de línea, guiones y signos invisibles; una letra o un punto quedan, y `parse` los rechaza.
- `getIssuerRuc()` va **sin los ceros** con que el CDC completa el RUC a ocho dígitos: `1234567` y no
  `01234567`. Así se compara directamente con el RUC de un proveedor.
- El CDC **no trae** el timbrado, los importes, la hora de emisión ni el receptor. Con el CDC solo no se puede
  saber a quién se emitió el documento.

### Plazos de los eventos del receptor: `ReceiverEventRules`

`ReceiverEventRules.evaluate(...)` dice qué eventos del receptor se pueden registrar hoy sobre un documento
recibido y hasta cuándo, según la Nota Técnica 019. Es una función pura: no consulta a SIFEN ni lee el reloj.

```java
DocumentStatus doc = new DocumentStatus(issueDate, approvalDate, true, false);   // approvalDate, null si no se conoce
List<EventKind> previos = List.of(EventKind.RECEPTION_NOTICE);                    // los que SIFEN ya aprobó

for (Assessment a : ReceiverEventRules.evaluate(doc, previos, LocalDate.now(ZoneId.of("America/Asuncion")))) {
    a.kind();        // RECEPTION_NOTICE, TOTAL_CONFORMITY, PARTIAL_CONFORMITY, NONCONFORMITY o DISAVOWAL
    a.severity();    // ALLOWED, WARNING o BLOCKED
    a.deadline();    // último día para registrarlo; daysLeft() es 0 si vence hoy y negativo si venció
    a.estimated();   // el plazo se contó desde la emisión, porque no se conoce la aprobación
    a.findings();    // cada motivo, con el código de SIFEN si tiene
}
```

- **Conformidad y disconformidad: 45 días corridos desde la aprobación** (4157, 4206). Si esa fecha no se conoce, se
  cuenta desde la emisión, sale con `estimated()` y solo advierte.
- **Desconocimiento: 45 días desde la emisión** (4253), aunque la aprobación sea reciente o no se conozca. Vencido,
  bloquea; nunca es estimado.
- **Notificación: solo advierte**, porque SIFEN la aprueba con observación, contando desde la aprobación (4114) o desde
  la emisión (4103).
- **Trabaja con lo que sabe la aplicación.** SIFEN puede tener eventos que se registraron por otro medio: un
  resultado `ALLOWED` no asegura que lo acepte.
- **No valida los datos del evento** (fecha de recepción, motivo, receptor): para eso está `validateEvents`.
- **No hay plazo para corregir** una conformidad con una disconformidad, o al revés: la NT 019 quitó los 15 días (4152,
  4202). También quitó el aviso por responder después de un desconocimiento (4156, 4205); `PRIOR_DISAVOWAL` lo conserva
  como advertencia, porque son dos respuestas que se contradicen.

### Eventos: `cancel`, `invalidateNumbers` y `sendEvents`

```java
EventResult c = sifen.cancel(cdc, "Error en el precio del ítem 2");   // motivo de 5 a 500 caracteres

NumberRange range = NumberRange.builder()
        .timbrado("12345678").establishment("001").issuePoint("001")
        .documentType(TTiDE.FACTURA_ELECTRONICA)
        .from("0000101").to("0000105")
        .reason("Números salteados por un corte de energía")
        .build();
EventResult i = sifen.invalidateNumbers(range);   // solo números que SIFEN NO aprobó; hasta 1000
```

- Registrado = `APPROVED` (0600) con `getAuthorizationProtocol()`. Un rechazo por los datos del
  evento es `REJECTED`. Un 0100, 0161 o 0162 vuelve como `UNRECOGNIZED`: **no** es un rechazo. En
  ese caso, consultar más tarde `queryDE(cdc).getEvents()` y, si el evento no está, enviarlo otra vez.
  La librería no reintenta sola un evento.
- `getEventId()` es el `Id` que viajó en el evento, **no una clave**: la aplicación identifica sus
  eventos con una clave propia.
- `sendEvents(EventosDE)`, para los demás eventos (conformidad, nominación, transporte…), es
  **PROVISIONAL** y acepta **exactamente un evento por llamada** (`JBS-ENT-14`). Si el evento no trae `Id`
  (nulo o en blanco) o `dFecFirma`, los completa en el mismo evento: un `Id` de la numeración del cliente y
  la hora de Asunción.
- **`validateEvents` sin `Id` ni `dFecFirma`** (PROVISIONAL): valida el evento como lo enviaría
  `sendEvents` —con la hora actual de Asunción y un `Id` supuesto de la numeración del cliente— y **no** los
  carga en el evento. Validar no consume la numeración: el `Id` supuesto no se reserva y `sendEvents` puede
  enviar otro, que cumple la misma regla. Si el evento los trae, se validan los suyos.

> **Aviso: no cancelar enseguida de la aprobación.** SIFEN exige que la cancelación se firme
> **después** de la hora de aprobación que él mismo informa (`SendResult.getProcessingDate()`), no
> la del reloj local. En SIFEN-test esa hora llega **adelantada unos 1 min 45 s**, así que una
> cancelación pedida a los pocos segundos de la aprobación vuelve `REJECTED` con **4009** «Plazo …
> extemporáneo» (4010 en los documentos que no son factura), aunque el plazo legal recién empiece.
> Qué hacer:
>
> - No ofrecer ni ejecutar `cancel` hasta que la hora local pase de `getProcessingDate()` **más un
>   minuto**.
> - Un 4009 o 4010 **dentro** del plazo legal (48 h para la factura electrónica, 168 h para los
>   demás documentos) se muestra como «todavía no se puede cancelar». Se espera unos minutos y se
>   vuelve a llamar a `cancel`, que firma un evento nuevo. Fuera del plazo legal, el rechazo es
>   definitivo.
> - La librería no espera ni reintenta sola. Si el desfase existe también en producción todavía no
>   está verificado.

> **Aviso: SIFEN no frena la cancelación de una factura que tiene una nota de
> crédito.** El MT (§11.1) dice que, si un DTE tiene otros asociados, se cancela primero el último; pero esa
> regla no tiene código de validación. Lo que pasó en SIFEN-test (casos OP-30 a OP-32):
>
> | Situación | Resultado |
> |---|---|
> | `cancel` de una factura con una nota de crédito **parcial** aprobada | **0600**: SIFEN registró la cancelación, con la nota activa |
> | `cancel` de una factura con una nota de crédito **por el total** aprobada | **0100** «Error Inesperado» (`UNRECOGNIZED`); la consulta posterior mostró que la cancelación **no** quedó registrada |
> | Nota de crédito sobre una factura **ya cancelada** | Rechazada con **2404** |
>
> Qué hace la aplicación:
>
> - **El control va en la aplicación, en el servidor.** Antes de llamar a `cancel` sobre una factura,
>   revisa en sus propios registros si tiene notas de crédito o de débito aprobadas o en trámite. Si las
>   tiene, no cancela: primero se cancela la nota. La librería no conoce los documentos asociados y no puede
>   frenarlo.
> - El control inverso también conviene hacerlo antes de firmar: una nota sobre una factura cancelada gasta
>   un número y vuelve rechazada (2404).
> - El 0100 de la cancelación con nota por el total se trata como cualquier evento `UNRECOGNIZED`: se
>   consulta `queryDE(cdc).getEvents()` y **no** se reenvía en un bucle.
> - «Cancelar la nota y después la factura», la secuencia que el control propone, **todavía no se probó**
>   en SIFEN-test.

### Firma de un XML recibido: `verifySignature`

`verifySignature(xml)` **no lanza**: devuelve `isValid()`, `getReason()` y los titulares del
certificado (`getSubjects()`). Si la verificación **falló** antes de dar un veredicto (un XML vacío
o mal formado), `isFailure()` es verdadero y trae `getCode()`, `getCategory()` y
`getCorrelationId()`. Comprueba la integridad y que el RUC del certificado sea el del emisor; **no**
valida la cadena del certificado contra las autoridades habilitadas.

### Diagnóstico sin enviar: `checkConnection`

`checkConnection()` abre la conexión y no envía ningún documento. Devuelve un `ConnectionDiagnosis`
con una fila (`Step`) por etapa. Primero las del camino, `CONFIG` (la URL base es absoluta y `https`),
`PROXY`, `DNS`, `TCP` y `TLS`: la primera que falla corta las siguientes. Después, desde la 2.3.0, una por
servicio, y que falle una no corta las demás: `QUERY_DE`, `SEND`, `SEND_BATCH`, `EVENT`, `QUERY_BATCH` y
`QUERY_RUC` (constantes de `ConnectionDiagnosis`). Cada fila trae `getName()`, `isOk()`, `getDurationMs()`
y, si falló, el código en `getCode()` (`JBS-CFG-*` en `CONFIG`, `JBS-CONEX-*` en las demás) y su texto en
`getMessage()`.

La etapa de un servicio pide su WSDL con un `GET` y solo se da por superada con un estado 200 o 202.
Con otro estado falla con el código que daría un pedido: 407 es del proxy (`JBS-CONEX-02` o
`JBS-CONEX-11`), una redirección `JBS-CONEX-10`, 4xx `JBS-CONEX-08`, 5xx `JBS-CONEX-09`, y otro 2xx o
una respuesta sin estado `JBS-RESP-02`. Con 200 o 202 mira además el contenido: si no es la descripción
del servicio (WSDL) ni un mensaje SOAP, como la página de un portal o una respuesta vacía, falla con
`JBS-CONEX-10`. Lo que puede ser pasajero (un corte, un tiempo agotado, un 5xx, una respuesta vacía o ajena)
tiene un segundo intento antes de darse por caído. Si el primer servicio falla por el proxy o el certificado,
hay una sola etapa `HTTP` y no se sigue: a los demás les pasaría lo mismo.

SIFEN puede publicar sus servicios y no estar procesando los pedidos. Por eso, desde la 2.3.0, si `QUERY_DE`
salió bien la última etapa es `PROCESSING`: una consulta real, la de un CDC bien formado de un documento que no
existe. No envía ningún documento. Sale bien con cualquiera de los resultados de la consulta (`0420` no existe,
`0421` sin permiso para verlo, `0422` encontrado). Con un `0160` («XML Mal Formado.») o la respuesta de
otro servicio falla con `JBS-CONEX-12`: SIFEN no está procesando. Con otro código, un SOAP Fault o una respuesta sin
código falla con `JBS-CONEX-13`, que muestra lo que contestó y no afirma la causa, porque puede ser del emisor. Una
respuesta vacía da `JBS-CONEX-10`, como en la etapa de un servicio, y si no hay respuesta, el `JBS-CONEX-*` que daría
el pedido. Lo que contestó SIFEN queda en el registro (`WARN`), con el id de operación. También tiene un segundo intento y el tope de 5 s. Prueba la consulta, no el envío: SIFEN puede estar
procesando una y rechazando el otro.

`isOk()` dice si la conexión sirve para emitir. La consulta de RUC no se usa para emitir, así que si es lo
único que falla su etapa es un **aviso** (`isWarning()`, con `isOk()` de la etapa en falso) y el diagnóstico
da bien; `hasWarnings()` lo informa. Cada espera de un servicio tiene un tope de 5 s aunque la configuración
diga más: con los seis sin contestar, la prueba de los servicios tarda cerca de un minuto. Conviene llamarla
fuera del hilo del pedido.

Junto con `validateConfig()` y `getCertificateInfo()`, alcanza para una pantalla de diagnóstico por
empresa.
El detalle por etapa es **PROVISIONAL**.

### Conciliación con SIFEN: `SifenReconciler` (PROVISIONAL)

`SifenReconciler` recorre una lista de documentos firmados de **una** empresa y consulta cada uno con
`queryDE`, con una pausa entre consultas, para decir si SIFEN lo tiene igual. **Solo consulta**: no
envía, no reenvía ni refirma nada. Sirve para un barrido periódico de lo emitido (por ejemplo, los
documentos de un rango de fechas). La lista la arma la aplicación.

| Veredicto (`ReconciliationStatus`) | Qué es | Qué hace la aplicación |
|---|---|---|
| `MATCH` — «Coincide» | SIFEN tiene el documento (0422) con el mismo `DigestValue` que el XML local | Nada. Ojo: un documento **cancelado** también da 0422 y coincide; sus eventos ya vienen en la consulta de la conciliación, `item.getQueryResult().getEvents()`: no hace falta otra consulta |
| `NOT_FOUND` — «Sin aprobación en SIFEN (0420)» | SIFEN contestó 0420: no tiene el documento **o no lo aprobó** | Solo con la **precondición** de abajo cumplida lo lleva a `resolve`. Sin ella, no hace nada: vuelve a conciliarlo más tarde |
| `DIGEST_MISMATCH` — «Digest distinto» | SIFEN tiene el CDC con **otro** `DigestValue`: otro XML firmado para el mismo CDC | Lo revisa una persona. No se reenvía ni se refirma |
| `UNDETERMINED` — «No se pudo determinar» | La consulta falló (transporte, respuesta), el código no se reconoce, faltó un digest, o el documento es de otro ambiente que el cliente (`JBS-ENT-12`, sin consultar) | **No** es «ausente»: vuelve a conciliarlo más tarde. El motivo está en `getError()` o en `getResponseCode()` |

`ReconciliationStatus.NOT_FOUND` es el veredicto de la conciliación; no confundirlo con
`ResultStatus.NOT_FOUND` de `queryDE`, del que sale.

**Precondición del 0420.** SIFEN contesta 0420 también por un documento que todavía está
procesando y por uno que **rechazó**. Antes de leer un `NOT_FOUND` como «falta en SIFEN», la aplicación
deja **fuera de la lista**:

- los documentos de un lote todavía en proceso (lote `RECEIVED` o `IN_PROCESS`, sin `queryBatch`
  concluido): reenviarlos arriesga el bloqueo del RUC de 10 a 60 minutos;
- los recién enviados: un `send` de resultado desconocido de hace menos del tiempo de lectura
  configurado (60 s por omisión) o un lote de resultado desconocido de hace menos de 10 minutos (las
  mismas esperas que `resolve`, en «[Volver a leer lo grabado…](#volver-a-leer-lo-grabado-y-resolver-un-envío-en-duda-readsigned-y-resolve)»);
- los que SIFEN ya devolvió `REJECTED`: se corrigen y se firman de nuevo, no se resuelven.

Recién con esos documentos afuera, un `NOT_FOUND` se resuelve con `resolve`, uno por uno.

**Ritmo, tope y tiempo.**

- `pause(...)` fija la espera **entre** dos consultas (1 s por omisión): no satura a SIFEN. Una pausa
  no nula se redondea hacia arriba al milisegundo entero; una negativa, o tan grande que no se puede
  expresar en milisegundos, la rechaza el constructor con `IllegalArgumentException`.
- `maxQueries(...)` fija el tope de consultas por pasada; alcanzado, el resto queda en `getPending()`
  con `StopReason.MAX_QUERIES` y se concilia en otra pasada. Por omisión es `0`, **sin tope**. **Se
  recomienda fijarlo siempre**: contra un SIFEN que no contesta, cada consulta consume el tiempo de
  lectura (60 s por omisión) y la conciliación **no** corta tras varias fallas seguidas, así que 500
  documentos sin tope serían unas 8 horas.
- `reconcile(...)` **bloquea** toda la pasada: corre fuera de una transacción y fuera del hilo del
  usuario (un temporizador o una tarea de fondo). Si el hilo se interrumpe, termina con
  `StopReason.INTERRUPTED`, deja el resto pendiente y conserva la marca de interrupción.
- Las fallas de cada consulta **no** se lanzan: van al veredicto (`UNDETERMINED`). `reconcile` lanza
  solo `SifenException` `JBS-ENT-11`, si la lista es nula o tiene un elemento nulo, antes de consultar
  nada.
- Los errores de la conciliación —el que lanza y los que quedan en cada `getError()`— llevan id de
  correlación y la operación `QUERY_DE`, y la librería los registra en el log como los de cualquier
  operación: se buscan por ese id.
- Si no se puede leer el ambiente del cliente (`getConfig()` nulo, sin ambiente o que falla), no se
  consulta nada: todos los documentos quedan `UNDETERMINED` con `JBS-ENT-12`. Lo mismo, documento por
  documento, para los firmados en otro ambiente que el del cliente.

**Qué necesita de cada documento y con qué cliente.**

- De cada `SignedDocument` la conciliación lee **solo** el CDC (`getCdc()`, lo que consulta), el
  `getDigestValue()` (lo que compara) y el `getEnvironment()` (el control de ambiente); el XML firmado no
  se usa. Alcanza con un `SignedDocument.builder()` con esos tres datos y **sin XML**: la aplicación arma
  la lista desde sus columnas, sin cargar miles de XML.
- El conciliador **se queda con el cliente** con el que se armó. Si la configuración de la empresa cambia
  y se retira el cliente (`registry.invalidate(clave)`), un conciliador guardado en un campo sigue
  consultando con el cliente retirado, con el certificado o el proxy anteriores. Se arma **un conciliador
  por pasada**, con el cliente que da `registry.get(...)` en ese momento.

**Cómo leer y guardar el resultado.** `getItems()` trae un `ReconciliationItem` por documento con
veredicto —los consultados y también los de otro ambiente, que quedan `UNDETERMINED` con `JBS-ENT-12` sin
consultarse—, en el orden de la entrada; `getItems(estado)` y `getDiscrepancies()` (los `NOT_FOUND` y los
`DIGEST_MISMATCH`) los filtran; `getPending()` son los que no se llegaron a consultar, que **no** son
ausentes; `isComplete()` es verdadero cuando no quedó ninguno. Los enums `ReconciliationStatus` y
`StopReason` son **abiertos**: un valor desconocido se trata
como `UNDETERMINED` (nunca como `NOT_FOUND`) y como «no completó». Para guardar o serializar se usan el
CDC, el `name()` del veredicto y el código (`getResponseCode()`, y `getError().getCode()` si lo hay); no
el objeto entero, que lleva el documento y la respuesta de SIFEN.

`ReconciliationItem.of(...)` y `ReconciliationResult.of(...)` sirven para que la aplicación arme
resultados en sus propias pruebas; `ReconciliationResult.of` rechaza con `IllegalArgumentException` un
motivo que contradice los pendientes (por ejemplo, `COMPLETED` con documentos pendientes).

`SifenReconciler` y los tipos `Reconciliation*` son **PROVISIONALES** (`@Provisional`): se usan aislados
detrás de una clase propia de la aplicación.

<!-- ejemplo-verificado: ConciliacionEjemplo.java -->
```java
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.SifenReconciler;
import org.javabeanstack.sifen.api.ReconciliationItem;
import org.javabeanstack.sifen.api.ReconciliationResult;
import org.javabeanstack.sifen.api.ReconciliationStatus;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;

public class ConciliacionEjemplo {

    public static void main(String[] args) throws Exception {
        try (SifenSimulator sim = SifenSimulator.start();
             ISifenClient sifen = SifenClient.create(sim.config())) {
            // La lista la arma la aplicación: documentos ya transmitidos, sin lote en proceso, sin envío reciente y
            // que no estén REJECTED (precondición del 0420). Acá, cuatro facturas armadas como en «Armar el documento».
            List<SignedDocument> documentos = new ArrayList<>();
            for (int i = 1; i <= 4; i++) {
                documentos.add(sifen.sign(ArmadoDEEjemplo.facturaContado(String.format("%07d", i))));
            }

            // Respuestas del simulador para las tres primeras consultas, en orden (la 0422 del simulador es fija:
            // trae el rDE de otro documento, así que un documento recién firmado sale con otro digest).
            sim.once(SimulatedService.QUERY_DE, Scenario.deNotFound());     // 0420
            sim.once(SimulatedService.QUERY_DE, Scenario.connectionCut());  // la consulta falla
            // la tercera cae en la 0422 por omisión del simulador

            SifenReconciler conciliador = SifenReconciler.builder(sifen)
                    .pause(Duration.ofMillis(200))   // entre dos consultas; por omisión 1 s
                    .maxQueries(3)                   // tope por pasada: fijarlo siempre (por omisión 0 = sin tope)
                    .build();
            ReconciliationResult r = conciliador.reconcile(documentos);   // bloquea: fuera de transacción y del hilo del usuario

            for (ReconciliationItem it : r.getItems()) {
                // Para guardar o serializar: CDC, veredicto (name()) y código; nunca el objeto entero.
                System.out.println(it.getStatus() + " | " + it.getStatus().getDescription() + " | código "
                        + it.getResponseCode() + (it.getError() == null ? "" : " | " + it.getError().getCode()));
            }
            System.out.println("Pendientes: " + r.getPending().size() + " (" + r.getStopReason() + "), consultas: "
                    + r.getQueryCount() + ", completa: " + r.isComplete());
            System.out.println("Sin aprobación en SIFEN: " + r.getItems(ReconciliationStatus.NOT_FOUND).size());
            System.out.println("Envíos durante la conciliación: " + sim.requests(SimulatedService.RECEIVE_DE).size());
        }
    }
}
```

Salida esperada:

```text
NOT_FOUND | Sin aprobación en SIFEN (0420) | código 0420
UNDETERMINED | No se pudo determinar | código  | JBS-CONEX-07
DIGEST_MISMATCH | Digest distinto | código 0422
Pendientes: 1 (MAX_QUERIES), consultas: 3, completa: false
Sin aprobación en SIFEN: 1
Envíos durante la conciliación: 0
```

El simulador no permite mostrar un `MATCH` sin armar a mano la respuesta: su 0422 es siempre la del
mismo documento de prueba, así que un documento recién firmado sale `DIGEST_MISMATCH`. La
última línea comprueba que la conciliación no envió nada. Verificado contra el simulador el
2026-11-25, como los otros ejemplos.

## Validación previa

Está **activa por omisión**. `sign`, `cancel`, `invalidateNumbers` y `sendEvents` validan antes de
firmar o enviar. Si algo falla, **esas cuatro** lanzan `SifenValidationException` con **todos** los
errores juntos. `validateDE` y `validateEvents` validan lo mismo sin firmar ni enviar y **no lanzan**:
devuelven un `ValidationResult` con la misma lista. Suponen lo que completarían `sign` y
`sendEvents` si falta (`dFecFirma`; en los eventos, también el `Id`). En los dos casos la lista es:
`getErrors()` → `ValidationError` con `getCode()`, `getPath()` (por ejemplo
`gDatGralOpe.gDatRec.dRucRec`, con índices desde 0), `getMessage()` en español, `getSeverity()`
(`ERROR` o `WARNING`) y `getSifenResponseCode()` (el código con el que SIFEN lo rechazaría).

```java
ValidationResult v = sifen.validateDE(de);     // no firma, no contacta a SIFEN, no lanza
if (!v.isValid()) {
    for (ValidationError e : v.getErrors()) {
        marcarCampo(e.getPath(), e.getMessage());
    }
}
v.getWarnings();   // no bloquean: mostrarlos como advertencia
```

- **Cuándo**: `validateDE` al confirmar el comprobante, **antes** de numerarlo en firme. `sign`
  vuelve a validar igual.
- **Avisos que conviene mostrar**: «el dato cargado no se envía a SIFEN» y `A004b` (pasaron más de
  72 h desde la firma).
- **Cómo están organizadas las reglas**: el catálogo se divide en **conjuntos de reglas**,
  uno por subgrupo del MT (emisor, receptor, ítems, totales, cada evento, configuración y
  certificado). Cada regla tiene un **código estable** (el ID del MT, como `D208c`, o
  `JBS-<grupo>-<nn>`), una severidad y una **vigencia** (la NT que la introdujo o la retiró). Las
  clases de los conjuntos (`core.validation.rules.*`) y el motor (`DEValidator`, `EventValidator`,
  `ValidationContext`) no son API pública v1: la aplicación valida con `validateDE` y
  `validateEvents`, y controla la validación **solo** con las tres claves de abajo.

| Clave | Qué hace |
|---|---|
| `sifen.validacion_previa` | `false` apaga las reglas del contenido del DE y de los eventos. La configuración y el certificado se validan igual. Es solo para diagnóstico |
| `sifen.validacion_reglas_desactivadas` | Desactiva reglas puntuales por su código, por ejemplo una que todavía no se ajusta a una NT nueva. Las guardas no se pueden desactivar: pedirlo da el aviso `JBS-CFG-14` |
| `sifen.validacion_fecha_reglas` | Evalúa las reglas vigentes en esa fecha y no en la de hoy. Sirve para revalidar documentos viejos o para probar una NT antes de que rija |

Todas las reglas, con su código, su ruta, su `dCodRes` y su mensaje, se declaran en los conjuntos de
`core.validation.rules` y las reúne `RuleCatalog`: la cantidad no se repite acá para que no se desfase.

## Conexión y diagnóstico

### Tiempos de espera

| Clave | Por omisión | Comentario |
|---|---|---|
| `sifen.http.connect_timeout` | 15 s | Un tiempo agotado al conectar no llegó a escribir el pedido: `isOutcomeUnknown()` falso |
| `sifen.http.read_timeout` | **60 s** | El máximo de respuesta de SIFEN según el MT. Un tiempo agotado al **leer** una recepción deja el envío en duda (`JBS-CONEX-05`, `isOutcomeUnknown()` verdadero) |

Los tiempos, el proxy y los reintentos se leen en cada pedido. Ante una falla de transporte o un
cambio de certificado, el contexto TLS se rearma sin reiniciar la JVM.

### Reintentos

- **Una recepción nunca se reintenta sola**: ni `send`, ni `sendBatch`, ni los eventos. Un
  reenvío a ciegas arriesga un duplicado. Lo que pudo haber llegado se resuelve con `resolve`.
- **Las consultas** (`queryDE`, `queryRuc`, `queryBatch`) se reintentan hasta
  `sifen.reintentos.max` veces. Por omisión es **0** (sin reintentos). El tope es 10 y se
  **recomienda 3**: con 2, una de cada veinte consultas de RUC en SIFEN-test se quedó sin respuesta.
- **Qué se reintenta**: las fallas rápidas de transporte, que un intento nuevo con un socket y un
  contexto TLS nuevos puede salvar. Son `JBS-CONEX-03` (conexión rechazada o sin ruta de red),
  `JBS-CONEX-06` (TLS), `JBS-CONEX-07` (corte) y `JBS-CONEX-09` (HTTP 5xx sin SOAP, también el de un proxy
  que no pudo abrir el túnel hacia SIFEN). En `queryRuc`, también
  `JBS-RESP-02` con 0160, 0161 o 0162.
- **Qué no se reintenta**: los tiempos agotados (`JBS-CONEX-04/05`), porque repetirlos multiplica el
  tiempo que espera el usuario; tampoco el DNS, el proxy, un 4xx, un `soap:Fault` ni un rechazo.
- **Espera**: arranca en `sifen.reintentos.backoff_ms` (1 s) y se duplica en cada reintento, hasta
  60 s.

### Proxy

`sifen.proxy.host`/`port` declaran un proxy propio de la empresa. Sin ellos rige el de la JVM. Con
`sifen.proxy.user`/`pass` y un destino `https`, el JDK **no** manda la credencial `Basic` en el
`CONNECT` salvo que la JVM arranque con `-Djdk.http.auth.tunneling.disabledSchemes=` (vacío). Si
falta, el error es `JBS-CONEX-11`.

### Log, id de operación y traza

- Cada operación tiene un **id de 8 hexadecimales**. Sale bien: `*Result.getOperationId()`. Falla:
  `SifenException.getCorrelationId()`, que también aparece al final del mensaje (`(ref. a1b2c3d4)`).
  El mismo id encabeza las líneas del log de esa operación: `grep a1b2c3d4 server.log`.
- La librería ya registra cada error **una vez**, con el id y la traza **sin mensajes**. La
  aplicación no vuelve a registrar la cadena de causas a INFO o WARN.
- **Traza** (`sifen.traza.activa=true`): pedido y respuesta brutos, con marca de tiempo y CDC, en
  `sifen.traza.carpeta` (un archivo por intercambio, que se borra a los
  `sifen.traza.retencion_dias`) o, sin carpeta, en el logger `org.javabeanstack.sifen.trace`. Se
  activa sin reiniciar y lleva **datos de clientes**: se enciende solo para diagnosticar y se apaga
  después.

> **Aviso: en un servidor de desarrollo con datos reales, `org.javabeanstack.sifen` en INFO.**
> En nivel DEBUG, la librería escribe el **XML completo del pedido** («Este es el xml a enviarse a la
> SIFEN») en el log. En las pruebas llegó a `server.log` porque el perfil de desarrollo del servidor
> tenía la categoría `org.javabeanstack` en DEBUG; con la raíz en INFO, como en un perfil de producción,
> no pasa. En un servidor de desarrollo o de pruebas que trabaje con datos reales, hay que fijar la
> categoría de la librería en INFO:
>
> ```text
> /subsystem=logging/logger=org.javabeanstack.sifen:add(level=INFO)
> ```
>
> Si la categoría ya existe, va `:write-attribute(name=level,value=INFO)`. La traza
> (`org.javabeanstack.sifen.trace`) sigue apagada salvo que se la active a propósito.

## Errores

Toda falla es una `SifenException`. Los códigos propios de la librería están en el enum `ErrorCode`
(`org.javabeanstack.sifen.core.exceptions`), con su mensaje y su acción sugerida en
`error_messages.properties`; los de las reglas de validación, en `RuleCatalog`. Lo que usa la aplicación:

| Getter | Para qué |
|---|---|
| `getCode()` | Código estable: `JBS-<CAT>-<nn>` o el de la regla (`D208c`). Se muestra y se guarda |
| `getCategory()` | `ErrorCategory`: decide icono, color y a quién avisar (`getResponsible()`: usuario, administrador, TI o soporte) |
| `getMessage()` / `getUserMessage()` | Texto en español, sin datos personales. `getMessage()` termina en `(ref. <id>)` |
| `getCorrelationId()` | El id de la operación, para buscar en el log |
| `getErrors()` | Las reglas que fallaron (`ValidationError`), para marcar los campos |
| `getSifenResponseCode()` | El `dCodRes` cuando SIFEN contestó algo interpretable pero incompleto, o el 0160 de `queryRuc` |
| `getTechnicalDetail()` | Solo para soporte, en un «ver detalle»: **puede tener datos del documento** |
| `isOutcomeUnknown()` | Verdadero cuando el documento **pudo haber llegado** a SIFEN |

- **`isOutcomeUnknown()`**: verdadero si se llegó a escribir al menos un byte del pedido y después
  hubo un corte, un tiempo de lectura agotado, un HTTP de error o una respuesta ilegible. También es
  verdadero en `JBS-RESP-08` y en toda excepción de `resolve`. Es falso si la falla fue **antes** de
  escribir (configuración, certificado, DNS, proxy, conexión rechazada, saludo TLS): en ese caso,
  `send` con el mismo XML es seguro. Con verdadero, la aplicación deja el documento en
  «resultado desconocido» y más tarde llama a `resolve`, nunca a `send`.
- **Falso no siempre autoriza a reenviar**: es certeza de que el pedido no salió, no permiso para
  repetirlo ya. Con `JBS-ENT-08` hay otro envío del mismo CDC en curso: se espera su resultado. Con
  `JBS-ENT-13` el registro de envíos de la aplicación no lo autorizó: se revisa su estado en la base.
  Con `JBS-ENT-12` el documento se firmó para el otro ambiente: no se envía por este cliente.
- **`UNRECOGNIZED`** (`ResultStatus` y `BatchStatus`) **también es resultado desconocido**. Es una
  respuesta que esta versión no reconoce, o un «Rechazado» con 0100, 0161 o 0162, que son fallas
  del servidor de SIFEN y no un rechazo del documento. No se refirma: se resuelve con `resolve`. En
  un evento, se consulta `queryDE(cdc).getEvents()`.
- **`isDigestMismatch()`** (en `SendResult`) es verdadero **solo** cuando SIFEN informó un `dDigVal`
  distinto del `DigestValue` del XML local: SIFEN tiene otro XML para ese CDC. Si SIFEN no informa
  digest, es falso.
- **Un rechazo de SIFEN no es una excepción**: es `REJECTED` con `getMessages()`. Se corrige y se
  **firma de nuevo**.
- La lista de códigos es abierta. La aplicación decide por la **categoría**, muestra el código y el
  mensaje, y no interpreta textos.

```java
try {
    SendResult r = sifen.send(doc);
    // APPROVED / APPROVED_WITH_OBSERVATION / REJECTED / UNRECOGNIZED …: ver «Estados» del contrato
} catch (SifenValidationException e) {
    mostrarErrores(e.getErrors());                       // todos juntos
} catch (SifenException e) {
    if (e.isOutcomeUnknown()) {
        marcarResultadoDesconocido(doc.getCdc());        // más tarde: resolve(readSigned(xml))
    }
    mostrar(e.getCode(), e.getCategory(), e.getUserMessage(), e.getCorrelationId());
}
```

Para un servicio REST, se serializan **solo** esos getters. Si se serializa la excepción entera,
viajan `cause`, la traza y el detalle técnico.

## Pruebas con el simulador

El `-tests.jar` de `jbs-sifen` (clasificador `tests`) trae el paquete
`org.javabeanstack.sifen.simulator`: un servidor HTTPS local, en `127.0.0.1` y con un puerto
efímero, que contesta respuestas grabadas por servicio y por empresa, y que puede provocar fallas
de transporte. Permite probar la aplicación **sin red, sin SIFEN y sin el certificado real**.

```xml
<!-- con el jbs-bom importado (ver «Dependencia») -->
<dependency>
    <groupId>org.javabeanstack</groupId>
    <artifactId>jbs-sifen</artifactId>
    <version>2.2.0</version>   <!-- obligatoria: el BOM gestiona jbs-sifen sin clasificador -->
    <classifier>tests</classifier>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>com.sun.xml.messaging.saaj</groupId>
    <artifactId>saaj-impl</artifactId>   <!-- versión del jbs-bom; en el servidor la da WildFly -->
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.apache.logging.log4j</groupId>
    <artifactId>log4j-core</artifactId>  <!-- versión del jbs-bom; opcional: sin ella no se ve el log -->
    <scope>test</scope>
</dependency>
```

El `-tests.jar` lleva `<version>` explícita porque `dependencyManagement` distingue el clasificador:
el BOM declara `jbs-sifen` sin clasificador, y un `jbs-sifen:tests` sin versión no se resuelve. Así
se probó con un proyecto Maven externo, sin red. Sin `log4j-core`, la librería funciona
igual y log4j avisa que no encuentra una implementación.

### Ejemplo: `queryRuc` contra el simulador

<!-- ejemplo-verificado: QueryRucEjemplo.java -->
```java
import java.util.Base64;
import java.util.Properties;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.RucQueryResult;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;

public class QueryRucEjemplo {

    public static void main(String[] args) throws Exception {
        // 1) El simulador arranca ANTES de crear el cliente: apunta el almacén de confianza de la JVM a su certificado.
        try (SifenSimulator sim = SifenSimulator.start()) {
            // 2) La misma configuración que en producción, con sifen.url_base apuntando al simulador.
            //    Sin esa clave, el ambiente DEV saldría a SIFEN-test (https://sifen-test.set.gov.py).
            Properties p = new Properties();
            p.setProperty("sifen.ambiente", "DEV");
            p.setProperty("sifen.url_base", sim.getBaseUrl());
            p.setProperty("sifen.certificado_cliente.tipo", "PFX");
            p.setProperty("sifen.certificado_cliente.archivo",
                    Base64.getEncoder().encodeToString(SifenSimulator.defaultClientCertificate()));
            p.setProperty("sifen.certificado_cliente.contrasena", SifenSimulator.PASSWORD);
            p.setProperty("sifen.csc.id", SifenSimulator.DEV_CSC_ID);
            p.setProperty("sifen.csc", SifenSimulator.DEV_CSC);
            p.setProperty("sifen.reintentos.max", "3");

            try (ISifenClient sifen = SifenClient.create(SifenConfig.load(p))) {
                // 3) RUC sin DV. Por omisión el simulador contesta 0502 «RUC encontrado».
                RucQueryResult r = sifen.queryRuc("80123456");
                System.out.println("Encontrado: " + r.isFound() + " (" + r.getResponseCode() + ")");
                System.out.println("Razón social: " + r.getBusinessName());
                System.out.println("Estado: " + r.getTaxpayerStatus());
                System.out.println("Facturador electrónico: " + r.isElectronicInvoicer());
                System.out.println("Operación: " + r.getOperationId());

                // 4) Un RUC inexistente no es una excepción: isFound() falso con 0500.
                sim.once(SimulatedService.QUERY_RUC, Scenario.rucNotFound());
                RucQueryResult n = sifen.queryRuc("80123456");
                System.out.println("Encontrado: " + n.isFound() + " (" + n.getResponseCode() + ")");
            } catch (SifenException e) {
                // Configuración, certificado, red o respuesta ilegible (incluido el 0160 de SIFEN-test).
                System.out.println(e.getCode() + " " + e.getCategory() + ": " + e.getMessage());
            }
            System.out.println("Pedidos recibidos por el simulador: "
                    + sim.requests(SimulatedService.QUERY_RUC).size());
        }
    }
}
```

Salida esperada. El id de la operación cambia en cada corrida:

```text
Encontrado: true (0502)
Razón social: EMPRESA FICTICIA DE PRUEBA S.A.
Estado: ACTIVO
Facturador electrónico: true
Operación: 3fa9c2d1
Encontrado: false (0500)
Pedidos recibidos por el simulador: 2
```

**Verificado contra el simulador** el 2026-11-25. Los tres primeros bloques marcados como verificados en esta
guía (`QueryRucEjemplo`, `ArmadoDEEjemplo` y `ConciliacionEjemplo`) se extrajeron de este documento sin
tocarlos, se compilaron como tests temporales en el módulo `sifen` y se corrieron con
`mvn -o -pl sifen test -Dtest=...`. La salida coincidió con la esperada, salvo el id de la operación.
No se usó red, ni SIFEN, ni el certificado real, y los temporales se borraron después. El RUC
`80123456` es el emisor ficticio del simulador.

Para repetir la verificación en el repo JavaBeanStack:

1. Copiar cada bloque marcado `ejemplo-verificado`, tal cual, a `sifen/src/test/java/<Clase>.java`, en
   el paquete por omisión (`ConciliacionEjemplo` usa `ArmadoDEEjemplo`: van juntos).
2. Al lado, un test JUnit 5 que llama al `main` de cada uno con `System.out` capturado y comprueba que
   aparezca cada línea de su salida esperada (la de `Operación:` con un id de 8 hexadecimales).
3. `mvn -o -pl sifen test -Dtest=<ese test>`, sin otros tests que usen el simulador corriendo en
   paralelo.
4. Borrar los archivos.

Los **once ejemplos de la entrada neutra** (desde el 2026-12-07; ocho de lo básico y tres del gestor de eventos) no se copian: son clases del módulo, en
`sifen/src/test/java/org/javabeanstack/sifen/ejemplos/`, y corren en cada build. Cada bloque de la guía es el texto de
su clase sin la cabecera de licencia, con la línea `package`. `EjemplosEntradaNeutraTest` y `EjemplosGestorEntradaTest` corren el `main` de cada una
con `System.out` capturado y exige su «Salida esperada» exacta, línea por línea; `AdvertenciasEntradaNeutraTest`
comprueba las advertencias de la mezcla con `Tg*` y de los errores de la remisión fuera de su tipo. Se corren solos con
`mvn -o -pl sifen test -Dtest='EjemplosEntradaNeutraTest,EjemplosGestorEntradaTest,AdvertenciasEntradaNeutraTest'`. Quien cambie un ejemplo
cambia también el bloque y la salida de esta guía.

Fuera del reactor, un `main` necesita en el classpath de **ejecución** `jbs-sifen`, su `-tests.jar`,
`saaj-impl`, la API `jakarta.xml.soap-api` y, si se quiere ver el log, `log4j-core`. Las dependencias
de arriba son de alcance `test` y **no alcanzan**: hay que declararlas como en
«[Dependencia](#dependencia)», con la API en `runtime` o `compile`, y el `-tests.jar` con el
alcance que use el `main`. Sin la API, el `main` falla con
`NoClassDefFoundError: jakarta/xml/soap/SOAPException`.

**Verificado el 2026-11-25** con un `main` empaquetado fuera del repo (un proyecto Maven desechable que
importa el `jbs-bom`, con este ejemplo en un jar y ejecutado con el classpath de runtime que arma
Maven, sin red): sin la API declarada, `NoClassDefFoundError`; con `jakarta.xml.soap-api` en
`runtime`, la salida esperada.

### Qué más ofrece el simulador

- `sim.config()` devuelve una `SifenConfig` ya lista: `DEV`, la URL del simulador, el certificado
  desechable en línea y el CSC de desarrollo. Es el atajo del ejemplo de arriba.
  `sim.config("empresa-a")` agrega un prefijo de empresa a la URL para separar los pedidos de
  varias empresas. `config(tenant, pkcs12, clave)` usa otro certificado de cliente.
- **Escenarios** con `sim.on(servicio, escenario)` (fijo; también por empresa, con
  `sim.on(empresa, servicio, escenario)`) o `sim.once(servicio, escenario)` (solo el próximo pedido de
  ese servicio, de cualquier empresa: no tiene variante por empresa; se pueden encolar varios): `Scenario.approved()`, `rejected(código, texto)`, `batchReceived()`,
  `batchInProcess()`, `batchCompleted(...)`, `deFound()`, `deNotFound()`, `rucFound()`,
  `rucNotFound()`, `eventRegistered()`, `eventRejected(...)`, `soapFault()`, `badGateway()`,
  `gatewayTimeout()`, `notSoap()`, `connectionCut()`, `delayed(demora, escenario)` y `noResponse()`.
  `sim.reset()` vuelve a los escenarios por omisión.
- **Respuestas grabadas de SIFEN-test** (2026-12-01): `RecordedResponses.scenario(clave)` da un escenario con el
  código y el mensaje que SIFEN-test devolvió de verdad en la batería de pruebas de la librería, para probar cómo reacciona
  la aplicación a cada uno. Son 18: rechazos de la recepción (`recepcion-1318`, `recepcion-1331`,
  `recepcion-2404`…), la observación `recepcion-1005`, el 0160 con sus tres mensajes, el 0100 de servidor y cinco
  rechazos de eventos (`evento-4003`, `evento-4009`, `evento-4010`, `evento-4065`, `evento-0100`).
  `RecordedResponses.entries()` las lista, y `entry(clave)` da además el servicio y el estado esperado:
  `sim.once(SimulatedService.RECEIVE_DE, RecordedResponses.scenario("recepcion-1331"))`. Llevan solo el código,
  el mensaje y la plantilla del simulador: ningún CDC ni dato real.
- **Qué llegó**: `sim.requests()`, `requests(servicio)` y `requests(empresa)` devuelven los pedidos
  recibidos (`RecordedRequest`): ruta, empresa, cuerpo, `dId`, CDC y el certificado TLS que usó el
  cliente.
- Para probar un **tiempo de lectura agotado**: `cfg.setHttpReadTimeout(300)` y
  `Scenario.delayed(Duration.ofMillis(1500), ...)` dan `JBS-CONEX-05`. En un `send`, además, dan
  `isOutcomeUnknown()`.

**Cuidado**: mientras haya un simulador abierto, `javax.net.ssl.trustStore*` apunta a un almacén
temporal. Es estado **global de la JVM**: las pruebas con el simulador no corren en paralelo con
otras que dependan del almacén de confianza. El último `close()` lo restaura.

Los tests que pegan al ambiente de pruebas real de SIFEN son otra cosa: llevan `@Tag("sifen-live")`,
se excluyen por omisión y solo corren contra `DEV` (ver «[Tests](../README.md#tests)» en el README).

## Despliegue en WildFly 41

| Tema | Qué hacer |
|---|---|
| Qué lleva el WAR | **Solo `jbs-sifen`** en `WEB-INF/lib` |
| SAAJ | Lo da el servidor: la API en el módulo `jakarta.xml.soap.api` y la implementación en `com.sun.xml.messaging.saaj`. Hace falta un perfil del servidor con el subsistema `webservices` activo, que es el que expone esos módulos. No empaquetar `saaj-impl`; `jakarta.xml.soap-api` va `provided` |
| log4j | Lo da el servidor (módulo `org.apache.logging.log4j.api`). `log4j-api` va **`provided`**, o excluido de la dependencia. El log de la librería pasa al subsistema de logging de WildFly |
| `jboss-deployment-structure.xml` | No hace falta para `jbs-sifen`. La firma no necesita declarar `java.xml.crypto`. Solo un WAR que lleve el **simulador** adentro (un WAR de prueba) necesita el módulo `jdk.httpserver` |
| Proxy con usuario hacia `https` | `-Djdk.http.auth.tunneling.disabledSchemes=` (vacío) en la JVM del servidor. Sin eso, `JBS-CONEX-11` |
| Log | Categoría `org.javabeanstack.sifen` en **INFO** en todo servidor con datos reales (ver el aviso del nivel DEBUG en «[Log, id de operación y traza](#log-id-de-operación-y-traza)»). La traza, apagada |
| Varios WAR | Cada WAR tiene su `SifenClientRegistry`. El doble envío entre WAR o nodos lo controla el estado en la base de la aplicación |
| Hilos | Cada llamada bloquea, y puede pasar de 60 s (ver «[Operaciones](#operaciones)»). No se hace dentro de una transacción abierta. Los envíos masivos van por lote; la conciliación, en una tarea de fondo |

Esta configuración se verificó con **un WAR** de prueba con solo `jbs-sifen` en WildFly 41:
dos empresas con `SifenClient.create`, `validateConfig`, `sign` → `send`, `queryDE` y `checkConnection`
contra el simulador, sin clases SAAJ en el WAR y sin errores en el log. Un **EAR** (el jar en `lib/` y
varios módulos) no está probado.

## Referencias

- [README del módulo](../README.md): resumen público, estado de la API (estable, provisional y mantenido
  por compatibilidad), configuración, despliegue, simulador, tests y la tabla «Cambios de comportamiento»
  respecto de `rshk-jsifenlib`, para migrar desde el fork.
- La foto de las firmas públicas: `src/test/resources/contract/api_v1.txt` (estable),
  `api_v1_provisional.txt` (`@Provisional`) y `api_v1_maintained.txt` (lo que se mantiene en `2.x` sin ser
  API v1).
- El javadoc de `ISifenClient` y de los tipos de `org.javabeanstack.sifen.api`: operaciones, resultados y
  estados.
- `ErrorCode` y `error_messages.properties` (`org.javabeanstack.sifen.core.exceptions`): los códigos de error
  de la librería, con su mensaje y su acción sugerida.
- `RuleCatalog` (`org.javabeanstack.sifen.core.validation`): las reglas de validación.
- [Diseño de la entrada neutra](entrada_neutra.md) (`api.extended`, provisional): la interfaz completa,
  los valores por omisión, las normalizaciones, los valores no admitidos, el conversor y la tabla de rutas de `pathOf`.
- `CasosFase12` y `CasosDePrueba` (`sifen/src/test/java/org/javabeanstack/sifen/test/casos/`): el catálogo
  de casos de prueba de facturación, con el número de cada caso que se cita en esta guía.
