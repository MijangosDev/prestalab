import { Compass } from 'lucide-react'
import { Link } from 'react-router'

export default function NoEncontrada() {
  return (
    <div className="vacio" style={{ minHeight: '100dvh' }}>
      <Compass aria-hidden="true" />
      <h1>No encontramos esta página</h1>
      <p>Puede que el enlace esté mal escrito o que la página ya no exista.</p>
      <Link to="/" className="boton boton-primario">
        Ir al inicio
      </Link>
    </div>
  )
}
