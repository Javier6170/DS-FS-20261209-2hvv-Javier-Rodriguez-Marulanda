# Incidente del 4 de diciembre de 2026

Las horas del extracto están en UTC. En Colombia, UTC−5, el lote de la empresa empieza a las 7:00, que es `2026-12-04T12:00:00Z`.

## Qué se observó

El viernes 4 de diciembre, día de pago de primas, los cajeros rechazaron como «código inválido» órdenes legítimas durante casi una hora. Soporte registró llamadas por ese mensaje, órdenes que quedaron `BLOQUEADA` y órdenes generadas de nuevo.

La red de cajeros llama a `POST /v2/cajeros/validaciones` cuando el beneficiario digita el código. Si no recibe respuesta en 5 segundos, el cajero muestra «código inválido» y cuenta un intento. Con 3 intentos fallidos la orden queda `BLOQUEADA`, y su monto sigue reservado hasta que vence.

La API comparte el pool R2DBC de 40 conexiones y la memoria con `GET /v2/retiros`. Ese `GET` devuelve en una sola respuesta todas las órdenes de la cuenta de los últimos 30 días, sin paginación. La pantalla de retiros 2.3 vuelve a pedir esa lista completa cada 10 segundos mientras alguna orden de la lista esté `VIGENTE`.

Las empresas son el 0,3 % de los clientes que usan el servicio y generan el 62 % de las órdenes. Una cuenta de empresa tiene mediana de 16.500 órdenes en 30 días y un máximo de 42.000. Sus operadores mantienen abierta la pantalla de retiros toda la jornada.

## Cronología

| Hora UTC | Qué ocurre | Lectura |
|---|---|---|
| 11:55:02 | Se renueva el certificado TLS de la conexión con la red de cajeros. | Cambio de operación previo. Todavía no hay síntoma de validación. |
| 12:00:00 | El ERP de `E-7710` inicia un lote de 1.400 órdenes sobre `8800091542`, con 8 en paralelo. | Empieza la carga de empresa del día de pago. |
| 12:00:03 | `POST /v2/retiros` de esa empresa responde `201` en 96 ms. | La creación todavía está sana. |
| 12:06:40 | Hay 22 sesiones de empresa con la pantalla de retiros abierta y refresco cada 10 s. | La carga de lectura periódica ya está activa. |
| 12:07:15 | `GET /v2/retiros` de `E-7710` devuelve 41.236 órdenes, 13,8 MB, en 2140 ms. | Una sola consulta materializa el historial de 30 días. |
| 12:10:00 | Las validaciones de cajero van a 310 por minuto, p95 de 180 ms y 0 timeouts. | Diez minutos después de renovar el certificado, el cajero responde con normalidad. |
| 12:21:44 | Otra empresa, `E-3390`, recibe 28.940 órdenes, 9,6 MB, en 1870 ms. | El patrón no es exclusivo de una cuenta. |
| 12:28:30 | Las sesiones de empresa abiertas suben a 61, con el mismo refresco de 10 s. | Crece el número de clientes que repiten la lista completa. |
| 12:31:12 | La réplica `api-2` usa 88 % de heap y una pausa de GC de 640 ms. | La memoria empieza a degradar la latencia de toda la réplica. |
| 12:31:15 | El pool R2DBC está en 40/40, con 96 solicitudes pendientes. | No quedan conexiones libres para el trabajo que comparte el pool. |
| 12:31:16 | La validación de `P-5202`, orden `RT-2026-0712877`, dura 5000 ms y termina como `CODIGO_INVALIDO`, intento 1/3. | El timeout de 5 segundos se presenta al beneficiario como código inválido. |
| 12:31:19 | La base está en CPU 21 % e IOPS 9 %. La sentencia más ejecutada es `SELECT * FROM orden_retiro WHERE cuenta=? AND creada_en>=?`, 366 veces por minuto. | La base no está saturada. El costo está en leer y devolver todas las columnas de muchas filas, una y otra vez. |
| 12:33:02 | La misma orden agota el intento 3/3 y queda `BLOQUEADA`. | Tres timeouts de infraestructura consumen los intentos de una orden legítima. La reserva se mantiene. |
| 12:34:40 | Un `POST` de `P-5202` tarda 4870 ms. El log incluye cuenta, documento y monto. | La creación de una persona ya espera detrás de la saturación. Además, el registro expone datos que no deberían quedar en claro. |
| 12:35:00 | Soporte lleva 87 llamadas por «código inválido» desde las 7:30. | El síntoma de negocio ya es masivo. |
| 12:40:00 | Cambio de emergencia: pool de 40 a 80 y réplicas de 3 a 6. | Se trata la saturación como falta de capacidad. |
| 12:44:21 | `api-5` usa 91 % de heap, con pausa de GC de 1120 ms. | Más réplicas siguen ejecutando el mismo listado costoso. |
| 12:44:23 | El pool está en 80/80, con 214 pendientes. | Ampliar el pool no libera la espera; la cola crece. |
| 12:45:10 | Se revierte el certificado TLS al anterior. | Si el certificado fuera la causa, aquí debería verse la recuperación. El extracto no la muestra. |
| 12:47:30 | Otra validación de `P-5202`, orden `RT-2026-0712990`, vuelve a durar 5000 ms y sale como `CODIGO_INVALIDO`. | El fallo continúa después del cambio de capacidad y de la reversión TLS. |
| 12:52:00 | Se crea un índice en `orden_retiro(cuenta, creada_en)`. | Mitigación orientada al acceso por cuenta y fecha. |
| 12:58:41 | El mismo `GET` de `E-7710` devuelve 41.890 órdenes, 14,0 MB, en 1790 ms. | El índice puede abaratar la búsqueda y no reduce el tamaño de la respuesta ni el trabajo de serializar decenas de miles de filas. |
| 13:05:00 | Las validaciones van a 520 por minuto, p95 de 4900 ms y 23 % de timeouts. | El cajero está al borde del límite de 5 segundos. |
| 13:06:12 | Un `POST` de `P-5202` tarda 3920 ms. | La API de personas sigue degradada. |
| 13:10:00 | Soporte acumula 312 llamadas, 1.140 órdenes `BLOQUEADA` y 2.020 órdenes generadas de nuevo desde las 7:30. | El bloqueo y la regeneración amplifican reservas y carga. |
| 13:20:00 | Se desactiva el refresco automático de la pantalla de retiros. | Se corta la repetición de la lista completa. |
| 13:21:30 | El pool queda en 12/80, sin pendientes. | Un minuto después, las conexiones dejan de ser el cuello de botella. |
| 13:22:00 | El heap baja a 34 % y la pausa de GC a 18 ms. | La presión de memoria desaparece con el refresco apagado. |
| 13:25:00 | Las validaciones vuelven a p95 de 170 ms, con 0,2 % de timeouts. | El cajero recupera un tiempo comparable al de las 12:10. |
| 13:45:00 | El servicio está estable. Se instala otra vez el certificado TLS nuevo, sin novedad. El lote de `E-7710` termina: 1.400 órdenes, 0 errores. | El certificado nuevo puede operar con el servicio sano. El lote no terminó en error. |

## Hipótesis descartadas

### Renovación del certificado TLS

Se descarta como causa. El certificado se renovó a las 11:55 (línea 01), y a las 12:10 las validaciones seguían en p95 de 180 ms, sin timeouts (línea 06). A las 12:45 se revirtió el certificado (línea 19), y a las 12:47 una validación todavía agotó los 5 segundos (línea 20). La recuperación llega a las 13:21–13:25, después de apagar el refresco (líneas 26 a 29), no después de tocar el certificado. A las 13:45 se instaló otra vez el certificado nuevo sin novedad (línea 30).

### Saturación de CPU o de IOPS de la base de datos

Se descarta como causa raíz. A las 12:31:19, con el pool agotado y las validaciones en timeout, la base estaba en CPU 21 % e IOPS 9 % (línea 12). La base estaba ejecutando con frecuencia la consulta del listado completo, pero no estaba al límite de capacidad. El problema visible es el volumen leído y transportado por cada ejecución, multiplicado por las sesiones abiertas.

### Falta del índice como causa principal

Se descarta como causa principal. A las 12:52 se creó el índice `(cuenta, creada_en)` (línea 21). A las 12:58 el `GET` de la misma cuenta seguía devolviendo 41.890 órdenes, 14,0 MB, en 1790 ms (línea 22). A las 13:05 las validaciones seguían con p95 de 4900 ms y 23 % de timeouts (línea 23). Un índice no corrige una respuesta que entrega el historial completo.

### Falta de conexiones o de réplicas como causa raíz

Se descarta como causa raíz, aunque la falta de conexiones libres es el mecanismo que hace fallar al cajero. A las 12:40 se subió el pool de 40 a 80 y las réplicas de 3 a 6 (línea 16). A las 12:44 el pool volvía a estar lleno, ahora 80/80, con 214 pendientes (línea 18), más que las 96 pendientes de las 12:31 (línea 10). La capacidad adicional se ocupó con el mismo patrón de lectura. Después de desactivar el refresco, el pool quedó en 12 conexiones usadas de 80 (línea 27), así que el tamaño anterior no era el origen mientras esa lectura periódica existiera.

### Códigos realmente inválidos o falla propia del cajero

Se descarta como causa de los rechazos masivos. Antes de la saturación, las validaciones eran estables (línea 06). El error aparece cuando la validación dura 5000 ms, el tiempo de espera del cajero (líneas 11 y 20). Después de recuperar pool y memoria, el p95 vuelve a 170 ms (línea 29). El código no había dejado de ser válido: la API no alcanzó a responder a tiempo, y el cajero tradujo esa espera a «código inválido».

### Errores del lote del ERP

Se descartan como causa. El lote de `E-7710` terminó con 1.400 órdenes y 0 errores (línea 30). Al inicio, su creación respondía en 96 ms (línea 03). El lote agrega escrituras; la degradación coincide con el crecimiento de sesiones que releen listas de decenas de miles de órdenes.

### Falla limitada al cliente persona

Se descarta como origen. Las órdenes que fallan en el extracto son de `P-5202` (líneas 11, 13 y 20), porque la validación comparte pool y memoria con el listado. La carga que precede a esa falla son listados de cuentas empresa de 13,8 MB y 9,6 MB, y el aumento de sesiones de empresa de 22 a 61 (líneas 05, 07, 04 y 08).

## Causa raíz y capa

La causa raíz es el listado sin paginación de la pantalla de retiros, repetido cada 10 segundos.

`GET /v2/retiros` devuelve todas las órdenes de la cuenta de los últimos 30 días. En la cuenta empresa del extracto eso son unas 41.000 órdenes y cerca de 14 MB por respuesta, leídas con `SELECT *`. La pantalla vuelve a pedir esa lista completa cada 10 segundos mientras alguna orden siga vigente. Las empresas concentran el volumen, y sus operadores dejan la pantalla abierta toda la jornada. Con decenas de sesiones haciendo esa lectura, se llenan el pool R2DBC y la memoria, y aparecen pausas largas de recolección.

`POST /v2/cajeros/validaciones` usa el mismo pool y la misma memoria. Cuando no obtiene conexión ni termina a tiempo, la red de cajeros espera 5 segundos, muestra «código inválido» y cuenta un intento. Tres timeouts bloquean una orden legítima y dejan el monto reservado. Las personas que regeneran la orden aumentan todavía más el trabajo.

La capa es de cliente y de servidor.

- En el cliente, el refresco periódico de la lista completa multiplica la carga mientras la pantalla permanece abierta. Es el disparador que, al apagarse, devuelve el servicio a un estado sano.
- En el servidor, el contrato sin paginación, la lectura de todas las columnas y el pool compartido convierten esa repetición en saturación, y la validación del cajero queda sin capacidad. El timeout de infraestructura se trata como error de código.

Ninguna de las dos capas, por sí sola, explica el bloqueo de órdenes legítimas. La lista completa hace cara cada llamada. El refresco hace que esa llamada se repita. El pool compartido traslada la saturación al cajero. El mensaje del cajero convierte la espera en intentos fallidos.

## Corrección inmediata

La acción que coincide con la recuperación es desactivar el refresco automático de la pantalla de retiros (línea 26). En un incidente igual, esa es la contención inmediata: detener la repetición de la lista completa.

Como contención adicional, mientras exista la versión 2.3:

- Limitar de urgencia la respuesta del listado a una página pequeña, o a las órdenes vigentes, si se puede cambiar sin esperar el rediseño.
- Separar o limitar la concurrencia del listado para que la validación de cajeros conserve conexiones.
- Dejar de contar como intento fallido una validación que terminó por timeout de la API. Un timeout no demuestra que el código sea inválido.

Subir pool y réplicas no fue una corrección efectiva: después de ese cambio la cola de espera aumentó (líneas 16 y 18). Revertir el certificado tampoco recuperó las validaciones (líneas 19 y 20).

## Corrección permanente

- Paginar el listado, con páginas de 20 y una respuesta menor de 50 KB, proyectando solo las columnas necesarias.
- Calcular el resumen con agregados, sin devolver el historial para que la pantalla lo sume.
- No refrescar la lista completa cada 10 segundos. Actualizar por acción de la persona, después de una operación, o con un cambio incremental si más adelante hace falta seguimiento continuo.
- Indexar el acceso por cuenta, fecha e identificador, como apoyo de la página, no como sustituto de la paginación.
- Aislar la validación de cajeros del listado: pool, límite de concurrencia y tiempo máximo propios, para que una consulta de pantalla no agote la capacidad del cobro.
- Responder un timeout de la API como error técnico de la red, reintentable, sin incrementar intentos y sin pasar la orden a `BLOQUEADA`.
- No registrar documento, cuenta completa ni código.
- Medir tamaño de respuesta, pendientes del pool y timeouts de validación, y alertar cuando el listado vuelva a crecer con el historial.

## Cómo este corte evita que se repita

El corte nuevo cambia el contrato que produjo la respuesta de varios megabytes y cambia el comportamiento de la pantalla que la repetía.

- `GET /v1/retiros` devuelve 20 órdenes, de la más reciente a la más antigua, con cursor. No entrega las 42.000 órdenes de `8800091542` en una sola respuesta.
- La respuesta enmascara datos, no incluye el código y no selecciona el hash. El tamaño queda acotado por la página, con el requisito de menos de 50 KB.
- El resumen se calcula con agregados. La pantalla no necesita el historial completo para mostrar disponible, cupo y vigentes.
- La pantalla no consulta cada 10 segundos. Actualiza al entrar, al cambiar de cuenta, al paginar, al pulsar actualizar y después de crear una orden.
- El listado de la cuenta empresa queda medido con 20 solicitudes concurrentes, p95 de hasta 200 ms.
- Los registros del corte no guardan el código ni los números completos.

El corte no implementa `POST /v2/cajeros/validaciones`, así que no demuestra el aislamiento del pool ni el cambio del conteo de intentos. Esa parte de la corrección permanente queda como riesgo y como trabajo posterior. Lo que el corte sí deja cerrado es la combinación que disparó el incidente: una respuesta no acotada y una pantalla que la vuelve a pedir sola.

## Relación con los reclamos del semestre

El incidente explica los rechazos del 4 de diciembre. Los reclamos del semestre son fallas distintas del mismo flujo, y el corte las trata aparte:

- Los códigos tomados de un computador compartido se mitigan mostrando el código una sola vez, sin guardarlo en el navegador y sin dejarlo en registros.
- El saldo retenido por órdenes vencidas se evita calculando la vigencia al consultar: una orden vencida deja de reservar aunque la conciliación todavía no haya escrito `VENCIDA`.
- Los montos que el cajero no puede entregar se rechazan al crear la orden, con la regla de billetes de 20.000 y 50.000.
