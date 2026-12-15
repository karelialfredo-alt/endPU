import { useEffect, useState } from "react";
import { createPortal } from "react-dom";

const estiloAzul = {
  padding: "8px 14px",
  border: "1px solid rgba(255, 255, 255, 0.1)",
  borderRadius: 8,
  background: "#3B82F6",
  color: "#FFFFFF",
  fontSize: 13,
  fontWeight: 500,
  lineHeight: 1.2,
  boxShadow: "0 2px 8px rgba(59, 130, 246, 0.30)",
  cursor: "pointer",
};

// Atajos que abren otra pestaña, ventana o aplicación:

const esAtajoBloqueado = (e) =>
  ((e.ctrlKey || e.metaKey) && (e.code === "KeyT" || e.code === "KeyN")) ||
  (e.altKey && e.code === "Tab");

export default function BloqueoPestana() {
  const [aviso, setAviso] = useState(false);
  const [manualUrl, setManualUrl] = useState(null);

  const detectar = (e) => {
    if (esAtajoBloqueado(e)) {
      e.preventDefault();
      setAviso(true);
    }
  };

  useEffect(() => {
    // En modo seguro, el manual se abre dentro de la app y no en otra pestaña
    const abrirManualAqui = (e) => {
      const enlace = e.target.closest?.('a[href*="manual.html"]');
      if (enlace && document.fullscreenElement) {
        e.preventDefault();
        setManualUrl(enlace.href);
      }
    };

    

    // Respaldo: si Alt+Tab se escapa y la ventana pierde el foco en
    // modo seguro, se muestra el aviso. Se ignora si el foco pasó al
    // iframe del manual, que es parte de la app.
    const alPerderFoco = () => {
      setTimeout(() => {
        if (
          document.fullscreenElement &&
          document.activeElement?.tagName !== "IFRAME"
        ) {
          setAviso(true);
        }
      }, 0);
    };

    window.addEventListener("keydown", detectar);
    window.addEventListener("blur", alPerderFoco);
    document.addEventListener("click", abrirManualAqui, true);
    return () => {
      window.removeEventListener("keydown", detectar);
      window.removeEventListener("blur", alPerderFoco);
      document.removeEventListener("click", abrirManualAqui, true);
    };
  }, []);

  // Eventos dentro del manual: atajos bloqueados y botón "Volver a TestTec"
  const prepararManual = (e) => {
    const doc = e.target.contentDocument;
    if (!doc) return;

    doc.addEventListener("keydown", detectar);
    doc.addEventListener(
      "click",
      (ev) => {
        const control = ev.target.closest("a, button");
        if (control?.textContent.includes("Volver a TestTec")) {
          ev.preventDefault();
          ev.stopImmediatePropagation();
          setManualUrl(null);
        }
      },
      true
    );
  };

  const activar = async () => {
    try {
      await document.documentElement.requestFullscreen();
      if (navigator.keyboard?.lock) {
        // Captura las teclas para que el navegador no ejecute el atajo
        await navigator.keyboard.lock(["KeyT", "KeyN", "Tab"]);
      } else {
        alert("Usa Chrome o Edge para activar esta función.");
      }
    } catch {
      alert("No se pudo activar el modo seguro.");
    }
  };

  return (
    <>
      <button
        type="button"
        onClick={activar}
        style={{ ...estiloAzul, position: "fixed", top: 16, right: 56, zIndex: 9997 }}
      >
        Modo seguro
      </button>

      {manualUrl &&
        createPortal(
          <iframe
            src={manualUrl}
            title="Manual de usuario"
            onLoad={prepararManual}
            style={{
              position: "fixed",
              inset: 0,
              width: "100%",
              height: "100%",
              border: 0,
              zIndex: 9998,
              background: "#0e1117",
            }}
          />,
          document.body
        )}

      {aviso &&
        createPortal(
          <div
            role="alertdialog"
            aria-label="Aviso de nueva pestaña"
            style={{
              position: "fixed",
              inset: 0,
              zIndex: 9999,
              background: "#000c",
              color: "#fff",
              display: "grid",
              placeContent: "center",
              justifyItems: "center",
              gap: "16px",
              textAlign: "center",
            }}
          >
            <h2>
              Modo seguro activado, no puedes abrir pestañas nuevas mientras
              este modo esté activo.
            </h2>
            <button type="button" onClick={() => setAviso(false)} style={estiloAzul}>
              Entendido
            </button>
          </div>,
          document.body
        )}
    </>
  );
}