# Java Test Lab — guía de instalación para Claude Code

Si te piden instalar, arrancar o probar este proyecto en una máquina nueva, sigue esta guía en
orden. Cada paso trae cómo verificar que funcionó; no pases al siguiente si la verificación falla.
El README es la versión para personas; esta es la versión operativa y ya se siguió completa
desde un clon limpio (Windows 11, Docker Desktop 29, JDK 25, Node 24, Maven 3.9).

## Qué es y cómo encaja

- `backend/`: Spring Boot 3.3 (Java 21). API única: `POST /api/tests/run`. Compila el código
  recibido, le pide a Gemini las pruebas JUnit y las ejecuta en un contenedor Docker.
- `frontend/`: React + Vite. Solo habla con el backend a través de `VITE_API_URL`.
- `Dockerfile.sandbox-base`: imagen `java-test-lab-sandbox:latest` donde corren las pruebas.
  El backend NO corre en Docker: invoca el CLI `docker run --rm --network none ...` por cada
  tipo de prueba, así que el daemon de Docker debe estar activo y `docker` en el PATH del
  proceso del backend.

## 0. Prerrequisitos (verifica cada uno)

| Herramienta | Verificar | Si falta (Windows: `winget`) |
|---|---|---|
| JDK 21 o superior | `java -version` | `winget install EclipseAdoptium.Temurin.21.JDK` |
| Maven 3.9+ | `mvn -v` | `winget install Apache.Maven`. NetBeans trae uno en `C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd` |
| Node 18+ y npm | `node -v`, `npm -v` | `winget install OpenJS.NodeJS.LTS` |
| Docker con daemon activo | `docker info` (debe mostrar `Server Version`) | `winget install Docker.DockerDesktop` (requiere WSL2 y reiniciar sesión) |
| Clave de Gemini | — | Pídesela al usuario. Se saca gratis en https://aistudio.google.com/apikey |

- Si `docker info` falla con `dockerDesktopLinuxEngine ... cannot find the file`, Docker Desktop
  está apagado: arráncalo (`"C:\Program Files\Docker\Docker\Docker Desktop.exe"`) y repite
  `docker info` cada pocos segundos; tarda entre 30 y 90 s.
- En Linux, el usuario debe poder usar `docker` sin `sudo` (grupo `docker`).
- Instalar software o Docker Desktop cambia la máquina del usuario: confirma con él antes.

## 1. Clonar

```bash
git clone https://github.com/dsaucedol14/pruebaunitarias.git
cd pruebaunitarias
```

El repositorio puede ser privado: si `git clone` pide credenciales o da 404, el usuario tiene que
iniciar sesión en GitHub en esa máquina (por ejemplo, con Git Credential Manager); no le pidas su token.

## 2. Imagen del sandbox (una sola vez por máquina)

```bash
docker build -f Dockerfile.sandbox-base -t java-test-lab-sandbox:latest .
```

- Se corre desde la raíz del repo (el contexto necesita `backend/` y `docker/`).
- Necesita internet; tarda unos 2 minutos y pesa unos 900 MB.
- Verifica: `docker images java-test-lab-sandbox` muestra la etiqueta `latest`.

## 3. Clave de Gemini

```bash
cp backend/.env.example backend/.env
```

Escribe la clave del usuario en `GEMINI_API_KEY=` dentro de `backend/.env`. Reglas:

- `backend/.env` está en `.gitignore`. Nunca lo agregues a un commit, nunca imprimas la clave en
  la salida y no la escribas en ningún otro archivo.
- Spring Boot no lee `.env`: hay que cargarlo como variables de entorno en el mismo shell que
  arranca el backend (paso 5).
- Sin clave el backend arranca igual, pero cada prueba devuelve `ERROR` con
  «No hay una clave de Gemini configurada».

## 4. Elegir puertos

Por omisión: backend `8080`, frontend `5173`. Comprueba antes que estén libres:

```bash
# Git Bash / Linux / macOS
(echo > /dev/tcp/127.0.0.1/8080) 2>/dev/null && echo ocupado || echo libre
```

```powershell
# PowerShell
Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
```

En Windows el 8080 suele estar ocupado por un servicio del sistema. Si un puerto está ocupado,
elige otro y mantén estas tres cosas iguales entre sí:

| Variable | Dónde | Debe valer |
|---|---|---|
| `SERVER_PORT` | entorno del backend | puerto del backend, ej. `8082` |
| `VITE_API_URL` | entorno o `frontend/.env` | `http://localhost:<puerto backend>` |
| `FRONTEND_ORIGIN` | entorno del backend | `http://localhost:<puerto frontend>`, exacto |

`FRONTEND_ORIGIN` se compara exacto: si el frontend corre en otro puerto, el navegador recibe
403 en el preflight de CORS y la app muestra un error de red. Por eso Vite se arranca con
`--strictPort`: así falla en lugar de cambiarse solo a otro puerto.

## 5. Backend

Desde `backend/`, en un proceso en segundo plano (se queda corriendo):

```bash
# Git Bash / Linux / macOS
cd backend
set -a; . ./.env; set +a
# export SERVER_PORT=8082 FRONTEND_ORIGIN=http://localhost:5173   # solo si cambiaste puertos
mvn -q spring-boot:run
```

```powershell
# PowerShell
cd backend
Get-Content .env | Where-Object { $_ -match '^\s*[A-Za-z_]\w*=' } | ForEach-Object {
  $n, $v = $_ -split '=', 2; Set-Item "env:$($n.Trim())" $v.Trim()
}
mvn -q spring-boot:run
```

Listo cuando el log diga `Started JavaTestLabApplication` (unos 5 s; la primera vez Maven
descarga dependencias y tarda más).

**Verificación rápida (sin Gemini ni Docker):** código que no compila debe devolver `ERROR` al instante.

```bash
curl -s -X POST http://localhost:8080/api/tests/run -H "Content-Type: application/json" \
  -d '{"code":"public class Roto { int x( }","tests":["POSITIVA"]}'
# → [{"type":"POSITIVA","status":"ERROR","explanation":"El código no compila:\n[ERROR] línea 1: illegal start of type"}]
```

**Verificación completa (Gemini + Docker):** manda `ejemplos/CalculadoraConError.java`, que tiene
dos errores a propósito. Arma el JSON con Node para no pelear con el escapado:

```bash
node -e 'const fs=require("fs");fs.writeFileSync("req.json",JSON.stringify({code:fs.readFileSync("ejemplos/CalculadoraConError.java","utf8"),tests:["EXCEPCION","LIMITE","POSITIVA"]}))'
curl -s -X POST http://localhost:8080/api/tests/run -H "Content-Type: application/json" --data-binary @req.json
rm req.json
```

Resultado esperado (30 a 60 s): `EXCEPCION` y `LIMITE` en `FAILED` (no lanza la excepción con
un divisor negativo; `expected: <1.5> but was: <1.0>`) y `POSITIVA` en `OK`. Un `FAILED` aquí
significa que funciona: la app encontró los errores del ejemplo. Lo que indica un problema es un `ERROR` (ver la tabla de problemas).

Los valores válidos de `tests` son los nombres del enum
`backend/src/main/java/mx/edu/itshuauchinango/javatestlab/web/dto/TestType.java`
(`LIMITE`, `CAJA_BLANCA`, `MUTATION`, ...). `status` es `OK`, `FAILED` o `ERROR`.

## 6. Frontend

En otro proceso en segundo plano:

```bash
cd frontend
npm ci
# Solo si el backend no está en 8080: export VITE_API_URL=http://localhost:8082
npm run dev -- --port 5173 --strictPort
```

Verifica: `http://localhost:5173` responde 200 y la página muestra el título «Java Test Lab»
y 29 tipos de prueba para seleccionar. Dale esa URL al usuario.

## 7. Pruebas del propio proyecto (opcional)

```bash
cd backend && mvn -q test     # termina sin "BUILD FAILURE"; los WARNING de Mockito/Unsafe son normales
cd frontend && npm test       # 4 archivos, 13 pruebas
```

Durante `mvn test` aparecen a propósito líneas como «No hay una clave de Gemini configurada»
y `[Fatal Error] jacoco.xml`: vienen de pruebas que comprueban esos casos de error y no
son fallas.

## Problemas conocidos

| Síntoma | Causa y solución |
|---|---|
| `ERROR` «No hay una clave de Gemini configurada» | El `.env` no se cargó en el shell del backend. Repite el paso 5 en el mismo proceso. |
| Gemini 403 `PERMISSION_DENIED` / `SERVICE_DISABLED` o 404 del modelo | Es un tema de permisos de la clave, no un bug. Habilita la API con el enlace del error o cambia `GEMINI_MODEL`. Lista los modelos disponibles con `GET https://generativelanguage.googleapis.com/v1beta/models` y la cabecera `x-goog-api-key`. Ver `docs/NOTAS-TECNICAS.md`. |
| Gemini 503 «alta demanda» | Saturación temporal de Google; reintenta o usa otro modelo. |
| `ERROR` que menciona `docker` o `Cannot connect` | Docker Desktop apagado, o `docker` no está en el PATH del backend. |
| `ERROR` con salida de Docker que dice que no encuentra la imagen | Falta el paso 2, o `SANDBOX_DOCKER_IMAGE` apunta a otra etiqueta (`docker images java-test-lab-sandbox`). |
| El build del sandbox falla en modo offline (`-o`) | La imagen se construyó con otra versión de `pom-template.xml`. Reconstruye la imagen (paso 2). |
| La app muestra error de red / 403 en el navegador | No coinciden `FRONTEND_ORIGIN`, `VITE_API_URL` o los puertos (paso 4). Si cambias `VITE_API_URL`, reinicia Vite. |
| `Port 8080 was already in use` | Usa otro `SERVER_PORT` (paso 4). |
| Mutation test da `ERROR` diciendo que la suite no está verde | PIT exige que las pruebas pasen contra el código original; es el comportamiento esperado. |

## Detener

Termina los dos procesos en segundo plano (backend y Vite). Los contenedores del sandbox usan
`--rm` y se borran solos; no hay base de datos ni otros servicios.
