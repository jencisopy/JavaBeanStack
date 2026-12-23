# JavaBeanStack
Framework para construcción de aplicaciones **Jakarta EE 11** (rama `master`; la rama `1.5.x` mantiene la línea Java EE 8)

## Business Stack: ## 
Contiene componentes para acceso, validación y grabación del dato.

![Business Layer](https://github.com/jencisopy/JavaBeanStack/blob/master/business/src/main/resources/images/javabeanstack_business.png)










## Lectura recorrida con cursor: `forEachObjsByQuery`

`IGenericDAO.forEachObjsByQuery(sessionId, jpql, parametros, maxRows, fetchSize, consumidor)` y su par en
`IDataLink` (sin `sessionId`) ejecutan una consulta JPQL en **una sola sentencia** y entregan cada fila a un
`IRowConsumer`, sin paginar con `offset`. Sirven para recorrer resultados grandes (por ejemplo, una exportación a
planilla) sin repetir en cada página el trabajo de las anteriores. Devuelven la cantidad de filas entregadas.

- **El cursor no sale del DAO.** `AbstractDAO` abre `Query.getResultStream()` (JPA estándar, sin clases de
  Hibernate), lo recorre y lo cierra con try-with-resources: al terminar, cuando el consumidor devuelve `false`, al
  llegar a `maxRows` (`setMaxResults`) y ante cualquier excepción. `fetchSize > 0` se pasa con el hint
  `org.hibernate.fetchSize`.
- **El consumidor corre dentro de la invocación del DAO**: no guarda la fila, no llama a escrituras y es breve
  por fila. Una proyección de una sola columna llega como arreglo de un elemento. Solo tiene sentido por la
  interfaz **local**: por la remota el consumidor viajaría serializado.
- **Excepciones del consumidor.** Salen del DAO envueltas en `RowConsumerException` (comprobada, para que el
  contenedor no las trate como excepción de sistema ni las envuelva en `EJBException`); `AbstractDataLink` la
  desenvuelve y quien llama recibe la original. Los errores de la lectura misma (base, driver) no se envuelven.
- **Transacción.** El método es `SUPPORTS`: sin transacción del que llama, la sesión de persistencia y la
  conexión son las de la invocación. Una lectura simple no necesita transacción.
- **Lectura anidada: requiere una transacción del que llama.** Si el consumidor hace otra lectura (otra
  llamada a `forEachObjsByQuery` o a cualquier método del DAO, por ejemplo la hoja hija de un libro de varias
  hojas), quien llama tiene que abrir una transacción **antes** del recorrido de afuera (por ejemplo, una
  `jakarta.transaction.UserTransaction` con su propio tope de tiempo) y cerrarla al terminar. Sin ella, al volver
  de la invocación anidada el cursor de afuera queda sin conexión administrada y el siguiente avance falla
  (`IJ031040` «Connection is not associated with a managed connection» en WildFly; hallazgo `I8-31` del plan
  `XLSEXP` de Maker, 2026-11-29). Dentro de la transacción el método se une a ella y las dos lecturas usan la
  misma sesión y la misma conexión; en SQL Server, la segunda sentencia obliga al driver a guardar en memoria el
  resto del resultado de afuera (tabla de abajo).
- **Parámetros.** Igual que `findListObjsByQuery`, `AbstractDataLink` **no** agrega los valores de la sesión
  (`:idempresa`, `:idcompany`, `:idperiodo`): los pasa quien llama. El DAO resuelve `:true`, `:false`, `:today`
  y `:now`.
- **Quién lo implementa.** En las interfaces es `default` (lanza `UnsupportedOperationException`, así los dobles de
  prueba no tienen que implementarlo); lo sobrescriben `AbstractDAO`, `AbstractDataService` (que delega en su DAO:
  la conexión de datos de una pantalla suele tener al servicio como DAO) y `AbstractDataLink`.

Cómo entrega las filas cada driver (el código es el mismo):

| Motor | Sin transacción | Con transacción |
|---|---|---|
| SQL Server (`mssql-jdbc`) | Lectura incremental (`responseBuffering=adaptive`): memoria plana | Igual; una segunda sentencia sobre la misma conexión obliga al driver a guardar en memoria el resto del resultado abierto |
| PostgreSQL (`pgjdbc`) | El driver ignora el `fetchSize` en autocommit y trae todo el resultado a memoria | Cursor del servidor de a `fetchSize` filas: memoria plana |
| Oracle | Lectura incremental de a `fetchSize` (por omisión, 10 filas) | Igual |

Con las unidades de persistencia dinámicas de `DBManagerV20` (`jbs.persistence.dynamic.enabled=true`), el
`@AroundInvoke` de `AbstractDAO` cierra al final de **cada** invocación los `EntityManager` dinámicos del hilo: una
lectura anidada desde el consumidor cerraría el del recorrido de afuera. Con el modo dinámico apagado (el valor
por omisión) no aplica.

## Lectura nativa recorrida con cursor: `forEachObjsByNativeQuery`

`IGenericDAO.forEachObjsByNativeQuery(sessionId, sql, parametros, maxRows, fetchSize, consumidor)` es el gemelo
**nativo** de `forEachObjsByQuery` (agregado el 2026-12-22, plan `CTBDNIT` de Maker, `DA28`): la misma entrega por
`IRowConsumer`, el mismo cierre del cursor, el mismo transporte de las excepciones del consumidor y los mismos
`maxRows` y `fetchSize`. La sentencia se arma como en `findByNativeQuery`: admite las constantes de consulta de la
unidad de persistencia (`{schema}`, `{schemacatalog}`, …) y los parámetros nombrados. Lo implementan `AbstractDAO` y
`AbstractDataService` (que delega en su DAO); en la interfaz es `default` y lanza `UnsupportedOperationException`.

- **El cursor necesita una transacción del que llama.** Sin transacción, el proveedor puede traer el resultado
  entero antes de entregar la primera fila, y el recorrido no ahorra memoria. Quien solo lee abre una transacción
  propia en **otro bean** (por ejemplo, un método `REQUIRES_NEW` con `@TransactionTimeout` explícito), recorre,
  y la **revierte** al terminar (`setRollbackOnly`); el método del DAO, que es `SUPPORTS`, se une a ella.
- **Un solo recurso por transacción.** Dentro de esa transacción no se lee ni se escribe en otra unidad de
  persistencia (por ejemplo, el catálogo): con datasources no XA, enlistar dos recursos falla
  (`ARJUNA012140` en WildFly).
- **El consumidor solo convierte cada fila.** Una lectura anidada desde el consumidor tiene las mismas reglas
  que en `forEachObjsByQuery`; lo que haga falta leer con los resultados se lee después de cerrar el cursor.
