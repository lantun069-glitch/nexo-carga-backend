# Postman — entrada principal

Para probar Nexo Carga con Postman, importá **solo estos dos archivos**
(los que están en esta misma carpeta, no en `regresion/` ni
`evidencia/`):

1. El entorno de ejemplo: **`Nexo Carga - Local.postman_environment.example.json`**
2. Las tres colecciones principales (`Nexo Carga - 01/02/03 ...json`)

Guía completa, con los dos recorridos documentados (web + Postman, y
circuito completo por API) y la tabla de variables: **`../docs/guia-prueba-manual-postman.md`**.

## ¿Qué colección uso?

| Quiero hacer… | Colección |
| --- | --- |
| Verificar todo el circuito automáticamente, sin tocar la web | **01 Circuito completo** |
| Mostrar una validación o una regla concreta (permisos, límites, descarte, alarmas, búsquedas) | **02 Casos puntuales** |
| Crear la orden en la web y simular las mediciones desde Postman | **03 Mediciones para demo web** |

## Primeros pasos

```bash
cp "postman/Nexo Carga - Local.postman_environment.example.json" \
   "postman/Nexo Carga - Local.postman_environment.json"
```

Completar ahí (ya excluido por `.gitignore`) `baseUrl` y las
credenciales reales — ver `docs/setup-local.md` sección 6 para crear
los usuarios si todavía no existen. Nunca completar `orderNumber` con
una orden protegida.

Importar ambos archivos en Postman (Desktop o CLI) y seleccionar el
entorno **"Nexo Carga — Local"** antes de enviar nada — sin esto, las
variables llegan al backend literalmente como `{{supervisorUsername}}`
en vez de un valor real.

- **01 Circuito completo**: admite **Run** (Collection Runner) de
  punta a punta, o **Send** solicitud por solicitud para entenderla.
  Repetible: genera su propio número de orden en cada corrida.
- **02 Casos puntuales**: pensada para **Send**, carpeta por carpeta.
  Cada carpeta prepara sus propios datos.
- **03 Mediciones para demo web**: pensada para **Send**, una por
  una, mientras mirás la web. Requiere completar `orderNumber` a mano
  con una orden que ya creaste, le registraste tara y activaste
  **desde la web** — esta colección nunca la crea ni la activa.

## Si falta una variable

Las tres colecciones validan antes de enviar: si falta `baseUrl`, el
token de sesión, o (en la 03) `orderNumber`, el request se corta con
un mensaje explicando qué falta — nunca se manda un `{{...}}` sin
resolver al backend.

## Otras carpetas de `postman/`

- **`regresion/`**: colecciones técnicas, una por unidad del proyecto
  (F2 a F7) más la demo automatizada (`tools/demo-circuito.sh`). Uso
  interno de verificación de cada unidad, no la entrada para probar
  el sistema por primera vez — ver `tools/README.md`.
- **`evidencia/`**: tres colecciones fijadas a una orden real
  específica (`261211001`), documentando un recorrido manual que ya
  pasó. No se corren contra una orden nueva ni se agregan a ninguna
  regresión — ver `tools/README.md`.

Si ya tenías importadas en tu Postman las colecciones viejas
(`iw3-f2-recepcion`, `iw3-demo-*`, `iw3-guia-manual-circuito`, etc.),
podés archivarlas o eliminarlas manualmente desde la aplicación — este
repositorio no las borra ni reorganiza por vos en tu workspace de
Postman, solo en los archivos de este proyecto.
