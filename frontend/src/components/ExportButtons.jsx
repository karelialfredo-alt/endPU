import { exportarMarkdown } from "../utils/exportMarkdown";
import { exportarPdf } from "../utils/exportPdf";

/** Botones para exportar el informe a PDF o Markdown (requisito 7). */
export default function ExportButtons({ informe, code }) {
  if (!informe || informe.length === 0) {
    return null;
  }

  return (
    <div className="export-buttons">
      <button type="button" onClick={() => exportarMarkdown(informe, code)}>
        ⬇ Exportar a Markdown
      </button>
      <button type="button" onClick={() => exportarPdf(informe, code)}>
        ⬇ Exportar a PDF
      </button>
    </div>
  );
}
