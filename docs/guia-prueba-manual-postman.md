# Guía de prueba con Postman

Guía en español para probar Nexo Carga con Postman: verificar el
circuito completo por API, demostrar casos concretos (permisos,
validaciones, reglas de la orden, alarmas, búsquedas), o combinar la
web con Postman para simular el equipo de medición. Reemplaza a la
versión anterior de esta guía (una sola colección) — la organización
actual son **tres colecciones** más un entorno compartido, todas en
`postman/` (entrada breve: `postman/README.md`).

## A. Preparación

### A.1 Iniciar el entorno

Seguir `docs/setup-local.md` desde el principio (MySQL, receptor SMTP
local, backend, frontend). Esta guía asume que ya terminaste esa guía
y tenés el backend en `http://localhost:8080`, el frontend en
`http://localhost:5173` y el receptor SMTP local corriendo.

### A.2 Qué importar en Postman

Desde la raíz del backend, **solo estos dos archivos** (no los de
`postman/regresion/` ni `postman/evidencia/`, que son para otra cosa
— ver `tools/README.md`):

```bash
cp "postman/Nexo Carga - Local.postman_environment.example.json" \
   "postman/Nexo Carga - Local.postman_environment.json"
```

Importar en Postman (Desktop o CLI):

1. El entorno: `postman/Nexo Carga - Local.postman_environment.json`
   (el que acabás de copiar, ya excluido de Git).
2. Las tres colecciones: `postman/Nexo Carga - 01 Circuito completo.postman_collection.json`,
   `postman/Nexo Carga - 02 Casos puntuales.postman_collection.json`,
   `postman/Nexo Carga - 03 Mediciones para demo web.postman_collection.json`.

### A.3 Variables del entorno

| Variable | Para qué | Quién la completa |
| --- | --- | --- |
| `baseUrl` | URL del **backend** (ver A.4) | Vos, una vez (`http://localhost:8080` si no cambiaste nada) |
| `supervisorUsername` / `supervisorPassword` | Usadas por las tres colecciones | Vos, con un usuario real (sección 6 de `setup-local.md`) |
| `operadorUsername` / `operadorPassword` | Usadas solo por algunos casos de la carpeta "Acceso y permisos" de 02 | Vos, con un usuario real (no hacen falta para 01 ni 03) |
| `orderNumber` | Solo para la colección 03 | Vos, a mano, con el número de la orden que creaste en la web (nunca una orden protegida) |

Todas quedan **vacías** en el archivo de ejemplo. El resto de las
variables que vas a ver en cada colección (`jwtToken`,
`orderNumberGenerado`, `claveActivacion`, `idAlarma`, etc.) son
variables de **colección**, no de este entorno: cada colección las
completa sola al correrla, no hay que tocarlas a mano.

Seleccioná el entorno **"Nexo Carga — Local"** (arriba a la derecha
en Postman) antes de enviar cualquier request. Las tres colecciones
validan esto solas: si falta una variable, el request se corta con un
mensaje explicando cuál falta y cómo resolverlo, en vez de mandar un
`{{supervisorUsername}}` literal al backend.

### A.4 URL del frontend vs. `baseUrl` del backend

Son dos cosas distintas:

- **URL del frontend** (`http://localhost:5173`): la abrís en el
  navegador, es la aplicación web completa (Nexo Carga).
- **`baseUrl` del backend** (`http://localhost:8080`, variable de
  Postman): es la API REST pura, sin interfaz. Postman habla directo
  con esta URL.

### A.5 Cómo se guarda el JWT

El primer request de cada colección (login) hace
`POST {{baseUrl}}/api/v1/login` con usuario/contraseña como
`x-www-form-urlencoded` (no JSON). La respuesta exitosa es el JWT en
**texto plano**. Un script en "Tests" lo guarda en la variable de
colección `jwtToken` solo si el login respondió 200; si falla, la
borra en vez de dejar un token anterior reutilizándose en silencio.

### A.6 Cómo configurar el umbral de alarmas desde la web

Con sesión de supervisor en `http://localhost:5173`: **Configuración
de alarmas** (link en la barra superior) → completar **Umbral de
temperatura (°C)** y **Destinatarios** → Guardar. Las colecciones 01
y 02 crean esta configuración solas si todavía no existe (sin pisar
una que ya exista); la colección 03 la consulta pero no la crea — si
falta, te avisa que la configures desde la web antes de seguir.

### A.7 Cómo consultar el correo en el receptor SMTP local

El receptor (`tools/smtp_test_catcher.py`) escribe cada correo en
texto plano en su archivo de log (ver `setup-local.md` sección 4):

```bash
tail -f tools/smtp-received.log
```

Mientras ese proceso esté corriendo, ningún correo sale a Internet:
**usá siempre este receptor durante las pruebas, nunca un SMTP real.**

## B. Las tres colecciones

### 01 — Circuito completo

Recorre recepción → tara → activación → telemetría (tres lecturas,
con alarma) → aceptación de alarma → cierre → pesaje final →
conciliación, histórico e historial de estados, sobre una orden
**nueva en cada corrida** (número, camión, chofer, cliente y
producto generados solos). Verifica estados y cálculos reales, no
solo el código HTTP — por ejemplo, el pesaje final comprueba
`netoKg === 2580` y `diferenciaKg === 80`, no solo "200 OK".

Ejemplo documentado (y el que efectivamente usa esta colección):
preset 2500 kg, tara 10000 kg, lecturas acumuladas 500/1500/2500 kg,
bruto final 12580 kg → neto 2580 kg, diferencia **+80 kg**.

Admite **Run** (Collection Runner) de punta a punta — se puede
repetir todas las veces que quieras sin borrar nada, porque genera un
número de orden nuevo cada vez — o **Send** solicitud por solicitud
para entenderla mejor. Si corrés toda la colección con Run, se envían
las tres lecturas de telemetría automáticamente (no hay forma de
pausarla a la mitad); para controlar el envío de cada lectura a mano,
usá Send.

### 02 — Casos puntuales

Seis carpetas, cada una demostrando algo concreto sin correr el
circuito completo: **Acceso y permisos** (credenciales incorrectas,
sin token, rol sin permiso), **Validaciones de formularios y API**
(campo obligatorio, exceso de decimales, duplicado, clave fuera de
rango), **Reglas de la orden** (acciones incompatibles con el estado
actual), **Mediciones descartadas** (los tres motivos reales de
descarte, verificando que el snapshot no cambie), **Alarmas**
(temperatura que no supera el umbral, que sí lo supera, aceptación
repetida) y **Historial y búsquedas** (búsqueda por producto, rango
de fecha, paginación). Cada carpeta prepara sus propios datos (una
orden propia cuando hace falta) y no depende de las otras colecciones
ni de las otras carpetas.

Un error esperado (401/403/409/400, según el caso) es el resultado
**correcto**: el test de cada request comprueba que el sistema
responda exactamente así. Pensada para **Send**, carpeta por carpeta;
también se puede correr toda con Run, cada carpeta es autónoma.

### 03 — Mediciones para demo web

Pensada para combinarse con la web: vos **creás la orden, le
registrás la tara y la activás desde la interfaz** (nunca desde esta
colección), completás `orderNumber` en el entorno, y después usás
esta colección para simular el equipo de medición mientras mirás los
resultados en pantalla. No crea otra orden, no registra tara, no
activa, no acepta alarmas ni registra el pesaje final — todo eso lo
hacés vos, desde la web.

Las cuatro masas de ejemplo se calculan solas a partir del **preset
real** de tu orden (20 %, 50 %, 80 % y 100 %) — nunca asume 2500 kg
fijo. La temperatura de la medición que genera la alarma se calcula a
partir del **umbral real** vigente (consultado, nunca modificado) más
2 °C — nunca un 33 fijo. Pensada para **Send**, una solicitud a la
vez, mirando la web entre cada una.

## C. Recorrido A — Web + Postman (colección 03)

1. Desde la web, con sesión de supervisor: **Órdenes → + Nueva
   orden**. Completá el asistente (preset, cliente, producto, camión
   con capacidad suficiente, chofer) y confirmá. Registrá la **tara**
   y anotá la clave de activación que se muestra una sola vez.
   **Activá** la orden con esa clave.
2. Copiá el número de esa orden a la variable `orderNumber` del
   entorno de Postman.
3. En la colección **03**, corré **01 - Iniciar sesión**, **02 -
   Consultar la orden...** y **02b - Consultar el umbral...** con
   Send.
4. Corré **03** a **06** (las cuatro mediciones) con Send, una por
   vez. Entre cada una, mirá la web: el detalle de la orden y la fila
   en Órdenes → En curso deberían actualizarse solos (sondeo cada
   ~3 segundos, no hace falta recargar). Después de la medición 05
   debería aparecer una alarma pendiente en la pestaña Alarmas de la
   orden, y un correo nuevo en el receptor SMTP local.
5. Corré **07a/07b/07c** para confirmar el estado final desde la API
   (opcional: la web ya muestra lo mismo).
6. De nuevo en la web: revisá y **aceptá la alarma** con una
   observación, **cerrá la carga**, registrá el **pesaje final**
   (bruto 12580 kg si usaste el preset de ejemplo 2500 kg - ajustá el
   bruto si usaste otro preset) y verificá **neto**/**diferencia**.
   Buscá la orden en **Historial** y abrí su **conciliación**.

No se omite ningún request de la colección 03 en este recorrido (no
duplica nada de lo que hacés en la web, ya que no crea/activa/cierra/
acepta por su cuenta); lo que **sí** se omite es correr la colección
01 o 02 en paralelo sobre la misma orden - usarías dos circuitos
distintos sobre el mismo número y se pisarían entre sí.

## D. Recorrido B — Circuito completo por API (colección 01)

Importá, seleccioná el entorno, y corré la colección **01** completa
con **Run** (o con Send, request por request, si preferís seguirla
paso a paso). No hace falta tocar la web en ningún momento: cada
request toma los identificadores, la clave de activación y el id de
la alarma de las respuestas anteriores, nunca de un valor fijo. Al
terminar, podés abrir `http://localhost:5173/ordenes/<el número que
generó la corrida>` para verla también desde la interfaz.

## E. Problemas frecuentes

- **Backend inaccesible / `baseUrl` incorrecta**: los requests fallan
  sin ninguna respuesta HTTP (error de conexión, no un código 4xx/5xx).
  Confirmar que el backend está arriba y que `baseUrl` coincide con
  el puerto real.
- **401 / token vencido**: volvé a correr el request de login de la
  colección correspondiente para renovar `jwtToken`. Si el login
  mismo da 401, revisá `supervisorUsername`/`supervisorPassword` del
  entorno.
- **Orden sin activar** (colección 03): el paso 02 corta la
  ejecución con un mensaje explícito si la orden no está en estado 2
  y activada - activala desde la web antes de continuar.
- **Lectura descartada**: `aceptada: false` con un `motivoDescarte`
  en el body (nunca un error HTTP). Revisá que la masa enviada sea
  mayor o igual a la última aceptada, y que `caudalKgH`/
  `masaAcumuladaKg` no sean 0 ni negativos.
- **No aparece ninguna alarma**: o falta configurar el umbral (A.6 -
  sin eso, nunca se dispara ninguna), o la temperatura enviada quedó
  igual o por debajo del umbral vigente (la condición es
  estrictamente mayor).
- **Diferencia entre una lectura aceptada y una muestra
  almacenada**: toda lectura aceptada actualiza el snapshot de la
  orden (lo que ves en el detalle en tiempo real); que además quede
  una fila nueva en el histórico persistido depende de si la orden
  tiene un intervalo de muestreo configurado - sin eso configurado,
  coinciden siempre.
- **`{{variable}}` sin resolver en la solicitud enviada**: significa
  que no seleccionaste el entorno "Nexo Carga — Local", o que esa
  variable específica quedó vacía en él - las tres colecciones
  cortan la ejecución con un mensaje antes de llegar a este caso,
  pero si lo ves de todos modos, revisá el selector de entorno arriba
  a la derecha en Postman.

Las instrucciones de Postman de esta guía son para la **prueba
manual**, no para el flujo normal de un operador: un operador real
nunca usa Postman, solo la interfaz web.
