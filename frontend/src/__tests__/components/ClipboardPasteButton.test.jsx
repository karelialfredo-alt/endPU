import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import ClipboardPasteButton from "../../components/ClipboardPasteButton";

// jsdom no implementa la Clipboard API; se define "navigator.clipboard" directamente
// sobre el objeto navigator real (en vez de reemplazar todo "navigator" con
// vi.stubGlobal, que en jsdom puede toparse con que la propiedad no es configurable).
function mockClipboard(readTextImpl) {
  Object.defineProperty(navigator, "clipboard", {
    value: { readText: readTextImpl },
    configurable: true,
  });
}

describe("ClipboardPasteButton", () => {
  afterEach(() => {
    delete navigator.clipboard;
  });

  it("llama a onPaste con el texto leído del portapapeles", async () => {
    // userEvent.setup() instala su propio stub de navigator.clipboard (para soportar
    // .paste()/.copy()); el nuestro debe definirse DESPUÉS para que prevalezca.
    const usuario = userEvent.setup();
    mockClipboard(vi.fn().mockResolvedValue("public class Foo {}"));
    const onPaste = vi.fn();
    render(<ClipboardPasteButton onPaste={onPaste} />);

    await usuario.click(screen.getByRole("button", { name: /pegar desde portapapeles/i }));

    expect(onPaste).toHaveBeenCalledWith("public class Foo {}");
  });

  it("muestra un aviso para pegar con Ctrl+V cuando el navegador niega el permiso", async () => {
    const usuario = userEvent.setup();
    mockClipboard(vi.fn().mockRejectedValue(new Error("permiso denegado")));
    const onPaste = vi.fn();
    render(<ClipboardPasteButton onPaste={onPaste} />);

    await usuario.click(screen.getByRole("button", { name: /pegar desde portapapeles/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent(/ctrl\+v/i);
    expect(onPaste).not.toHaveBeenCalled();
  });
});
