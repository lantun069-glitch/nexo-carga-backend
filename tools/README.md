# tools/

Utilidades de prueba locales, no código de producción. Para la puesta
en marcha completa del entorno (de la que estas herramientas son una
pieza), ver `docs/setup-local.md`.

## `CrearUsuariosLocal.java`

En `iw3/src/test/java/ar/edu/iua/iw3/tools/CrearUsuariosLocal.java`.
La aplicación no tiene (todavía) un endpoint de alta de usuarios, así
que esta es la forma de crear los dos usuarios de prueba por rol
(`ROLE_OPERADOR`, `ROLE_SUPERVISOR`) que pide el login. No agrega
ningún endpoint nuevo ni cambia el contrato de autenticación: hashea la
contraseña con el mismo `BCryptPasswordEncoder` que usa la aplicación
real e inserta directamente con JDBC.

No imprime ninguna contraseña ni hash, ni los recibe por línea de
comandos. Lee un archivo local de formato `rol:usuario:contraseña` por
línea (dos líneas: `operador:...` y `supervisor:...`), pensado para no
versionarse nunca y borrarse después de usarlo.

**Uso** (desde `iw3/`, con `DB_USERNAME`/`DB_PASSWORD` ya exportadas —
ver `docs/setup-local.md` sección 6 para el paso completo):

```bash
./mvnw -q -o dependency:build-classpath -Dmdep.outputFile=/tmp/iw3-cp.txt \
  -Dbuild=war -Pmysqldev
javac -cp "target/classes:$(cat /tmp/iw3-cp.txt)" -d target/test-classes \
  src/test/java/ar/edu/iua/iw3/tools/CrearUsuariosLocal.java
java -cp "target/classes:target/test-classes:$(cat /tmp/iw3-cp.txt)" \
  ar.edu.iua.iw3.tools.CrearUsuariosLocal ruta/al/archivo-credenciales.txt
```

Es idempotente en el sentido de que no rompe nada si se vuelve a
correr: si un usuario ya existe, lo informa (sin imprimir su nombre)
y no lo modifica.

## `demo-circuito.sh`

Corre el circuito completo de demostración (recepción → tara/activación
→ telemetría a dos cadencias → lectura descartada y alarma → cierre →
pesaje final → conciliación) sobre **una orden nueva por corrida**,
usando las colecciones técnicas `postman/regresion/iw3-demo-*.postman_collection.json`
(distinta de las tres colecciones principales de `postman/` para
probar el sistema a mano - ver más abajo, "Entrada principal de
Postman"). Pensado para reproducirse desde un clon limpio del repositorio: no
depende de rutas personales, no tiene ninguna credencial incrustada y
no imprime ningún secreto ni token en la salida.

**Requisitos:**

- Backend arriba y alcanzable en la URL configurada (perfil/base de
  datos a elección de quien lo levanta; este script no inicia el
  backend).
- [Postman CLI](https://learning.postman.com/docs/postman-cli/postman-cli-overview/)
  instalado (`postman collection run ...`); no requiere `postman
  login` para colecciones locales.
- `python3` (solo biblioteca estándar, sin dependencias nuevas) para
  leer el archivo de entorno y el detalle de cada orden.
- Receptor SMTP local arriba si se quiere observar el correo del
  escenario de alarma (ver `smtp_test_catcher.py` más abajo); no es
  obligatorio para que el circuito complete con éxito.

**Configuración (URL y credenciales, sin secretos en el repositorio):**

El script acepta la configuración de dos formas, en este orden de
preferencia:

1. Variables de entorno ya exportadas: `BASE_URL`,
   `SUPERVISOR_USERNAME`, `SUPERVISOR_PASSWORD` (y opcionalmente
   `FRONTEND_URL`, solo para el mensaje final). No quedan en ningún
   archivo.
2. Un archivo de entorno Postman, con la misma estructura que
   `postman/regresion/iw3-local.postman_environment.example.json`
   (variables `baseUrl`, `supervisorUsername`, `supervisorPassword`).
   Para usarlo:

   ```bash
   cp postman/regresion/iw3-local.postman_environment.example.json postman/regresion/iw3-local.postman_environment.json
   # completar supervisorUsername/supervisorPassword con credenciales reales
   ```

   Ese archivo ya está excluido por `.gitignore`
   (`postman/**/*.postman_environment.json`, salvo los
   `*.example.json`). Es el mismo archivo que usan el resto de las
   colecciones técnicas de `postman/regresion/`, así que no hace falta
   mantener una copia aparte para la demo.

**Comando:**

```bash
tools/demo-circuito.sh                                    # usa postman/regresion/iw3-local.postman_environment.json
tools/demo-circuito.sh ruta/a/otro-entorno.postman_environment.json

# o sin archivo de entorno en absoluto:
BASE_URL=http://localhost:8080 \
SUPERVISOR_USERNAME=test_supervisor SUPERVISOR_PASSWORD='...' \
  tools/demo-circuito.sh
```

**Frecuencias de telemetría:** la tanda 2a envía 5 lecturas con
`--delay-request 500` (cadencia de 0.5 s); la tanda 2b envía 4 lecturas
con `--delay-request 2000` (cadencia de 2 s). Ambas reutilizan la misma
colección `iw3-demo-telemetria.postman_collection.json`, cambiando solo
`--iteration-count`/`--delay-request` y la masa inicial (`masaBase`),
que el script lee del **detalle real** de la orden (`GET
/orders/{orderNumber}`), no de un listado paginado.

**Resultado esperado:** `exit 0` y, en la salida, cinco bloques con
`failed: 0` en requests/assertions:

| Bloque | Colección | Qué verifica |
| --- | --- | --- |
| 1) Preparación | `iw3-demo-preparacion` | login propio, recepción (estado 1), tara (estado 2) y activación |
| 2a/2b) Telemetría | `iw3-demo-telemetria` | lecturas válidas aceptadas a dos cadencias distintas |
| 3) Escenarios | `iw3-demo-escenarios` | una lectura con masa decreciente se descarta (no es error) y una lectura sobre el umbral dispara una alarma real; la orden se ubica recorriendo la paginación del listado por `estado=2`, sin asumir que entra en una sola página |
| 4) Cierre | `iw3-demo-cierre` | cierre (estado 3), pesaje final (estado 4, devuelve conciliación) y que la conciliación por GET coincida |

La última línea indica el `orderNumber` creado y, si el frontend está
arriba en `FRONTEND_URL` (por defecto `http://localhost:5173`), la URL
para verla ahí.

**Datos que crea (nuevos en cada corrida, no reutiliza nada):** una
orden con `orderNumber` = timestamp Unix de la corrida; un camión, un
chofer, un cliente y un producto con `externalCode` derivado del mismo
sufijo `DEMO-<timestamp>`; nueve lecturas de telemetría válidas más una
descartada; una alarma de temperatura pendiente (visible en
`GET /orders/{orderNumber}/alarmas`, con su correo en el receptor SMTP
local si está arriba); y la orden queda finalmente en estado 4
(finalizada), con conciliación disponible. No modifica ninguna orden
preexistente.

**Archivos involucrados:** `tools/demo-circuito.sh` (este script),
`postman/regresion/iw3-demo-preparacion.postman_collection.json`,
`postman/regresion/iw3-demo-telemetria.postman_collection.json`,
`postman/regresion/iw3-demo-escenarios.postman_collection.json`,
`postman/regresion/iw3-demo-cierre.postman_collection.json` y
`postman/regresion/iw3-local.postman_environment.example.json`
(plantilla de configuración, sin secretos).

## Entrada principal de Postman (distinta de la demo automática y de la regresión)

Para **probar el sistema a mano** (no para automatizar una
regresión), la entrada es `postman/` (raíz, no `regresion/` ni
`evidencia/`): tres colecciones -
`Nexo Carga - 01 Circuito completo.postman_collection.json` (circuito
completo por API, repetible, ideal para Run),
`Nexo Carga - 02 Casos puntuales.postman_collection.json` (carpetas
con casos concretos: acceso y permisos, validaciones, reglas de la
orden, mediciones descartadas, alarmas, historial y búsquedas) y
`Nexo Carga - 03 Mediciones para demo web.postman_collection.json`
(para usar junto con la web: creás/activás la orden en la interfaz y
simulás las mediciones desde Postman) - más el entorno
`Nexo Carga - Local.postman_environment.example.json`. Ninguna de las
tres es una variante de `demo-circuito.sh`: no están pensadas para
`postman collection run` sin supervisión salvo la 01 (que sí admite
Run de punta a punta); la 02 y la 03 están pensadas para "Send", una
solicitud a la vez. Documentadas en `postman/README.md` (guía breve,
con la tabla de "qué colección usar para qué") y
`docs/guia-prueba-manual-postman.md` (guía completa). No crean,
cierran, finalizan ni aceptan alarmas por script oculto fuera de lo
que cada colección documenta explícitamente.

## Colecciones técnicas por unidad (`postman/regresion/`)

Las colecciones `iw3-f2-recepcion` ... `iw3-f7-monitoreo-ordenes`,
`iw3-demo-*`, `iw3-detalle-orden`, `iw3-recepcion-reutilizacion-y-panel`
y `iw3-referencias-camiones-choferes` (con su entorno
`iw3-local.postman_environment.example.json`) son el registro técnico
de regresión de cada unidad del proyecto (F2 a F7), documentadas en
sus propios `docs/contrato-f*.md` y en `docs/requisitos.md`/
`docs/estado-proyecto.md`. Esas referencias históricas pueden seguir
mostrando la ruta anterior sin la carpeta `regresion/` (no se
reescribió cada mención una por una): a partir de esta reorganización,
los archivos en sí viven en `postman/regresion/`.

## Colecciones de evidencia puntual sobre la orden 261211001 (`postman/evidencia/`)

Tres colecciones **no son regresión general ni parte de la demo**:
quedan fijadas a la orden real `261211001` (número de orden incrustado
en sus requests, no un `{{orderNumber}}` parametrizado) porque
documentan, paso a paso, un recorrido manual que un usuario hizo una
sola vez sobre esa orden puntual. No se agregan a ningún lote de
regresión ni se ejecutan contra una orden nueva — perderían el sentido
de "evidencia de lo que realmente pasó en esa orden".

| Colección | Qué hace | ¿Escribe? | ¿Se puede repetir? |
| --- | --- | --- | --- |
| `iw3-lectura-alarma-261211001.postman_collection.json` | Envía una lectura (masa 2500 kg, temperatura 40 °C) sobre la 261211001 y confirma que generó una alarma pendiente por superar el umbral | **Sí** (`POST .../lecturas`) | **No.** La orden ya quedó finalizada (estado 4) en una sesión posterior; el backend rechazaría la lectura por estado, y de todos modos no tiene sentido reabrir ese recorrido ya cerrado |
| `iw3-lectura-manual-261211001.postman_collection.json` | Envía una lectura única (masa 500 kg, temperatura 22 °C) sobre la 261211001 | **Sí** (`POST .../lecturas`) | **No**, mismo motivo que la anterior |
| `iw3-verificacion-final-261211001.postman_collection.json` | Consulta detalle, conciliación, histórico y la alarma aceptada de la 261211001 y verifica los valores finales (estado 4, tara 10000, neto 2580, promedio de temperatura 31 °C, alarma aceptada por `test_supervisor`) | **No**, todo `GET` salvo el login | **Sí**, es segura de repetir en cualquier momento — así se usó en el cierre de la regresión final (5 requests / 25 assertions / 0 fallos) sin modificar la orden |

En una regresión general (`postman/regresion/iw3-f*`) o en la demo
(`tools/demo-circuito.sh`) **no corresponde incluir estas tres**: las
primeras dos escriben sobre una orden específica ya cerrada y la
tercera verifica un estado puntual ya alcanzado, no un circuito
repetible con datos nuevos.

## `smtp_test_catcher.py`

Receptor SMTP mínimo para verificar el envío de correo de alarmas
(TP28/TP29, F6) sin proveedores ni destinatarios reales. Detalle
completo del mecanismo y de los casos verificados con él en
`docs/contrato-f6-correo-alarmas.md`.

**Uso:**

```bash
python3 -I tools/smtp_test_catcher.py            # puerto 1025, salida en tools/smtp-received.log
python3 -I tools/smtp_test_catcher.py 1025 /ruta/propia.log   # parámetros opcionales
```

Apuntar la aplicación al receptor (variables de entorno; los valores
por defecto de `application.properties` siguen apuntando a un
proveedor real, sin cambios):

```bash
export SMTP_HOST=127.0.0.1
export SMTP_PORT=1025
export SMTP_AUTH=false
export SMTP_STARTTLS=false
export SMTP_USER=local-test@example.invalid
export SMTP_PASS=local-test-placeholder-not-real
export MAIL_FROM=alertas-iw3@local.invalid
```

Un destinatario cuya casilla contenga la palabra "fallo" (por ejemplo
`fallo@local.invalid`) es rechazado a propósito por el receptor, para
probar que una falla de **un** destinatario no impide la entrega a
los demás. Esto no simula una caída total del servidor SMTP
(indisponibilidad del servidor, no probada en esta unidad).

El archivo de salida (`tools/smtp-received.log` por defecto) queda
excluido por `.gitignore`; no contiene datos reales.

**Relación con `AlarmaRollbackIntegrationTest`:** ese test (en
`iw3/src/test/java/.../AlarmaRollbackIntegrationTest.java`) lee el
mismo archivo de salida para confirmar que una lectura cuya
transacción se revierte no agrega ningún mensaje nuevo. El test no
requiere que este receptor esté corriendo para pasar (una transacción
revertida nunca llega a intentar el envío); correrlo igual, en la
misma sesión que los casos de envío exitoso, es lo que le da valor de
evidencia real al archivo compartido — confirma negativamente contra
un receptor que sí funciona, no contra uno que nunca se usó.
