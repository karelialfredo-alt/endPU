import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Configuración de Vite: plugin de React + Vitest (jsdom) para las pruebas del frontend.
export default defineConfig({
  plugins: [react()],
  base: "./",
  test: {
    environment: "jsdom",
    setupFiles: "./src/__tests__/setupTests.js",
    globals: true,
  },
});
