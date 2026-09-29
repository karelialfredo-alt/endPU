import { useEffect, useMemo, useState } from "react";
import CodeEditor from "./components/CodeEditor";
import ClipboardPasteButton from "./components/ClipboardPasteButton";
import TestTypeSelector from "./components/TestTypeSelector";
import RunTestsButton from "./components/RunTestsButton";
import ReportPanel from "./components/ReportPanel";
import ExportButtons from "./components/ExportButtons";
import { useTestRunner } from "./hooks/useTestRunner";
import "./App.css";

/**
 * Componente principal: conecta el editor de código, el selector de tipos de prueba, la
 * ejecución contra el backend y el panel de informe con exportación.
 */
export default function App() {
  const [code, setCode] = useState("");
  const [selectedTests, setSelectedTests] = useState([]);
  const { cargando, informe, errorGeneral, ejecutar } = useTestRunner();
  const [segundosTranscurridos, setSegundosTranscurridos] = useState(0);

  const puedeEjecutar = useMemo(
    () => code.trim().length > 0 && selectedTests.length > 0,
    [code, selectedTests]
  );

  // La generación con Gemini suele tardar segundos, pero cada tipo de prueba seleccionado
  // corre su propio contenedor Docker EN SECUENCIA (ver README), así que el total crece
  // con la cantidad de tipos marcados. Este contador evita que la espera se sienta "trabada".
  useEffect(() => {
    if (!cargando) {
      setSegundosTranscurridos(0);
      return;
    }
    const intervalo = setInterval(() => setSegundosTranscurridos((s) => s + 1), 1000);
    return () => clearInterval(intervalo);
  }, [cargando]);

  return (
    <main className="app">
      <header className="app__header">
        <h1>Java Test Lab</h1>
        <p>Pega un fragmento de código Java, elige qué pruebas ejecutar y obtén un informe real.</p>
      </header>

      <section className="app__editor-section">
        <ClipboardPasteButton onPaste={setCode} />
        <CodeEditor value={code} onChange={setCode} />
      </section>

      <TestTypeSelector selected={selectedTests} onChange={setSelectedTests} />

      <RunTestsButton
        disabled={!puedeEjecutar}
        loading={cargando}
        onClick={() => ejecutar(code, selectedTests)}
      />

      {cargando && (
        <p className="app__loading-note" role="status">
          {segundosTranscurridos < 15
            ? `Generando y ejecutando pruebas… (${segundosTranscurridos}s)`
            : `Sigue trabajando (${segundosTranscurridos}s). Cada tipo de prueba marcado se ` +
              "ejecuta en su propio contenedor Docker, uno tras otro: con varios tipos " +
              "seleccionados a la vez, la espera total crece."}
        </p>
      )}

      {errorGeneral && (
        <p className="app__error" role="alert">
          {errorGeneral}
        </p>
      )}

      <ReportPanel informe={informe} />
      <ExportButtons informe={informe} code={code} />
    </main>
  );
}
