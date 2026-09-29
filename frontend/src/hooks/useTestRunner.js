import { useCallback, useState } from "react";
import { runTests } from "../services/testApi";

/**
 * Estado y disparo de la ejecución de pruebas: indicador de carga, informe resultante y
 * mensaje de error general (por ejemplo, si el backend no responde).
 */
export function useTestRunner() {
  const [cargando, setCargando] = useState(false);
  const [informe, setInforme] = useState(null);
  const [errorGeneral, setErrorGeneral] = useState("");

  const ejecutar = useCallback(async (code, tests) => {
    setCargando(true);
    setErrorGeneral("");
    setInforme(null);
    try {
      const resultado = await runTests(code, tests);
      setInforme(resultado);
    } catch (e) {
      setErrorGeneral(e.message || "Ocurrió un error al ejecutar las pruebas.");
    } finally {
      setCargando(false);
    }
  }, []);

  return { cargando, informe, errorGeneral, ejecutar };
}
