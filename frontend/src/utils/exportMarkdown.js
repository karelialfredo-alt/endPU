import { TEST_TYPES } from "../constants/testTypes";

const ICONOS = { OK: "✅ OK", FAILED: "❌ FALLÓ", ERROR: "⚠️ NO EJECUTADA" };

function etiquetaDe(code) {
  return TEST_TYPES.find((tipo) => tipo.code === code)?.label || code;
}

function escaparCeldaMarkdown(texto) {
  return (texto || "").replace(/\|/g, "\\|").replace(/\r?\n/g, " ");
}

/** Construye el contenido Markdown; separado de exportarMarkdown() para poder probarlo
 *  sin depender del DOM (Blob/URL.createObjectURL) en las pruebas del frontend. */
export function construirMarkdown(informe, code, fecha = new Date()) {
  const lineas = [
    "# Informe de pruebas — Java Test Lab",
    "",
    `Fecha: ${fecha.toLocaleDateString("es-MX")} ${fecha.toLocaleTimeString("es-MX")}`,
    "",
    "## Código analizado",
    "",
    "```java",
    code,
    "```",
    "",
    "## Resultados",
    "",
    "| Tipo de prueba | Resultado | Detalle |",
    "|---|---|---|",
    ...informe.map((fila) =>
      `| ${etiquetaDe(fila.type)} | ${ICONOS[fila.status] || fila.status} | ${
        fila.status === "OK" ? "" : escaparCeldaMarkdown(fila.explanation)
      } |`
    ),
  ];
  return lineas.join("\n");
}

export function exportarMarkdown(informe, code) {
  const contenido = construirMarkdown(informe, code);
  const blob = new Blob([contenido], { type: "text/markdown;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const enlace = document.createElement("a");
  enlace.href = url;
  enlace.download = `informe-java-test-lab-${Date.now()}.md`;
  document.body.appendChild(enlace);
  enlace.click();
  document.body.removeChild(enlace);
  URL.revokeObjectURL(url);
}
