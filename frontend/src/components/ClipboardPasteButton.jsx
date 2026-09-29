import { useClipboard } from "../hooks/useClipboard";

/**
 * Botón "Pegar desde portapapeles". Si navigator.clipboard.readText() falla (permiso
 * denegado o API no soportada), muestra un aviso pidiendo pegar manualmente con Ctrl+V.
 */
export default function ClipboardPasteButton({ onPaste }) {
  const { pegar, error } = useClipboard();

  const manejarClick = async () => {
    const texto = await pegar();
    if (texto !== null) {
      onPaste(texto);
    }
  };

  return (
    <div className="clipboard-button">
      <button type="button" onClick={manejarClick}>
        📋 Pegar desde portapapeles
      </button>
      {error && <p className="clipboard-button__error" role="alert">{error}</p>}
    </div>
  );
}
