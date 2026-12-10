# Registro de decisiones — DS-FS-20261209-2hvv

Inicio: 2026-12-10 14:57 · Fin de la Parte 1: 2026-12-10 15:01 · Fin: 2026-12-10 15:10

## Supuestos

| # | Supuesto | Por qué lo asumí | Qué cambiaría si es falso |
|---|---|---|---|
| S-01 | El instante de referencia del corte es `2026-12-15T15:00:00Z`, el mismo de los datos de 4.1 y de los ejemplos de 4.2. | El `GET` de ejemplo devuelve `saldoDisponible = 1450000`, `cupoDisponibleHoy = 1000000` y `ordenesVigentes = 1` solo si se evalúa en ese instante. | Si la evaluación usa la hora real del día de la prueba, el reloj de demo dejaría de cuadrar con el contrato y el seed tendría que generarse relativo a «ahora». |
| S-02 | El estado persistido es el último escrito por cajero, oficina o conciliación. El estado que se responde se calcula al consultar. | La columna `estado` guarda `COBRADA`, `ANULADA` o `VENCIDA` cuando esos actores escriben. `RT-2026-0000984` sigue `VIGENTE` en la tabla a las 15:00 UTC aunque expiró a las 14:40 UTC. El contrato pide el estado en el momento de la consulta. | Si el evaluador exigiera mutar la fila al vencer, haría falta un proceso que escriba `VENCIDA` y la reserva seguiría dependiendo de esa escritura. Los 12 reclamos por saldo retenido vienen precisamente de esperar esa escritura. |
| S-03 | Una orden reserva solo si su estado efectivo es `VIGENTE`. | En `2310045581`, a las 15:00 UTC, la única reserva vigente es `RT-2026-0000990` por 400.000. `1.850.000 - 400.000 = 1.450.000`. | Si `RT-2026-0000984` (250.000, ya expirada) también reservara, el disponible sería 1.200.000 y el ejemplo no cuadraría. |
| S-04 | El tope diario suma órdenes del día calendario de Colombia que están efectivamente vigentes o `COBRADA`. `ANULADA` y las vencidas no suman. | Con esa regla, el día del 15 en Colombia empieza a las `2026-12-15T05:00:00Z`. Entran `RT-2026-0000981` (600.000, cobrada) y `RT-2026-0000990` (400.000, vigente). El cupo es `2.000.000 - 1.000.000 = 1.000.000`. | Si las vencidas del día siguieran consumiendo tope, el cupo sería 750.000 y el ejemplo fallaría. Si el día fuera UTC, `RT-2026-0000977` entraría al 15 y el cupo también cambiaría. |
| S-05 | `RT-2026-0000977` pertenece al 14 de diciembre en Colombia. | Se creó a las `2026-12-15T03:40:05Z`, que son las 22:40 del 14 en UTC−5. No entra al tope del 15. | Si el día se cortara en UTC, esa cobrada de 300.000 reduciría el cupo del ejemplo. |
| S-06 | Tras crear la orden del ejemplo `POST` de 1.000.000 sobre `2310045581`, el disponible queda en 450.000 y el cupo del día en 0. | `1.450.000 - 1.000.000 = 450.000` y `1.000.000 - 1.000.000 = 0`. La nueva orden cuenta como vigente y como consumo del día. | Un cálculo distinto de reserva o de tope rompería el `201` de ejemplo. |
| S-07 | El tope de monto del contrato, 20.000 a 2.000.000 inclusive, aplica a personas y a empresas. | El contrato de `POST` fija ese rango sin distinguir segmento. El tope diario de empresa es más alto, pero el monto de una orden sigue el contrato publicado. | Si una empresa pudiera superar 2.000.000 por orden, la validación dejaría de ser la misma en cliente y servidor para el formulario de persona, y el contrato habría que versionarlo. |
| S-08 | Un monto es dispensable si está en el rango, es múltiplo de 10.000 y es distinto de 30.000. | Los cajeros solo tienen billetes de 20.000 y 50.000. Toda combinación es múltiplo de 10.000. Con esas denominaciones se puede armar cualquier múltiplo de 10.000 desde 20.000, salvo 30.000. Los 31 reclamos del semestre son códigos de montos que el cajero no podía entregar. | Si el cajero también tuviera billetes de 10.000, 30.000 pasaría a ser válido y la regla cambiaría. |
| S-09 | Los límites de tope diario y de órdenes vigentes dependen del prefijo del cliente dueño de la cuenta: `P-` usa 2.000.000 y 3; `E-` usa 400.000.000 y 5.000. | El glosario separa personas y empresas, y el cliente se identifica por ese prefijo. | Si el límite dependiera del tipo de cuenta, una persona con cuenta corriente tendría el mismo tope que hoy y la regla habría que documentarla de otro modo. El dato disponible es el `cliente_id`. |
| S-10 | «Yo mismo» en la pantalla envía el documento de la sesión simulada: `CC 79845120`. | El `POST` siempre recibe tipo y número de beneficiario. La sesión de `P-4101` entrega ese documento. | Si «yo mismo» debiera omitir el beneficiario, el contrato del cuerpo tendría que aceptar esa ausencia. |
| S-11 | Una cuenta inexistente y una cuenta de otro cliente responden igual: `403 CUENTA_NO_AUTORIZADA`. | El contrato define ese código cuando la cuenta no es del cliente. Distinguir «no existe» permitiría enumerar cuentas. | Si se pidiera `404` para la inexistente, se documentaría el cambio y se aceptaría esa filtración. |
| S-12 | Falta de `X-Cliente-Id` o valor en blanco responde `400 DATOS_INVALIDOS`. | La autenticación es simulada y el contrato no define un `401`. El encabezado es un dato de entrada obligatorio. | Con autenticación real, la ausencia de identidad sería `401` y la autorización seguiría siendo `403`. |
| S-13 | El dueño puede listar una cuenta `EMBARGADA`. Solo se impide crear órdenes si la cuenta no está `ACTIVA`. | `422 CUENTA_NO_DISPONIBLE` está definido para la creación. El listado solo declara `400` y `403`. | Si el embargo también ocultara el historial, el `GET` necesitaría un error de negocio que el contrato no publica. |
| S-14 | El identificador de ejemplo `RT-2026-0001024` es ilustrativo. | El seed llega hasta `RT-2026-0000991`. La primera orden nueva puede ser `RT-2026-0000992` si la secuencia es correlativa. | Si se exigiera exactamente `0001024` como primer id, la secuencia inicial se fijaría en 1024. |
| S-15 | El cursor de ejemplo muestra que el valor es opaco y va en Base64. La implementación puede incluir también el id. | Dos órdenes pueden compartir `creadaEn`. Sin desempate, una página puede repetir u omitir filas. | Si la evaluación comparara el cursor byte a byte con el ejemplo, habría que emitir exactamente `{"c":"<creadaEn>"}` y aceptar el riesgo de empate. |
| S-16 | El enmascarado conserva la longitud y deja visibles los últimos 4 caracteres, sustituyendo el resto por `X`. | Los ejemplos son `XXXXXX5581` y `XXXXXX8877`. | Un enmascarado de longitud fija cambiaría la forma de la respuesta sin cambiar la regla de los últimos 4. |
| S-17 | «Últimos 30 días» significa `creadaEn >= ahora - 30 días`, inclusive, comparado en UTC. | El listado se pide de la más reciente a la más antigua y el volumen de referencia cubre esa ventana. | Una ventana de 30 días calendario en Colombia cambiaría el borde respecto de una duración de 30 × 24 horas. Se elige la duración, y queda escrito. |
| S-18 | El día del tope se atribuye por `creadaEn` convertido a fecha de Colombia. | Las cobradas de ejemplo se cobran el mismo tramo en que se crean, y el tope habla de órdenes del día. | Si una orden creada ayer y cobrada hoy debiera consumir el tope de hoy, la atribución pasaría a `cobradaEn` para las cobradas. |
| S-19 | `GET /v1/retiros` de la cuenta `8800091542` se llama con `X-Cliente-Id: E-7710`. | Esa cuenta pertenece a `E-7710`. La sesión de la pantalla es `P-4101` y recibiría `403`. | La medición de rendimiento usaría otro cliente solo si la autorización se relajara, y eso no se hará. |
| S-20 | Las 42.000 órdenes de volumen son adicionales a las 10 órdenes de ejemplo y pertenecen solo a `8800091542`. | El enunciado pide esas 42.000 para esa cuenta, además de los datos de 4.1 cargados al iniciar. | Si las 10 de ejemplo contaran dentro de las 42.000, el volumen de esa cuenta sería otro y no coincidiría con el máximo de 42.000 en 30 días. |
| S-21 | El listado no devuelve el código, ni siquiera enmascarado. | El código solo viaja en el `201`. Ningún otro endpoint lo devuelve. | No hay cambio razonable dentro de este contrato. |
| S-22 | Un rechazo de negocio o de validación no inserta la orden ni altera el saldo. | El enunciado lo exige de forma explícita. La reserva se deriva de las órdenes vigentes; no hay un saldo reservado separado que pueda quedar escrito a medias. | Si la reserva fuera una columna, el rechazo tendría que revertir esa columna en la misma transacción. |

## Decisiones

### D-01 Monolito modular, no servicios separados

- **Tema:** arquitectura
- **Contexto:** El corte une creación, reserva, listado y una pantalla. Quien lo extienda debe poder agregar la anulación sin reconstruir el flujo. El incidente de producción mostró que listado y validación de cajero compartían pool y memoria; esa frontera sí importa, aunque el cajero no forme parte de este corte.
- **Alternativas consideradas:**
  - Servicios separados para cuentas, órdenes y consulta, con una transacción distribuida o un saga para que la orden y la reserva nazcan juntas. Aísla el listado de la escritura, y en dos horas introduce consistencia eventual justo donde un rechazo no puede dejar reserva.
  - Un BFF delante de la API, útil si hubiera varios clientes. Aquí hay una pantalla y el contrato ya es el de esa pantalla.
  - Capas técnicas globales (`controller`, `service`, `repository`) sin frontera de dominio. Arranca rápido y mezcla autorización, cálculo de vigencia y SQL, lo que complica la extensión.
  - Monolito modular por capacidad: creación de orden, consulta de cuenta y mapeo del contrato, con la persistencia detrás de puertos del dominio.
- **Decisión:** Un solo desplegable de servidor, organizado por capacidad, y la pantalla en su propio proyecto. La creación es la única operación que toma el bloqueo de la cuenta. La consulta no escribe.
- **Por qué:** La invariante de saldo, tope y vigentes se decide en un solo proceso y en una sola transacción. Separar servicios no mejora ese punto y sí debilita la atomicidad que el enunciado exige.
- **Consecuencias y trade-offs:** El listado y la creación comparten proceso y pool, igual que en el diseño que falló en producción. La diferencia es que el listado queda acotado a una página y a agregados. Si más adelante entra la validación de cajero, deberá tener límite de concurrencia propio, para que una lectura no deje sin capacidad al cobro.
- **Dónde se ve:** `backend/` y `frontend/`, con los documentos en la raíz.

### D-02 Modelo de concurrencia dentro del stack obligatorio

- **Tema:** stack
- **Contexto:** Una cuenta puede crear varias órdenes a la vez, y nunca se pueden superar saldo disponible, tope diario ni máximo de vigentes. El listado de empresa debe atender 20 solicitudes concurrentes sin materializar 42.000 filas. El stack del servidor no admite sustitución: Java 17 o superior, Spring Boot 3 y WebFlux de punta a punta. Spring MVC queda fuera.
- **Alternativas consideradas:**
  - Elixir sobre la BEAM, con un proceso por cuenta. Las creaciones de la misma cuenta entrarían al buzón de ese proceso y se aplicarían en serie, que es exactamente la exclusión mutua que pide la reserva. Un fallo en una cuenta no tumba las demás, y la supervisión reinicia el proceso sin arrastrar el estado de otras cuentas. Los errores de dominio se expresan como resultados etiquetados, no como excepciones que atraviesan la pila. Es el modelo más claro para este problema de concurrencia y aislamiento. Queda fuera porque la prueba fija Java, Spring Boot 3 y WebFlux, y porque el estado durable de la reserva seguiría necesitando la base de datos si el proceso se reinicia: el buzón serializa, la transacción conserva.
  - Ruby, con hilos o con Ractors. El bloqueo global del intérprete limita el paralelismo real, y el aislamiento entre cuentas depende de cómo se escriba el bloqueo, no del runtime. El manejo de errores por excepción es usable, pero no aporta una frontera de fallo por cuenta. También queda fuera del stack pedido, y no resuelve mejor que la base de datos la carrera sobre el mismo saldo.
  - Hilos virtuales de Java, con E/S bloqueante. Simplifican el código concurrente y escalan bien cuando cada solicitud espera en JDBC. No cumplen el modelo reactivo de punta a punta, y un bloqueo de fila seguiría siendo necesario: cambiar el modelo de hilos no serializa por sí solo las creaciones de una cuenta.
  - Kotlin con corrutinas sobre Spring. Reduce el ruido de Reactor y conserva la JVM. Introduce un segundo modelo de concurrencia junto al que la prueba pide evaluar, WebFlux y Reactor.
  - WebFlux en el controlador y JDBC bloqueante en el repositorio. El `Mono` ocultaría una llamada que ocupa el hilo del event loop, y bajo las 20 consultas concurrentes ese hilo es el recurso escaso.
- **Decisión:** Java 21, Spring Boot 3.4, WebFlux y Reactor hasta el acceso a datos con R2DBC. La exclusión mutua no se deja al scheduler: se serializa en la base, por cuenta, dentro de la transacción de creación. Los errores de dominio viajan como resultados del flujo y se traducen al contrato HTTP en un solo punto. Un fallo de una solicitud no altera el estado de otra cuenta.
- **Por qué:** Dentro de lo permitido, lo que Elixir resuelve con un proceso por cuenta se reproduce con un bloqueo por fila de cuenta, durable y válido aunque mañana haya más de una instancia. Lo que no se copia es el aislamiento del runtime: aquí el aislamiento se logra no compartiendo estado mutable de la reserva en memoria.
- **Consecuencias y trade-offs:** Reactor exige que ninguna etapa bloquee. El código es más largo que un servicio imperativo equivalente. A cambio, la regla de concurrencia queda en el dato compartido, no en un candado local que dejaría de servir con dos réplicas.
- **Dónde se ve:** `backend/pom.xml`, la cadena `Mono` de creación y el manejador único de errores.

### D-03 Persistencia reactiva y motor de arranque

- **Tema:** datos
- **Contexto:** La base es de elección libre, debe hablar el modelo reactivo y levantarse con un solo comando. Hay 42.000 órdenes que consultar por página y una creación que debe bloquear la cuenta mientras recalcula límites.
- **Alternativas consideradas:**
  - PostgreSQL con R2DBC. `SELECT ... FOR UPDATE`, aislamiento y tipos temporales son los de un banco en producción, y varias instancias pueden coordinarse sobre la misma fila. Exige un proceso aparte o Docker, y el enunciado pide un solo comando de arranque.
  - Redis como contador de reserva, con un script atómico, y otra base para las órdenes. El decremento sería rápido. La reserva dejaría de ser la suma de órdenes vigentes y volvería a ser un acumulado que el vencimiento tiene que actualizar, que es el origen de los saldos retenidos.
  - Un libro de movimientos, donde cada reserva y cada liberación son asientos. Audita mejor y obliga a proyectar el disponible en cada lectura. Es más modelo del que el corte necesita para dos endpoints.
  - H2 en archivo con R2DBC. Sobrevive al reinicio y deja un estado que ya no coincide con el seed de la evaluación.
  - H2 en memoria con R2DBC, esquema y datos creados al iniciar.
- **Decisión:** H2 en memoria mediante R2DBC. El bloqueo de creación se escribe como bloqueo de la fila de la cuenta, de modo que el mismo diseño pueda pasar a PostgreSQL sin cambiar la regla de negocio.
- **Por qué:** La evaluación tiene que levantar el corte sin infraestructura externa. El p95 depende de página, proyección e índice, no de que el motor sea el de producción. 42.000 filas caben en memoria.
- **Consecuencias y trade-offs:** El alcance real del bloqueo en H2 no es idéntico al de PostgreSQL entre sesiones. La prueba concurrente verifica el resultado observable: los límites no se superan. Queda como riesgo llevar este motor a varias réplicas.
- **Dónde se ve:** configuración R2DBC en `backend/src/main/resources/application.yml`.

### D-04 Construcción reproducible del servidor

- **Tema:** stack
- **Contexto:** Las pruebas del servidor deben correr con un solo comando documentado, en una máquina que puede no tener la misma herramienta global.
- **Alternativas consideradas:**
  - Gradle con catálogo de versiones y bloqueo de dependencias. Buen control de versiones y un segundo ecosistema de construcción para un solo módulo.
  - Maven con dependencias resueltas solo desde la instalación local de quien evalúa. El comando existe, y el resultado depende de lo que esa máquina ya tenga.
  - Maven Wrapper, con versiones fijadas en el POM, para que el comando de prueba no dependa del Maven instalado.
- **Decisión:** Maven Wrapper. El README documentará `./mvnw test` y, en Windows, `mvnw.cmd test`.
- **Por qué:** La reproducibilidad del comando pesa más que la herramienta. Un solo módulo no justifica catálogo ni multi-proyecto.
- **Consecuencias y trade-offs:** El wrapper forma parte de la entrega. No se agrega bloqueo estricto de dependencias transitivas; las versiones directas quedan fijadas por el BOM de Spring Boot.
- **Dónde se ve:** `backend/mvnw`, `backend/mvnw.cmd` y `README.md`.

### D-05 Estado de la pantalla y frontera con RxJS

- **Tema:** stack
- **Contexto:** El cliente debe ser Angular 17 o superior, con TypeScript y RxJS. La pantalla tiene formulario, resumen, página actual, cursor y el código que solo puede vivir en memoria.
- **Alternativas consideradas:**
  - Un almacén global al estilo NgRx o NGXS, con acciones para crear, paginar y ocultar el código. Ordena flujos grandes y, en una sola pantalla, agrega indirección sin un segundo consumidor del estado.
  - Estado local con signals, y RxJS reducido al `HttpClient`. Encaja con Angular reciente. El enunciado pide RxJS de forma explícita, y la paginación, el cambio de cuenta y la cancelación de la solicitud anterior se expresan bien como flujo.
  - Formularios por plantilla. Menos control sobre validación cruzada de monto, tipo de documento y beneficiario propio o de otra persona.
  - Componentes standalone, formulario reactivo y un servicio que expone las llamadas como flujos RxJS. El estado de la vista permanece en la pantalla.
- **Decisión:** Angular 19 standalone, formulario reactivo, `HttpClient` y RxJS para crear, listar, cambiar de cuenta y descartar respuestas que ya no corresponden a la cuenta visible. Sin almacén global.
- **Por qué:** Hay un solo consumidor. Cancelar la lista anterior al cambiar de cuenta evita pintar órdenes de otra cuenta, y eso es un problema de flujo, no de almacén.
- **Consecuencias y trade-offs:** Si aparecen más pantallas que compartan la orden recién creada, habrá que extraer el estado. El código en claro no sale de la memoria de esta vista.
- **Dónde se ve:** `frontend/` y el servicio de retiros.

### D-06 Reloj del dominio, no el reloj de la máquina

- **Tema:** diseño
- **Contexto:** Vigencia, ventana de 30 días y día de Colombia dependen del instante. Los ejemplos están calculados al `2026-12-15T15:00:00Z`. Una prueba que dependa del día en que se ejecute no puede afirmar el resumen del contrato.
- **Alternativas consideradas:**
  - `Instant.now()` en cada regla. Refleja producción y vuelve irreproducible el seed en cuanto cambia la fecha de evaluación.
  - La hora de la base de datos como única fuente. Evita desfases entre réplicas, y ata la regla de negocio al motor y dificulta fijar el instante en una prueba.
  - Un instante congelado por configuración, siempre igual a las 15:00:00Z. El ejemplo cuadra durante toda la sesión, y una orden nueva no vence a los 30 minutos.
  - `Clock` inyectado. En demo arranca en el instante del seed y avanza con el tiempo transcurrido. En pruebas se fija.
- **Decisión:** Toda regla temporal lee el `Clock` inyectado. La demo parte de `2026-12-15T15:00:00Z`. Las pruebas usan un reloj fijo o desplazable, incluido el borde de expiración y el cambio de día en Colombia.
- **Por qué:** El resumen del contrato se puede afirmar al arrancar, y el vencimiento sigue siendo observable durante la sesión.
- **Consecuencias y trade-offs:** El ejemplo numérico es exacto justo después del arranque. Después, una orden semilla vence cuando le corresponde. Eso es el dominio, no un defecto del ejemplo.
- **Dónde se ve:** bean de `Clock` y su sustitución en las pruebas.

### D-07 Carga inicial determinista

- **Tema:** datos
- **Contexto:** Al iniciar deben existir las cuentas, las órdenes de ejemplo y 42.000 órdenes de los últimos 30 días para `8800091542`, generadas por script. La medición de rendimiento no puede depender de un orden de carga manual.
- **Alternativas consideradas:**
  - Migración versionada más un `data.sql`. Separa esquema y datos, y deja el volumen de 42.000 filas como un archivo enorme o como un paso aparte.
  - Generación aleatoria en cada arranque. El p95 y el resumen de la empresa cambiarían entre corridas, y una falla dejaría de ser reproducible.
  - Un comando previo al arranque. Contradice el arranque con un solo comando y deja la medición vacía si alguien lo omite.
  - Inicializador de aplicación, determinista, con inserción por lotes, ejecutado después del esquema.
- **Decisión:** El arranque carga las 5 cuentas, las 10 órdenes de ejemplo y las 42.000 de volumen con semilla fija. Los identificadores de volumen usan un rango propio para no chocar con la secuencia de órdenes nuevas.
- **Por qué:** El seed y el volumen quedan listos para las pruebas y para la medición sin un paso previo.
- **Consecuencias y trade-offs:** El arranque incluye la carga. Se acepta y se acota con lotes. Si el tiempo de inicio resulta alto, se registra; no se saca el volumen del arranque.
- **Dónde se ve:** inicializador del backend.

### D-08 Volumen de empresa con estados posibles

- **Tema:** datos
- **Contexto:** La cuenta `8800091542` tiene saldo 3.480.000.000, tope diario de empresa 400.000.000 y máximo de 5.000 órdenes vigentes. El `GET` de esa cuenta es el que se mide con 20 solicitudes concurrentes.
- **Alternativas consideradas:**
  - Las 42.000 como vigentes. El listado tendría volumen, y el estado violaría el máximo de vigentes y podría reservar más que el saldo. El resumen medido dejaría de ser un estado que las reglas permitirían.
  - Las 42.000 cobradas el mismo día de Colombia. El tope diario quedaría agotado o superado, y el cupo del resumen sería artificial.
  - Montos fuera de la regla de billetes, solo para llenar filas. El dato dejaría de representar órdenes que el corte habría aceptado.
  - Mezcla determinista de `COBRADA`, `VENCIDA` y `ANULADA` a lo largo de 30 días, con un número bajo de vigentes efectivas, montos dispensables y dentro del rango del contrato.
- **Decisión:** El volumen sirve para exigir página, índice y agregados. No deja la cuenta en un estado imposible.
- **Por qué:** Medir sobre datos que las reglas rechazarían mezcla el costo de la consulta con un resumen incoherente.
- **Consecuencias y trade-offs:** El seed no simula un día de pago con miles de vigentes a la vez. Esa presión se prueba en la creación concurrente de una cuenta de persona, donde el máximo es 3 y la carrera es observable.
- **Dónde se ve:** generador de volumen y resumen de `E-7710`.

### D-09 Vigencia derivada, sin escritor de vencimiento

- **Tema:** diseño
- **Contexto:** El listado debe devolver el estado en el momento de la consulta. La conciliación nocturna escribe `VENCIDA` más tarde. Mientras tanto, la fila puede seguir guardada como `VIGENTE`. Los 12 reclamos por saldo retenido corresponden a órdenes ya vencidas que siguieron reservando.
- **Alternativas consideradas:**
  - Devolver el estado guardado. Es fiel a la columna y falso respecto del momento de la consulta. Mantiene la reserva después de `expiraEn`.
  - Un trabajo periódico que escribe `VENCIDA`. Acerca la columna al estado real y deja una ventana entre el vencimiento y la siguiente ejecución. Esa ventana es exactamente el saldo retenido.
  - Un temporizador por orden, al estilo de un proceso que despierta a los 30 minutos. En Elixir sería natural por orden. Aquí agrega estado en memoria, se pierde al reiniciar y no es la fuente de verdad si hay más de una instancia.
  - Derivar el estado al leer, al resumir y al autorizar una creación. La fila no se reescribe en la consulta.
- **Decisión:** Si el estado guardado es `VIGENTE` y el instante del reloj es mayor o igual que `expiresAt`, el estado efectivo es `VENCIDA`. `COBRADA`, `ANULADA` y `VENCIDA` ya guardadas se conservan. La consulta no actualiza la fila.
- **Por qué:** La reserva termina en el instante del vencimiento, sin esperar un escritor. Lo que cajero y oficina ya cerraron no se reinterpreta.
- **Consecuencias y trade-offs:** Columna y respuesta pueden diferir hasta la conciliación. Todo agregado repite la misma condición; filtrar solo por la columna reabre el reclamo.
- **Dónde se ve:** regla de estado efectivo, listado y resumen.

### D-10 Reserva derivada, no acumulada

- **Tema:** diseño
- **Contexto:** El disponible es el saldo menos los montos de las órdenes vigentes. Una vencida o anulada no reserva. Orden y reserva se registran juntas, y un rechazo no deja ninguna de las dos.
- **Alternativas consideradas:**
  - Columna `reserved_amount` en la cuenta, actualizada al crear y al vencer. La lectura es inmediata. Cualquier vencimiento, anulación o fallo que no actualice la columna deja el disponible mal, y el vencimiento derivado dejaría de liberar solo.
  - Tabla de retenciones, con una fila por reserva y una liberación explícita. Audita el ciclo y duplica el estado que ya expresa la orden vigente.
  - Recalcular la suma de órdenes efectivamente vigentes, dentro de la transacción de creación y en el resumen.
- **Decisión:** No persistir un acumulado. Insertar la orden vigente es registrar la reserva. El disponible resta esa suma al saldo guardado.
- **Por qué:** Cuando la orden deja de estar efectivamente vigente, deja de reservar sin una segunda escritura. Eso cierra el reclamo de saldo retenido.
- **Consecuencias y trade-offs:** Cada creación suma las vigentes de esa cuenta. El máximo es 3 en persona y 5.000 en empresa, así que la suma es acotada si se filtra por cuenta y vigencia, no por el historial de 42.000 filas.
- **Dónde se ve:** cálculo de disponible en creación y en listado.

### D-11 Tope diario en el calendario de Colombia

- **Tema:** diseño
- **Contexto:** El tope suma vigentes y cobradas del día. El día es el calendario de Colombia, UTC−5, sin horario de verano. Personas: 2.000.000. Empresas: 400.000.000.
- **Alternativas consideradas:**
  - Cortar el día en UTC. Más directo sobre el instante guardado, y distinto del glosario. Movería `RT-2026-0000977` al día 15 y cambiaría el cupo del ejemplo.
  - Contar toda orden creada hoy, incluidas anuladas y vencidas. Evita que el cupo se recupere al vencer, y no coincide con «vigentes y cobradas».
  - Acumular el consumo del día en una columna reiniciada a medianoche de Colombia. La lectura es barata y el reinicio, el vencimiento y la zona horaria pasan a ser escritores que pueden fallar por separado.
  - Sumar, para la fecha de Colombia del instante de creación, las órdenes efectivamente vigentes y las cobradas.
- **Decisión:** Aplicar S-04, S-05 y S-18. Si esa suma más el monto nuevo supera el tope del prefijo del cliente, la respuesta es `422 TOPE_DIARIO_EXCEDIDO`.
- **Por qué:** Con los datos de ejemplo, esa suma deja cupo 1.000.000, y la creación de 1.000.000 deja cupo 0. Las otras lecturas no reproducen el contrato.
- **Consecuencias y trade-offs:** Al vencer una orden del día, su monto deja de consumir tope. Es coherente con el texto vigente y debe poder explicarse. Una cobrada sigue consumiendo aunque después no esté vigente.
- **Dónde se ve:** cálculo de `cupoDisponibleHoy` y prueba del ejemplo de creación.

### D-12 Monto dispensable como error de campo

- **Tema:** diseño
- **Contexto:** El cajero solo tiene billetes de 20.000 y 50.000. El contrato admite enteros de 20.000 a 2.000.000. Los 31 reclamos del semestre fueron códigos de montos que el cajero no podía entregar.
- **Alternativas consideradas:**
  - Aceptar el rango y dejar la entrega al cajero. Traslada el error al momento del cobro, cuando el código ya fue emitido.
  - Calcular en cada solicitud si existe combinación de billetes, con búsqueda de combinaciones. Es correcto y más costoso que la regla cerrada: todo múltiplo de 10.000 desde 20.000 se puede armar, salvo 30.000.
  - Tabla de montos permitidos. Equivale a la regla cerrada y agrega un dato que hay que mantener si cambia el rango.
  - Rechazar como regla de negocio con un código `422` propio. Describe mejor la causa y sale de los códigos publicados.
  - Rechazar en la validación de entrada, sobre `monto`, con `400 DATOS_INVALIDOS`.
- **Decisión:** `400 DATOS_INVALIDOS` si el monto no es entero, está fuera de rango, no es múltiplo de 10.000 o es 30.000. El mensaje del campo indica que el cajero no puede entregar ese monto cuando la causa es la denominación.
- **Por qué:** El formulario puede asociar el error al monto. Los `422` publicados quedan para cuenta no disponible, saldo, tope y máximo de vigentes.
- **Consecuencias y trade-offs:** Un `422` sería más preciso como regla de negocio. Se prefiere el error de campo porque el contrato ya fijó esa lista y la pantalla debe mostrar el mensaje junto al monto.
- **Dónde se ve:** validación de creación y validación del formulario.

### D-13 Errores de dominio como resultado, no como excepción filtrada

- **Tema:** diseño
- **Contexto:** Una solicitud puede incumplir varias reglas. El contrato responde un código y, en validación, la lista de campos. La pantalla necesita distinguir error de campo, rechazo de autorización y rechazo de negocio.
- **Alternativas consideradas:**
  - Devolver todos los incumplimientos de negocio en una sola respuesta. Ayuda a corregir de una vez, y el contrato publica un `codigo` por error, no una lista de códigos de negocio.
  - Lanzar una excepción por cada regla y dejar que cada capa la traduzca. El mapeo se dispersa, y un fallo no previsto puede terminar como `500` con detalle interno.
  - Tratar el rechazo de negocio como resultado del caso de uso, con un único traductor hacia el estado HTTP y el cuerpo del contrato. La validación de forma sí acumula los campos inválidos, porque el `400` publica `campos`.
  - Orden fijo cuando hay más de un incumplimiento de negocio: forma, pertenencia, estado de la cuenta, máximo de vigentes, saldo disponible y tope diario.
- **Decisión:** La validación de forma devuelve todos los campos inválidos juntos. Las reglas de negocio se evalúan después, en ese orden, y la primera que falla determina la respuesta. Un error inesperado responde de forma genérica, sin traza, sin SQL y sin datos de la solicitud.
- **Por qué:** No se informa saldo ni tope de una cuenta ajena. No se habla de fondos de una cuenta que no puede operar. El cliente recibe un código estable, y la sustentación puede predecir cuál sale cuando dos reglas fallan a la vez.
- **Consecuencias y trade-offs:** Tras corregir un rechazo de negocio puede aparecer el siguiente. Es el costo de un código por respuesta.
- **Dónde se ve:** servicio de creación y traductor de errores.

### D-14 Autorización en el caso de uso, no en la pantalla

- **Tema:** seguridad
- **Contexto:** `X-Cliente-Id` simula la sesión. La autorización es obligatoria. La pantalla de `P-4101` solo ofrece sus dos cuentas, y eso no protege la API.
- **Alternativas consideradas:**
  - Confiar en las cuentas que envía la pantalla. Cualquier llamada directa lee o debita una cuenta ajena.
  - Un filtro que solo compruebe que el encabezado existe. Autentica la presencia del dato y no la pertenencia de la cuenta.
  - Seguridad a nivel de fila en la base, con el cliente como predicado obligatorio. Correcta como defensa adicional, y opaca para devolver el `403` del contrato cuando la cuenta no corresponde.
  - Comprobar en creación y en listado que la cuenta pertenece al cliente del encabezado, antes de calcular saldo o devolver órdenes.
- **Decisión:** Ambos endpoints exigen el encabezado y operan solo si `account.customerId` coincide. Si no coincide, o la cuenta no existe, `403 CUENTA_NO_AUTORIZADA`.
- **Por qué:** La pertenencia es una regla del caso de uso. Tiene que cumplirse aunque la llamada no venga de la pantalla. La medición de la cuenta empresa usa `E-7710`, dueño de `8800091542`.
- **Consecuencias y trade-offs:** Mientras la identidad siga simulada, el encabezado se puede declarar. La pertenencia sí se aplica sobre la cuenta pedida. Ese límite queda en riesgos.
- **Dónde se ve:** comprobación previa a crear y a listar.

### D-15 La respuesta no revela si la cuenta existe

- **Tema:** seguridad
- **Contexto:** Hay que rechazar una cuenta que no es del cliente. Distinguir «no existe» de «es de otro» permite enumerar números de cuenta.
- **Alternativas consideradas:**
  - `404` si no existe y `403` si es ajena. Es la semántica HTTP habitual y filtra el padrón.
  - `404` en ambos casos. Oculta la diferencia y se aparta del código que el contrato define para la cuenta que no es del cliente.
  - `403 CUENTA_NO_AUTORIZADA` en ambos casos, con el mismo mensaje.
- **Decisión:** Misma respuesta para cuenta inexistente y cuenta ajena.
- **Por qué:** Quien no es dueño no obtiene una señal distinta según exista o no el número.
- **Consecuencias y trade-offs:** Un número propio mal digitado recibe el mismo rechazo que una cuenta ajena. Se acepta para no enumerar.
- **Dónde se ve:** respuestas `403` de ambos endpoints.

### D-16 Código irrecuperable, verificable después

- **Tema:** seguridad
- **Contexto:** El código tiene 6 dígitos, se muestra una sola vez y no se guarda en claro. Si se pierde, no se recupera. Más adelante el cajero tendrá que comprobarlo.
- **Alternativas consideradas:**
  - Guardarlo cifrado con una clave de la aplicación. Permite devolverlo otra vez, y el enunciado dice que no se puede recuperar.
  - SHA-256 sin secreto, con o sin sal. La sal evita tablas precalculadas y no impide probar un millón de combinaciones si se filtra la base.
  - Argon2id o BCrypt. Encajan un espacio tan pequeño frente a un ataque sin secreto, y encarecen cada creación y cada verificación futura en cajero. Siguen siendo defendibles si el hash debe resistir sin un secreto externo.
  - HMAC-SHA256 con sal por orden y un pepper de configuración, fuera de la fila.
- **Decisión:** `SecureRandom`, con ceros a la izquierda para no reducir el espacio. Persistencia solo del HMAC y de la sal. El claro existe en memoria durante la creación y en el `201`.
- **Por qué:** Sin el pepper, la fila no alcanza para reconstruir el código con un cálculo barato. La verificación futura puede repetir el HMAC sin haber guardado el secreto.
- **Consecuencias y trade-offs:** Quien obtenga base, sal y pepper puede recorrer el millón de códigos. Por eso el pepper no vive junto al hash y el código no se registra. Si el hash debiera resistir también con el pepper expuesto, el paso siguiente es un derivador lento.
- **Dónde se ve:** persistencia de `WithdrawalOrder` y respuesta `201`.

### D-17 El dato completo no sale de la API

- **Tema:** seguridad
- **Contexto:** Las respuestas enmascaran cuenta y documento, dejando los últimos 4 dígitos. Un enmascarado solo en pantalla deja el valor completo en la red y en cualquier otro consumidor.
- **Alternativas consideradas:**
  - Enmascarar únicamente en la pantalla. La respuesta sigue llevando el documento completo, y el almacenamiento o una herramienta del navegador pueden verlo.
  - Enmascarar en la consulta SQL, de modo que el valor completo ni siquiera llegue a la aplicación al listar. Reduce exposición en memoria y complica el enmascarado si la regla de longitud cambia.
  - Enmascarar en el servidor, al construir la respuesta, y no ofrecer un campo con el valor completo.
- **Decisión:** Creación y listado responden cuenta y documento enmascarados, con la longitud original y los últimos 4 caracteres visibles. El documento completo solo viaja en la solicitud de creación.
- **Por qué:** La protección no depende de que la pantalla se comporte bien.
- **Consecuencias y trade-offs:** La lista no permite reconstruir el documento del beneficiario. Para este flujo es lo deseado.
- **Dónde se ve:** respuestas de ambos endpoints y la lista de la pantalla.

### D-18 Identificador único bajo creación concurrente

- **Tema:** datos
- **Contexto:** Los identificadores de ejemplo tienen la forma `RT-2026-0000990`. Varias creaciones pueden ocurrir a la vez, sobre la misma cuenta o sobre cuentas distintas.
- **Alternativas consideradas:**
  - UUID. Único sin coordinación, y distinto del formato visible del dominio.
  - ULID u otro identificador ordenable por tiempo. Único y ordenable, y también distinto del formato de los datos de ejemplo.
  - Máximo actual más uno. Bajo concurrencia, dos solicitudes leen el mismo máximo y producen el mismo identificador, o una de las dos falla por clave duplicada después de haber calculado la reserva.
  - Secuencia de base de datos, o contador persistido incrementado de forma atómica, dentro de la transacción de creación.
- **Decisión:** Contador persistido, incrementado de forma atómica. El identificador es `RT-`, año UTC del reloj inyectado y consecutivo de 7 dígitos.
- **Por qué:** Conserva el formato del dominio y no depende de una lectura previa del máximo.
- **Consecuencias y trade-offs:** El contador serializa un instante breve de todas las creaciones, no solo las de una cuenta. Se acepta frente a un identificador duplicado. Si el volumen de escritura creciera, una secuencia por año con asignación en bloque reduciría esa contención.
- **Dónde se ve:** generación del id al insertar la orden.

### D-19 Paginación por clave, no por desplazamiento

- **Tema:** rendimiento
- **Contexto:** El listado devuelve órdenes de los últimos 30 días, de la más reciente a la más antigua, de a 20. En producción, devolver el historial completo produjo respuestas de unos 14 MB. La respuesta medida debe quedar por debajo de 50 KB.
- **Alternativas consideradas:**
  - Devolver el historial completo. Es el diseño del incidente.
  - `OFFSET` con número de página. Permite saltar a una página, y se degrada al avanzar porque la base recorre las filas omitidas. Además, una orden nueva desplaza las siguientes y puede repetir u omitir filas.
  - Cursor firmado con HMAC. Impide alterar el punto de lectura. El cursor de este listado solo marca posición; la cuenta sigue sujeta a autorización. La firma agrega gestión de clave sin cambiar qué cuenta se puede leer.
  - Paginación por clave, con `createdAt` e `id`, en ese orden descendente.
- **Decisión:** Página de 20. El cursor opcional es Base64 URL de la última fecha e id entregados. Se piden 21 filas para saber si hay siguiente. Un cursor mal formado responde `400 DATOS_INVALIDOS`.
- **Por qué:** La página siguiente continúa desde la última fila vista, sin recorrer las anteriores y sin depender de un número de página que las inserciones desplazan. El desempate por id cubre órdenes del mismo instante.
- **Consecuencias y trade-offs:** No hay salto directo a una página arbitraria. La pantalla avanza y puede volver con la pila de cursores ya visitados.
- **Dónde se ve:** `GET /v1/retiros` y los controles de paginación.

### D-20 El resumen no materializa el historial

- **Tema:** rendimiento
- **Contexto:** La cuenta empresa puede tener 42.000 órdenes en 30 días. El resumen necesita disponible, cupo del día y cantidad de vigentes. Durante el incidente, la sentencia más ejecutada leía todas las columnas del historial de la cuenta.
- **Alternativas consideradas:**
  - Cargar las órdenes de la cuenta y calcular en memoria. El costo y la memoria crecen con el historial, y 20 solicitudes concurrentes multiplican esa materialización. Es el patrón que subió el heap y las pausas de recolección.
  - Guardar el resumen en la cuenta y actualizarlo en cada cambio. La lectura es barata, y el vencimiento derivado obliga a recalcular o a guardar un resumen que envejece.
  - Agregaciones en base de datos, filtradas por cuenta, con la condición de vigencia efectiva. El listado proyecta solo las columnas de la respuesta y no lee el hash del código.
- **Decisión:** Sumas y conteos en la base. La página y el resumen no cargan las 42.000 filas.
- **Por qué:** El tiempo del `GET` debe depender de la página y de agregados acotados. Así el p95 de 200 ms y el límite de 50 KB son alcanzables bajo 20 solicitudes concurrentes.
- **Consecuencias y trade-offs:** La regla de estado efectivo se expresa en la consulta, con el instante del reloj. Es más trabajo que filtrar en memoria, y es lo que evita repetir el consumo del incidente.
- **Dónde se ve:** consultas de listado y de resumen.

### D-21 Índice como apoyo de la página, no como corrección del volumen

- **Tema:** rendimiento
- **Contexto:** El listado filtra por cuenta y fecha, y ordena por creación e id. En el incidente se creó un índice sobre cuenta y fecha, y la respuesta siguió siendo de 14,0 MB y unos 1790 ms.
- **Alternativas consideradas:**
  - Sin índice, confiando en que H2 en memoria recorre rápido. Con 42.000 filas y 20 solicitudes concurrentes, el recorrido se repite en cada página y en cada agregado.
  - Índice solo por cuenta. Localiza la cuenta y deja el orden y el rango de fechas para un filtro posterior.
  - Índice por `(account_number, created_at, id)`, alineado con el predicado y el orden de la página, y útil como prefijo de acceso por cuenta para los agregados.
  - Índice cubriente con todas las columnas de la respuesta. Reduce lecturas y encarece cada inserción; para 20 filas proyectadas no es la primera necesidad.
- **Decisión:** Índice alineado con cuenta, fecha de creación e id. Toda consulta del listado entra por cuenta. El índice no sustituye la paginación.
- **Por qué:** El incidente ya mostró que indexar sin acotar la respuesta no recupera el servicio. Aquí el índice sirve a una página de 20, no a una descarga completa.
- **Consecuencias y trade-offs:** Cada inserción mantiene el índice. El volumen de escritura de este corte lo permite.
- **Dónde se ve:** definición del esquema.

### D-22 Serializar por cuenta, no por proceso

- **Tema:** diseño
- **Contexto:** Una cuenta puede generar varias órdenes a la vez. Nunca se superan el saldo disponible, el tope diario ni el máximo de vigentes. Dos cuentas distintas no deberían esperarse entre sí.
- **Alternativas consideradas:**
  - Leer límites, insertar y confiar en que no coincidan dos escrituras. Es la carrera clásica: ambas leen el mismo disponible y ambas insertan.
  - Un mutex en memoria por número de cuenta, equivalente local al buzón de un proceso por cuenta. Serializa dentro de una sola instancia y deja de proteger si el proceso se reinicia a mitad de la operación o si más adelante hay otra instancia. Tampoco cubre la transacción con la base.
  - Bloqueo optimista con versión en la cuenta. Detecta el choque al escribir. Bajo contención hay que reintentar, y un reintento de creación puede emitir otro código y confundir el resultado si el primero sí quedó guardado. Rechazar el conflicto con un error nuevo sale del contrato publicado.
  - Aislamiento serializable de toda la transacción. Protege la invariante y aborta por conflictos que luego hay que reintentar, con el mismo problema del código ya generado.
  - Bloqueo pesimista de la fila de la cuenta, dentro de la transacción, antes de recalcular vigentes, disponible y tope.
- **Decisión:** La creación bloquea la fila de la cuenta, recalcula los tres límites con el estado efectivo y solo entonces inserta. Si una regla falla, la transacción termina sin insertar. El código se genera antes de insertar, y si la transacción no confirma, ese código no queda asociado a ninguna orden.
- **Por qué:** La exclusión queda en el dato que ambas solicitudes comparten. Cuentas distintas bloquean filas distintas. No hace falta reintentar una creación ni inventar un código de conflicto.
- **Consecuencias y trade-offs:** Las creaciones concurrentes de la misma cuenta esperan. Es el costo de no exceder los límites. Una espera larga no debe superar el corte de 8 segundos de la pasarela en este volumen; si lo superara, el cliente no reintenta y reconcilia con el listado.
- **Dónde se ve:** transacción de creación y prueba con creaciones simultáneas.

### D-23 Una transacción para bloqueo, comprobación e inserción

- **Tema:** datos
- **Contexto:** La orden y su reserva se registran en la misma operación. Una solicitud rechazada no deja orden ni reserva. Un corte a mitad de camino no puede dejar la orden guardada y la reserva sin efecto, o al revés.
- **Alternativas consideradas:**
  - Insertar la orden y después actualizar un saldo reservado. Entre ambas escrituras hay una ventana inconsistente, y un rechazo posterior tendría que compensar.
  - Confirmar la orden y publicar un evento para que otro componente reserve. Encaja en un saga y admite un estado intermedio que este contrato no tiene.
  - Una transacción reactiva que cubre el bloqueo, las comprobaciones y la inserción. Como la reserva se deriva de la orden vigente, confirmar la inserción confirma la reserva.
- **Decisión:** Una sola transacción. Cualquier error la revierte. El rechazo no escribe la orden.
- **Por qué:** No queda una orden sin efecto sobre el disponible, ni una reserva sin orden.
- **Consecuencias y trade-offs:** El hash se calcula dentro del mismo flujo, antes de insertar, para no persistir el claro mientras tanto.
- **Dónde se ve:** servicio de creación.

### D-24 Un corte de red no se convierte en una segunda orden

- **Tema:** diseño
- **Contexto:** La pasarela corta a los 8 segundos con `504` aunque el servidor siga procesando. El código solo puede entregarse en el `201` y no se guarda en claro.
- **Alternativas consideradas:**
  - Reintentar el `POST` ante timeout, con espera creciente. Si la primera solicitud sí confirmó, la segunda crea otra orden, otra reserva y otro código.
  - Clave de idempotencia, guardando la respuesta completa durante unos minutos. Permite repetir el `201` y obliga a conservar el código en claro o a cifrarlo solo para ese reintento. Es la solución correcta cuando el cliente debe reintentar, y contradice en este corte la regla de no persistir el código.
  - Clave de idempotencia que, ante repetición, responde que la orden existe y no vuelve a entregar el código. Evita el duplicado y deja a la persona sin el código, que es el mismo resultado que consultar la lista.
  - Un solo envío, botón deshabilitado mientras la solicitud está en curso, y reconciliación con el listado si la respuesta se pierde.
- **Decisión:** El cliente envía el `POST` una vez. Ante `504`, timeout o corte, informa que la orden pudo haberse creado, refresca la lista y no reenvía. No se agrega clave de idempotencia en este corte.
- **Por qué:** Reintentar a ciegas duplica reserva. Guardar el claro para repetir la respuesta debilita que el código no se pueda recuperar.
- **Consecuencias y trade-offs:** Si la orden se creó y la respuesta se perdió, el código no vuelve a mostrarse. La orden aparece en la lista. Cuando exista la anulación, se podrá liberar esa reserva sin esperar los 30 minutos.
- **Dónde se ve:** manejo de error del envío en la pantalla.

### D-25 Trazas sin secretos y sin estado en el navegador

- **Tema:** seguridad
- **Contexto:** Ni el código ni los números completos pueden quedar en registros. Ningún dato de las órdenes va al almacenamiento del navegador. En el incidente, un `POST` dejó cuenta, documento y monto en el log.
- **Alternativas consideradas:**
  - Registrar el cuerpo de la solicitud y de la respuesta para soporte. Permite reconstruir el caso y deja el código y el documento en un archivo que se copia.
  - Registrar el cuerpo con el código omitido y el documento completo. El documento sigue siendo dato personal y el enunciado pide no dejar números completos en registros.
  - Registrar identificador de orden, cliente y valores ya enmascarados. El estado de la pantalla permanece en memoria, sin `localStorage`, `sessionStorage` ni cookies de órdenes.
- **Decisión:** Logs sin código, sin cuenta completa y sin documento. El frontend no persiste órdenes, códigos ni documentos.
- **Por qué:** Un equipo compartido, o un log copiado, no debe conservar lo necesario para retirar el efectivo o identificar el documento. Responde a los 17 fraudes en computadores compartidos, junto con mostrar el código una sola vez.
- **Consecuencias y trade-offs:** Un reclamo posterior se rastrea por id de orden, no por documento completo.
- **Dónde se ve:** mensajes de log del backend y ausencia de escrituras de almacenamiento en el frontend.

### D-26 Exposición breve del código en la pantalla

- **Tema:** seguridad
- **Contexto:** El código se muestra una sola vez. En equipos compartidos, dejarlo visible permitió tomarlo de la pantalla.
- **Alternativas consideradas:**
  - Dejarlo visible mientras dure la vista. Cómodo para anotarlo, y permanece expuesto si la persona se aleja.
  - Ocultarlo solo al recargar. Una recarga no ocurre si la pantalla queda abierta.
  - Ocultamiento automático por tiempo, con aviso previo. Reduce la exposición aunque nadie pulse nada, y puede ocultarlo antes de que se anote si el plazo es corto.
  - Mostrarlo tras el `201` en una región anunciada, con una acción explícita para ocultarlo, y borrarlo de la memoria de la vista al ocultarlo, al cambiar de cuenta o al cerrar el aviso.
- **Decisión:** Exposición bajo control de la persona, con borrado al ocultar. El aviso indica que no podrá recuperarse. No se vuelve a pedir al servidor.
- **Por qué:** Reduce el tiempo en pantalla sin retirar el código antes de que pueda anotarse. El ocultamiento automático queda como mejora, no como condición del corte.
- **Consecuencias y trade-offs:** Si se oculta antes de anotarlo, no hay recuperación.
- **Dónde se ve:** panel de resultado de la pantalla.

### D-27 Origen de desarrollo acotado

- **Tema:** seguridad
- **Contexto:** En local, la pantalla y la API no comparten origen.
- **Alternativas consideradas:**
  - CORS abierto a cualquier origen. Evita configurar el puerto y permite que otra página del navegador llame a la API con el encabezado simulado.
  - Solo proxy de desarrollo hacia `/v1`. Evita CORS en ese modo y deja sin camino a una llamada directa durante la revisión.
  - CORS limitado al origen local de Angular, más proxy de `/v1` en el servidor de desarrollo.
- **Decisión:** Permitir `http://localhost:4200` y configurar el proxy. No se abre CORS a cualquier origen.
- **Por qué:** La pantalla puede llamar a la API en local sin aceptar orígenes arbitrarios.
- **Consecuencias y trade-offs:** Otro puerto de frontend exige ajustar el origen permitido. Queda en el README.
- **Dónde se ve:** configuración CORS del backend y proxy del frontend.

### D-28 Una vista, con estados de carga separados

- **Tema:** diseño
- **Contexto:** La Parte 2 pide una sola pantalla: formulario arriba y, abajo, resumen y lista paginada. No se espera diseño de alta fidelidad.
- **Alternativas consideradas:**
  - Rutas distintas para crear y para consultar. Separa estados y agrega navegación que el enunciado no pide.
  - Un asistente de varios pasos. Reduce lo visible a la vez y aleja el resumen, que debe verse después de crear.
  - Una vista con formulario, resultado, resumen y lista, y estados explícitos de carga, error y código recién emitido.
- **Decisión:** Una ruta. El beneficiario es «yo mismo» u «otra persona»; en el segundo caso se piden tipo y número de documento. El código recién emitido no se mezcla con las filas de la lista.
- **Por qué:** Es el corte pedido, y el resultado de la creación debe permanecer visible hasta que la persona lo oculte.
- **Consecuencias y trade-offs:** La vista concentra varios estados. Se manejan por separado para que un error de listado no borre el código que todavía no se ocultó, y para que ocultarlo no borre la lista.
- **Dónde se ve:** componente de la pantalla «Retiro sin tarjeta».

### D-29 La misma regla en dos capas, con el servidor como autoridad

- **Tema:** diseño
- **Contexto:** La validación debe ser coherente en cliente y servidor. Los errores de campo van junto al campo; los de negocio, como mensaje general.
- **Alternativas consideradas:**
  - Validar solo en el servidor. Una sola regla, y cada error de forma espera el viaje de red.
  - Validar solo en el cliente. Una llamada directa aceptaría montos que el cajero no puede entregar.
  - Validar en el cliente con reglas más laxas o más estrictas que el servidor. Produce aceptaciones locales que la API rechaza, o rechazos locales de montos válidos.
  - Repetir en el formulario las reglas de monto, billetes y documento, y volver a aplicarlas en el servidor. Los `400` con `campos` se asignan al control. `403` y `422` se muestran como mensaje general.
- **Decisión:** Doble validación alineada. El servidor decide. El cliente anticipa solo lo que el servidor también rechaza.
- **Por qué:** La persona corrige el dato sin esperar, y una llamada que no pasa por el formulario sigue rechazada.
- **Consecuencias y trade-offs:** La regla de billetes queda en dos lenguajes. Las pruebas de ambos lados fijan 30.000, un monto que no es múltiplo de 10.000 y un monto válido, para que no diverjan en silencio.
- **Dónde se ve:** validadores del formulario y manejador de errores de la API.

### D-30 Actualización por acción, no por temporizador

- **Tema:** rendimiento
- **Contexto:** La pantalla 2.3 pide la lista completa cada 10 segundos mientras alguna orden esté vigente. Sobre cuentas de empresa, esa repetición saturó pool y memoria. Los operadores de empresa dejan la pantalla abierta toda la jornada.
- **Alternativas consideradas:**
  - Repetir el temporizador con la lista paginada. Cada llamada es más pequeña, y el número de llamadas sigue creciendo con las sesiones abiertas. No hace falta para operar este corte.
  - Consulta condicional, enviando la fecha de la última orden vista y recibiendo solo lo nuevo. Es un buen diseño si más adelante hay que ver cobros sin recargar. El contrato actual no define esa consulta, y agregarla cambia el `GET` publicado.
  - Flujo de eventos del servidor hacia la pantalla. Evita preguntar cada 10 segundos y abre conexiones largas que este corte no necesita.
  - Actualizar al entrar, al cambiar de cuenta, al paginar, al pulsar actualizar y después de crear.
- **Decisión:** Sin intervalo automático. Un botón de actualización y la recarga posterior a la creación mantienen el resumen al día después de una operación de esta pantalla.
- **Por qué:** El listado de persona es pequeño, y el de empresa no debe multiplicarse por sesiones abiertas. La causa del incidente fue la repetición, no la falta de un dato en vivo.
- **Consecuencias y trade-offs:** Un cobro hecho en cajero no aparece solo. Quien opera la pantalla pide la actualización. Un seguimiento continuo posterior deberá ser incremental o condicional.
- **Dónde se ve:** ciclo de carga de la pantalla.

### D-31 Presentación en hora de Colombia, contrato en UTC

- **Tema:** diseño
- **Contexto:** Servidores y base de datos usan UTC. Los instantes viajan en ISO-8601 UTC. Quien usa el portal está en Colombia, y el día del tope también es el de Colombia.
- **Alternativas consideradas:**
  - Mostrar el instante ISO en UTC. Fiel al contrato y fácil de confundir con la hora en que vence la orden.
  - Mostrar la zona del navegador. Un equipo configurado en otra zona cambiaría la hora y podría cambiar el día visible.
  - Formatear en hora de Colombia, con la zona indicada, sin alterar lo que viaja por la API.
- **Decisión:** Persistencia y API en UTC. La pantalla muestra creación, expiración y cobro en hora de Colombia.
- **Por qué:** El vencimiento a 30 minutos se entiende en la hora local de la operación, y el contrato permanece comparable.
- **Consecuencias y trade-offs:** Hay una conversión solo de presentación.
- **Dónde se ve:** formato de fechas de la lista y del resultado.

### D-32 Semántica nativa con presentación en Tailwind

- **Tema:** diseño
- **Contexto:** La interfaz debe cumplir WCAG 2.2 AA en Chrome, Edge y Firefox. No se espera diseño de alta fidelidad.
- **Alternativas consideradas:**
  - Angular Material o un sistema de componentes. Aporta comportamiento accesible ya resuelto y agrega estilos, temas y una revisión de lo que esa librería renderiza. Para una pantalla, el costo de integración compite con el tiempo de las reglas.
  - Controles construidos con elementos genéricos y roles añadidos después. Es fácil dejar un botón que no recibe foco o un error que no se anuncia.
  - Elementos nativos, etiquetas asociadas y anuncios de error y de resultado, comprobados con una herramienta automática y con un recorrido por teclado.
  - La misma semántica nativa, con Tailwind CSS sobre esos controles, para definir fondo, contraste, foco visible y estados de la pantalla.
- **Decisión:** La página declara idioma español. Cada control tiene etiqueta. El beneficiario va en `fieldset` con `legend`. Los errores de campo usan `aria-invalid` y `aria-describedby`. Al fallar el envío, el foco va al primer campo inválido o al mensaje general. El código se anuncia en una región viva. La lista es una tabla con encabezados. La paginación se opera con teclado y el foco es visible. Los controles mantienen un tamaño de objetivo usable. Tailwind solo presenta esos controles, y los estados también se leen en texto.
- **Por qué:** La semántica nativa cubre el requisito de operación. Tailwind deja contraste, foco y jerarquía comprobables sin introducir una librería de componentes.
- **Consecuencias y trade-offs:** El aspecto deja de ser el estilo por defecto del navegador. Se conserva el comportamiento nativo y la revisión automática de accesibilidad.
- **Dónde se ve:** plantilla de la pantalla, `frontend/src/styles.css` y revisión automática de accesibilidad.

### D-33 Pruebas en la regla y en el contrato

- **Tema:** pruebas
- **Contexto:** La Parte 1 debe responder según las reglas, y las pruebas deben pasar con un solo comando. El ejemplo numérico fija reserva, vencimiento y tope.
- **Alternativas consideradas:**
  - Solo comprobación manual con un cliente HTTP. No se repite y no protege la concurrencia.
  - Solo pruebas HTTP de punta a punta. Cubren el contrato y dejan opaco el borde de los 30.000, el cambio de día en Colombia y el instante exacto de expiración.
  - Solo pruebas de dominio, sin levantar el contrato. Las reglas pueden estar bien y la respuesta puede enmascarar mal, devolver el código en el listado o traducir mal el error.
  - Pruebas de dominio para billetes, documento, estado efectivo y ventana del día, más `WebTestClient` para el ejemplo de creación, cada código de error, enmascarado, ausencia del código en el listado, paginación, autorización y creaciones concurrentes.
- **Decisión:** Las dos capas. La concurrencia se afirma por el resultado: después de solicitudes simultáneas, no se superan saldo, tope ni máximo de vigentes, y un rechazo no deja orden.
- **Por qué:** El ejemplo numérico demuestra la interpretación. La concurrencia es requisito, no un caso borde.
- **Consecuencias y trade-offs:** No se cubre validación en cajero ni anulación, porque no forman parte de los dos endpoints.
- **Dónde se ve:** pruebas del backend, ejecutadas con el comando del README.

### D-34 Medición concurrente del listado de empresa

- **Tema:** rendimiento
- **Contexto:** `GET /v1/retiros` de `8800091542`, con 20 solicitudes concurrentes, debe tener p95 de hasta 200 ms y menos de 50 KB por respuesta.
- **Alternativas consideradas:**
  - Una medición manual, una sola vez. No se repite y no ejerce concurrencia.
  - Medir una solicitud secuencial. Puede cumplir el tiempo y no representa las 20 solicitudes simultáneas.
  - Una prueba automatizada que, con el volumen ya cargado, lanza 20 solicitudes concurrentes como `E-7710`, calcula el percentil 95 y comprueba el tamaño de cada respuesta.
- **Decisión:** Dejar esa medición como prueba o script documentado, y registrar el valor obtenido.
- **Por qué:** Es la verificación no funcional del endpoint más exigido, sobre el volumen que el enunciado manda a generar.
- **Consecuencias y trade-offs:** El p95 depende de la máquina. Si una corrida queda cerca del límite, se registra el valor y las condiciones. No se relaja la paginación ni el cálculo por agregados para mejorar el número.
- **Dónde se ve:** prueba o script de rendimiento y README.

### D-35 Comportamiento de la pantalla y accesibilidad automática

- **Tema:** pruebas
- **Contexto:** Las pruebas del cliente deben pasar, y hace falta una revisión automática de accesibilidad.
- **Alternativas consideradas:**
  - Solo una prueba de extremo a extremo en navegador. Cubre el flujo real y depende de servidor, pantalla y navegador a la vez, lo que alarga el diagnóstico.
  - Solo la revisión automática. Puede pasar con un formulario que no mapea los errores del servidor.
  - Pruebas del formulario con el cliente HTTP simulado, más axe sobre la pantalla renderizada.
- **Decisión:** Probar validación, envío del documento propio cuando el beneficiario es el cliente, mapeo de errores de campo y generales, ocultamiento del código y ausencia de escrituras en almacenamiento del navegador. Ejecutar axe y documentar el comando.
- **Por qué:** Separa el comportamiento de la pantalla de la revisión de accesibilidad, y ambos quedan repetibles.
- **Consecuencias y trade-offs:** La revisión automática no sustituye el recorrido por teclado. Ese recorrido se registra aparte, sobre la pantalla renderizada.
- **Dónde se ve:** pruebas del frontend y comando de accesibilidad en el README.

### D-36 Alcance de la verificación

- **Tema:** pruebas
- **Contexto:** El registro debe indicar qué se probó, qué no y por qué.
- **Alternativas consideradas:**
  - Cubrir también cajero, anulación y autenticación real, que no forman parte del corte y consumen el tiempo de lo que sí se evalúa.
  - Limitar la prueba al camino exitoso de creación y listado. Deja sin evidencia los errores publicados, la autorización y la concurrencia.
  - Cubrir reglas, contrato, concurrencia, rendimiento, pantalla y accesibilidad, y declarar fuera lo que el corte no implementa.
- **Decisión:** Se prueban las reglas de creación, los errores publicados, la autorización, el enmascarado, la paginación, el estado derivado, la concurrencia de límites, el rendimiento del `GET` de empresa, el formulario y la accesibilidad automática. El recorrido por teclado se comprueba en Chrome y Edge. No se prueba autenticación real, cobro en cajero, conciliación nocturna, anulación, carga de muchos clientes a la vez, ni una sesión hablada con lector de pantalla.
- **Por qué:** El tiempo se usa en lo que el contrato y los requisitos no funcionales hacen observable.
- **Consecuencias y trade-offs:** Un defecto en un flujo no implementado no lo detecta esta suite. La guía de extensión indica las pruebas que la anulación deberá agregar.
- **Dónde se ve:** esta decisión y el README, después de ejecutar la suite.

### D-37 Causa del incidente leída en la recuperación, no en el primer evento

- **Tema:** operación
- **Contexto:** La Parte 3 pide cronología, hipótesis descartadas con la línea que las demuestra, causa raíz, capa, corrección y relación con el corte.
- **Alternativas consideradas:**
  - Atribuirlo a la renovación del certificado TLS, que es el primer evento del extracto. Las validaciones seguían sanas después de esa renovación, y reinstalar el certificado al final no reprodujo el fallo.
  - Atribuirlo a capacidad de base de datos. Con el pool agotado, la base estaba en CPU 21 % e IOPS 9 %.
  - Atribuirlo a la falta de índice. Después de crearlo, la respuesta siguió en 14,0 MB.
  - Atribuirlo a pool o réplicas insuficientes. Ampliarlos aumentó las solicitudes pendientes; la recuperación llegó al desactivar el refresco.
  - Seguir la secuencia de listados completos, sesiones de empresa, saturación del pool compartido, timeout del cajero y recuperación al apagar el refresco.
- **Decisión:** Tratar el incidente como un problema de cliente y servidor: listado sin paginación, refresco cada 10 segundos, pool y memoria compartidos con la validación de cajeros, y timeout traducido a «código inválido».
- **Por qué:** La recuperación coincide con el cese de la repetición, no con los cambios de certificado, capacidad o índice.
- **Consecuencias y trade-offs:** El corte no incluye el endpoint de cajeros. Lo que sí puede demostrar es paginar, responder poco y no repetir la lista por temporizador.
- **Dónde se ve:** `INCIDENTE.md`.

### D-38 La anulación se especifica antes de implementarla

- **Tema:** proceso
- **Contexto:** Otra persona debe poder agregar la anulación de una orden vigente, en API y en pantalla. El enunciado no pide implementarla en este corte.
- **Alternativas consideradas:**
  - Implementarla dentro de las dos horas. Deja la extensión hecha y resta tiempo a concurrencia, listado, pantalla y análisis.
  - Dejar solo una nota de que falta. No alcanza para extender el corte sin ayuda.
  - Especificar contrato, autorización, estado efectivo, bloqueo de la cuenta, idempotencia de una orden ya anulada, efecto en la pantalla y pruebas.
- **Decisión:** No implementar la anulación ahora. La guía describe cómo agregarla sin devolver el código y sin reinterpretar la vigencia.
- **Por qué:** El tiempo se reserva para los dos endpoints, la pantalla, las pruebas y el análisis. La guía es el entregable pedido para esa extensión.
- **Consecuencias y trade-offs:** Después de un `504` con creación exitosa, todavía no se puede anular. Queda esperar los 30 minutos de vigencia.
- **Dónde se ve:** `GUIA-EXTENSION.md`.

### D-39 Historia de cambios por pieza verificable

- **Tema:** proceso
- **Contexto:** La entrega es un repositorio Git con commits pequeños y descriptivos, y esa historia se revisa.
- **Alternativas consideradas:**
  - Un solo commit al final. Oculta el orden de construcción y obliga a defender todo el árbol como un bloque.
  - Un commit por archivo. Multiplica cambios que no se pueden ejecutar ni explicar por separado.
  - Un commit por pieza que ya se puede revisar: esqueleto, datos, creación, listado, pruebas de servidor, pantalla, pruebas de cliente y documentos finales, con mensajes en español.
- **Decisión:** Esa secuencia, sin incluir código en el avance de diseño. No se reescribe la historia salvo el caso en que un gancho modifique el commit recién creado y todavía no compartido.
- **Por qué:** Cada paso se puede explicar en la sustentación y, si el tiempo se corta, la historia muestra hasta dónde llegó el corte.
- **Consecuencias y trade-offs:** Hay más commits que en una entrega de un solo paso.
- **Dónde se ve:** historial Git, cuando exista, y `PLAN-120-MIN.md`.

### D-40 Código en inglés, commits y documentación en español

- **Tema:** proceso
- **Contexto:** El código va en inglés, incluidos los nombres de dominio. Los commits y la documentación van en español. El contrato JSON ya publica nombres en español.
- **Alternativas consideradas:**
  - Nombres de dominio en español, cercanos al enunciado y mezclados con un código que en el resto queda en inglés.
  - Traducir también los campos JSON. Homogeneiza el código y rompe el contrato que la pantalla y las pruebas deben enviar y recibir.
  - Código en inglés, mapeo hacia los nombres publicados, commits en español, documentación en español, y textos visibles en español porque los lee quien usa el portal.
- **Decisión:** Clases, campos internos, paquetes, pruebas y comentarios en inglés: `Account`, `WithdrawalOrder`, `availableBalance`, `customerId`. Serialización hacia `cuenta`, `monto`, `saldoDisponible` y `creadaEn`.
- **Por qué:** El código queda homogéneo, y la entrega escrita se revisa en español. El contrato no se traduce.
- **Consecuencias y trade-offs:** Hay un mapeo entre el modelo interno y el JSON publicado. Se acepta para no alterar los nombres publicados.
- **Dónde se ve:** documentos de la raíz, mensajes de commit y, más adelante, clases y DTOs.

### D-41 Instantes de respuesta con precisión de segundo

- **Tema:** diseño
- **Contexto:** El contrato publica instantes ISO-8601 en UTC, con precisión de segundo en los ejemplos. El reloj de demo avanza con fracciones de segundo, y `Instant.toString()` las incluye cuando existen.
- **Alternativas consideradas:**
  - Devolver el instante completo, con nanosegundos. Es ISO-8601 válido y cambia la forma de la respuesta respecto de los ejemplos publicados.
  - Guardar y responder solo segundos. Simplifica la comparación y pierde el orden fino de dos creaciones dentro del mismo segundo.
  - Conservar la precisión almacenada para ordenar y paginar, y publicar el instante truncado a segundos.
- **Decisión:** La respuesta formatea `creadaEn`, `expiraEn` y `cobradaEn` en UTC, truncados a segundos. El cursor sigue usando el instante almacenado y el identificador.
- **Por qué:** El contrato se mantiene estable durante la sesión de demo, y la paginación no depende del texto publicado.
- **Consecuencias y trade-offs:** Dos órdenes creadas en el mismo segundo pueden mostrar la misma hora. El orden de la lista sigue siendo el de creación y el identificador.
- **Dónde se ve:** `InstantFormat` y las respuestas de creación y listado.

### D-42 El listado visible descarta la consulta anterior

- **Tema:** diseño
- **Contexto:** Al cambiar de cuenta, actualizar o paginar, una respuesta anterior puede llegar después y pintar órdenes de otra consulta.
- **Alternativas consideradas:**
  - Ignorar respuestas cuyo número de cuenta no coincide. Evita mezclar cuentas y deja pasar una página anterior de la misma cuenta.
  - Bloquear nuevas consultas mientras una está en curso. Evita la carrera y hace esperar una acción que la persona ya pidió.
  - Encadenar las consultas con `switchMap`, de modo que la solicitud nueva cancele la anterior.
- **Decisión:** La pantalla emite cada consulta de listado a un flujo que cancela la anterior. Al cambiar de cuenta también oculta el código visible y limpia el resumen mientras llega la cuenta nueva.
- **Por qué:** La cuenta seleccionada es la única que debe verse, y el código no debe permanecer al salir de esa consulta.
- **Consecuencias y trade-offs:** Una consulta cancelada no actualiza la pantalla. Si la consulta nueva falla, el error queda visible y no se reutiliza el resumen anterior.
- **Dónde se ve:** `frontend/src/app/app.component.ts`.

### D-43 Cierre de huecos en ramas de trabajo

- **Tema:** proceso
- **Contexto:** La historia publicada quedó en `main`, con commits pequeños. El cierre posterior de pruebas y de comportamiento debe poder revisarse por pieza, sin reescribir lo ya compartido.
- **Alternativas consideradas:**
  - Reescribir la historia publicada para simular ramas desde el inicio. Cambia commits ya compartidos y obliga a reemplazar `main`.
  - Seguir confirmando directo sobre `main`. Mezcla el trabajo nuevo con la rama de entrega y no deja ver la integración.
  - Abrir ramas de trabajo desde el estado actual, confirmar por pieza e integrar a `main` con un merge que conserve esas ramas.
- **Decisión:** El cierre se hace en `feature/cierre-de-contrato`, `feature/cobertura-de-huecos` y `docs/evidencia-de-cierre`, y se integra a `main` con merge commits. La historia ya publicada no se reescribe.
- **Por qué:** Las ramas nuevas muestran el trabajo posterior sin alterar los commits que ya están en el remoto.
- **Consecuencias y trade-offs:** La historia inicial sigue siendo lineal en `main`. El flujo de ramas queda visible a partir de este cierre.
- **Dónde se ve:** historial Git de las ramas de cierre y sus merges.

### D-44 La pantalla explica el retiro y mueve el foco cuando aparece un resultado

- **Tema:** diseño
- **Contexto:** La pantalla tiene que dejar claro qué hace el retiro sin tarjeta, y el teclado debe llegar al resultado o al error que acaba de aparecer. El panel del código y el mensaje general se crean después de la respuesta, así que el foco solo puede moverse cuando ese elemento ya está en la página.
- **Alternativas consideradas:**
  - Dejar el foco en el botón de envío. Evita un salto y obliga a buscar el código o el error.
  - Mover el foco en el siguiente microtask. Es corto y puede ejecutarse antes de que el panel o el mensaje existan.
  - Presentar el flujo en tres pasos, montos sugeridos y estados escritos, y mover el foco después de actualizar la vista hacia el código, o hacia el mensaje general si la creación se rechaza.
- **Decisión:** La pantalla muestra el propósito, los tres pasos, el resumen, montos sugeridos y los estados en español. Al crear la orden, el foco pasa al panel del código. Al ocultarlo, vuelve al monto. Si el servidor rechaza la creación con un mensaje general, el foco pasa a ese mensaje, con contorno visible. Un error de tipo de documento lleva el foco al tipo.
- **Por qué:** Quien usa teclado o lector necesita encontrar el código de un solo uso y el rechazo, sin depender de que el mensaje quede solo anunciado fuera del foco.
- **Consecuencias y trade-offs:** El foco se mueve de forma programática. El contorno del panel y del mensaje general se dibuja al recibir ese foco.
- **Dónde se ve:** `frontend/src/app/app.component.html`, `frontend/src/app/app.component.ts` y `frontend/src/styles.css`.

## Lo que dejé fuera y por qué

- Anulación de una orden por el cliente: se especifica en la guía y no se implementa en este corte.
- Validación en cajero, intentos fallidos y estado `BLOQUEADA`: pertenecen a la versión en producción analizada en el incidente, no a los dos endpoints pedidos.
- Conciliación nocturna que escribe `VENCIDA`: el estado efectivo se calcula al consultar, y el proceso nocturno no forma parte del corte.
- Autenticación real, usuarios y proveedores de identidad: el enunciado pide simular la sesión con `X-Cliente-Id`.
- Idempotencia persistida del `POST`: repetir el `201` exigiría conservar el código o aceptar una segunda orden. Se evita el reintento y se reconcilia con el listado.
- Refresco automático, aunque sea paginado: no hace falta para operar la pantalla y reabre el patrón que multiplicó la carga.
- PostgreSQL y Docker como requisito de arranque: mejoran el parecido con producción y no son necesarios para levantar y evaluar este corte con un comando.
- Un proceso o un mutex en memoria por cuenta: serializa dentro de una instancia y no sustituye el bloqueo durable de la fila.
- Elixir o Ruby como implementación: el modelo de un proceso por cuenta es una referencia útil para la concurrencia, y el stack del servidor no admite sustitución.
- NgRx, más endpoints, más pantallas y diseño visual de alta fidelidad: el enunciado no los espera.
- Despliegue en la nube.
- Persistencia del código en claro, aunque fuera temporal, para soporte o reintentos.
- Registro de solicitudes completas.

## Qué se probará y qué no

Se ejecutaron las pruebas de dominio, el contrato de creación y listado, la autorización, el enmascarado, la paginación, la concurrencia del máximo de vigentes y la medición del `GET` de `8800091542` con 20 solicitudes concurrentes. En el cierre posterior también se cubrieron la segunda página, el cursor inválido, el código guardado como HMAC y no como texto, el rechazo que no altera la reserva, y la concurrencia de saldo disponible y de tope diario. En esta máquina, `backend` terminó con 25 pruebas correctas. El cliente terminó con 13 pruebas correctas, incluida la revisión con axe, el beneficiario distinto, la página siguiente, el corte `504` sin reintento, la cancelación del listado al cambiar de cuenta, el foco al monto cuando el envío vacío falla y el enlace para saltar al campo de cuenta. La respuesta paginada de la cuenta empresa quedó en 4.516 bytes y 20 órdenes. El p95 medido en la última corrida fue 125 ms, con máximo de 4.516 bytes, dentro del límite de 200 ms.

El recorrido por teclado se ejecutó en Chrome y en Edge sobre `http://localhost:4200`. El orden observado fue: enlace para saltar al formulario, cuenta, monto, montos sugeridos, beneficiario, generar orden y actualizar. El enlace de salto lleva el foco a la cuenta. Un envío vacío deja el foco en el monto, marca el campo como inválido y muestra «El monto es obligatorio». Un monto sugerido se puede elegir con teclado. Al crear la orden, el foco llega al panel del código, el siguiente tabulador llega a «Ocultar código», y al ocultarlo el foco vuelve al monto. Al rechazar por máximo de órdenes vigentes, el foco llega al mensaje general. Los controles recorridos muestran anillo de foco. En escritorio la lista se ve como tabla; en un ancho de 390 px la tabla se oculta, aparecen las tarjetas y no hay desborde horizontal. El contraste medido del encabezado, la ayuda del monto, la etiqueta y el botón principal quedó por encima de 4,5:1. El árbol de accesibilidad expone los nombres de cuenta, monto, beneficiario, acciones y tabla. Firefox no está instalado en esta máquina, así que esa comprobación renderizada no se ejecutó. Tampoco se ejecutó una sesión hablada con NVDA o Narrador.

Se probará el contrato de creación y listado, las reglas del glosario que esos endpoints aplican, la autorización, la protección de datos en las respuestas, la concurrencia sobre los límites, el rendimiento del listado de la cuenta con 42.000 órdenes, el formulario y la accesibilidad automática.

No se probará el cobro en cajero, la anulación, la autenticación real, ni una campaña de carga con muchas cuentas de empresa a la vez. Esas pruebas corresponden a una etapa posterior, cuando existan esos flujos o un ambiente más cercano a producción.

## Si tuviera más tiempo

- Verificar el bloqueo de creación también sobre PostgreSQL, con el mismo contrato.
- Aislar el pool de las consultas de listado del que usaría la validación de cajeros, y dar a esa validación un tiempo de espera propio.
- Tratar un timeout de infraestructura como error técnico reintentable por la red de cajeros, sin contarlo como intento fallido y sin bloquear la orden.
- Agregar la anulación descrita en la guía, con liberación inmediata de la reserva.
- Añadir una clave de idempotencia que guarde el resultado sin persistir el código en claro, por ejemplo con el código cifrado solo durante la ventana de reintento y entregado una vez.
- Medir el `GET` con varias cuentas de empresa concurrentes, no solo con 20 solicitudes sobre la misma cuenta.
- Recorrer la pantalla con un lector de pantalla en Chrome, Edge y Firefox, y repetir el recorrido renderizado en Firefox.
- Rotar el pepper del código y definir el procedimiento de verificación en cajero con comparación en tiempo constante.
- Evaluar un ocultamiento automático del código, con aviso previo, para el caso en que la pantalla quede abierta en un equipo compartido.
