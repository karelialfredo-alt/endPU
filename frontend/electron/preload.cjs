const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("testtecDesktop", {
  avisarTrabajoEnCurso: (valor) =>
    ipcRenderer.send("testtec:trabajo-en-curso", valor),
});