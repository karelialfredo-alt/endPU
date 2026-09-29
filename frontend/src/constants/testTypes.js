// Los tipos de prueba seleccionables, en el mismo orden y con el mismo "code" que el enum
// TestType del backend (mx.edu.itshuauchinango.javatestlab.web.dto.TestType). Mantenerlos
// sincronizados es importante: "code" es justo lo que viaja en el campo "tests" del POST.
export const TEST_TYPES = [
  // --- Los 9 originales ---
  { code: "LIMITE", label: "Límite", description: "Valores frontera: mínimo, máximo, mínimo-1, máximo+1, vacío, null, cero y negativos." },
  { code: "CAJA_NEGRA", label: "Caja negra", description: "Particiones de equivalencia basadas solo en entradas/salidas esperadas." },
  { code: "CAJA_GRIS", label: "Caja gris", description: "Conocimiento parcial de la estructura (firmas, tipos, dependencias) sin recorrer toda la lógica interna." },
  { code: "CAJA_BLANCA", label: "Caja blanca", description: "Cobertura de sentencias y ramas medida con JaCoCo; falla si la cobertura de ramas es menor al umbral." },
  { code: "FALSO_POSITIVO", label: "Falso positivo", description: "Se introduce un defecto conocido; la prueba debe detectarlo (si sigue pasando, falla)." },
  { code: "EXCEPCION", label: "Excepción", description: "Entradas inválidas deben lanzar la excepción esperada (assertThrows) y no otras inesperadas." },
  { code: "MUTATION", label: "Mutation test", description: "Ejecuta PIT; falla si el mutation score es menor al umbral, indicando mutantes sobrevivientes." },
  { code: "ESTADO", label: "Estado", description: "Transiciones de estado: inicial, tras cada operación y ante estados inválidos." },
  { code: "POSITIVA", label: "Positiva", description: "Entradas válidas deben producir exactamente los resultados correctos." },

  // --- 20 tipos adicionales ---
  { code: "NEGATIVA", label: "Negativa", description: "Entradas inválidas que no lanzan excepción: deben devolver un resultado de error controlado." },
  { code: "CONCURRENCIA", label: "Concurrencia", description: "Varios hilos usando el mismo objeto a la vez; valida que no haya condiciones de carrera." },
  { code: "RENDIMIENTO", label: "Rendimiento", description: "El método debe responder dentro de un tiempo razonable (assertTimeout)." },
  { code: "IDEMPOTENCIA", label: "Idempotencia", description: "Ejecutar la misma operación varias veces debe dar siempre el mismo resultado." },
  { code: "NULABILIDAD", label: "Nulabilidad", description: "Prueba sistemáticamente pasar null en cada parámetro de tipo referencia." },
  { code: "IGUALDAD", label: "Igualdad", description: "Valida el contrato de equals()/hashCode(): reflexividad, simetría, transitividad, consistencia." },
  { code: "INMUTABILIDAD", label: "Inmutabilidad", description: "Verifica que el objeto no pueda modificarse después de construido (si pretende ser inmutable)." },
  { code: "REGRESION", label: "Regresión", description: "Fija el comportamiento actual como línea base, para detectar cambios accidentales en refactors." },
  { code: "GENERICOS", label: "Genéricos", description: "Prueba el uso con distintos tipos concretos si la clase/método usa genéricos." },
  { code: "INTERNACIONALIZACION", label: "Internacionalización", description: "Prueba comportamiento sensible a locale (fechas, números, texto) con al menos dos regiones." },
  { code: "SEGURIDAD", label: "Seguridad básica", description: "Prueba con entradas típicas de inyección (comillas, '../', scripts) para validar que se tratan como datos." },
  { code: "CONTRATO_INTERFAZ", label: "Contrato de interfaz", description: "Si implementa una interfaz, valida que cumple su contrato (sustitución de Liskov)." },
  { code: "PROPIEDADES", label: "Basada en propiedades", description: "Genera varios valores de entrada variados y verifica que una propiedad/invariante se cumpla siempre." },
  { code: "PRECISION_NUMERICA", label: "Precisión numérica", description: "Compara resultados de punto flotante con tolerancia (delta), no con igualdad exacta." },
  { code: "COMPARABILIDAD", label: "Comparabilidad", description: "Si implementa Comparable, valida que compareTo sea consistente y el orden resultante sea el esperado." },
  { code: "GESTION_RECURSOS", label: "Gestión de recursos", description: "Si maneja recursos (AutoCloseable), valida que se liberen correctamente incluso si hay una excepción." },
  { code: "VALORES_DEFECTO", label: "Valores por defecto", description: "Valida los valores iniciales o por defecto cuando no se especifica algo explícitamente." },
  { code: "ENCADENAMIENTO", label: "Encadenamiento fluido", description: "Si usa un estilo fluido/builder, valida que encadenar varias llamadas dé el resultado correcto." },
  { code: "DOCUMENTACION", label: "Documentación vs. comportamiento", description: "Verifica que el código cumpla lo que su Javadoc (@param/@return/@throws) promete." },
  { code: "CASOS_COMBINADOS", label: "Casos combinados", description: "Varía dos o más parámetros a la vez (no uno por uno) para detectar errores de interacción entre ellos." },
];
