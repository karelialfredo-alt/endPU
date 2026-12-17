import { obtenerClave } from "./keyStorage";

// Cliente HTTP del único endpoint del backend.
// La URL base se toma de VITE_API_URL para no "quemar" localhost en el bundle.
const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";

/**
 * @param {string} code fragmento de código Java a probar.
 * @param {string[]} tests tipos de prueba seleccionados.
 * @param {{ signal?: AbortSignal }} options opciones de la petición.
 * @returns {Promise<Array<{type: string, status: string, explanation: string}>>}
 */
export async function runTests(code, tests, options = {}) {
  const headers = { "Content-Type": "application/json" };

  // Si el usuario guardó su propia clave de Gemini, se manda en esta petición.
  const clave = obtenerClave();
  if (clave) {
    headers["X-Gemini-Key"] = clave;
  }

  const response = await fetch(`${API_URL}/api/tests/run`, {
    method: "POST",
    headers,
    body: JSON.stringify({ code, tests, previousCode: options.previousCode }),
    signal: options.signal,
  });

  if (!response.ok) {
    let mensaje = `Error HTTP ${response.status}`;

    try {
      const cuerpo = await response.json();
      mensaje = cuerpo.message || mensaje;
    } catch {
      // La respuesta de error no era JSON.
    }

    throw new Error(mensaje);
  }

  return response.json();
}