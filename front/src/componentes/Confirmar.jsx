import Modal from './Modal.jsx'

/** Pide confirmación antes de una acción que no se puede deshacer. */
export default function Confirmar({ abierto, titulo, mensaje, textoAccion = 'Confirmar', textoCancelar = 'Cancelar', peligro = false, ocupado = false, alConfirmar, alCancelar }) {
  return (
    <Modal
      abierto={abierto}
      titulo={titulo}
      alCerrar={alCancelar}
      ancho="chico"
      pie={
        <>
          <button type="button" className="boton boton-secundario" onClick={alCancelar} disabled={ocupado}>
            {textoCancelar}
          </button>
          <button
            type="button"
            className={`boton ${peligro ? 'boton-peligro' : 'boton-primario'}`}
            onClick={alConfirmar}
            disabled={ocupado}
          >
            {ocupado ? 'Procesando…' : textoAccion}
          </button>
        </>
      }
    >
      <p>{mensaje}</p>
    </Modal>
  )
}
