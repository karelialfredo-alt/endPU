// Cliente HTTP del único endpoint del backend. La URL base se toma de la variable de
// entorno VITE_API_URL (ver .env.example) para no "quemar" localhost en el bundle.
const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";

/**
 * @param {string} code fragmento de código Java a probar.
 * @param {string[]} tests tipos de prueba seleccionados (códigos del enum, ej. "LIMITE").
 * @returns {Promise<Array<{type: string, status: string, explanation: string}>>}
 */
export async function runTests(code, tests) {
  const response = await fetch(`${API_URL}/api/tests/run`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ code, tests }),
  });

  if (!response.ok) {
    let mensaje = `Error HTTP ${response.status}`;
    try {
      const cuerpo = await response.json();
      mensaje = cuerpo.message || mensaje;
    } catch {
      // La respuesta de error no era JSON; se conserva el mensaje genérico.
    }
    throw new Error(mensaje);
  }

  return response.json();
}
