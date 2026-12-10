# Plan de ejecución — 120 minutos

Este plan se usa el día de la prueba. El diseño ya está fijado en `DECISIONES.md`. Durante el reloj no se reabre una decisión salvo que la implementación demuestre que el supuesto era falso; en ese caso se corrige y se anota.

Las horas de `DECISIONES.md` se llenan con el reloj real: inicio al abrir el enunciado, fin de la Parte 1 cuando los dos endpoints y sus pruebas pasan, y fin al cerrar la entrega.

## Antes de arrancar el reloj

- Tener Java 21, Node y un navegador disponibles.
- No generar el proyecto todavía si el reloj aún no empezó, salvo que la prueba permita preparación previa. Si la preparación previa no está permitida, este plan y las decisiones se usan como memoria de trabajo, no como entrega anticipada.
- Leer una vez el orden de abajo y no empezar por la pantalla.

## Reparto

| Minutos | Trabajo | Resultado verificable |
|---|---|---|
| 0–8 | Releer contrato, ejemplos numéricos y este plan. Anotar la hora de inicio. | Horas y supuestos confirmados. |
| 8–16 | Crear `backend/` con WebFlux, R2DBC, H2 y Maven Wrapper. Crear el esqueleto de `frontend/` solo si sobra tiempo de este bloque; si no, dejarlo para la Parte 2. | La aplicación de servidor arranca. |
| 16–24 | Esquema, índices, `Clock` de demo y carga de cuentas, órdenes de ejemplo y 42.000 órdenes de volumen. | Al arrancar existen los datos de 4.1 y el volumen de `8800091542`. |
| 24–40 | `POST /v1/retiros`: validación, autorización, reglas, bloqueo de la cuenta, hash del código, enmascarado y errores del contrato. | El ejemplo de creación devuelve disponible 450.000 y cupo 0 sobre el estado inicial. |
| 40–50 | `GET /v1/retiros`: estado efectivo, resumen por agregados, página de 20 y cursor. | El listado de `2310045581` reproduce el resumen del ejemplo y no incluye el código. |
| 50–62 | Pruebas de dominio y de contrato: errores, autorización, paginación, enmascarado y concurrencia. Medición del `GET` de empresa si el tiempo del bloque alcanza; si no, dejarla para el margen. | `mvnw.cmd test` pasa. Anotar la hora de fin de la Parte 1. |
| 62–82 | Pantalla Angular: formulario, validación, errores, resultado con el código, resumen, lista y paginación. Sin almacenamiento del navegador y sin refresco periódico. | La pantalla crea una orden contra la API local y muestra la lista de la cuenta elegida. |
| 82–90 | Pruebas del cliente y revisión automática de accesibilidad. Ajustes de etiquetas, foco y errores si la revisión falla. | El comando de pruebas del cliente pasa, y queda el resultado de accesibilidad. |
| 90–108 | Ajustar `INCIDENTE.md`, `RIESGOS.md` y `GUIA-EXTENSION.md` a lo realmente entregado. Completar `README.md`. | Los tres documentos describen el corte real, no solo el diseño previsto. |
| 108–116 | Completar horas, desviaciones y resultado de las mediciones en `DECISIONES.md`. Revisar que el README tenga los comandos de instalación, ejecución y prueba. | La entrega se puede levantar siguiendo solo el README. |
| 116–120 | Margen: arranque limpio, una creación manual y revisión de que no falte un archivo obligatorio. | Lista de entrega completa o faltantes anotados. |

## Orden si el tiempo no alcanza

1. Parte 1: endpoints, datos, reglas y pruebas de servidor.
2. Parte 2: pantalla funcionando contra esa API, aunque falte alguna prueba de cliente.
3. Parte 3: primero `INCIDENTE.md`, después la guía, después los riesgos.
4. `DECISIONES.md` se mantiene al día con lo que se decidió sobre la marcha, aunque el resto quede corto.

Si un bloque se pasa, se recorta el siguiente bloque de la misma parte antes de sacrificar la parte anterior. No se añade anulación, autenticación real ni una segunda pantalla para compensar.

## Commits previstos

Mensajes de commit en español. El código de cada pieza va en inglés, con los nombres JSON del contrato sin traducir. Un commit por pieza que ya se pueda explicar:

1. `Agrega el esqueleto reactivo del servidor de retiros`
2. `Carga las cuentas, las órdenes de ejemplo y el volumen de la empresa`
3. `Implementa la creación de órdenes con reserva y autorización`
4. `Implementa el listado paginado y el resumen de la cuenta`
5. `Agrega las pruebas del contrato, los límites y la concurrencia`
6. `Agrega la pantalla de retiro sin tarjeta`
7. `Agrega las pruebas del formulario y la revisión de accesibilidad`
8. `Documenta el incidente, los riesgos y la guía de extensión`
9. `Completa el README y el registro de decisiones`

Si dos piezas quedan listas juntas y el reloj va justo, se pueden unir solo si el mensaje sigue describiendo un avance entendible. No se reescribe la historia con amend salvo que un gancho modifique el mismo commit recién creado y todavía no compartido.

## Criterio para dar por cerrada cada parte

- Parte 1: `POST` y `GET` aplican las reglas, una solicitud rechazada no deja orden, y las pruebas del servidor pasan con el comando del README.
- Parte 2: la pantalla crea y lista contra esa API, muestra el código una sola vez, asocia los errores y no guarda órdenes en el navegador.
- Parte 3: el incidente señala la causa y la capa con líneas del extracto, y la guía permite agregar la anulación sin conocer de memoria el código.
- Cierre: están `README.md`, `DECISIONES.md`, `INCIDENTE.md`, `RIESGOS.md` y `GUIA-EXTENSION.md`, con las tres horas registradas.

## Comandos que el README deberá dejar listos

- Servidor: `mvnw.cmd spring-boot:run` desde `backend/`.
- Pruebas de servidor: `mvnw.cmd test` desde `backend/`.
- Cliente: `npm install` y `npm start` desde `frontend/`.
- Pruebas de cliente: el comando sin modo observación que quede configurado.
- Rendimiento y accesibilidad: el comando exacto que se haya dejado automatizado.

## Comprobación manual mínima, si queda margen

- Crear una orden de 1.000.000 sobre `2310045581` como `P-4101` y ver el código una sola vez.
- Confirmar que la lista muestra documentos y cuenta enmascarados.
- Pedir la cuenta `2310078820` como `P-4101` y obtener `403`.
- Pedir `8800091542` como `E-7710` y ver una página de 20, no el historial completo.
- Recorrer el formulario solo con teclado y comprobar que el error de monto aparece asociado al campo.
