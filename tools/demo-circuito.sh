#!/usr/bin/env bash
# Corre el circuito completo de demo (preparacion -> telemetria a dos
# cadencias -> escenarios -> cierre) sobre una orden nueva, generada en
# cada corrida.
#
# Reproducible desde un clon limpio: no depende de rutas personales, no
# tiene ninguna credencial incrustada y no imprime ningun secreto ni
# token (el token de la corrida vive solo en una variable de shell y en
# los --env-var que recibe cada coleccion). La URL del backend y las
# credenciales se parametrizan asi, en este orden de preferencia:
#   1. Variables de entorno ya exportadas (BASE_URL, SUPERVISOR_USERNAME,
#      SUPERVISOR_PASSWORD) - no quedan en ningun archivo.
#   2. El archivo de entorno Postman indicado como argumento (o el
#      default de mas abajo), mismo archivo que usan las colecciones
#      tecnicas de postman/regresion/ y con la misma estructura que
#      postman/regresion/iw3-local.postman_environment.example.json.
#
# Requisitos:
#   - Backend arriba y alcanzable en BASE_URL (perfil/DB a elección de
#     quien lo levanta; este script no inicia ni configura el backend).
#   - Postman CLI instalado (`postman collection run ...`); no requiere
#     `postman login` para colecciones locales.
#   - python3 (solo biblioteca estandar) para leer el JSON del entorno.
#   - Si se usa la opcion 2: copiar
#     postman/regresion/iw3-local.postman_environment.example.json a
#     postman/regresion/iw3-local.postman_environment.json (ya excluido
#     por .gitignore) y completar ahi supervisorUsername/supervisorPassword
#     con credenciales reales del entorno de prueba.
#
# Uso:
#   tools/demo-circuito.sh [archivo_de_entorno]
#   BASE_URL=http://localhost:8080 \
#   SUPERVISOR_USERNAME=test_supervisor SUPERVISOR_PASSWORD=*** \
#     tools/demo-circuito.sh   # sin archivo de entorno en absoluto
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
ENV="${1:-$BACKEND_DIR/postman/regresion/iw3-local.postman_environment.json}"

leer_variable_entorno() {
  # $1 = nombre de la variable; $2 = "obligatoria" para fallar si falta.
  if [ ! -f "$ENV" ]; then
    if [ "${2:-}" = "obligatoria" ]; then
      echo "Falta '$1': no hay variable de entorno exportada y no existe el archivo $ENV" >&2
      exit 1
    fi
    return 0
  fi
  python3 -I -c "
import json, sys
with open('$ENV') as f:
    d = json.load(f)
vals = {v['key']: v.get('value', '') for v in d.get('values', [])}
valor = vals.get('$1', '')
if valor == '' and '${2:-}' == 'obligatoria':
    print('Falta la variable \"$1\" en $ENV (y no esta exportada como variable de entorno)', file=sys.stderr)
    sys.exit(1)
print(valor)
"
}

BASE_URL="${BASE_URL:-$(leer_variable_entorno baseUrl)}"
BASE_URL="${BASE_URL:-http://localhost:8080}"
USUARIO="${SUPERVISOR_USERNAME:-$(leer_variable_entorno supervisorUsername obligatoria)}"
PASS="${SUPERVISOR_PASSWORD:-$(leer_variable_entorno supervisorPassword obligatoria)}"
FRONTEND_URL="${FRONTEND_URL:-http://localhost:5173}"

echo "== Backend destino: $BASE_URL =="
echo "== Login fresco para esta corrida (no se reutiliza ningun token anterior) =="
TOKEN="$(curl -sf -X POST "$BASE_URL/api/v1/login" \
  --data-urlencode "username=$USUARIO" --data-urlencode "password=$PASS")"
if [ -z "$TOKEN" ] || [ "$(echo -n "$TOKEN" | tr -cd '.' | wc -c)" != "2" ]; then
  echo "El login no devolvio un JWT valido. Revisar credenciales (variables de entorno o $ENV) o que el backend este arriba en $BASE_URL." >&2
  exit 1
fi
echo "Login OK (token nuevo, de esta corrida; no se imprime)."

masa_actual() {
  # Consulta el detalle de ESA orden puntual (GET /orders/{orderNumber}),
  # no un listado filtrado por estado: con muchas ordenes acumuladas en
  # estado 2, una pagina de tamano fijo puede no incluir la orden de
  # esta corrida y devolver 0 por error, no porque la orden realmente
  # arranque en masa 0.
  local http_code body
  body="$(curl -s -w '\n%{http_code}' "$BASE_URL/api/v1/orders/$1" -H "Authorization: Bearer $TOKEN")"
  http_code="$(echo "$body" | tail -1)"
  body="$(echo "$body" | sed '$d')"
  if [ "$http_code" != "200" ]; then
    echo "No se pudo obtener el detalle de la orden $1 (HTTP $http_code): $body" >&2
    exit 1
  fi
  echo "$body" | python3 -I -c "
import json, sys
d = json.load(sys.stdin)
if d.get('orderNumber') != $1:
    print('El detalle devuelto no corresponde a la orden $1', file=sys.stderr)
    sys.exit(1)
print(d['masaAcumuladaKg'] if d.get('masaAcumuladaKg') is not None else 0)
"
}

cd "$BACKEND_DIR"
ORD=$(date +%s)
SUF="DEMO-${ORD}"
echo
echo "== Orden de demo: $ORD =="

# "-e" solo si el archivo existe: en el modo "variables de entorno
# exportadas, sin archivo en absoluto" (ver uso arriba) $ENV puede no
# existir, y no corresponde pasarle a Postman un archivo inexistente.
POSTMAN_ENV_FLAG=()
if [ -f "$ENV" ]; then
  POSTMAN_ENV_FLAG=(-e "$ENV")
fi

echo; echo "## 1) Preparacion (login propio + recepcion + tara + activacion) =="
# supervisorUsername/supervisorPassword se pasan siempre por --env-var,
# no solo via "$ENV": esta coleccion hace su propio login interno (no
# reutiliza $TOKEN) y --env-var tiene mayor precedencia que el archivo,
# asi que esto funciona igual si no hay archivo de entorno y tambien si
# hay uno con credenciales de otro usuario/entorno.
postman collection run postman/regresion/iw3-demo-preparacion.postman_collection.json "${POSTMAN_ENV_FLAG[@]}" \
  --env-var baseUrl="$BASE_URL" --env-var orderNumber="$ORD" --env-var extSuffix="$SUF" \
  --env-var supervisorUsername="$USUARIO" --env-var supervisorPassword="$PASS"

M0=$(masa_actual "$ORD")
echo; echo "## 2a) Telemetria --delay-request 500 (masa inicial=$M0) =="
postman collection run postman/regresion/iw3-demo-telemetria.postman_collection.json "${POSTMAN_ENV_FLAG[@]}" \
  --env-var baseUrl="$BASE_URL" --env-var orderNumber="$ORD" --env-var tokenSupervisor="$TOKEN" --env-var masaBase="$M0" \
  --iteration-count 5 --delay-request 500

M1=$(masa_actual "$ORD")
echo; echo "## 2b) Telemetria --delay-request 2000 (masa inicial=$M1) =="
postman collection run postman/regresion/iw3-demo-telemetria.postman_collection.json "${POSTMAN_ENV_FLAG[@]}" \
  --env-var baseUrl="$BASE_URL" --env-var orderNumber="$ORD" --env-var tokenSupervisor="$TOKEN" --env-var masaBase="$M1" \
  --iteration-count 4 --delay-request 2000

echo; echo "## 3) Escenarios (descartada + alarma) =="
postman collection run postman/regresion/iw3-demo-escenarios.postman_collection.json "${POSTMAN_ENV_FLAG[@]}" \
  --env-var baseUrl="$BASE_URL" --env-var orderNumber="$ORD" --env-var tokenSupervisor="$TOKEN"

echo; echo "## 4) Cierre + pesaje final + conciliacion =="
postman collection run postman/regresion/iw3-demo-cierre.postman_collection.json "${POSTMAN_ENV_FLAG[@]}" \
  --env-var baseUrl="$BASE_URL" --env-var orderNumber="$ORD" --env-var tokenSupervisor="$TOKEN"

echo
echo "== Listo. Orden de demo: $ORD (mirala en $FRONTEND_URL/ordenes/$ORD si el frontend esta arriba) =="
