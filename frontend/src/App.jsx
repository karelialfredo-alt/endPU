import { useEffect, useRef, useState } from "react";
import { useTestRunner } from "./hooks/useTestRunner";
import ReportPanel from "./components/ReportPanel";
import ExportButtons from "./components/ExportButtons";
import ConfigPanel from "./components/ConfigPanel";
import "./App.css";
import BloqueoPestana from './components/BloqueoPestana';


const ALL_TEST_TYPES = [
  { code: "POSITIVA", label: "Positiva" },
  { code: "NEGATIVA", label: "Negativa" },
  { code: "LIMITE", label: "Límite" },
  { code: "EXCEPCION", label: "Excepción" },
  { code: "NULABILIDAD", label: "Nulabilidad" },
  { code: "ESTADO", label: "Estado" },
  { code: "CONCURRENCIA", label: "Concurrencia" },
  { code: "REGRESION", label: "Regresión" },
];

const WELCOME_MESSAGE = {
  id: "welcome",
  role: "assistant",
  text: "Hola, comencemos. ¿Qué clase vamos a probar hoy?",
};

const SAMPLE_PROJECTS = [
  {
    name: "ContadorVisitas.java",
    code: `public class ContadorVisitas {
    private int visitas;
    private final int maximo;

    public ContadorVisitas(int maximo) {
        if (maximo <= 0) {
            throw new IllegalArgumentException("El máximo debe ser mayor a cero");
        }
        this.maximo = maximo;
        this.visitas = 0;
    }

    public boolean registrarVisita() {
        if (this.visitas >= this.maximo) {
            return false;
        }
        this.visitas++;
        return true;
    }
}`,
  },
  {
    name: "BufferSeguro.java",
    code: `import java.util.ArrayList;
import java.util.List;

public class BufferSeguro {
    private final List<String> elementos = new ArrayList<>();
    private final int capacidad;

    public BufferSeguro(int capacidad) {
        this.capacidad = capacidad;
    }

    public synchronized boolean agregar(String item) {
        if (item == null || elementos.size() >= capacidad) {
            return false;
        }
        elementos.add(item);
        return true;
    }
}`,
  },
];

// TEMAS DE LA SECCIÓN DE AYUDA (los id coinciden con las secciones de /manual.html)
const HELP_TOPICS = [
  { id: "inicio",   title: "Primeros pasos",        description: "Qué es TestTec y cómo empezar." },
  { id: "funcion",  title: "Compartir una función", description: "Cómo pegar tu código Java para analizarlo." },
  { id: "pruebas",  title: "Tipos de prueba",       description: "Positiva, negativa, límite, excepción y más." },
  { id: "informe",  title: "Leer el informe",       description: "Qué significan OK y FALLÓ y el detalle." },
  { id: "exportar", title: "Exportar resultados",   description: "Descarga el informe en Markdown o PDF." },
  { id: "chats",    title: "Chats y proyectos",     description: "Historial, búsqueda y acciones sobre mensajes." },
  { id: "faq",      title: "Preguntas frecuentes",  description: "Dudas comunes y soluciones." },
];

function sugerirPruebas(codigo) {
  const sugeridas = new Set(["POSITIVA", "NEGATIVA"]);

  if (/if\s*\(|<|>|<=|>=|\.length\(|\.size\(/.test(codigo))
    sugeridas.add("LIMITE");

  if (/throw\s+new\s+/.test(codigo))
    sugeridas.add("EXCEPCION");

  if (/null|Optional|Objects\.requireNonNull/.test(codigo))
    sugeridas.add("NULABILIDAD");

  if (/synchronized|Atomic|ReentrantLock|volatile/.test(codigo))
    sugeridas.add("CONCURRENCIA");

  if (/this\.[a-zA-Z0-9_]+\s*=/.test(codigo))
    sugeridas.add("ESTADO");

  return Array.from(sugeridas);
}

function pareceCodigoJava(texto) {
  const limpio = texto.trim();
  if (limpio.length < 8) return false;

  const senalesCodigo = [
    /\b(public|private|protected|class|interface|record|enum|static|void|return|new|import|package)\b/,
    /\b(int|double|float|long|boolean|String|char|byte|short|var|List|Map|Set|Optional)\b/,
    /\b(if|else|for|while|switch|try|catch|throw)\s*\(/,
    /[{};]/,
    /=\s*[^=]+;/,
    /\([^{};]+\)\s*\{/,
  ];

  const coincidencias = senalesCodigo.filter((regex) => regex.test(limpio)).length;
  return coincidencias >= 2;
}

// AGRUPAR CHATS POR FECHA (Hoy, Ayer, 21 nov...)
function etiquetaFecha(ts) {
  const hoy = new Date();
  hoy.setHours(0, 0, 0, 0);
  const d = new Date(ts);
  d.setHours(0, 0, 0, 0);

  const dias = Math.round((hoy - d) / 86400000);
  if (dias === 0) return "Hoy";
  if (dias === 1) return "Ayer";
  return d.toLocaleDateString("es-MX", { day: "numeric", month: "short" });
}

function agruparChats(chats) {
  const ordenados = [...chats].sort((a, b) => b.createdAt - a.createdAt);
  const grupos = [];

  ordenados.forEach((chat) => {
    const etiqueta = etiquetaFecha(chat.createdAt);
    const grupo = grupos.find((g) => g.etiqueta === etiqueta);
    if (grupo) grupo.chats.push(chat);
    else grupos.push({ etiqueta, chats: [chat] });
  });

  return grupos;
}

// SVG: ICONO DEL MENÚ
function MenuIcon({ open }) {
  return open ? (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="m6 6 12 12M18 6 6 18" />
    </svg>
  ) : (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 6h16M4 12h16M4 18h16" />
    </svg>
  );
}

// SVG: ICONO DE ENVÍO
function SendIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="m22 2-11 11" />
      <path d="m22 2-7 20-4-9-9-4z" />
    </svg>
  );
}

// SVG: ICONO DE EJECUCIÓN
function PlayIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="m8 5 12 7-12 7z" fill="currentColor" stroke="none" />
    </svg>
  );
}

// SVG: ICONOS DEL MENÚ LATERAL
function SidebarIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3" y="4" width="18" height="16" rx="3" />
      <path d="M9 4v16" />
    </svg>
  );
}

function NewChatIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 5v14M5 12h14" />
    </svg>
  );
}

function SearchIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="11" cy="11" r="7" />
      <path d="m20 20-3.5-3.5" />
    </svg>
  );
}

function FolderIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />
    </svg>
  );
}

function ChatIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z" />
    </svg>
  );
}

// SVG: ICONO DE AYUDA
function HelpIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="10" />
      <path d="M9.1 9a3 3 0 0 1 5.8 1c0 2-3 3-3 3" />
      <path d="M12 17h.01" />
    </svg>
  );
}

// SVG: AVATAR DEL ASISTENTE (BOT / CHIP)
function BotAvatarIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <rect x="4" y="6" width="16" height="12" rx="3" />
      <path d="M12 2v4" />
      <circle cx="9" cy="12" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="15" cy="12" r="1.2" fill="currentColor" stroke="none" />
      <path d="M9 15.5h6" />
    </svg>
  );
}

// SVG: AVATAR DEL USUARIO (DESARROLLADOR)
function UserAvatarIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="8" r="4" />
      <path d="M4 20c0-3.3 3.6-6 8-6s8 2.7 8 6" />
    </svg>
  );
}

export default function App() {
  const [menuOpen, setMenuOpen] = useState(false);
  const [drawerSection, setDrawerSection] = useState("chats");
  const [searchQuery, setSearchQuery] = useState("");
  const [inputText, setInputText] = useState("");
  const [configOpen, setConfigOpen] = useState(false);

  // CUADRO PROPIO PARA RENOMBRAR CONVERSACIONES
  const [renameTarget, setRenameTarget] = useState(null);
  const [renameValue, setRenameValue] = useState("");

  // ERROR AL COPIAR (el error de ejecución viene de useTestRunner)
  const [errorCopia, setErrorCopia] = useState("");

  const [chats, setChats] = useState(() => {
    try {
      const guardados = JSON.parse(localStorage.getItem("testtec-chats") || "null");
      if (Array.isArray(guardados) && guardados.length > 0) return guardados;
    } catch {
      // Si el almacenamiento está dañado, se inicia una conversación nueva.
    }

    return [{
      id: "chat-inicial",
      title: "Sesión actual",
      messages: [WELCOME_MESSAGE],
      lastCode: "",
      createdAt: Date.now(),
    }];
  });

  const [activeChatId, setActiveChatId] = useState(() => {
    try {
      const guardados = JSON.parse(localStorage.getItem("testtec-chats") || "null");
      const idGuardado = localStorage.getItem("testtec-active-chat");
      if (Array.isArray(guardados) && guardados.some((chat) => chat.id === idGuardado)) {
        return idGuardado;
      }
    } catch {
      // Se usa la conversación inicial.
    }
    return "chat-inicial";
  });

  const chatInicial = chats.find((chat) => chat.id === activeChatId) || chats[0];
  const [messages, setMessages] = useState(chatInicial?.messages || [WELCOME_MESSAGE]);

  const [pendingCode, setPendingCode] = useState("");
  const [lastCode, setLastCode] = useState("");
  const [suggestedTests, setSuggestedTests] = useState([]);
  const [activeSuggestionId, setActiveSuggestionId] = useState(null);

  const textareaRef = useRef(null);
  const chatEndRef = useRef(null);

  const {
  cargando,
  informe,
  errorGeneral,
  ejecutar,
  detener,
} = useTestRunner();

  const [segundos, setSegundos] = useState(0);
  const [copiedMessageId, setCopiedMessageId] = useState(null);
  
  // ADVERTENCIA AL CERRAR O RECARGAR MIENTRAS HAY TRABAJO EN CURSO
const trabajoEnCurso = cargando || Boolean(pendingCode);

useEffect(() => {
  if (!trabajoEnCurso) return;

  const avisarAntesDeSalir = (e) => {
    e.preventDefault();
    e.returnValue = ""; // necesario para que Chrome/Edge muestren el aviso
  };

  window.addEventListener("beforeunload", avisarAntesDeSalir);
  return () => window.removeEventListener("beforeunload", avisarAntesDeSalir);
}, [trabajoEnCurso]);

useEffect(() => {
  window.testtecDesktop?.avisarTrabajoEnCurso(trabajoEnCurso);
}, [trabajoEnCurso]);

  // Guardar conversaciones y selección activa en el navegador.
  useEffect(() => {
    try {
      localStorage.setItem("testtec-chats", JSON.stringify(chats));
      localStorage.setItem("testtec-active-chat", activeChatId);
    } catch {
      // La aplicación sigue funcionando aunque el navegador no permita guardar.
    }
  }, [chats, activeChatId]);

  // CONTADOR DE EJECUCIÓN
  useEffect(() => {
    if (!cargando) {
      setSegundos(0);
      return;
    }

    const timer = setInterval(() => {
      setSegundos((s) => s + 1);
    }, 1000);

    return () => clearInterval(timer);
  }, [cargando]);

  // RECEPCIÓN DEL INFORME
  useEffect(() => {
    if (!informe) return;

    setMessages((prev) => [
      ...prev,
      {
        id: crypto.randomUUID(),
        role: "assistant",
        text: "Aquí tienes el informe de ejecución de pruebas:",
        informe,
        code: lastCode,
      },
    ]);
  }, [informe]);

  // DESPLAZAMIENTO AUTOMÁTICO AL ÚLTIMO CONTENIDO
  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, cargando, errorGeneral, errorCopia]);

  // OCULTAR EL ERROR DE COPIA TRAS UNOS SEGUNDOS
  useEffect(() => {
    if (!errorCopia) return;
    const t = window.setTimeout(() => setErrorCopia(""), 4000);
    return () => window.clearTimeout(t);
  }, [errorCopia]);

  // SINCRONIZAR CHAT ACTIVO CON SUS MENSAJES Y ÚLTIMO CÓDIGO
  // Si el usuario renombró el chat (renamed), se respeta su nombre.
  useEffect(() => {
    const classNameMatch = lastCode.match(
      /(?:class|interface|record|enum)\s+([A-Za-z0-9_]+)/
    );

    setChats((prev) =>
      prev.map((c) =>
        c.id === activeChatId
          ? {
              ...c,
              title: c.renamed
                ? c.title
                : classNameMatch
                ? classNameMatch[1]
                : c.title,
              messages,
              lastCode,
            }
          : c
      )
    );
  }, [messages, lastCode, activeChatId]);

  const closeDrawer = () => {
    setMenuOpen(false);
    setDrawerSection("chats");
    setSearchQuery("");
  };

  const handleCopyMessage = async (msg) => {
    const texto = msg.text || "";
    try {
      await navigator.clipboard.writeText(texto);
      setCopiedMessageId(msg.id);
      window.setTimeout(() => {
        setCopiedMessageId((actual) => actual === msg.id ? null : actual);
      }, 1600);
    } catch {
      setErrorCopia("No se pudo copiar. Verifica los permisos del navegador.");
    }
  };

  // Editar: devuelve el mensaje al cuadro de entrada y elimina las respuestas posteriores.
  const handleEditMessage = (msg) => {
    const index = messages.findIndex((item) => item.id === msg.id);
    if (index < 0) return;
    setMessages((prev) => prev.slice(0, index));
    setInputText(msg.text || "");
    requestAnimationFrame(() => textareaRef.current?.focus());
  };

  // Reintentar vuelve a procesar el mensaje desde el historial.
  const handleRetryMessage = (msg) => {
    const texto = (msg.text || "").trim();
    if (!texto || cargando) return;

    const index = messages.findIndex((item) => item.id === msg.id);
    if (index < 0) return;

    const userMessage = { id: crypto.randomUUID(), role: "user", text: texto };

    if (!pareceCodigoJava(texto)) {
      setMessages((prev) => [
        ...prev.slice(0, index),
        userMessage,
        {
          id: crypto.randomUUID(),
          role: "assistant",
          text: "No detecté una clase o método. Comparte tu código para analizarlo y sugerir tipos de prueba.",
        },
      ]);
      return;
    }

    const recomendadas = sugerirPruebas(texto);
    const suggestionId = crypto.randomUUID();
    setMessages((prev) => [
      ...prev.slice(0, index),
      userMessage,
      {
        id: suggestionId,
        role: "assistant",
        text: `Analicé tu código. Te sugiero ejecutar: ${recomendadas.join(", ")}. Puedes ajustarlas y confirmar:`,
        isSuggestion: true,
      },
    ]);
    setPendingCode(texto);
    setSuggestedTests(recomendadas);
    setActiveSuggestionId(suggestionId);
    setLastCode("");
  };

  // RENOMBRAR: abre el cuadro propio de TestTec
  const handleRenameChat = (chat) => {
    setRenameTarget(chat);
    setRenameValue(chat.title);
  };

  const closeRename = () => {
    setRenameTarget(null);
    setRenameValue("");
  };

  const handleConfirmRename = (e) => {
    e.preventDefault();
    const nombre = renameValue.trim();
    if (!nombre || !renameTarget) return;

    setChats((prev) =>
      prev.map((item) =>
        item.id === renameTarget.id
          ? { ...item, title: nombre, renamed: true }
          : item
      )
    );
    closeRename();
  };

  // ELIMINAR: borra directamente, sin ventana de confirmación del navegador
  const handleDeleteChat = (chat) => {
    const restantes = chats.filter((item) => item.id !== chat.id);
    if (restantes.length === 0) {
      const nueva = {
        id: crypto.randomUUID(),
        title: "Nueva conversación",
        messages: [WELCOME_MESSAGE],
        lastCode: "",
        createdAt: Date.now(),
      };
      setChats([nueva]);
      setActiveChatId(nueva.id);
      setMessages([WELCOME_MESSAGE]);
      setLastCode("");
      setPendingCode("");
      setSuggestedTests([]);
      setActiveSuggestionId(null);
      return;
    }

    setChats(restantes);
    if (chat.id === activeChatId) {
      const siguiente = restantes[0];
      setActiveChatId(siguiente.id);
      setMessages(siguiente.messages || [WELCOME_MESSAGE]);
      setLastCode(siguiente.lastCode || "");
      setPendingCode("");
      setSuggestedTests([]);
      setActiveSuggestionId(null);
    }
  };

  // REINICIAR / CREAR NUEVA CONVERSACIÓN DESDE EL MENÚ
  const handleNewConversation = () => {
    if (cargando) return;

    const newId = crypto.randomUUID();
    const newChat = {
      id: newId,
      title: `Chat #${chats.length + 1}`,
      messages: [WELCOME_MESSAGE],
      lastCode: "",
      createdAt: Date.now(),
    };

    setChats((prev) => [newChat, ...prev]);
    setActiveChatId(newId);
    setMessages([WELCOME_MESSAGE]);
    setPendingCode("");
    setLastCode("");
    setSuggestedTests([]);
    setActiveSuggestionId(null);
    setInputText("");
    closeDrawer();

    if (textareaRef.current) {
      textareaRef.current.style.height = "auto";
    }
  };

  const handleSelectChat = (chat) => {
    if (cargando) return;

    setActiveChatId(chat.id);
    setMessages(chat.messages || [WELCOME_MESSAGE]);
    setLastCode(chat.lastCode || "");
    setPendingCode("");
    setActiveSuggestionId(null);
    closeDrawer();
  };

  const handleLoadProject = (code) => {
    if (cargando) return;

    setInputText(code);
    closeDrawer();

    if (textareaRef.current) {
      textareaRef.current.style.height = "auto";
      textareaRef.current.style.height = `${Math.min(
        textareaRef.current.scrollHeight,
        200
      )}px`;
      textareaRef.current.focus();
    }
  };

  // ENVÍO DEL MENSAJE
  const handleSend = (e) => {
    if (e) e.preventDefault();

    const trimmed = inputText.trim();

    if (!trimmed || cargando) return;

    const userMessage = {
      id: crypto.randomUUID(),
      role: "user",
      text: trimmed,
    };

    if (!pareceCodigoJava(trimmed)) {
      setMessages((prev) => [
        ...prev,
        userMessage,
        {
          id: crypto.randomUUID(),
          role: "assistant",
          text: "No detecté una clase o método. Comparte tu código.",
        },
      ]);

      setInputText("");

      if (textareaRef.current) {
        textareaRef.current.style.height = "auto";
      }

      return;
    }

    const recomendadas = sugerirPruebas(trimmed);
    const suggestionId = crypto.randomUUID();

    setMessages((prev) => [
      ...prev,
      userMessage,
      {
        id: suggestionId,
        role: "assistant",
        text: `Analicé tu código. Te sugiero ejecutar: ${recomendadas.join(
          ", "
        )}. Puedes ajustarlas y confirmar:`,
        isSuggestion: true,
      },
    ]);

    setInputText("");

    if (textareaRef.current) {
      textareaRef.current.style.height = "auto";
    }

    setPendingCode(trimmed);
    setSuggestedTests(recomendadas);
    setActiveSuggestionId(suggestionId);
  };

  // AUTOAJUSTE DEL TEXTAREA
  const handleInputChange = (e) => {
    setInputText(e.target.value);

    const textarea = e.target;

    textarea.style.height = "auto";
    textarea.style.height = `${Math.min(
      textarea.scrollHeight,
      200
    )}px`;
  };

  // ENTER ENVÍA / SHIFT + ENTER NUEVA LÍNEA
  const handleKeyDown = (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      handleSend(e);
    }
  };

  // SELECCIÓN DE TIPOS DE PRUEBA
  const toggleTest = (code) => {
    setSuggestedTests((prev) =>
      prev.includes(code)
        ? prev.filter((item) => item !== code)
        : [...prev, code]
    );
  };

  // EJECUTAR PRUEBAS
  const handleConfirmRun = async () => {
    if (
      !pendingCode ||
      suggestedTests.length === 0 ||
      cargando
    ) {
      return;
    }

    const codeToRun = pendingCode;
    const testsToRun = [...suggestedTests];

    setLastCode(codeToRun);
    setPendingCode("");
    setActiveSuggestionId(null);

    // lastCode es la versión anterior: la prueba de Regresión las compara.
    await ejecutar(codeToRun, testsToRun, lastCode);
  };

  // BÚSQUEDA EN TODOS LOS CHATS
  const trimmedSearch = searchQuery.trim().toLowerCase();

  const searchResults = trimmedSearch
    ? chats.flatMap((chat) =>
        chat.messages
          .filter((m) => m.text?.toLowerCase().includes(trimmedSearch))
          .map((m) => ({ chat, message: m }))
      )
    : [];

  // HISTORIAL AGRUPADO POR FECHA
  const chatGroups = agruparChats(chats);

  return (
    <div className="testtec-shell">
       <BloqueoPestana />
      {configOpen && <ConfigPanel onClose={() => setConfigOpen(false)} />}

      {/* CUADRO PARA RENOMBRAR CONVERSACIÓN */}
      {renameTarget && (
        <div className="tt-modal-backdrop" onClick={closeRename}>
          <form
            className="tt-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="rename-title"
            onClick={(e) => e.stopPropagation()}
            onSubmit={handleConfirmRename}
            onKeyDown={(e) => {
              if (e.key === "Escape") closeRename();
            }}
          >
            <h2 id="rename-title" className="tt-modal__title">TestTec</h2>

            <label className="tt-modal__label" htmlFor="rename-input">
              Nuevo nombre de la conversación:
            </label>
            <input
              id="rename-input"
              className="tt-modal__input"
              type="text"
              value={renameValue}
              onChange={(e) => setRenameValue(e.target.value)}
              onFocus={(e) => e.target.select()}
              maxLength={60}
              autoFocus
            />

            <div className="tt-modal__actions">
              <button type="button" className="tt-modal__btn" onClick={closeRename}>
                Cancelar
              </button>
              <button
                type="submit"
                className="tt-modal__btn tt-modal__btn--primary"
                disabled={!renameValue.trim()}
              >
                Aceptar
              </button>
            </div>
          </form>
        </div>
      )}

      <style>{`
        .drawer-chat-row {
          display: flex;
          align-items: center;
          gap: 4px;
          width: 100%;
        }
        .drawer-chat-row > .drawer-chat-btn {
          flex: 1;
          min-width: 0;
        }
        .chat-options {
          position: relative;
          flex: 0 0 auto;
        }
        .chat-options > summary {
          list-style: none;
          cursor: pointer;
          display: grid;
          place-items: center;
          width: 30px;
          height: 30px;
          border-radius: 8px;
          color: var(--tt-text-secondary, #a1a1aa);
          font-size: 22px;
          line-height: 1;
        }
        .chat-options > summary::-webkit-details-marker { display: none; }
        .chat-options > summary:hover { background: rgba(255,255,255,.08); }
        .chat-options__menu {
          position: absolute;
          z-index: 20;
          right: 0;
          top: calc(100% + 4px);
          min-width: 140px;
          padding: 5px;
          border: 1px solid rgba(255,255,255,.12);
          border-radius: 10px;
          background: #20232b;
          box-shadow: 0 8px 24px rgba(0,0,0,.28);
        }
        .chat-options__menu button,
        .message-actions button {
          border: 0;
          background: transparent;
          color: inherit;
          cursor: pointer;
          font: inherit;
        }
        .chat-options__menu button {
          display: block;
          width: 100%;
          padding: 8px 10px;
          border-radius: 6px;
          text-align: left;
        }
        .chat-options__menu button:hover { background: rgba(255,255,255,.09); }
        .chat-options__menu .chat-options__delete { color: #f87171; }
        .message-actions {
          display: flex;
          flex-wrap: wrap;
          gap: 6px;
          margin-top: 10px;
        }
        .message-actions button {
          display: grid;
          place-items: center;
          width: 30px;
          height: 30px;
          padding: 6px;
          border: 1px solid rgba(255,255,255,.14);
          border-radius: 8px;
          color: var(--tt-text-secondary, #a1a1aa);
        }
        .message-actions button svg {
          width: 16px;
          height: 16px;
          fill: none;
          stroke: currentColor;
          stroke-width: 1.8;
          stroke-linecap: round;
          stroke-linejoin: round;
        }
        .message-actions button:hover,
        .message-actions button:focus,
        .message-actions button:focus-visible,
        .message-actions button:active {
          background: transparent !important;
          color: var(--tt-text-secondary, #a1a1aa) !important;
          border-color: rgba(255,255,255,.14) !important;
          box-shadow: none !important;
          transform: none !important;
          outline: none;
        }
        .message-actions button:disabled { opacity: .45; cursor: not-allowed; }
      `}</style>

      {/* HEADER */}
      <header className="testtec-header">

        <button
          type="button"
          onClick={() => setMenuOpen((o) => !o)}
          aria-label={menuOpen ? "Cerrar menú" : "Abrir menú"}
          aria-expanded={menuOpen}
          disabled={cargando}
        >
          <MenuIcon open={menuOpen} />
        </button>

        <div className="testtec-brand">
          TestTec
        </div>

      

      </header>

      {/* MENÚ LATERAL */}
      {menuOpen && (
        <>
          <div
            className="testtec-backdrop"
            onClick={closeDrawer}
            aria-hidden="true"
          />

          <aside className="testtec-drawer" aria-label="Menú de TestTec">
            <div className="drawer-header">
              <span className="drawer-brand">TestTec</span>
              <button
                type="button"
                className="drawer-close"
                onClick={closeDrawer}
                aria-label="Cerrar menú"
              >
                <SidebarIcon />
              </button>
            </div>

            <nav className="drawer-nav" aria-label="Opciones del menú">
              <button
                type="button"
                className="drawer-item drawer-item--primary"
                onClick={handleNewConversation}
                disabled={cargando}
              >
                <NewChatIcon />
                <span>Nueva conversación</span>
              </button>

              <button
                type="button"
                className={`drawer-item ${
                  drawerSection === "search" ? "drawer-item--active" : ""
                }`}
                onClick={() => setDrawerSection("search")}
              >
                <SearchIcon />
                <span>Buscar</span>
              </button>

              <button
                type="button"
                className={`drawer-item ${
                  drawerSection === "projects" ? "drawer-item--active" : ""
                }`}
                onClick={() => setDrawerSection("projects")}
              >
                <FolderIcon />
                <span>Proyectos</span>
              </button>

              <button
                type="button"
                className={`drawer-item ${
                  drawerSection === "chats" ? "drawer-item--active" : ""
                }`}
                onClick={() => setDrawerSection("chats")}
              >
                <ChatIcon />
                <span>Chats</span>
              </button>

              <button
                type="button"
                className="drawer-item"
                onClick={() => {
                  closeDrawer();
                  setConfigOpen(true);
                }}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <circle cx="12" cy="12" r="3" />
                  <path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z" />
                </svg>
                <span>Configuración</span>
              </button>

              <button
                type="button"
                className={`drawer-item ${
                  drawerSection === "help" ? "drawer-item--active" : ""
                }`}
                onClick={() => setDrawerSection("help")}
              >
                <HelpIcon />
                <span>Ayuda</span>
              </button>
            </nav>

            <div className="drawer-content">
              {/* AYUDA */}
              {drawerSection === "help" && (
                <>
                  <p className="drawer-group-label">Manual de usuario</p>

                  {HELP_TOPICS.map((topic) => (
                    <a
                      key={topic.id}
                      className="drawer-result drawer-result--link"
                      href={`./manual.html#${topic.id}`}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <span className="drawer-result-title">{topic.title}</span>
                      <span className="drawer-result-snippet">
                        {topic.description}
                      </span>
                    </a>
                  ))}

                  <a
                    className="drawer-help-link"
                    href="./manual.html"
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    Abrir manual completo
                  </a>
                </>
              )}

              {/* BUSCAR */}
              {drawerSection === "search" && (
                <>
                  <input
                    type="text"
                    className="drawer-search-input"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Buscar en tus chats..."
                    aria-label="Buscar en tus chats"
                    autoFocus
                  />
                  {trimmedSearch &&
                    searchResults.map(({ chat, message }) => (
                      <button
                        key={`${chat.id}-${message.id}`}
                        type="button"
                        className="drawer-result"
                        onClick={() => handleSelectChat(chat)}
                      >
                        <span className="drawer-result-title">{chat.title}</span>
                        <span className="drawer-result-snippet">
                          {message.text}
                        </span>
                      </button>
                    ))}
                  {trimmedSearch && searchResults.length === 0 && (
                    <p className="drawer-meta">Sin coincidencias.</p>
                  )}
                </>
              )}

              {/* PROYECTOS */}
              {drawerSection === "projects" && (
                <>
                  <p className="drawer-group-label">Cargar clase de prueba</p>
                  {SAMPLE_PROJECTS.map((proj) => (
                    <button
                      key={proj.name}
                      type="button"
                      className="drawer-chat-btn"
                      onClick={() => handleLoadProject(proj.code)}
                      disabled={cargando}
                    >
                      <span className="drawer-chat-dot" />
                      <span className="drawer-chat-title">{proj.name}</span>
                    </button>
                  ))}
                </>
              )}

              {/* CHATS: HISTORIAL AGRUPADO POR FECHA */}
              {drawerSection === "chats" &&
                chatGroups.map((grupo) => (
                  <div key={grupo.etiqueta} className="drawer-group">
                    <p className="drawer-group-label">{grupo.etiqueta}</p>
                    {grupo.chats.map((chat) => (
                      <div className="drawer-chat-row" key={chat.id}>
                        <button
                          type="button"
                          className={`drawer-chat-btn ${
                            chat.id === activeChatId
                              ? "drawer-chat-btn--active"
                              : ""
                          }`}
                          onClick={() => handleSelectChat(chat)}
                        >
                          <span className="drawer-chat-dot" />
                          <span className="drawer-chat-title">{chat.title}</span>
                        </button>

                        <details className="chat-options">
                          <summary aria-label={`Opciones de ${chat.title}`} title="Opciones">
                            ⋯
                          </summary>
                          <div className="chat-options__menu">
                            <button
                              type="button"
                              onClick={(e) => {
                                e.currentTarget
                                  .closest("details")
                                  ?.removeAttribute("open");
                                handleRenameChat(chat);
                              }}
                            >
                              Renombrar
                            </button>
                            <button
                              type="button"
                              className="chat-options__delete"
                              onClick={() => handleDeleteChat(chat)}
                            >
                              Eliminar
                            </button>
                          </div>
                        </details>
                      </div>
                    ))}
                  </div>
                ))}
            </div>
          </aside>
        </>
      )}

      {/* CHAT */}
      <main
        className="testtec-chat"
        aria-label="Conversación con TestTec"
        aria-live="polite"
      >

        {messages.map((msg) => (

          <div
            key={msg.id}
            className={`msg msg--${msg.role}`}
          >

            {/* AVATAR DEL BOT */}
            {msg.role === "assistant" && (
              <div
                className="msg__avatar msg__avatar--bot"
                aria-hidden="true"
              >
                <BotAvatarIcon />
              </div>
            )}

            {/* CONTENIDO DEL MENSAJE */}
            <div className="msg__bubble">

              <p>{msg.text}</p>

              {/* CONFIGURACIÓN DE PRUEBAS */}
              {msg.isSuggestion &&
                msg.id === activeSuggestionId &&
                pendingCode && (

                <div className="suggestion-box">

                  <div className="suggestion-chips">

                    {ALL_TEST_TYPES.map((t) => {
                      const active = suggestedTests.includes(t.code);

                      return (
                        <button
                          key={t.code}
                          type="button"
                          onClick={() => toggleTest(t.code)}
                          className={
                            active
                              ? "chip chip--active"
                              : "chip"
                          }
                          aria-pressed={active}
                        >
                          {active ? "✓" : "+"}
                          {" "}
                          {t.label}
                        </button>
                      );
                    })}

                  </div>

                  {/* BOTÓN EJECUTAR */}
                  <button
                    type="button"
                    className="btn-primary"
                    disabled={
                      suggestedTests.length === 0 || cargando
                    }
                    onClick={handleConfirmRun}
                  >

                    <PlayIcon />

                    Ejecutar pruebas

                    <span>
                      ({suggestedTests.length})
                    </span>

                  </button>

                </div>
              )}

              {/* INFORME DE RESULTADOS */}
              {msg.informe && (
                <>
                  <ReportPanel informe={msg.informe} />
                  <ExportButtons
                    informe={msg.informe}
                    code={msg.code || lastCode}
                  />
                </>
              )}

              {(msg.role === "user" || msg.role === "assistant") && (
                <div className="message-actions" aria-label="Acciones del mensaje">
                  <button
                    type="button"
                    onClick={() => handleCopyMessage(msg)}
                    title={copiedMessageId === msg.id ? "Copiado" : "Copiar mensaje"}
                    aria-label={copiedMessageId === msg.id ? "Mensaje copiado" : "Copiar mensaje"}
                  >
                    {copiedMessageId === msg.id ? (
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="m5 12 4 4L19 6" />
                      </svg>
                    ) : (
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <rect x="8" y="8" width="12" height="12" rx="2" />
                        <path d="M16 8V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h3" />
                      </svg>
                    )}
                  </button>

                  {msg.role === "user" && (
                    <>
                      <button
                        type="button"
                        onClick={() => handleEditMessage(msg)}
                        disabled={cargando}
                        title="Editar mensaje"
                        aria-label="Editar mensaje"
                      >
                        <svg viewBox="0 0 24 24" aria-hidden="true">
                          <path d="M12 20h9" />
                          <path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L8 18l-4 1 1-4Z" />
                        </svg>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRetryMessage(msg)}
                        disabled={cargando}
                        title="Reintentar mensaje"
                        aria-label="Reintentar mensaje"
                      >
                        <svg viewBox="0 0 24 24" aria-hidden="true">
                          <path d="M20 7v5h-5" />
                          <path d="M4 17a8 8 0 0 0 13.7 2.3L20 17M4 7l2.3-2.3A8 8 0 0 1 20 7" />
                        </svg>
                      </button>
                    </>
                  )}
                </div>
              )}

            </div>

            {/* AVATAR DEL USUARIO */}
            {msg.role === "user" && (
              <div
                className="msg__avatar msg__avatar--user"
                aria-label="Usuario"
              >
                <UserAvatarIcon />
              </div>
            )}

          </div>

        ))}

        {/* ESTADO DE CARGA */}
        {cargando && (
          <div className="msg msg--assistant">

            <div className="msg__avatar msg__avatar--bot" aria-hidden="true">
              <BotAvatarIcon/>
            </div>

            <div className="msg__bubble">
              <p>
                Generando y ejecutando pruebas…
              </p>

              <p
                style={{
                  color: "var(--tt-text-secondary)",
                  fontFamily: "var(--tt-mono)",
                  fontSize: "12px",
                  marginTop: "7px",
                }}
              >
                PROCESANDO · {segundos}s
              </p>
              <button
                type="button"
                className="btn-stop"
                onClick={detener}
              >
                Detener
              </button>
            </div>

          </div>
        )}

        {/* ERROR GENERAL (ejecución o copia) */}
        {(errorGeneral || errorCopia) && (
          <div className="msg msg--assistant">

            <div className="msg__avatar msg__avatar--bot" aria-hidden="true">
              <BotAvatarIcon/>
            </div>

            <div className="msg__bubble msg__bubble--error">
              {errorGeneral || errorCopia}
            </div>

          </div>
        )}

        <div ref={chatEndRef} />

      </main>

      {/* INPUT */}
      <form
        className="testtec-inputbar"
        onSubmit={handleSend}
      >

        <textarea
          ref={textareaRef}
          rows={2}
          value={inputText}
          onChange={handleInputChange}
          onKeyDown={handleKeyDown}
          placeholder="Escribe tu pregunta o comparte una función..."
          aria-label="Escribe tu pregunta o comparte una función"
        />

        <button
          type="submit"
          className="btn-send-blue"
          disabled={cargando || !inputText.trim()}
          aria-label="Enviar mensaje"
        >
          <SendIcon />
        </button>

      </form>

    </div>
  );
}