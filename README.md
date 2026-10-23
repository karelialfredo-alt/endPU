# Java Test Lab

Aplicación web para **generar y ejecutar pruebas unitarias sobre código Java**. Pegas una
clase, eliges qué tipos de prueba quieres (límite, caja blanca, mutation test, etc.) y la
aplicación:

1. Compila tu código para asegurarse de que es válido.
2. Le pide a **Gemini** (IA de Google) que escriba las clases de prueba JUnit 5.
3. **Ejecuta esas pruebas de verdad** dentro de un contenedor Docker aislado.
4. Muestra un informe con el resultado real (✅ OK / ❌ FALLÓ), que puedes exportar a
   Markdown o PDF.

> La IA solo *escribe* las pruebas; el veredicto sale de ejecutarlas, no de la opinión del
> modelo. Si Gemini escribe una prueba incorrecta o tu código tiene un error, la ejecución
> real lo muestra.

## Cómo funciona

```
Frontend (React + Vite)  →  POST /api/tests/run  →  Backend (Spring Boot 3 / Java 21)
                                                          │
                                  1. Compila el código (javax.tools.JavaCompiler)
                                                          │
                                  2. Genera las pruebas con Gemini (una sola llamada)
                                                          │
                                  3. Una Strategy por tipo de prueba
                                                          │
                                  4. Ejecuta en Docker (--network none, memoria limitada)
                                                          │
                                  5. Lee resultados de Maven, JaCoCo y PIT
```

Cada tipo de prueba es una clase independiente que implementa `TestStrategy` (patrón
Strategy), en `backend/src/main/java/mx/edu/itshuauchinango/javatestlab/strategy/`.

## Tipos de prueba disponibles (29)

| Clásicos | Adicionales |
|---|---|
| Límite · Caja negra · Caja gris · Caja blanca (cobertura con JaCoCo) · Falso positivo · Excepción · Mutation test (PIT) · Estado · Positiva | Negativa · Concurrencia · Rendimiento · Idempotencia · Nulabilidad · Igualdad · Inmutabilidad · Regresión · Genéricos · Internacionalización · Seguridad básica · Contrato de interfaz · Basada en propiedades · Precisión numérica · Comparabilidad · Gestión de recursos · Valores por defecto · Encadenamiento fluido · Documentación vs. comportamiento · Casos combinados |

La descripción de cada uno aparece en la aplicación y en
[`frontend/src/constants/testTypes.js`](frontend/src/constants/testTypes.js).

## Requisitos

- **JDK 21** o superior
- **Maven 3.9+**
- **Node.js 18+** y npm
- **Docker Desktop** en ejecución (el backend usa el CLI de Docker para lanzar un
  contenedor por cada ejecución; el backend en sí no corre en Docker)
- Una **clave de la API de Gemini**, gratis en
  [Google AI Studio](https://aistudio.google.com/apikey)

## Instalación y ejecución

### 1. Clonar el repositorio

```bash
git clone https://github.com/dsaucedol14/pruebaunitarias.git
cd pruebaunitarias
```

### 2. Construir la imagen del sandbox (una sola vez)

```bash
docker build -f Dockerfile.sandbox-base -t java-test-lab-sandbox:latest .
```

Precarga JUnit 5, JaCoCo y PIT dentro de la imagen para que las pruebas corran sin acceso a
internet.

### 3. Configurar la clave de Gemini

Copia `backend/.env.example` a `backend/.env` y escribe tu clave en `GEMINI_API_KEY`.
El archivo `.env` está en `.gitignore`: **nunca subas tu clave al repositorio**.

> El backend **no lee `.env` automáticamente**; toma los valores de las variables de
> entorno. Cárgalas en la terminal antes de arrancarlo (ver el paso 4).

### 4. Arrancar el backend

**Linux / macOS / Git Bash:**

```bash
cd backend
set -a; source .env; set +a
mvn spring-boot:run
```

**Windows (PowerShell):**

```powershell
cd backend
Get-Content .env | Where-Object { $_ -match '^\s*[A-Za-z_]\w*=' } | ForEach-Object {
  $n, $v = $_ -split '=', 2; Set-Item "env:$($n.Trim())" $v.Trim()
}
mvn spring-boot:run
```

Queda escuchando en `http://localhost:8080`.

### 5. Arrancar el frontend

```bash
cd frontend
npm install
npm run dev
```

Abre **http://localhost:5173**.

### ¿El puerto 8080 está ocupado?

En algunos equipos Windows el puerto 8080 lo usa un servicio del sistema. Puedes usar otro
puerto:

1. Arranca el backend con la variable `SERVER_PORT=8081`.
2. Crea `frontend/.env` con `VITE_API_URL=http://localhost:8081` y reinicia `npm run dev`.

## Variables de entorno

| Variable | Dónde | Descripción | Por defecto |
|---|---|---|---|
| `GEMINI_API_KEY` | backend | Clave de Gemini (obligatoria). | *(vacío)* |
| `GEMINI_MODEL` | backend | Modelo de Gemini. | `gemini-3.5-flash-lite` |
| `SERVER_PORT` | backend | Puerto del backend. | `8080` |
| `FRONTEND_ORIGIN` | backend | Origen permitido por CORS. | `http://localhost:5173` |
| `SANDBOX_DOCKER_IMAGE` | backend | Imagen del sandbox. | `java-test-lab-sandbox:latest` |
| `SANDBOX_MEMORY_LIMIT` | backend | Memoria máxima por contenedor. | `512m` |
| `DEFAULT_TIMEOUT_SECONDS` | backend | Tiempo límite por tipo de prueba. | `30` |
| `MUTATION_TIMEOUT_SECONDS` | backend | Tiempo límite de Mutation test. | `180` |
| `BRANCH_COVERAGE_THRESHOLD` | backend | Cobertura de ramas mínima (Caja blanca), en %. | `80` |
| `MUTATION_SCORE_THRESHOLD` | backend | Mutation score mínimo, en %. | `70` |
| `VITE_API_URL` | frontend | URL del backend. | `http://localhost:8080` |

## Pruébalo con un error intencional

[`ejemplos/CalculadoraConError.java`](ejemplos/CalculadoraConError.java) tiene dos defectos
a propósito: no valida un divisor negativo y hace división entera donde debería ser de punto
flotante. Pégala en la aplicación, selecciona **Excepción**, **Límite** y **Positiva** y
ejecuta: el informe debe mostrar filas **❌ FALLÓ** con el valor esperado vs. el obtenido.

## Pruebas del propio proyecto

```bash
cd backend && mvn test      # JUnit 5: controlador, strategies, parsers, mutador
cd frontend && npm test     # Vitest: App y componentes principales
```

## Seguridad y aislamiento

- Cada ejecución corre en un contenedor Docker temporal (`--rm`) **sin red**
  (`--network none`) y con memoria limitada.
- El único directorio montado es el temporal de esa ejecución, que se borra al terminar.
- La clave de Gemini se envía solo en la cabecera `x-goog-api-key` desde el backend; nunca
  llega al navegador.
- En el plan gratuito de Gemini, Google puede usar el contenido enviado para mejorar sus
  servicios: no pegues código confidencial ni datos personales.

## Limitaciones

- El código pegado debe tener **una sola clase** (o interfaz, enum o record) de nivel
  superior.
- Los tipos de prueba se ejecutan **uno tras otro**, no en paralelo.
- Si Gemini responde 403/404 con el modelo por defecto, normalmente es un tema de permisos
  de tu clave; revisa qué modelos tienes disponibles o cambia `GEMINI_MODEL`.

Más detalle sobre decisiones de diseño y cómo se verificó con Gemini y Docker reales en
[docs/NOTAS-TECNICAS.md](docs/NOTAS-TECNICAS.md).

Para instalarlo con Claude Code en otra máquina, clona el repositorio, abre Claude Code en la
carpeta y pídele «instala y corre el proyecto»: lee [CLAUDE.md](CLAUDE.md), que trae los pasos
con su verificación y los problemas conocidos.

## Estructura

```
backend/     API Spring Boot: compilación, generación con Gemini, estrategias y sandbox
frontend/    Interfaz React + Vite
docker/      Clases usadas para precalentar la imagen del sandbox
ejemplos/    Código de ejemplo con errores intencionales
docs/        Notas técnicas
```
