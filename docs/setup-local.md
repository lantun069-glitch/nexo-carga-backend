# Puesta en marcha local — guía única

Esta es la guía de referencia para levantar el sistema completo (backend
+ frontend + base de datos + receptor de correo de prueba) en una
máquina nueva, sin depender de nada previamente configurado en esa
máquina. Reúne y actualiza lo que estaba repartido en
`docs/desarrollo-local.md` (F1) y `docs/f8-1-reproducibilidad-local.md`
(F8.1): esos dos documentos quedan como registro histórico de cómo se
llegó a esta configuración y de un ensayo puntual con el artefacto
empaquetado — para levantar el entorno **desde cero, seguí esta guía**,
no esos dos.

No se necesita ningún archivo ni ruta particular de ninguna máquina
específica: todo lo que hace falta está en los dos repositorios y en
los archivos `.example` que se copian más abajo.

## 0. Mapa de los dos repositorios

Este repositorio (`nexo-carga-backend`, Spring Boot + MySQL) y su
hermano `nexo-carga-frontend` (React) son independientes; se clonan
como carpetas **hermanas**, no uno dentro del otro:

```text
algun-directorio/
├── nexo-carga-backend/     (este repositorio)
└── nexo-carga-frontend/
```

El resto de esta guía asume esa ubicación relativa. Cuando se indique
"desde la raíz del backend" o "desde la raíz del frontend", es la raíz
de cada uno de esos dos clones — no una ruta absoluta de ninguna
computadora en particular.

## 1. Requisitos y versiones verificadas

| Herramienta | Versión verificada | Dónde se usa |
| --- | --- | --- |
| JDK | 21 | Backend (Maven Wrapper ya incluido en `iw3/`, no hace falta instalar Maven aparte) |
| Node.js | ≥20.19.0 (verificado puntualmente con 22.23.4 LTS) | Frontend (`engines` en `package.json`, `.nvmrc`) |
| Docker Engine + Compose | — (cualquier versión reciente) | Base de datos MySQL local |
| Postman CLI o Postman Desktop | — | Importar y correr las colecciones de `postman/` |
| `python3` | 3.x, solo biblioteca estándar | Lo usan `tools/demo-circuito.sh` y el receptor SMTP de prueba; no hace falta instalar ningún paquete adicional |

No se instala ningún servidor MySQL "a mano" en la máquina: se usa
siempre el contenedor Docker de `compose.local.yaml` (sección 4).

## 2. Obtener ambos repositorios

```bash
mkdir -p algun-directorio && cd algun-directorio
git clone https://github.com/lantun069-glitch/nexo-carga-backend.git
git clone https://github.com/lantun069-glitch/nexo-carga-frontend.git
```

## 3. Configuración mediante archivos de ejemplo, sin secretos

Cada variable "obligatoria" hace que el backend **no arranque** si
falta; no tienen valor por defecto en el código a propósito, para no
dejar una contraseña de ejemplo funcionando en un entorno real.

Desde la raíz del backend:

```bash
cp .env.example .env.local
```

Editar `.env.local` (ya excluido por `.gitignore`, igual que cualquier
`.env.*` salvo `.env.example`) y completar con valores propios, no los
de ejemplo:

| Variable (en `.env.local`) | Cómo obtener el valor |
| --- | --- |
| `DB_USERNAME`, `DB_PASSWORD` | Elegidos por quien levanta el entorno (cualquier usuario/contraseña nuevos); son los que usará la aplicación para conectarse a MySQL |
| `MYSQL_ROOT_PASSWORD` | También elegida por quien levanta el entorno; solo para administrar el contenedor, Spring no la usa |
| `JWT_SECRET` | Una cadena aleatoria propia, por ejemplo `openssl rand -base64 48` |
| `SMTP_HOST`/`SMTP_PORT` | `127.0.0.1`/`1025`, apuntando al receptor local de la sección 4, nunca a un proveedor real |
| `SMTP_USER`/`SMTP_PASS` | Cualquier valor no vacío — el receptor de prueba no valida credenciales (ver `tools/README.md` → `smtp_test_catcher.py`) |
| `SPRING_PROFILES_ACTIVE` | Fijo en `mysqldev`, selecciona el perfil de desarrollo con la base local |

Dar permisos restringidos al archivo con credenciales:

```bash
chmod 600 .env.local
```

Frontend — desde su propia raíz:

```bash
cd ../nexo-carga-frontend
cp .env.example .env.local
```

No hace falta editar `.env.local` para desarrollo local: por defecto
usa el proxy de Vite hacia `http://localhost:8080` (ver sección 8).

## 4. Iniciar MySQL y el receptor SMTP local

**MySQL (Docker), desde la raíz del backend:**

```bash
docker compose --env-file .env.local -f compose.local.yaml up -d mysql
docker compose --env-file .env.local -f compose.local.yaml logs --tail=40 mysql
```

Esperar el mensaje `ready for connections` antes de continuar. Los
datos quedan en el volumen Docker `iw3-local_mysql-data`: parar y
volver a levantar el contenedor (sección 12) **no borra nada**.

**Receptor SMTP de prueba (no es un servidor de correo real), desde la
raíz del backend, en otra terminal:**

```bash
python3 -I tools/smtp_test_catcher.py 1025 tools/smtp-received.log
```

Queda escuchando en `127.0.0.1:1025` y escribe cada correo recibido en
texto plano en `tools/smtp-received.log` (archivo ya excluido por
`.gitignore`). Mientras este proceso esté corriendo, ningún correo de
alarma sale a Internet — quedan todos en ese archivo. Detalle completo
y casos de prueba: `tools/README.md`.

## 5. Base, usuario de aplicación y esquema

**Quién crea la base y el usuario de MySQL:** el contenedor de
`compose.local.yaml` (sección 4) crea automáticamente, al arrancar por
primera vez con un volumen vacío, la base `iw3_2026` y el usuario de
aplicación con las credenciales de `.env.local` (variables
`MYSQL_DATABASE`/`MYSQL_USER`/`MYSQL_PASSWORD` del propio Compose). No
hace falta ningún script SQL manual para este paso.

**Quién crea las tablas (el esquema):** Hibernate, con
`spring.jpa.hibernate.ddl-auto=update`, al arrancar el backend por
primera vez contra esa base vacía (sección 6). No hay migraciones
versionadas (Flyway/Liquibase) en este proyecto — es una decisión de
simplicidad del equipo para el alcance de la materia, no una limitación
oculta. Esto significa que **el primer arranque del backend ya
inicializa el esquema**; no hay un paso separado de "correr el
`.sql`".

## 6. Instalar dependencias y arrancar el backend

Desde la raíz del backend:

```bash
cd iw3
export JAVA_HOME="<ruta a tu instalación de JDK 21>"
export PATH="$JAVA_HOME/bin:$PATH"

set -a
source ../.env.local
set +a

export SMTP_HOST=127.0.0.1
export SMTP_PORT=1025
export SMTP_USER=local-test@example.invalid
export SMTP_PASS=local-test-placeholder-not-real
export SMTP_AUTH=false
export SMTP_STARTTLS=false
export SPRING_PROFILES_ACTIVE=mysqldev
export EXPIRED_NOTIFICATION_ENABLED=false

./mvnw -Dbuild=war -Pmysqldev spring-boot:run
```

- `-Dbuild=war` y `-Pmysqldev` seleccionan el perfil de **Maven**
  (empaquetado y escaneo de paquetes); `SPRING_PROFILES_ACTIVE=mysqldev`
  selecciona el perfil de **Spring** (la URL de base de datos real).
  Hacen falta los tres — no alcanza con la variable de entorno sola ni
  con el perfil de Maven solo.
- El Maven Wrapper (`./mvnw`) descarga las dependencias la primera vez;
  no hace falta instalar Maven en la máquina.
- Confirmación de que arrancó bien: el log debe mostrar `Perfil activo
  mysqldev` y terminar sin excepciones, escuchando en el puerto 8080.

**Creación del usuario de aplicación con roles (supervisor y
operador):** la aplicación no tiene (todavía) un endpoint de alta de
usuarios — es una decisión de alcance del equipo, no un error. Con el
backend ya arriba (este paso necesita el esquema ya creado), desde
`iw3/`, en otra terminal:

```bash
export JAVA_HOME="<la misma ruta de JDK 21 de arriba>"
export PATH="$JAVA_HOME/bin:$PATH"

./mvnw -q -o dependency:build-classpath -Dmdep.outputFile=/tmp/iw3-cp.txt \
  -Dbuild=war -Pmysqldev

javac -cp "target/classes:$(cat /tmp/iw3-cp.txt)" -d target/test-classes \
  src/test/java/ar/edu/iua/iw3/tools/CrearUsuariosLocal.java

cat > /tmp/iw3-credenciales.txt <<'EOF'
operador:mi_operador:una-contraseña-propia
supervisor:mi_supervisor:otra-contraseña-propia
EOF
chmod 600 /tmp/iw3-credenciales.txt

export DB_USERNAME DB_PASSWORD   # ya exportadas por el `source` de más arriba
java -cp "target/classes:target/test-classes:$(cat /tmp/iw3-cp.txt)" \
  ar.edu.iua.iw3.tools.CrearUsuariosLocal /tmp/iw3-credenciales.txt

rm -f /tmp/iw3-credenciales.txt
```

Esta herramienta (`iw3/src/test/java/.../tools/CrearUsuariosLocal.java`,
documentada también en `tools/README.md`) crea los roles si no existen
todavía, inserta cada usuario con la contraseña hasheada igual que lo
haría la aplicación real (`BCryptPasswordEncoder`) y asocia el rol
correspondiente. No imprime ninguna contraseña ni hash. Si un usuario ya
existe, lo informa y no lo modifica — se puede volver a correr sin
riesgo de duplicar nada.

## 7. Configurar el umbral de alarmas (primera vez)

**Sin este paso, las alarmas de temperatura nunca se disparan — no hay
ningún error ni aviso, simplemente no pasa nada.** En una instalación
recién creada no existe ninguna fila de configuración de alarmas. Esto
no es un defecto: es una decisión del equipo documentada en el propio
código (`OrdenBusiness`, método de registro de lecturas) para no
inventar un umbral por defecto. Confirmarlo así:

```bash
export TOKEN_SUPERVISOR="<pegar aquí el JWT de un login de supervisor,
  por ejemplo el de la sección 6>"

curl -s http://localhost:8080/api/v1/alarmas/configuracion \
  -H "Authorization: Bearer $TOKEN_SUPERVISOR"
```

Una instalación nueva responde `404` con `"message": "No hay
configuracion de alarmas definida"`. Crearla (es un upsert: el mismo
comando sirve para crearla la primera vez o para cambiar el umbral
después):

```bash
curl -s -X PUT http://localhost:8080/api/v1/alarmas/configuracion \
  -H "Authorization: Bearer $TOKEN_SUPERVISOR" \
  -H "Content-Type: application/json" \
  -d '{"umbralTemperaturaC": 33.0, "destinatarios": "alertas@example.invalid"}'
```

El valor de `umbralTemperaturaC` y `destinatarios` son de ejemplo —
usar los que correspondan al entorno real; `destinatarios` acepta una
lista separada por comas. `tools/demo-circuito.sh` (sección 11) ya
hace este mismo chequeo automáticamente antes de generar su alarma de
ejemplo (crea el umbral solo si todavía no existe uno, sin pisar el de
una instalación que ya lo tenga configurado) — este paso manual es
para cualquier otro uso de las alarmas fuera de la demo.

## 8. Instalar dependencias y arrancar el frontend

Desde la raíz del frontend:

```bash
npm ci
npm run dev
```

El servidor de desarrollo de Vite expone un proxy en `/api` hacia
`http://localhost:8080` (configurable con `VITE_API_PROXY_TARGET` en
`.env.local`), así que no hace falta resolver CORS para desarrollo
local.

## 9. URLs una vez que todo está arriba

| Qué | URL |
| --- | --- |
| Portada pública (landing) | `http://localhost:5173/` |
| Login | `http://localhost:5173/login` |
| API del backend | `http://localhost:8080/api/v1/...` |
| Documentación OpenAPI (JSON) | `http://localhost:8080/v3/api-docs` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |

## 10. Importar el entorno y las colecciones Postman

**Para probar el sistema por primera vez** (circuito completo por
API, casos puntuales, o mediciones combinadas con la web), importar
solo los archivos en la raíz de `postman/` (las tres colecciones
`Nexo Carga - 01/02/03 ...json` y el entorno
`Nexo Carga - Local.postman_environment.example.json`) — ver
`postman/README.md` y `docs/guia-prueba-manual-postman.md`. Lo que
sigue en esta sección es para las colecciones **técnicas** de
`postman/regresion/` (una por unidad: F2...F7) y para
`postman/evidencia/` (tres colecciones ligadas a una orden real
específica, `261211001`, que no corresponde correr sobre datos
nuevos — ver `tools/README.md`).

Desde la raíz del backend:

```bash
cp postman/regresion/iw3-local.postman_environment.example.json \
   postman/regresion/iw3-local.postman_environment.json
```

Completar en ese archivo (ya excluido por `.gitignore`) `baseUrl`
(`http://localhost:8080` si no se cambió nada) y las credenciales de
los usuarios creados en la sección 6
(`supervisorUsername`/`supervisorPassword`,
`operadorUsername`/`operadorPassword`; `testUsername`/`testPassword`
si se van a correr las colecciones `iw3-f2`...`iw3-f5`, que necesitan
un usuario con `ROLE_SUPERVISOR`).

Importar en Postman (Desktop o CLI): el entorno
(`postman/regresion/iw3-local.postman_environment.json`) y las
colecciones que se quieran correr desde
`postman/regresion/*.postman_collection.json`.

Con Postman CLI, por ejemplo:

```bash
postman collection run postman/regresion/iw3-f6-roles-permisos.postman_collection.json \
  -e postman/regresion/iw3-local.postman_environment.json
```

## 11. Pruebas automatizadas y demo

**Pruebas del backend**, desde `iw3/` (mismas variables de entorno de
la sección 6; `SPRING_PROFILES_ACTIVE=mysqldev` es necesaria también
acá, no solo para `spring-boot:run`):

```bash
./mvnw -Dbuild=war -Pmysqldev test
```

**Demo guiada del circuito completo** (una orden nueva por corrida, no
toca datos existentes), desde la raíz del backend:

```bash
cp postman/regresion/iw3-local.postman_environment.example.json \
   postman/regresion/iw3-local.postman_environment.json   # si no se hizo en la sección 10
tools/demo-circuito.sh
```

Requiere el backend arriba y, en ese archivo de entorno,
`supervisorUsername`/`supervisorPassword` ya completados. La demo
configura el umbral de alarmas sola si todavía no existe uno (mismo
mecanismo de la sección 7, sin pisar un umbral ya definido) — no hace
falta hacer ese paso a mano solo para correr la demo. Detalle de lo
que hace cada fase, las frecuencias de telemetría y qué datos crea:
`tools/README.md`.

## 12. Detener y volver a iniciar, conservando los datos

Para una sesión normal de trabajo (nada destructivo: los datos quedan
intactos):

```bash
# Backend y frontend: Ctrl+C en cada terminal donde corren.

# MySQL, desde la raíz del backend:
docker compose --env-file .env.local -f compose.local.yaml stop mysql

# Para retomar despues:
docker compose --env-file .env.local -f compose.local.yaml up -d mysql
```

**Reinicio destructivo (borra todos los datos de la base) — usar solo
si realmente se quiere empezar de cero, no como parte del flujo
normal:**

```bash
docker compose --env-file .env.local -f compose.local.yaml down -v
```

El flag `-v` borra el volumen `iw3-local_mysql-data` junto con el
contenedor. La próxima vez que se levante, MySQL vuelve a crear la base
vacía (sección 5) y hay que repetir la creación de usuarios de
aplicación (sección 6) antes de poder loguearse.
