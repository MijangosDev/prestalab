import { CheckCircle2, AlertCircle, Info, X } from 'lucide-react'
import { useCallback, useRef, useState } from 'react'
import { NotificacionesContexto } from './notificaciones.js'

const ICONOS = { exito: CheckCircle2, error: AlertCircle, info: Info }
const DURACION_MS = 4500

/** Avisos breves en la esquina, que se anuncian a lectores de pantalla. */
export default function NotificacionesProveedor({ children }) {
  const [avisos, setAvisos] = useState([])
  const siguienteId = useRef(1)

  const quitar = useCallback((id) => setAvisos((a) => a.filter((x) => x.id !== id)), [])

  const avisar = useCallback(
    (texto, tipo = 'exito') => {
      const id = siguienteId.current++
      setAvisos((a) => [...a.slice(-3), { id, texto, tipo }])
      setTimeout(() => quitar(id), DURACION_MS)
    },
    [quitar],
  )

  return (
    <NotificacionesContexto.Provider value={avisar}>
      {children}
      <div className="notificaciones" aria-live="polite">
        {avisos.map(({ id, texto, tipo }) => {
          const Icono = ICONOS[tipo] ?? Info
          return (
            <div key={id} className={`notificacion notificacion-${tipo}`} role={tipo === 'error' ? 'alert' : 'status'}>
              <Icono aria-hidden="true" />
              <span>{texto}</span>
              <button type="button" onClick={() => quitar(id)} aria-label="Cerrar aviso">
                <X />
              </button>
            </div>
          )
        })}
      </div>
    </NotificacionesContexto.Provider>
  )
}
