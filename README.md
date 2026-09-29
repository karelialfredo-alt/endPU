# Java Test Lab

Aplicación web para pegar un fragmento de código Java, elegir qué tipos de prueba unitaria
ejecutar sobre él, generarlas con **Gemini** (API de Google), **ejecutarlas de verdad** en
un contenedor Docker aislado y obtener un informe basado en el resultado real de la
ejecución (no en la opinión del modelo de lenguaje).

## Arquitectura (resumen)

```
Frontend (React + Vite)  →  POST /api/tests/run  →  Backend (Spring Boot 3 / Java 21)
                                                          │
                                    JavaCompilationService (javax.tools.JavaCompiler)
                                                          │
                                GeminiTestGeneratorClient (1 llamada, texto con delimitadores)
                                                          │
                              TestOrchestrationService → Strategy por tipo de prueba
                                                          │
                          MavenProjectScaffolder + DockerSandboxExecutor (--network none)
                                                          │
                        MavenOutputParser / JacocoReportParser / PitestReportParser
```

Cada tipo de prueba (Límite, Caja negra, Caja gris, Caja blanca, Falso positivo, Excepción,
Mutation test, Estado, Positiva) es una clase independiente que implementa `TestStrategy`
(patrón Strategy), registrada en `backend/src/main/java/.../strategy/`.

## Requisitos

- **JDK 21** (o superior; el proyecto compila con `--release 21`).
- **Maven 3.9+**.
- **Node.js 18+** y npm.
- **Docker Desktop**, con el daemon corriendo y accesible desde la línea de comandos
  (`docker run ...`). El backend NO corre dentro de Docker; solo usa el CLI de Docker para
  lanzar contenedores efímeros por cada ejecución de pruebas.
- Una **clave de la API de Gemini**, gratis en [Google AI Studio](https://aistudio.google.com/apikey)
  (independiente de cualquier cuenta de Google Workspace o Gemini para usuarios finales).

## Variables de entorno

Copia `backend/.env.example` a `backend/.env` (o expórtalas en tu shell) y
`frontend/.env.example` a `frontend/.env`. Las más importantes:

| Variable | Dónde | Descripción | Por defecto |
|---|---|---|---|
| `GEMINI_API_KEY` | backend | Clave de Gemini. **Nunca se escribe en el código.** | *(vacío, obligatorio)* |
| `GEMINI_MODEL` | backend | Modelo de Gemini usado para generar las pruebas. | `gemini-3.5-flash-lite` |
| `SANDBOX_DOCKER_IMAGE` | backend | Imagen usada para ejecutar el sandbox. | `java-test-lab-sandbox:latest` |
| `DEFAULT_TIMEOUT_SECONDS` | backend | Tiempo límite para la mayoría de los tipos de prueba. | `30` |
| `MUTATION_TIMEOUT_SECONDS` | backend | Tiempo límite específico para Mutation Test (PIT es más lento). | `180` |
| `BRANCH_COVERAGE_THRESHOLD` | backend | Umbral mínimo de cobertura de ramas (Caja blanca). | `80` |
| `MUTATION_SCORE_THRESHOLD` | backend | Umbral mínimo de mutation score (Mutation test). | `70` |
| `FRONTEND_ORIGIN` | backend | Origen permitido por CORS. | `http://localhost:5173` |
| `VITE_API_URL` | frontend | URL base del backend. | `http://localhost:8080` |

## Instalación y ejecución

### 1. Construir la imagen del sandbox (una sola vez, o cuando cambie la plantilla de pom)

```bash
# Desde la raíz del repositorio
docker build -f Dockerfile.sandbox-base -t java-test-lab-sandbox:latest .
```

Esto precarga JUnit 5, JaCoCo y PIT en el repositorio `.m2` de la imagen, para que cada
ejecución pueda correr con `mvn -o` (offline) y `--network none`.

### 2. Backend

```bash
cd backend
export GEMINI_API_KEY=...   # gratis en aistudio.google.com/apikey — o usa un .env
mvn spring-boot:run
```

El backend queda escuchando en `http://localhost:8080`.

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Abre `http://localhost:5173`.

## Ejecutar las pruebas del propio proyecto ("probar al probador")

```bash
# Backend: controlador, cada Strategy y el mutador de defectos conocidos.
cd backend
mvn test

# Frontend: componente principal (App) y componentes clave.
cd frontend
npm test
```

Ambas suites se ejecutaron y pasan en este repositorio (81 pruebas JUnit 5 / 13 pruebas
Vitest) antes de entregarlo. Además, el flujo completo de ejecución en Docker (compilar,
correr Surefire con fallas reales, generar el reporte de JaCoCo y correr PIT) se probó
end-to-end con Docker Desktop real, sin mocks, y el camino completo con Gemini (generar →
compilar → correr en Docker → "✅ OK") también — ver las últimas dos secciones.

## Ejemplo con error intencional

`ejemplos/CalculadoraConError.java` contiene una clase con dos defectos a propósito
(un divisor negativo que no se valida y una división entera donde debería ser de punto
flotante). Pégala en la aplicación, selecciona por ejemplo "Excepción", "Límite" y
"Positiva", y ejecuta: el informe debe mostrar filas "❌ FALLÓ" con el detalle del valor
esperado vs. obtenido, demostrando que el sistema detecta fallas reales y no solo pruebas
que siempre pasan.

## Decisiones y limitaciones conocidas (para que no haya sorpresas)

- **Sin "tool use"/function calling ni JSON**: el formato de "Schema" que acepta Gemini para
  forzar salida estructurada es un subconjunto restringido de OpenAPI 3.0 que no soporta
  bien un objeto con claves dinámicas como `"tests"` (una por tipo de prueba seleccionado).
  Pedirle JSON como texto libre tampoco resultó confiable: el modelo escribiendo JSON "a
  mano" con código Java real adentro (comillas, backslashes) producía JSON inválido con
  cierta frecuencia. Se usa en su lugar un formato de texto con delimitadores simples
  (`<<<TEST tipo="..." clase="...">>> ...código sin escapar... <<<FIN>>>`) donde el código
  fuente va tal cual, sin ningún escape que el modelo pueda hacer mal — ver
  `GeneratedTestSuiteParser` y la sección de abajo con el detalle de cómo se encontró.
- **Aislamiento**: cada ejecución corre en un contenedor Docker `--rm` con `--network none`
  y límite de memoria (`--memory`, 512m por defecto). El único acceso a disco es el
  directorio temporal de esa ejecución, montado como volumen y borrado al terminar.
- **Falso positivo**: el "defecto conocido" se introduce con un mutador determinista y
  simple a nivel de código fuente (invierte el primer operador de comparación, o si no hay
  ninguno, aplica un off-by-one al primer literal numérico). No es un motor de mutación
  completo (para eso está PIT, usado en "Mutation test").
- **Ejecución secuencial**: los tipos de prueba seleccionados se ejecutan uno tras otro, no
  en paralelo, para no saturar la máquina con varios contenedores Docker simultáneos. Es una
  oportunidad de mejora futura (ej. `CompletableFuture` con un límite de concurrencia).
- **Una clase pública por fragmento**: el código pegado debe declarar una única clase,
  interfaz, enum o record de nivel superior (top-level), que es lo que
  `SourceClassNameExtractor` detecta para nombrar el archivo `.java`.
- **Mockito/Byte Buddy**: `backend/pom.xml` fija versiones de Mockito y Byte Buddy más
  nuevas que las que trae `spring-boot-starter-parent 3.3.4`, para poder ejecutar las
  pruebas también en JDKs muy recientes (24/25) que las versiones más viejas de Byte Buddy
  aún no reconocían. No afecta el target de compilación, que sigue siendo Java 21.
- **Docker en Windows**: `DockerSandboxExecutor` monta el directorio temporal con la ruta
  de Windows tal cual (`C:\...`); Docker Desktop (backend WSL2) la traduce automáticamente.

## Verificado de verdad con una clave real de Gemini

Se probó directo contra la API (sin pasar por el backend, para aislar la causa de cada
error) antes de dar por buena la integración:

- **El formato de salida original (JSON) le fallaba al modelo con código real**: al pedirle
  a Gemini que devolviera el código fuente como valor de un campo JSON
  (`{"source": "...código..."}`), el propio modelo cometía errores de escape con el código
  Java real (comillas, backslashes de rutas tipo `C:\...`), produciendo JSON inválido
  (`Unexpected character ('\'...)`). La causa no era un bug de parseo del backend (Jackson
  funciona bien), sino que un LLM "escribiendo JSON a mano" con código fuente adentro es
  propenso a escapar mal. Se cambió el formato de salida a delimitadores simples
  (`<<<TEST tipo="..." clase="...">>> ...código sin escapar... <<<FIN>>>`), donde el código
  va tal cual — elimina esta clase de error de raíz en vez de intentar tolerar JSON mal
  escapado. Hay una prueba de regresión (`GeminiTestGeneratorClientTest`) que reproduce
  exactamente el código con comillas y backslashes que causaba el fallo.
- El modelo elegido originalmente (`gemini-2.5-flash`) ya **no está disponible para
  proyectos nuevos** — Google responde 404 pidiendo usar el sucesor de esa familia. El
  sucesor sugerido (`gemini-3.8-flash`) sí existe pero dio **503 "alta demanda"** de forma
  consistente en varios intentos.
- Probando el listado real de modelos disponibles para la clave (`GET /v1beta/models`), la
  mayoría de las variantes "grandes" (`gemini-3.5-flash`, `gemini-3.1-pro-preview`, etc.)
  dieron `403 PERMISSION_DENIED` o `SERVICE_DISABLED` — parecen requerir un nivel de acceso
  o facturación que esta clave/proyecto en particular no tiene habilitado.
- **`gemini-3.5-flash-lite`** sí respondió normalmente y es el que quedó como valor por
  defecto (`GEMINI_MODEL`). Si tu clave tiene acceso a algo mejor, cámbialo por variable de
  entorno; si te da 403/404 con el modelo por defecto, es casi seguro un tema de
  permisos/disponibilidad del lado de Google para tu clave, no un bug de esta app — revisa
  qué modelos te devuelve `GET https://generativelanguage.googleapis.com/v1beta/models` con
  tu clave antes de reportarlo como error.
- Si tu clave da `403 SERVICE_DISABLED`, habilita la Gemini API en el link que trae el
  propio mensaje de error (`console.developers.google.com/apis/api/generativelanguage...`)
  y espera 1-2 minutos.
- El flujo completo (generar con Gemini → compilar → correr en Docker → "✅ OK") se probó
  end-to-end con Playwright y funcionó, en ~15 segundos totales.

## Verificado con Docker real (no solo con mocks)

Se instaló Docker Desktop (vía `winget`, con WSL2 ya habilitado) y se construyó la imagen
del sandbox, y luego se corrió el pipeline completo (`mvn test`, `jacoco:report`,
`org.pitest:pitest-maven:mutationCoverage`) **dentro de un contenedor real**, con
`--network none`, contra la clase `ejemplos/CalculadoraConError.java`. Eso encontró y
corrigió tres problemas que los mocks no podían detectar:

1. **Proveedor de Surefire para JUnit 5 no cacheado**: `dependency:go-offline` +
   `dependency:resolve-plugins` no alcanzaban a precachear `surefire-junit-platform` ni sus
   propias dependencias transitivas, así que el build fallaba en modo offline dentro del
   contenedor. Se cambió el calentamiento de la imagen (`Dockerfile.sandbox-base`) para que
   corra un build **real** (`mvn test jacoco:report` + `mvn test-compile
   org.pitest:pitest-maven:mutationCoverage`, con red, en tiempo de construcción de la
   imagen) contra una clase trivial en `docker/sandbox-warmup/`, garantizando que el `.m2`
   cacheado contenga exactamente lo que esos mismos comandos necesitan después, offline.
2. **Encabezado real de fallas de Surefire**: Maven 3.9.9 / Surefire 3.3.1 imprimen el
   resumen de fallas bajo el encabezado `"Failures:"` (con el prefijo `[ERROR] ` de Maven),
   no `"Failed tests:"` como asumía la primera versión de `MavenOutputParser`. Se corrigió
   el parser (con una prueba de regresión que usa la salida real capturada,
   `MavenOutputParserTest`).
3. **`jacoco:report` nunca se ejecutaba si las pruebas fallaban**: en un proyecto de un solo
   módulo, si Surefire falla, Maven aborta el build ahí mismo y nunca llega al goal
   `jacoco:report`, aunque esté ligado a la fase `test` en la plantilla de pom. Se agregó
   `-Dmaven.test.failure.ignore=true` al goal de `CajaBlancaTestStrategy` para que el
   reporte de cobertura se genere sí o sí, sin perder el detalle de qué pruebas fallaron
   (que se sigue leyendo del texto, no del código de salida).

También se confirmó que **PIT exige que la prueba generada ya pase contra el código sin
mutar** ("mutation testing requires a green suite"); si no, se niega a correr y no genera
`mutations.xml`. `MutationTestStrategy` ya lo refleja en el mensaje de error.
