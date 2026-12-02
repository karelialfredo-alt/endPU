import { useState } from "react";
import { obtenerClave, guardarClave, borrarClave } from "../services/keyStorage";

export default function ConfigPanel({ onClose }) {
  const [valor, setValor] = useState("");
  const [mostrar, setMostrar] = useState(false);
  const [guardada, setGuardada] = useState(obtenerClave());
  const [aviso, setAviso] = useState("");

  const handleGuardar = (e) => {
    e.preventDefault();
    const limpia = valor.trim();
    if (!limpia) {
      setAviso("Pega tu clave de Gemini antes de guardar.");
      return;
    }
    if (guardarClave(limpia)) {
      setGuardada(limpia);
      setValor("");
      setAviso("Clave guardada en este navegador.");
    } else {
      setAviso("No se pudo guardar. Revisa los permisos del navegador.");
    }
  };

  const handleBorrar = () => {
    borrarClave();
    setGuardada("");
    setValor("");
    setAviso("Clave borrada de este navegador.");
  };

  return (
    <>
      <style>{`
        .cfg-fondo {
          position: fixed; inset: 0; z-index: 40;
          background: rgba(1, 4, 9, 0.72);
          display: grid; place-items: center; padding: 16px;
        }
        .cfg-caja {
          width: min(480px, 100%);
          padding: 22px;
          background: var(--tt-surface);
          color: var(--tt-text);
          border: 1px solid var(--tt-border);
          border-radius: var(--tt-radius-lg);
          box-shadow: 0 16px 48px rgba(0, 0, 0, .5);
          display: flex; flex-direction: column; gap: 14px;
        }
        .cfg-caja h2 { margin: 0; font-size: 18px; }
        .cfg-caja p { margin: 0; color: var(--tt-text-secondary); line-height: 1.55; }
        .cfg-caja a { color: var(--tt-blue); }
        .cfg-fila { display: flex; gap: 8px; }
        .cfg-fila input {
          flex: 1; min-width: 0; padding: 10px 12px;
          color: var(--tt-text); background: var(--tt-bg);
          border: 1px solid var(--tt-border); border-radius: 8px;
          font-family: var(--tt-mono); font-size: 13px;
        }
        .cfg-fila input:focus { outline: none; border-color: var(--tt-blue); }
        .cfg-btn {
          padding: 9px 14px; border-radius: 8px; font-size: 13px; font-weight: 600;
          color: var(--tt-text); background: var(--tt-surface-2);
          border: 1px solid var(--tt-border);
        }
        .cfg-btn:hover { background: var(--tt-surface-hover); }
        .cfg-btn--azul { color: #fff; background: #3B82F6; border-color: transparent; }
        .cfg-btn--azul:hover { background: #4F8FF7; }
        .cfg-btn--rojo { color: var(--tt-red); }
        .cfg-estado { font-size: 13px; }
        .cfg-estado--ok { color: var(--tt-green-text); }
        .cfg-acciones { display: flex; gap: 8px; justify-content: flex-end; flex-wrap: wrap; }
      `}</style>

      <div className="cfg-fondo" onClick={onClose}>
        <div
          className="cfg-caja"
          role="dialog"
          aria-modal="true"
          aria-label="Configuración"
          onClick={(e) => e.stopPropagation()}
        >
          <h2>Configuración</h2>

          <p>
            TestTec usa Gemini para generar las pruebas. Pega aquí tu propia clave. Se guarda
            solo en este navegador y se envía al servidor únicamente al ejecutar pruebas.
            Puedes crear una gratis en{" "}
            <a href="https://aistudio.google.com/apikey" target="_blank" rel="noreferrer">
              aistudio.google.com/apikey
            </a>.
          </p>

          <p className={`cfg-estado ${guardada ? "cfg-estado--ok" : ""}`}>
            {guardada
              ? `Hay una clave guardada (termina en ${guardada.slice(-4)}).`
              : "No hay clave guardada en este navegador."}
          </p>

          <form onSubmit={handleGuardar} autoComplete="off">
            <div className="cfg-fila">
              <input
                type={mostrar ? "text" : "password"}
                value={valor}
                onChange={(e) => setValor(e.target.value)}
                placeholder="Pega tu clave de Gemini"
                aria-label="Clave de Gemini"
                autoComplete="off"
                spellCheck={false}
              />
              <button type="button" className="cfg-btn" onClick={() => setMostrar((m) => !m)}>
                {mostrar ? "Ocultar" : "Ver"}
              </button>
            </div>
          </form>

          {aviso && <p className="cfg-estado" role="status">{aviso}</p>}

          <div className="cfg-acciones">
            {guardada && (
              <button type="button" className="cfg-btn cfg-btn--rojo" onClick={handleBorrar}>
                Borrar clave
              </button>
            )}
            <button type="button" className="cfg-btn cfg-btn--azul" onClick={handleGuardar}>
              Guardar
            </button>
            <button type="button" className="cfg-btn" onClick={onClose}>
              Cerrar
            </button>
          </div>
        </div>
      </div>
    </>
  );
}