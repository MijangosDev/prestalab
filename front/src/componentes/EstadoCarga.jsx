import { RotateCcw } from 'lucide-react'
import Alerta from './Alerta.jsx'
import Cargando from './Cargando.jsx'

/** Muestra carga o error de un useDatos; si ya hay datos, muestra children. */
export default function EstadoCarga({ datos, error, cargando, recargar, children }) {
  if (error && !datos) {
    return (
      <div className="tarjeta" style={{ display: 'grid', gap: '1rem', justifyItems: 'start' }}>
        <Alerta tipo="error">{error.message}</Alerta>
        <button type="button" className="boton boton-secundario" onClick={recargar}>
          <RotateCcw aria-hidden="true" /> Reintentar
        </button>
      </div>
    )
  }
  if (cargando && !datos) {
    return <Cargando />
  }
  return children
}
