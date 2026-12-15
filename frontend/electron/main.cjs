const { app, BrowserWindow, dialog, ipcMain } = require("electron");
const path = require("path");

const isDev = !app.isPackaged;
let trabajoEnCurso = false;

// La app (React) avisa si hay pruebas corriendo
ipcMain.on("testtec:trabajo-en-curso", (_event, valor) => {
  trabajoEnCurso = Boolean(valor);
});

function crearVentana() {
  const win = new BrowserWindow({
    width: 1200,
    height: 800,
    minWidth: 480,
    minHeight: 600,
    backgroundColor: "#0D1117",
    title: "TestTec",
    webPreferences: {
      preload: path.join(__dirname, "preload.cjs"),
      contextIsolation: true,
      nodeIntegration: false,
    },
  });

  if (isDev) {
    win.loadURL("http://localhost:5173");
  } else {
    win.loadFile(path.join(__dirname, "../dist/index.html"));
  }

  // Aviso al cerrar la ventana si hay pruebas en curso
  win.on("close", (e) => {
    if (!trabajoEnCurso) return;

    const opcion = dialog.showMessageBoxSync(win, {
      type: "warning",
      title: "TestTec",
      message: "Estás en medio de pruebas unitarias.",
      detail: "Si sales ahora, la ejecución se interrumpirá. ¿Deseas salir?",
      buttons: ["Quedarme", "Salir"],
      defaultId: 0,
      cancelId: 0,
    });

    if (opcion === 0) e.preventDefault();
  });
}

app.whenReady().then(crearVentana);

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});