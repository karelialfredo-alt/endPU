
import { useState } from "react";
import { TEST_TYPES } from "../constants/testTypes";

const ICONOS = {
  OK: "✅ OK",
  FAILED: "❌ FALLÓ",
  ERROR: "⚠️ NO EJECUTADA",
};

function etiquetaDe(code) {
  return TEST_TYPES.find((tipo) => tipo.code === code)?.label || code;
}

export default function ReportPanel({
  informe,
  codigoPruebas = "",
}) {
  const [copiado, setCopiado] = useState(false);

  const copiarCodigo = async () => {
    if (!codigoPruebas) return;

    try {
      await navigator.clipboard.writeText(codigoPruebas);
      setCopiado(true);

      setTimeout(() => {
        setCopiado(false);
      }, 2000);
    } catch (error) {
      console.error("No se pudo copiar el código:", error);
      setCopiado(false);
    }
  };

  if (!informe || informe.length === 0) {
    return null;
  }

  return (
    <section className="report-panel" aria-label="Informe de resultados">
      <h2>Informe</h2>

      <table>
        <thead>
          <tr>
            <th>Tipo de prueba</th>
            <th>Resultado</th>
            <th>Detalle</th>
          </tr>
        </thead>

        <tbody>
          {informe.map((fila) => (
            <tr
              key={fila.type}
              className={`report-panel__row report-panel__row--${fila.status.toLowerCase()}`}
            >
              <td>{etiquetaDe(fila.type)}</td>
              <td>{ICONOS[fila.status] || fila.status}</td>
             <td>
  {fila.explanation || (fila.status === "OK" ? "Prueba ejecutada correctamente." : "")}
</td>

            </tr>
          ))}
        </tbody>
      </table>

      {codigoPruebas && (
        <section className="generated-tests">
          <div className="generated-tests__header">
            <h3>Código de pruebas generado</h3>

            <button
              type="button"
              onClick={copiarCodigo}
              disabled={!codigoPruebas}
              aria-label="Copiar código de pruebas"
            >
              {copiado ? "✓ Copiado" : "Copiar"}
            </button>
          </div>

          <pre>
            <code>{codigoPruebas}</code>
          </pre>
        </section>
      )}
    </section>
  );
}
