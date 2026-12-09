/** Botones Cancelar / Guardar al final de un formulario. */
export default function AccionesFormulario({ alCancelar, ocupado, texto = 'Guardar' }) {
  return (
    <div className="formulario-acciones">
      <button type="button" className="boton boton-secundario" onClick={alCancelar} disabled={ocupado}>
        Cancelar
      </button>
      <button type="submit" className="boton boton-primario" disabled={ocupado}>
        {ocupado ? 'Guardando…' : texto}
      </button>
    </div>
  )
}
