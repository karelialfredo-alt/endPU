import { TEST_TYPES } from "../constants/testTypes";

const ICONOS = { OK: "✅ OK", FAILED: "❌ FALLÓ", ERROR: "⚠️ NO EJECUTADA" };

function etiquetaDe(code) {
  return TEST_TYPES.find((tipo) => tipo.code === code)?.label || code;
}

/**
 * Panel de informe: una fila por prueba seleccionada, con el ícono/estado que pide el
 * requisito y, cuando no es "OK", la explicación breve devuelta por el backend.
 */
export default function ReportPanel({ informe }) {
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
              <td>{fila.status === "OK" ? "" : fila.explanation}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
