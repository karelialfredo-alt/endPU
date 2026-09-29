import { describe, expect, it } from "vitest";
import { construirMarkdown } from "../utils/exportMarkdown";

describe("construirMarkdown", () => {
  it("incluye el código analizado y una fila por resultado con su ícono", () => {
    const informe = [
      { type: "POSITIVA", status: "OK", explanation: "" },
      { type: "LIMITE", status: "FAILED", explanation: "Se esperaba 5 y se obtuvo 4" },
      { type: "MUTATION", status: "ERROR", explanation: "Tiempo límite agotado" },
    ];
    const fechaFija = new Date(2026, 0, 15, 10, 30);

    const markdown = construirMarkdown(informe, "public class Foo {}", fechaFija);

    expect(markdown).toContain("public class Foo {}");
    expect(markdown).toContain("| Positiva | ✅ OK |  |");
    expect(markdown).toContain("Se esperaba 5 y se obtuvo 4");
    expect(markdown).toContain("⚠️ NO EJECUTADA");
  });

  it("escapa las barras verticales del detalle para no romper la tabla Markdown", () => {
    const informe = [{ type: "EXCEPCION", status: "FAILED", explanation: "esperado A | obtenido B" }];

    const markdown = construirMarkdown(informe, "class X {}");

    expect(markdown).toContain("esperado A \\| obtenido B");
  });
});
