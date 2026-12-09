import { Hammer } from 'lucide-react'

/** Pantalla provisional mientras se construye cada módulo. */
export default function Proximamente({ titulo }) {
  return (
    <>
      <div className="pagina-encabezado">
        <h1>{titulo}</h1>
      </div>
      <div className="tarjeta vacio">
        <Hammer aria-hidden="true" />
        <p>Esta sección está en construcción.</p>
      </div>
    </>
  )
}
