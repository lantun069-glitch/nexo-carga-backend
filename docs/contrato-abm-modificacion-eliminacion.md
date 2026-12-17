# Contrato — Ampliación del ABM: modificar/eliminar órdenes, camiones y choferes

Ampliación posterior al cierre del integrador (ver `docs/estado-proyecto.md`):
agrega las operaciones de modificación y eliminación de órdenes, camiones y
choferes que no existían hasta ahora (solo había alta y consulta). No toca
estados, mediciones, pesajes, alarmas ni conciliaciones de forma directa, ni
agrega columnas o tablas nuevas (`spring.jpa.hibernate.ddl-auto=update` sigue
generando el esquema a partir de las mismas entidades).

Las seis operaciones son exclusivas de `ROLE_SUPERVISOR` (`@PreAuthorize`,
mismo criterio que el resto del ABM).

## Endpoints nuevos

| Método | Ruta | Rol | Body | Éxito |
| --- | --- | --- | --- | --- |
| `PUT` | `/api/v1/orders/{orderNumber}` | ROLE_SUPERVISOR | `OrdenModificacionRequest` | 200, `OrdenDetalleResponse` |
| `DELETE` | `/api/v1/orders/{orderNumber}` | ROLE_SUPERVISOR | — | 204 |
| `PUT` | `/api/v1/camiones/{id}` | ROLE_SUPERVISOR | `CamionModificacionRequest` | 200, `CamionDetalleResponse` |
| `DELETE` | `/api/v1/camiones/{id}` | ROLE_SUPERVISOR | — | 204 |
| `PUT` | `/api/v1/choferes/{id}` | ROLE_SUPERVISOR | `ChoferModificacionRequest` | 200, `ChoferDetalleResponse` |
| `DELETE` | `/api/v1/choferes/{id}` | ROLE_SUPERVISOR | — | 204 |

Documentados en Swagger/OpenAPI con las mismas anotaciones (`@Operation`,
`@ApiResponses`) que el resto de cada controller.

## Modificar una orden (solo estado 1)

`OrdenModificacionRequest` = `{ fechaCargaPrevista, presetKg }` (mismas
validaciones que en la recepción). **No incluye** `orderNumber` (identifica
la orden en el resto de los endpoints del circuito, no se reasigna),
`camión`/`chofer` (tienen su propia gestión de modificación: editar el
registro del camión/chofer ya corrige sus datos en cualquier orden que lo
referencie, sin tocar la orden), `cliente`/`producto` (fuera de alcance de
esta ampliación) ni `detalleIntervaloSegundos` (decisión del equipo previa,
ya registrada en `OrdenRecepcionRequest`: se fija solo en la recepción).

Precondición: la orden debe existir y estar en **estado 1**. No cambia el
estado ni agrega una fila en `HistorialEstado` (no es una transición de
estado). Bloqueo `PESSIMISTIC_WRITE` sobre la fila de la orden, mismo
criterio que `registrarTara`, para serializarse con una tara concurrente
que la saque de estado 1.

| Código | Caso |
| --- | --- |
| 400 | `fechaCargaPrevista` ausente, o `presetKg` ausente/no positivo/con más de 3 decimales o 12 enteros |
| 401 | Sin token o token inválido |
| 403 | Autenticado sin ROLE_SUPERVISOR |
| 404 | No existe una orden con ese `orderNumber` |
| 409 | La orden no está en estado 1 |
| 500 | Error no clasificado |

## Eliminar una orden (solo estado 1, sin cascada general)

Requiere que la orden exista y esté en **estado 1**: sin tara, activación,
telemetría, cierre ni pesaje final — ninguna actividad de carga ni
información histórica que deba conservarse todavía. Con la orden en estado 1,
la única fila de `HistorialEstado` posible es la de su propia creación (toda
transición posterior agrega una fila y avanza el estado); `DetalleCarga` y
`Alarma` nunca existen sin una activación previa. `OrdenBusiness.eliminarOrden`
borra esa única fila de `HistorialEstado` **explícitamente**
(`HistorialEstadoRepository.deleteByOrden`) y recién después la orden — no se
agregó `CascadeType.REMOVE`/`orphanRemoval` en la entidad `Orden`: es una
eliminación acotada y verificada por el gate de estado, no una cascada
general.

| Código | Caso |
| --- | --- |
| 401 | Sin token o token inválido |
| 403 | Autenticado sin ROLE_SUPERVISOR |
| 404 | No existe una orden con ese `orderNumber` |
| 409 | La orden no está en estado 1 |
| 500 | Error no clasificado |

## Modificar camión/chofer

`CamionModificacionRequest`/`ChoferModificacionRequest`: mismos campos que el
alta (`CamionAltaRequest`/`ChoferAltaRequest`). `externalCode` puede
cambiar, pero se revalida su unicidad contra **cualquier otro** registro
(nunca contra sí mismo): `CamionBusiness.modificar`/`ChoferBusiness.modificar`
excluyen explícitamente el `id` que se está modificando antes de comparar, y
la restricción única de la base sigue cubriendo la colisión concurrente
(mismo criterio que el alta, con `FoundException` → 409).

| Código | Caso |
| --- | --- |
| 400 | Campo obligatorio ausente/vacío, o fuera de la longitud/precisión admitida |
| 401 | Sin token o token inválido |
| 403 | Autenticado sin ROLE_SUPERVISOR |
| 404 | No existe un camión/chofer con ese `id` |
| 409 | El `externalCode` recibido ya pertenece a OTRO camión/chofer |
| 500 | Error no clasificado |

## Eliminar camión/chofer (integridad referencial, sin cascada)

Rechaza con 409 (`AssociatedEntityException`, nueva en
`ordenes.business.exception`, mismo criterio que `InvalidStateException`) si
existe al menos una orden que referencia ese camión/chofer
(`OrdenRepository.existsByCamion`/`existsByChofer`, derivadas sobre el
`@ManyToOne` existente de `Orden`). Nunca elimina esas órdenes en cascada:
primero hay que resolverlas (completar el circuito o, si corresponde y están
en estado 1, eliminarlas) antes de poder eliminar el camión/chofer.

| Código | Caso |
| --- | --- |
| 401 | Sin token o token inválido |
| 403 | Autenticado sin ROLE_SUPERVISOR |
| 404 | No existe un camión/chofer con ese `id` |
| 409 | El camión/chofer tiene al menos una orden asociada |
| 500 | Error no clasificado |

## Pruebas

- `OrdenAbmIntegrationTest` (`@SpringBootTest`, contra `IOrdenBusiness`):
  modificar en estado 1, rechazo fuera de estado 1, rechazo con orden
  inexistente, eliminar en estado 1 (junto con su `HistorialEstado`),
  rechazo fuera de estado 1, rechazo con orden inexistente.
- `ReferenciasAbmIntegrationTest` (`@SpringBootTest`, contra
  `ICamionBusiness`/`IChoferBusiness`/`IOrdenBusiness`): modificar,
  unicidad contra otro registro, unicidad no se autorrechaza, eliminar sin
  asociaciones, eliminar con una orden asociada (409) para camión y chofer.
- `postman/regresion/iw3-abm-modificacion-eliminacion.postman_collection.json`:
  circuito end-to-end de las seis operaciones por API, incluidos los 403 por
  rol, 404, 409 por estado/unicidad/integridad referencial y 401 sin token.

Ninguna de las dos suites (JUnit/Postman) se ejecutó en este cierre puntual:
requieren la base MySQL local levantada (`docs/setup-local.md`), que no
estaba disponible en el entorno donde se escribió este cambio. Se
compiló/revisó el código a mano contra las convenciones existentes; falta
correrlas una vez disponible el entorno local real.
