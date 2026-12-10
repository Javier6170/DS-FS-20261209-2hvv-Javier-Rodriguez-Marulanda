# Prueba técnica — Desarrollador de Software (Full-Stack) — DS-FS-20261209-2hvv

## 1. Antes de empezar

- Tienes 120 minutos desde que abres este documento. Registra en DECISIONES.md la hora de inicio, la hora en que terminaste la Parte 1 y la hora de fin.
- Lee todo el enunciado antes de empezar. Las tres partes son obligatorias.
- Tiempo sugerido: Parte 1 30 min · Parte 2 25 min · Parte 3 20 min · DECISIONES.md 12 min.
- Si el tiempo no alcanza, trabaja en este orden: Parte 1, Parte 2, Parte 3. Entrega lo que tengas y explica en DECISIONES.md qué faltó y cómo lo resolverías.
- No se espera: más de un corte vertical; diseño visual propio de alta fidelidad; despliegue en la nube; integración con proveedores reales de autenticación; más endpoints, pantallas o entidades de los indicados.
- Si algo es ambiguo, no preguntes: decide, documenta el supuesto en DECISIONES.md y sigue.
- Se valora la solución más adecuada para el contexto descrito: rendimiento, seguridad, mantenibilidad y buenas prácticas. Que funcione no basta.

## 2. Contexto de negocio

Banco Sabana (entidad ficticia) ofrece el retiro sin tarjeta: desde el portal web, el cliente genera una orden para sí mismo o para otra persona, el banco reserva el monto y entrega un código de 6 dígitos que el beneficiario usa en cualquier cajero de la red, con su número de documento, dentro de los 30 minutos siguientes. Las empresas lo usan para pagar a trabajadores sin cuenta. En el último semestre hubo 60 reclamos: 17 fraudes en los que el código se tomó del computador compartido donde se generó (cafés internet, corresponsales), 12 por saldo retenido por órdenes ya vencidas y 31 por códigos para montos que el cajero no podía entregar. El viernes 4 de diciembre, día de pago de primas, los cajeros rechazaron como «código inválido» órdenes legítimas durante casi una hora.

## 3. Objetivo

Construir un corte vertical funcional del flujo «Retiro sin tarjeta» (API con persistencia y la pantalla que la consume), analizar el incidente del 4 de diciembre y dejar el corte listo para que otro desarrollador lo extienda.

## 4. Datos iniciales y glosario

Estos son los únicos insumos de la prueba. No necesitas buscar información externa.

### 4.1 Datos de ejemplo

Los datos reflejan el estado del martes 15 de diciembre de 2026 a las 15:00:00 UTC (10:00 en Colombia).

#### Cuentas

| numero | cliente_id | tipo | estado | saldo (COP) |
|---|---|---|---|---|
| 2310045581 | P-4101 | AHORROS | ACTIVA | 1.850.000 |
| 2310045599 | P-4101 | CORRIENTE | ACTIVA | 9.300.000 |
| 2310078820 | P-5202 | AHORROS | ACTIVA | 640.000 |
| 2310012267 | P-6303 | AHORROS | EMBARGADA | 5.200.000 |
| 8800091542 | E-7710 | CORRIENTE | ACTIVA | 3.480.000.000 |

#### Órdenes de retiro

La columna estado guarda el último estado registrado: COBRADA la escribe la red de cajeros al entregar el efectivo, ANULADA la escribe la oficina y VENCIDA la escribe la conciliación nocturna.

| id | cuenta | monto (COP) | beneficiario | estado | creada_en (UTC) | expira_en (UTC) | cobrada_en (UTC) |
|---|---|---|---|---|---|---|---|
| RT-2026-0000975 | 2310078820 | 200.000 | CC 1023456789 | COBRADA | 2026-12-15T04:50:00Z | 2026-12-15T05:20:00Z | 2026-12-15T05:08:00Z |
| RT-2026-0000977 | 2310045581 | 300.000 | CC 79845120 | COBRADA | 2026-12-15T03:40:05Z | 2026-12-15T04:10:05Z | 2026-12-15T03:52:31Z |
| RT-2026-0000979 | 2310078820 | 100.000 | CE 4471203 | VIGENTE | 2026-12-15T14:40:00Z | 2026-12-15T15:10:00Z | |
| RT-2026-0000981 | 2310045581 | 600.000 | CC 1015998877 | COBRADA | 2026-12-15T13:05:12Z | 2026-12-15T13:35:12Z | 2026-12-15T13:21:40Z |
| RT-2026-0000982 | 2310078820 | 80.000 | CC 1023456789 | VIGENTE | 2026-12-15T14:15:00Z | 2026-12-15T14:45:00Z | |
| RT-2026-0000984 | 2310045581 | 250.000 | CC 79845120 | VIGENTE | 2026-12-15T14:10:00Z | 2026-12-15T14:40:00Z | |
| RT-2026-0000986 | 2310045581 | 500.000 | CC 1015998877 | ANULADA | 2026-12-15T12:30:00Z | 2026-12-15T13:00:00Z | |
| RT-2026-0000988 | 2310078820 | 120.000 | CC 1023456789 | VIGENTE | 2026-12-15T14:52:10Z | 2026-12-15T15:22:10Z | |
| RT-2026-0000990 | 2310045581 | 400.000 | CC 1015998877 | VIGENTE | 2026-12-15T14:48:30Z | 2026-12-15T15:18:30Z | |
| RT-2026-0000991 | 2310012267 | 60.000 | CC 52111333 | VENCIDA | 2026-12-14T20:00:00Z | 2026-12-14T20:30:00Z | |

#### Sesión simulada

La pantalla trabaja con el cliente P-4101, identificado con CC 79845120. Su sesión simulada entrega `clienteId = P-4101`, su documento y sus cuentas: 2310045581 y 2310045599.

#### Volumen por segmento

| segmento | % de los clientes que usan el servicio | órdenes por cuenta en 30 días (mediana) | máximo en 30 días en una cuenta | % de las órdenes |
|---|---|---|---|---|
| Personas (P-) | 99,7 % | 2 | 9 | 38 % |
| Empresas (E-) | 0,3 % | 16.500 | 42.000 | 62 % |

Las empresas generan sus órdenes por lotes desde su ERP a partir de las 7:00, hora de Colombia, y sus operadores mantienen abierta la pantalla de retiros toda la jornada para ver qué órdenes se cobraron.

#### Extracto de registros del incidente del 4 de diciembre (horas en UTC)

```text
01 2026-12-04T11:55:02.110Z INFO  ops     certificado TLS de la conexión con la red de cajeros renovado
02 2026-12-04T12:00:00.420Z INFO  erp     cliente=E-7710 cuenta=8800091542 lote inicio ordenes=1400 en_paralelo=8
03 2026-12-04T12:00:03.880Z INFO  api     POST /v2/retiros cliente=E-7710 orden=RT-2026-0711201 201 dur=96ms
04 2026-12-04T12:06:40.002Z INFO  web     pantalla=retiros sesiones_abiertas_empresas=22 refresco=10s
05 2026-12-04T12:07:15.517Z INFO  api     GET /v2/retiros cliente=E-7710 cuenta=8800091542 200 ordenes=41236 bytes=13,8MB dur=2140ms
06 2026-12-04T12:10:00.000Z INFO  cajero  validaciones_min=310 p95=180ms timeouts=0
07 2026-12-04T12:21:44.931Z INFO  api     GET /v2/retiros cliente=E-3390 cuenta=8800044120 200 ordenes=28940 bytes=9,6MB dur=1870ms
08 2026-12-04T12:28:30.000Z INFO  web     pantalla=retiros sesiones_abiertas_empresas=61 refresco=10s
09 2026-12-04T12:31:12.400Z WARN  jvm     replica=api-2 heap_usado=88% gc_pausa=640ms
10 2026-12-04T12:31:15.021Z WARN  r2dbc   pool conexiones=40/40 pendientes=96
11 2026-12-04T12:31:16.302Z ERROR cajero  POST /v2/cajeros/validaciones cliente=P-5202 orden=RT-2026-0712877 dur=5000ms resultado=CODIGO_INVALIDO intento=1/3
12 2026-12-04T12:31:19.880Z INFO  db      cpu=21% iops=9% sentencia_mas_ejecutada="SELECT * FROM orden_retiro WHERE cuenta=? AND creada_en>=?" ejecuciones_min=366
13 2026-12-04T12:33:02.640Z ERROR cajero  POST /v2/cajeros/validaciones cliente=P-5202 orden=RT-2026-0712877 dur=5000ms resultado=CODIGO_INVALIDO intento=3/3 estado=BLOQUEADA
14 2026-12-04T12:34:40.117Z INFO  api     POST /v2/retiros cliente=P-5202 orden=RT-2026-0712990 201 dur=4870ms cuenta=2310078820 documento=1023456789 monto=300000
15 2026-12-04T12:35:00.000Z WARN  soporte 87 llamadas por «código inválido» en cajeros desde las 7:30
16 2026-12-04T12:40:00.000Z INFO  ops     cambio de emergencia: pool r2dbc 40→80 y réplicas api 3→6
17 2026-12-04T12:44:21.390Z WARN  jvm     replica=api-5 heap_usado=91% gc_pausa=1120ms
18 2026-12-04T12:44:23.005Z WARN  r2dbc   pool conexiones=80/80 pendientes=214
19 2026-12-04T12:45:10.000Z INFO  ops     certificado TLS de la red de cajeros revertido al anterior
20 2026-12-04T12:47:30.552Z ERROR cajero  POST /v2/cajeros/validaciones cliente=P-5202 orden=RT-2026-0712990 dur=5000ms resultado=CODIGO_INVALIDO intento=2/3
21 2026-12-04T12:52:00.000Z INFO  ops     cambio de emergencia: índice nuevo en orden_retiro(cuenta, creada_en)
22 2026-12-04T12:58:41.200Z INFO  api     GET /v2/retiros cliente=E-7710 cuenta=8800091542 200 ordenes=41890 bytes=14,0MB dur=1790ms
23 2026-12-04T13:05:00.000Z INFO  cajero  validaciones_min=520 p95=4900ms timeouts=23%
24 2026-12-04T13:06:12.774Z INFO  api     POST /v2/retiros cliente=P-5202 orden=RT-2026-0713544 201 dur=3920ms
25 2026-12-04T13:10:00.000Z WARN  soporte 312 llamadas; 1.140 órdenes BLOQUEADAS y 2.020 órdenes generadas de nuevo desde las 7:30
26 2026-12-04T13:20:00.000Z INFO  ops     cambio de emergencia: refresco automático de la pantalla de retiros desactivado (web.retiros.refresco=false)
27 2026-12-04T13:21:30.118Z INFO  r2dbc   pool conexiones=12/80 pendientes=0
28 2026-12-04T13:22:00.000Z INFO  jvm     heap_usado=34% gc_pausa=18ms
29 2026-12-04T13:25:00.000Z INFO  cajero  validaciones_min=505 p95=170ms timeouts=0,2%
30 2026-12-04T13:45:00.000Z INFO  ops     servicio estable; certificado TLS nuevo instalado otra vez sin novedad; lote E-7710 terminado (1.400 órdenes, 0 errores)
```

### 4.2 Contrato de API o sistema bajo prueba

#### API del nuevo flujo (la construyes tú)

En todas las llamadas, el encabezado `X-Cliente-Id` identifica al cliente autenticado (la sesión se simula). Los ejemplos corresponden al instante de los datos de 4.1, antes de cualquier orden nueva.

`POST /v1/retiros`

- Cuerpo: `{"cuenta":"2310045581","monto":1000000,"beneficiario":{"tipoDocumento":"CC","numeroDocumento":"1015998877"}}`
- `monto`: entero en pesos, de 20.000 a 2.000.000. `beneficiario`: tipo CC o CE y número según 4.3.
- 201: `{"id":"RT-2026-0001024","estado":"VIGENTE","codigo":"483920","cuenta":"XXXXXX5581","monto":1000000,"beneficiario":{"tipoDocumento":"CC","numeroDocumento":"XXXXXX8877"},"creadaEn":"2026-12-15T15:00:00Z","expiraEn":"2026-12-15T15:30:00Z","saldoDisponible":450000,"cupoDisponibleHoy":0}`
- El código solo viaja en esta respuesta: ningún otro endpoint lo devuelve.
- 400 `DATOS_INVALIDOS`, con la lista de campos y mensajes.
- 403 `CUENTA_NO_AUTORIZADA`: la cuenta no es del cliente.
- 422 `CUENTA_NO_DISPONIBLE`: la cuenta no está ACTIVA.
- 422 `SALDO_INSUFICIENTE`: el saldo disponible para retiro no cubre el monto.
- 422 `TOPE_DIARIO_EXCEDIDO`.
- 422 `MAXIMO_ORDENES_VIGENTES`.

`GET /v1/retiros?cuenta={numero}&cursor={cursor}`

- Devuelve las órdenes de la cuenta generadas en los últimos 30 días, de la más reciente a la más antigua, de a 20, con su estado en el momento de la consulta. `cursor` es opcional.
- 200: `{"resumen":{"saldoDisponible":1450000,"cupoDisponibleHoy":1000000,"ordenesVigentes":1},"ordenes":[{"id":"RT-2026-0000990","estado":"VIGENTE","monto":400000,"beneficiario":{"tipoDocumento":"CC","numeroDocumento":"XXXXXX8877"},"creadaEn":"2026-12-15T14:48:30Z","expiraEn":"2026-12-15T15:18:30Z","cobradaEn":null}],"siguiente":"eyJjIjoiMjAyNi0xMi0xNVQxNDo0ODozMFoifQ"}` (lista recortada)
- 400 `DATOS_INVALIDOS`; 403 `CUENTA_NO_AUTORIZADA`.

Formato de error: `{"codigo":"...","mensaje":"...","campos":[{"campo":"monto","mensaje":"..."}]}`

#### Versión 2.3 en producción (solo para el incidente)

`GET /v2/retiros?cuenta=` devuelve en una sola respuesta todas las órdenes de la cuenta de los últimos 30 días, sin paginación. La pantalla de retiros 2.3 vuelve a pedir la lista completa cada 10 segundos mientras alguna orden de la lista esté VIGENTE. La API comparte su pool R2DBC de 40 conexiones y su memoria con `POST /v2/cajeros/validaciones`, que la red de cajeros llama cuando el beneficiario digita el código: si no recibe respuesta en 5 segundos, el cajero muestra «código inválido» y cuenta un intento. Con 3 intentos fallidos la orden queda BLOQUEADA y su monto sigue reservado hasta que vence.

### 4.3 Glosario del dominio

- Cliente autenticado: persona (prefijo P-) o empresa (prefijo E-), identificado por `X-Cliente-Id`.
- Orden de retiro: autorización para retirar en efectivo, sin tarjeta y en cualquier cajero de la red, un monto de una cuenta del cliente. La cobra el beneficiario con su número de documento y el código.
- Beneficiario: el mismo cliente u otra persona, con cédula de ciudadanía (CC, de 6 a 10 dígitos) o cédula de extranjería (CE, de 6 a 7 dígitos).
- Código: 6 dígitos aleatorios. El banco lo muestra una sola vez, al generar la orden; si se pierde, no se puede recuperar.
- Estados: VIGENTE (por cobrar, durante los 30 minutos siguientes a su creación), COBRADA (el cajero entregó el efectivo y debitó la cuenta), VENCIDA (pasaron 30 minutos desde su creación sin cobrarse) y ANULADA.
- Billetes: los cajeros de la red solo tienen billetes de 20.000 y 50.000 pesos. El monto de una orden debe poder entregarse con esos billetes.
- Saldo: el de la cuenta; ya descuenta los retiros cobrados.
- Saldo disponible para retiro: saldo menos la suma de los montos de las órdenes vigentes de la cuenta (la reserva). Una orden vencida o anulada no reserva.
- Tope diario por cuenta: suma de los montos de las órdenes vigentes y cobradas del día. Personas: 2.000.000; empresas: 400.000.000.
- Máximo de órdenes vigentes por cuenta: personas, 3; empresas, 5.000.
- Día: calendario en hora de Colombia (UTC−5, sin horario de verano).
- Cuenta disponible: solo una cuenta ACTIVA puede generar órdenes.


## 5. Lo que debes resolver

### 5.1 Parte 1: Corte vertical: API y persistencia (30 min)

Construir desde cero los 2 endpoints y las 2 entidades descritos, con sus reglas de negocio y pruebas.

Implementa los endpoints de 4.2 con las entidades Cuenta y OrdenRetiro, los datos de 4.1 cargados al iniciar y 42.000 órdenes de los últimos 30 días para la cuenta 8800091542, generadas por script. Aplica las reglas de 4.3. La orden y su reserva se registran en la misma operación; una solicitud rechazada no deja orden ni reserva.

Entregables de esta parte: código del servidor, pruebas del servidor, README.md.

### 5.2 Parte 2: Corte vertical: interfaz (25 min)

Construir la pantalla y el formulario que consumen tu API, con validación coherente en cliente y servidor, accesibilidad WCAG 2.2 AA y protección de los datos sensibles en ambas capas.

Construye en Angular una sola pantalla «Retiro sin tarjeta»: arriba, el formulario para generar la orden (cuenta de la sesión simulada, monto y beneficiario: yo mismo u otra persona con tipo y número de documento); abajo, el resumen y la lista paginada de órdenes de la cuenta. Al generar la orden, muestra el código y los datos de la respuesta. Los errores de 4.2 van junto a su campo o como mensaje general.

Entregables de esta parte: código del cliente, pruebas del cliente.

### 5.3 Parte 3: Incidente, riesgos y extensión (20 min)

Analizar el incidente descrito, que cruza cliente y servidor, registrar los riesgos técnicos y dejar una guía para que un desarrollador junior extienda el corte.

Con los registros de 4.1, explica en INCIDENTE.md qué pasó el 4 de diciembre: cronología, hipótesis descartadas con la línea que lo demuestra, causa raíz y capa, corrección inmediata y permanente, y cómo tu corte evita que se repita. En RIESGOS.md, los riesgos técnicos de tu corte con probabilidad, impacto y mitigación. En GUIA-EXTENSION.md, una guía para que un desarrollador junior agregue la anulación de una orden vigente por el cliente, en la API y en la pantalla.

Entregables de esta parte: INCIDENTE.md, RIESGOS.md, GUIA-EXTENSION.md.


## 6. Requisitos no funcionales y restricciones

- Stack obligatorio, sin sustituciones: servidor en Java 17 o superior con Spring Boot 3 y Spring WebFlux (modelo reactivo de punta a punta, no Spring MVC); cliente en Angular 17 o superior con TypeScript y RxJS. Base de datos a tu elección, coherente con el modelo reactivo, que se levanta con un solo comando.
- Rendimiento: `GET /v1/retiros` de la cuenta 8800091542 con p95 de hasta 200 ms y menos de 50 KB por respuesta, con 20 solicitudes concurrentes.
- Concurrencia: una cuenta puede generar varias órdenes a la vez; nunca se superan el saldo disponible, el tope diario ni el máximo de vigentes.
- Red: la pasarela corta a los 8 segundos con 504 aunque el servidor siga procesando.
- Fechas en UTC en servidores y base de datos; instantes en ISO-8601 UTC. Dinero en pesos enteros.
- Datos sensibles: el código no se guarda en texto claro; las respuestas enmascaran cuentas y documentos (últimos 4 dígitos); ni el código ni los números completos quedan en registros, y ningún dato de las órdenes va al almacenamiento del navegador.
- Autenticación simulada con `X-Cliente-Id`; la autorización es obligatoria.
- Interfaz: WCAG 2.2 AA; Chrome, Edge y Firefox.

## 7. Verificación y calidad

Tu entrega debe incluir pruebas automatizadas que se ejecuten con un solo comando documentado en el README, y al menos una verificación no funcional: una medición de rendimiento del endpoint más exigido y una revisión automática de accesibilidad de la pantalla. Indica en DECISIONES.md qué probaste, qué no y por qué.

## 8. Registro de decisiones

DECISIONES.md es obligatorio y se evalúa tanto como la solución. Registra cada decisión que tomes, no solo las grandes: tecnología, arquitectura, patrones, diseño, datos, seguridad, rendimiento, pruebas y lo que decidiste no hacer. Para cada una explica qué alternativas consideraste y por qué elegiste la tuya en este contexto. En la sustentación tendrás que defender cada decisión registrada.

```markdown
# Registro de decisiones — DS-FS-20261209-2hvv
Inicio: <hora> · Fin de la Parte 1: <hora> · Fin: <hora>

## Supuestos
| # | Supuesto | Por qué lo asumí | Qué cambiaría si es falso |
|---|---|---|---|

## Decisiones
### D-01 <Título corto>
- **Tema:** stack | arquitectura | patrón | diseño | datos | seguridad | rendimiento | pruebas | operación | proceso | otro
- **Contexto:** qué problema o restricción obliga a decidir.
- **Alternativas consideradas:** al menos dos, con pros y contras en este contexto.
- **Decisión:** qué elegí.
- **Por qué:** la razón determinante, con datos del enunciado si aplica.
- **Consecuencias y trade-offs:** qué gano, qué sacrifico, qué deuda acepto.
- **Dónde se ve:** archivo, componente, commit o artefacto.

(Una entrada por cada decisión: no solo las grandes. Incluye lo que decidiste no hacer.)

## Lo que dejé fuera y por qué

## Si tuviera más tiempo
```

## 9. Uso de IA

Puedes usar asistentes de IA durante la prueba. No necesitas entregar tus conversaciones con la IA.
Ten presente que la evaluación no termina con la entrega. En una sustentación de 30 minutos, sin asistencia de IA, tendrás que:
- explicar tu solución de memoria y recorrerla sin ayuda;
- defender cada decisión de DECISIONES.md y las alternativas que descartaste;
- adaptar tu solución en vivo a un cambio que se te planteará;
- responder por cualquier parte de lo que entregaste.

Lo que no puedas explicar o defender en la sustentación no cuenta como evidencia, aunque esté en la entrega. Usa la IA como apoyo, pero toma tú cada decisión y asegúrate de entender todo lo que entregas.

## 10. Criterio de completitud

Tu prueba está completa cuando se cumple todo lo siguiente:
- Parte 1: Los endpoints responden según las reglas de negocio y sus pruebas pasan con un solo comando.
- Parte 2: La pantalla y el formulario funcionan contra tu API, la validación es coherente en ambas capas y las pruebas pasan.
- Parte 3: INCIDENTE.md ubica la causa raíz en la capa correcta con evidencia y GUIA-EXTENSION.md permite extender el corte sin ayuda.
- DECISIONES.md registra cada decisión con sus alternativas y las tres horas.

Una parte incompleta se evalúa por lo que muestra; lo que no alcanzaste a hacer se explorará en la sustentación.

## 11. Entrega

Entrega un repositorio Git con commits pequeños y descriptivos (la historia de commits se revisa) y un README con los comandos para instalar, ejecutar y probar.

Archivos obligatorios:
- `README.md`
- `DECISIONES.md`
- `INCIDENTE.md`
- `RIESGOS.md`
- `GUIA-EXTENSION.md`
