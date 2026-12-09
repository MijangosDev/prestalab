import { X } from 'lucide-react'
import { useEffect, useId, useRef } from 'react'

/**
 * Ventana modal accesible basada en <dialog>: atrapa el foco, se cierra con Esc
 * y devuelve el foco al elemento que la abrió.
 */
export default function Modal({ abierto, titulo, alCerrar, children, pie, ancho = 'normal' }) {
  const ref = useRef(null)
  const idTitulo = useId()

  useEffect(() => {
    const dialogo = ref.current
    if (!dialogo) {
      return
    }
    if (abierto && !dialogo.open) {
      dialogo.showModal()
    } else if (!abierto && dialogo.open) {
      dialogo.close()
    }
  }, [abierto])

  return (
    <dialog
      ref={ref}
      className={`modal modal-${ancho}`}
      aria-labelledby={idTitulo}
      onCancel={(e) => {
        e.preventDefault()
        alCerrar()
      }}
      onClick={(e) => {
        // Clic fuera de la caja (en el fondo) cierra
        if (e.target === ref.current) {
          alCerrar()
        }
      }}
    >
      {abierto && (
        <div className="modal-caja">
          <header className="modal-cabecera">
            <h2 id={idTitulo}>{titulo}</h2>
            <button type="button" className="boton boton-fantasma boton-icono" onClick={alCerrar} aria-label="Cerrar">
              <X />
            </button>
          </header>
          <div className="modal-cuerpo">{children}</div>
          {pie && <footer className="modal-pie">{pie}</footer>}
        </div>
      )}
    </dialog>
  )
}
