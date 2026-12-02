// La clave de Gemini del usuario vive solo en su navegador (localStorage).
const LLAVE = "testtec_gemini_key";

export function obtenerClave() {
  try {
    return localStorage.getItem(LLAVE) || "";
  } catch {
    return "";
  }
}

export function guardarClave(valor) {
  try {
    localStorage.setItem(LLAVE, String(valor).trim());
    return true;
  } catch {
    return false;
  }
}

export function borrarClave() {
  try {
    localStorage.removeItem(LLAVE);
  } catch {
    // Sin acceso al almacenamiento del navegador.
  }
}