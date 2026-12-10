# Guía de extensión — anulación de una orden vigente

Esta guía es para quien agregue la anulación de una orden vigente por el cliente, en la API y en la pantalla, sin haber construido el corte.

El diseño de partida está en `DECISIONES.md`. Esta operación no forma parte de los dos endpoints iniciales. El código nuevo sigue en inglés (`WithdrawalOrder`, `Account`). Los campos JSON de respuesta conservan los nombres del contrato. No se cambia el contrato de creación ni el de listado, salvo para exponer en la lista lo mínimo que la pantalla necesite para ofrecer la acción. La vigencia efectiva ya se calcula en `EffectiveStatus`, y la lista ya devuelve el estado de cada orden.

## Qué debe poder hacer el cliente

El cliente autenticado anula una orden de una cuenta suya solo si, en el momento de la solicitud, la orden está efectivamente vigente.

Anular libera la reserva. Una orden `ANULADA` no reserva saldo, no cuenta para el máximo de vigentes y no consume el tope diario. El código de esa orden deja de servir para un cobro. Esta versión no devuelve el código.

La anulación la pide el cliente dueño de la cuenta. No es la anulación de oficina, aunque el estado resultante sea el mismo `ANULADA` que la oficina ya escribe en los datos de ejemplo.

## Contrato propuesto

`POST /v1/retiros/{id}/anulacion`

- Encabezado obligatorio: `X-Cliente-Id`.
- Sin cuerpo, o con cuerpo vacío.
- No recibe cuenta en la URL. La cuenta sale de la orden encontrada. Así no se puede anular una orden usando una cuenta distinta de la suya.

Respuesta `200`:

```json
{
  "id": "RT-2026-0000990",
  "estado": "ANULADA",
  "monto": 400000,
  "beneficiario": {
    "tipoDocumento": "CC",
    "numeroDocumento": "XXXXXX8877"
  },
  "creadaEn": "2026-12-15T14:48:30Z",
  "expiraEn": "2026-12-15T15:18:30Z",
  "cobradaEn": null,
  "saldoDisponible": 1850000,
  "cupoDisponibleHoy": 1400000
}
```

Los valores del ejemplo corresponden a anular `RT-2026-0000990` sobre el estado inicial de `2310045581`, antes de crear otras órdenes. Esa orden es la única efectivamente vigente de la cuenta en ese instante. Al anularla:

- el saldo disponible vuelve a 1.850.000, porque ya no hay reserva vigente;
- el cupo del día vuelve a 1.400.000, porque deja de contar la vigente de 400.000 y sigue contando la cobrada de 600.000: `2.000.000 - 600.000 = 1.400.000`.

La respuesta enmascara el documento. No incluye el código, ni el hash, ni la cuenta completa. Si se incluye la cuenta, va enmascarada.

Errores, con el mismo formato `{"codigo":"...","mensaje":"...","campos":[...]}`:

| Situación | Estado | Código |
|---|---|---|
| Falta `X-Cliente-Id` | 400 | `DATOS_INVALIDOS` |
| El id no existe, o la cuenta de la orden no es del cliente | 403 | `CUENTA_NO_AUTORIZADA` |
| La orden existe, es del cliente y su estado efectivo no es `VIGENTE` | 422 | `ORDEN_NO_ANULABLE` |
| La orden ya está `ANULADA` | 200 | Se devuelve el estado actual, sin un segundo efecto |

Si el id no existe, se responde igual que ante una orden ajena. No se informa si el identificador existe.

`ORDEN_NO_ANULABLE` cubre `COBRADA`, `VENCIDA` guardada y `VIGENTE` cuya hora de expiración ya pasó. Una orden vencida no se anula: ya no está vigente, y su reserva ya no cuenta.

La segunda anulación de una orden ya anulada por el mismo cliente responde `200` con el estado actual. Eso permite repetir la solicitud si la primera respuesta se perdió, sin liberar dos veces y sin crear un error falso. Una orden anulada por la oficina sigue la misma regla: si ya está `ANULADA`, la respuesta es el estado actual.

## Reglas que no se pueden omitir

1. Resolver la identidad con `X-Cliente-Id` y comprobar que la cuenta de la orden pertenece a ese cliente.
2. Calcular el estado efectivo con el mismo reloj y la misma regla del listado. No anular usando solo la columna guardada.
3. Bloquear la fila de la cuenta, igual que en la creación, y dentro de esa transacción volver a leer la orden. Entre la lectura inicial y la escritura, otra solicitud pudo cobrarla, o pudo vencer.
4. Si la orden sigue efectivamente vigente, escribir `ANULADA`.
5. Recalcular `saldoDisponible`, `cupoDisponibleHoy` y, si se devuelve, el conteo de vigentes, con las mismas reglas del resumen.
6. Confirmar la transacción. Si algo falla, la orden no queda anulada a medias.
7. No borrar la fila. El listado de los últimos 30 días debe seguir mostrándola como `ANULADA`.
8. No regenerar ni registrar el código.
9. No escribir código, cuenta completa ni documento en el log. El id de la orden alcanza.

La creación concurrente y la anulación de la misma cuenta deben respetar el mismo bloqueo. Si una creación espera el cupo y otra anulación lo libera, el orden lo define el bloqueo de la cuenta: cada una ve el estado ya confirmado por la anterior.

## Dónde tocar en la API

Buscar estas piezas por responsabilidad, no por un nombre supuesto:

- `backend/src/main/java/com/bancosabana/withdrawals/api/WithdrawalController.java`: agregar la ruta de anulación junto a las dos rutas existentes.
- `backend/src/main/java/com/bancosabana/withdrawals/service/WithdrawalService.java`: reutilizar la autorización, el reloj, el cálculo de estado efectivo y el cálculo del resumen. No copiar esas reglas con otra interpretación del vencimiento.
- La transacción que bloquea la cuenta, en `WithdrawalRepository.lockAccount`: la anulación entra por el mismo mecanismo.
- `backend/src/main/java/com/bancosabana/withdrawals/repository/WithdrawalRepository.java`: lectura por id, actualización del estado a `ANULADA` y lectura de la cuenta dueña.
- `backend/src/main/java/com/bancosabana/withdrawals/api/ApiExceptionHandler.java`: agregar `ORDEN_NO_ANULABLE` con estado 422, sin cambiar los códigos ya publicados.
- `frontend/src/app/app.component.ts` y `frontend/src/app/app.component.html`: agregar la acción en la lista y la confirmación.

No agregar el código a la respuesta de anulación ni a la del listado.

## Pantalla

En la lista de órdenes de la cuenta seleccionada, mostrar la acción «Anular» solo cuando el estado devuelto sea `VIGENTE`.

Comportamiento:

- La acción es un botón, operable con teclado, con nombre accesible que incluya el identificador de la orden.
- Antes de enviar, pedir confirmación en un diálogo con el monto y el identificador. El foco entra al diálogo y, al cancelar, vuelve al botón que lo abrió. Escape cancela.
- Mientras la solicitud está en curso, deshabilitar esa acción para no enviarla dos veces a propósito.
- Si la respuesta es correcta, anunciar el resultado, quitar el código de la vista si esa orden era la que se acababa de crear, y recargar el resumen y la primera página de la cuenta.
- Si la respuesta es `422 ORDEN_NO_ANULABLE`, mostrar el mensaje general y recargar la lista: la orden pudo vencer o cobrarse mientras se confirmaba.
- Si la respuesta es `403`, mostrar el mensaje general sin revelar datos de otra cuenta.
- Si la pasarela responde 504 o la red se corta, no asumir el resultado. Recargar la lista y mostrar el estado que devuelva el servidor. Repetir la anulación es seguro solo porque una orden ya anulada responde con su estado actual.
- No guardar la orden, el identificador anulado ni el resultado en `localStorage`, `sessionStorage` ni cookies.

La lista debe seguir mostrando la orden anulada, con su estado, para que la persona vea el efecto.

## Pruebas que hay que agregar

Servidor:

- Anular `RT-2026-0000990` como `P-4101` y obtener `ANULADA`, disponible 1.850.000 y cupo 1.400.000, partiendo del seed sin órdenes nuevas.
- Rechazar la anulación de una orden de otra cuenta con `403`, y comprobar que esa orden no cambia.
- Rechazar, como `P-4101`, la anulación de `RT-2026-0000984`. Esa orden es de la cuenta `2310045581` y, a la hora de referencia, su estado efectivo ya es vencido: expiró a las 14:40 UTC. La respuesta es `422 ORDEN_NO_ANULABLE` y la orden no cambia.
- Rechazar la anulación de una orden `COBRADA` y de una `ANULADA` de oficina, esta última con la respuesta idempotente solo si ya está `ANULADA`. Para `ANULADA`, el resultado esperado es `200` y el estado sin cambio. Para `COBRADA`, `422 ORDEN_NO_ANULABLE`.
- Anular dos veces la misma orden vigente y comprobar que la segunda respuesta es `200` y que el disponible no aumenta otra vez.
- Crear hasta el máximo de vigentes de una persona, anular una y comprobar que después se puede crear otra.
- Comprobar que la respuesta no contiene `codigo`.
- Comprobar que, con el reloj después de `expiraEn`, una orden todavía guardada como `VIGENTE` no se anula.

Los identificadores de las órdenes de ejemplo y sus dueños están en los datos iniciales. Usar el cliente dueño de cada cuenta.

Cliente:

- El botón aparece en una orden vigente y no aparece en una cobrada, anulada o vencida.
- Cancelar la confirmación no llama a la API.
- Confirmar envía la anulación y refresca el resumen.
- Un error de negocio queda anunciado y asociado al mensaje general.
- La operación se puede iniciar y cancelar solo con teclado.

## Cómo comprobar que la extensión quedó bien

1. Arrancar servidor y pantalla con los comandos del README.
2. Entrar como la sesión de `P-4101` y anular una orden vigente propia.
3. Ver que el disponible sube, que la orden queda `ANULADA` y que el código no aparece.
4. Intentar anular una orden vencida y ver el rechazo, con la reserva sin cambios incorrectos.
5. Crear una orden, anularla y comprobar que el cupo y el máximo de vigentes vuelven a permitir otra creación dentro de las reglas.
6. Ejecutar las pruebas de servidor y de cliente con los comandos ya documentados.

## Qué no hacer en esta extensión

- No borrar la orden.
- No devolver el código para «confirmar» la anulación.
- No anular órdenes de otra cuenta aunque se conozca el identificador.
- No tratar como vigente una orden cuya expiración ya pasó.
- No liberar la reserva con una suma aparte que pueda desfasarse del estado. La reserva sigue siendo la suma de las órdenes efectivamente vigentes.
- No agregar un refresco periódico para ver el resultado. La recarga posterior a la anulación es suficiente.
