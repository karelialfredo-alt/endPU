import { TEST_TYPES } from "../constants/testTypes";

/**
 * Casillas de verificación para los 9 tipos de prueba, más el atajo
 * "Seleccionar todas / Ninguna" que pide el requisito.
 */
export default function TestTypeSelector({ selected, onChange }) {
  const todasSeleccionadas = selected.length === TEST_TYPES.length;

  const alternarTodas = () => {
    onChange(todasSeleccionadas ? [] : TEST_TYPES.map((tipo) => tipo.code));
  };

  const alternarUna = (code) => {
    onChange(
      selected.includes(code)
        ? selected.filter((c) => c !== code)
        : [...selected, code]
    );
  };

  return (
    <fieldset className="test-type-selector">
      <legend>Tipos de prueba</legend>

      <label className="test-type-selector__todas">
        <input
          type="checkbox"
          checked={todasSeleccionadas}
          onChange={alternarTodas}
        />
        {todasSeleccionadas ? "Ninguna" : "Seleccionar todas"}
      </label>

      <div className="test-type-selector__grid">
        {TEST_TYPES.map((tipo) => (
          <label key={tipo.code} className="test-type-selector__item">
            <input
              type="checkbox"
              checked={selected.includes(tipo.code)}
              onChange={() => alternarUna(tipo.code)}
            />
            <span>
              <strong>{tipo.label}</strong>
              <small>{tipo.description}</small>
            </span>
          </label>
        ))}
      </div>
    </fieldset>
  );
}
