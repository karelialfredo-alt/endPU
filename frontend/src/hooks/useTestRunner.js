
import { useCallback, useRef, useState } from "react";
import { runTests } from "../services/testApi";

export function useTestRunner() {
  const [cargando, setCargando] = useState(false);
  const [informe, setInforme] = useState(null);
  const [errorGeneral, setErrorGeneral] = useState("");

  const controllerRef = useRef(null);

  const ejecutar = useCallback(async (code, tests, previousCode) => {
    if (controllerRef.current) return null;

    const controller = new AbortController();
    controllerRef.current = controller;

    setCargando(true);
    setErrorGeneral("");
    setInforme(null);

    try {
      const resultado = await runTests(code, tests, {
        signal: controller.signal,
        previousCode,
      });

      if (controller.signal.aborted) return null;

      setInforme(resultado);
      return resultado;
    } catch (err) {
      const cancelado =
        controller.signal.aborted ||
        err?.name === "AbortError" ||
        err?.name === "CanceledError";

      if (!cancelado) {
        setErrorGeneral(
          err instanceof Error
            ? err.message
            : "No se pudo completar la ejecución en el backend."
        );
      }

      return null;
    } finally {
      if (controllerRef.current === controller) {
        controllerRef.current = null;
        setCargando(false);
      }
    }
  }, []);

  const detener = useCallback(() => {
    controllerRef.current?.abort();
  }, []);

  const limpiarEstado = useCallback(() => {
    setInforme(null);
    setErrorGeneral("");
  }, []);

  return {
    cargando,
    informe,
    errorGeneral,
    ejecutar,
    detener,
    limpiarEstado,
  };
}
