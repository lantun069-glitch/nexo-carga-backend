# Nexo Carga — Backend

Backend del proyecto integrador de Ingeniería Web III: sistema de
órdenes de carga de gas licuado (recepción, tara y activación,
telemetría, cierre, pesaje final y conciliación, roles y alarmas).
Spring Boot + MySQL. Repositorio hermano de
[`nexo-carga-frontend`](https://github.com/lantun069-glitch/nexo-carga-frontend)
(React), no anidado dentro de él.

## Para levantar el entorno

**`docs/setup-local.md` es la guía única para poner en marcha todo el
sistema (backend + frontend + base de datos + correo de prueba) desde
un clon limpio.** Empezar ahí.

**`docs/guia-prueba-manual-postman.md`** es la guía para probar el
sistema con Postman (circuito completo por API, casos puntuales, o
mediciones combinadas con la web). Punto de entrada a `postman/`:
las tres colecciones principales (`Nexo Carga - 01/02/03 ....postman_collection.json`)
y el entorno de ejemplo `Nexo Carga - Local.postman_environment.example.json`
están en la raíz de esa carpeta; `postman/README.md` tiene la guía
breve de importación. `postman/regresion/` tiene las colecciones
técnicas por unidad (F2-F7) y `postman/evidencia/` las ligadas a una
orden real específica - ninguna de las dos es la entrada para probar
el sistema por primera vez.

El resto de `docs/` son el registro de decisiones, requisitos y
verificación de cada unidad del proyecto (no instrucciones de puesta
en marcha):

- `docs/estado-proyecto.md`: estado general y avance por fase.
- `docs/requisitos.md`: matriz de requisitos con su estado real.
- `docs/decisiones.md` / `docs/fuentes.md`: decisiones del equipo y
  fuentes usadas.
- `docs/contrato-*.md`: contrato (entradas, salidas, reglas y
  verificación) de cada funcionalidad.
- `docs/desarrollo-local.md` y `docs/f8-1-reproducibilidad-local.md`:
  registro histórico de cómo se llegó a la configuración actual; no
  son la guía vigente para arrancar (esa es `docs/setup-local.md`).
