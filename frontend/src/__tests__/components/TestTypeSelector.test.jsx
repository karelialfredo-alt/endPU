import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import TestTypeSelector from "../../components/TestTypeSelector";
import { TEST_TYPES } from "../../constants/testTypes";

describe("TestTypeSelector", () => {
  it("muestra una casilla por cada uno de los 9 tipos de prueba", () => {
    render(<TestTypeSelector selected={[]} onChange={vi.fn()} />);
    expect(screen.getAllByRole("checkbox")).toHaveLength(TEST_TYPES.length + 1); // +1 = "Seleccionar todas"
  });

  it('"Seleccionar todas" marca los 9 tipos cuando ninguno estaba seleccionado', async () => {
    const onChange = vi.fn();
    const usuario = userEvent.setup();
    render(<TestTypeSelector selected={[]} onChange={onChange} />);

    await usuario.click(screen.getByText(/seleccionar todas/i));

    expect(onChange).toHaveBeenCalledWith(TEST_TYPES.map((t) => t.code));
  });

  it('cambia a "Ninguna" y limpia la selección cuando ya estaban todos marcados', async () => {
    const onChange = vi.fn();
    const usuario = userEvent.setup();
    const todos = TEST_TYPES.map((t) => t.code);
    render(<TestTypeSelector selected={todos} onChange={onChange} />);

    expect(screen.getByText(/ninguna/i)).toBeInTheDocument();
    await usuario.click(screen.getByText(/ninguna/i));

    expect(onChange).toHaveBeenCalledWith([]);
  });

  it("agrega un tipo individual a la selección al marcarlo", async () => {
    const onChange = vi.fn();
    const usuario = userEvent.setup();
    render(<TestTypeSelector selected={["LIMITE"]} onChange={onChange} />);

    await usuario.click(screen.getByLabelText(/^excepción/i));

    expect(onChange).toHaveBeenCalledWith(["LIMITE", "EXCEPCION"]);
  });
});
