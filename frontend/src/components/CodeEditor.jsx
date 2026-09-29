/**
 * Área de texto grande, con fuente monoespaciada, para pegar el fragmento de código Java.
 */
export default function CodeEditor({ value, onChange }) {
  return (
    <div className="code-editor">
      <label htmlFor="codigo-java">Código Java a probar</label>
      <textarea
        id="codigo-java"
        className="code-editor__textarea"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder="Pega aquí tu clase Java (o usa el botón de arriba / Ctrl+V)..."
        spellCheck={false}
        rows={18}
      />
    </div>
  );
}
