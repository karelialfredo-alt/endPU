import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import App from "../App";
import * as testApi from "../services/testApi";

describe("App", () => {
  it("el botón Ejecutar pruebas empieza deshabilitado sin código ni tipos seleccionados", () => {
    render(<App />);
    expect(screen.getByRole("button", { name: /ejecutar pruebas/i })).toBeDisabled();
  });

  it("se habilita al escribir código y marcar al menos un tipo de prueba", async () => {
    const usuario = userEvent.setup();
    render(<App />);

    const editor = screen.getByLabelText(/código java a probar/i);
    await usuario.click(editor);
    await usuario.paste("public class Foo {}");
    await usuario.click(screen.getByLabelText(/^positiva/i));

    expect(screen.getByRole("button", { name: /ejecutar pruebas/i })).toBeEnabled();
  });

  it("al ejecutar, muestra el informe devuelto por el backend con los íconos esperados", async () => {
    vi.spyOn(testApi, "runTests").mockResolvedValue([
      { type: "POSITIVA", status: "OK", explanation: "" },
      { type: "LIMITE", status: "FAILED", explanation: "Se esperaba 5 y se obtuvo 4" },
    ]);

    const usuario = userEvent.setup();
    render(<App />);

    const editor = screen.getByLabelText(/código java a probar/i);
    await usuario.click(editor);
    await usuario.paste("public class Foo {}");
    await usuario.click(screen.getByLabelText(/^positiva/i));
    await usuario.click(screen.getByRole("button", { name: /ejecutar pruebas/i }));

    await waitFor(() => expect(screen.getByText("✅ OK")).toBeInTheDocument());
    expect(screen.getByText("❌ FALLÓ")).toBeInTheDocument();
    expect(screen.getByText("Se esperaba 5 y se obtuvo 4")).toBeInTheDocument();
    expect(testApi.runTests).toHaveBeenCalledWith("public class Foo {}", ["POSITIVA"]);
  });

  it("muestra un aviso de progreso mientras espera la respuesta del backend", async () => {
    let resolverPromesa;
    vi.spyOn(testApi, "runTests").mockReturnValue(
      new Promise((resolve) => { resolverPromesa = resolve; })
    );

    const usuario = userEvent.setup();
    render(<App />);

    const editor = screen.getByLabelText(/código java a probar/i);
    await usuario.click(editor);
    await usuario.paste("public class Foo {}");
    await usuario.click(screen.getByLabelText(/^positiva/i));
    await usuario.click(screen.getByRole("button", { name: /ejecutar pruebas/i }));

    expect(await screen.findByRole("status")).toHaveTextContent(/generando y ejecutando pruebas/i);

    resolverPromesa([{ type: "POSITIVA", status: "OK", explanation: "" }]);
    await waitFor(() => expect(screen.queryByRole("status")).not.toBeInTheDocument());
  });

  it("muestra un mensaje de error general cuando falla la llamada al backend", async () => {
    vi.spyOn(testApi, "runTests").mockRejectedValue(new Error("El backend no respondió"));

    const usuario = userEvent.setup();
    render(<App />);

    const editor = screen.getByLabelText(/código java a probar/i);
    await usuario.click(editor);
    await usuario.paste("public class Foo {}");
    await usuario.click(screen.getByLabelText(/^positiva/i));
    await usuario.click(screen.getByRole("button", { name: /ejecutar pruebas/i }));

    await waitFor(() => expect(screen.getByRole("alert")).toHaveTextContent("El backend no respondió"));
  });
});
