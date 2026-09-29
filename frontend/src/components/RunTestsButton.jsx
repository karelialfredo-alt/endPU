/**
 * Botón "Ejecutar pruebas": deshabilitado si no hay código o no hay ningún tipo
 * seleccionado (controlado por el padre vía "disabled"); muestra un indicador de carga
 * mientras la petición está en curso.
 */
export default function RunTestsButton({ disabled, loading, onClick }) {
  return (
    <button
      className="run-tests-button"
      type="button"
      disabled={disabled || loading}
      onClick={onClick}
    >
      {loading ? "⏳ Ejecutando pruebas…" : "▶ Ejecutar pruebas"}
    </button>
  );
}
