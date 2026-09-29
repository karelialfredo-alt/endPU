import { useCallback, useState } from "react";

/**
 * Encapsula la lectura del portapapeles con navigator.clipboard.readText(). Si el
 * navegador niega el permiso (o no soporta la API), expone un mensaje de error para que
 * la interfaz indique que se pegue manualmente con Ctrl+V, tal como pide el requisito.
 */
export function useClipboard() {
  const [error, setError] = useState("");

  const pegar = useCallback(async () => {
    setError("");
    try {
      if (!navigator.clipboard || !navigator.clipboard.readText) {
        throw new Error("no-soportado");
      }
      return await navigator.clipboard.readText();
    } catch {
      setError(
        "No se pudo leer el portapapeles automáticamente (el navegador negó el permiso o no lo soporta). " +
          "Pega el código manualmente con Ctrl+V en el área de texto."
      );
      return null;
    }
  }, []);

  return { pegar, error };
}
