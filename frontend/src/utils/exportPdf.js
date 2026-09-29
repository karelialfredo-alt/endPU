import { jsPDF } from "jspdf";
import { TEST_TYPES } from "../constants/testTypes";

const ETIQUETAS_ESTADO = { OK: "OK", FAILED: "FALLÓ", ERROR: "NO EJECUTADA" };
const MARGEN = 40;
const ANCHO_UTIL = 515;
const ALTO_PAGINA_UTIL = 780;

function etiquetaDe(code) {
  return TEST_TYPES.find((tipo) => tipo.code === code)?.label || code;
}

/** Exporta el informe a PDF: fecha/hora, tabla de resultados y el fragmento de código probado. */
export function exportarPdf(informe, code, fecha = new Date()) {
  const doc = new jsPDF({ unit: "pt" });
  let y = MARGEN;

  doc.setFontSize(16);
  doc.text("Informe de pruebas — Java Test Lab", MARGEN, y);
  y += 24;

  doc.setFontSize(10);
  doc.text(`Fecha: ${fecha.toLocaleDateString("es-MX")} ${fecha.toLocaleTimeString("es-MX")}`, MARGEN, y);
  y += 24;

  doc.setFontSize(12);
  doc.text("Resultados:", MARGEN, y);
  y += 16;
  doc.setFontSize(10);

  for (const fila of informe) {
    const encabezado = `${etiquetaDe(fila.type)}: ${ETIQUETAS_ESTADO[fila.status] || fila.status}`;
    y = escribirParrafo(doc, encabezado, MARGEN, y, ANCHO_UTIL, 14);

    if (fila.status !== "OK" && fila.explanation) {
      y = escribirParrafo(doc, fila.explanation, MARGEN + 15, y, ANCHO_UTIL - 15, 12);
    }
    y += 4;
  }

  y += 10;
  doc.setFontSize(12);
  y = escribirParrafo(doc, "Código analizado:", MARGEN, y, ANCHO_UTIL, 16);

  doc.setFontSize(9);
  doc.setFont("courier", "normal");
  const lineasCodigo = doc.splitTextToSize(code, ANCHO_UTIL);
  for (const linea of lineasCodigo) {
    if (y > ALTO_PAGINA_UTIL) {
      doc.addPage();
      y = MARGEN;
    }
    doc.text(linea, MARGEN, y);
    y += 11;
  }

  doc.save(`informe-java-test-lab-${Date.now()}.pdf`);
}

function escribirParrafo(doc, texto, x, y, anchoMax, alturaLinea) {
  const lineas = doc.splitTextToSize(texto, anchoMax);
  for (const linea of lineas) {
    if (y > ALTO_PAGINA_UTIL) {
      doc.addPage();
      y = MARGEN;
    }
    doc.text(linea, x, y);
    y += alturaLinea;
  }
  return y;
}
