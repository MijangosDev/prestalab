import { Inbox } from 'lucide-react'

export default function Vacio({ icono: Icono = Inbox, titulo, children }) {
  return (
    <div className="vacio">
      <Icono aria-hidden="true" />
      {titulo && <h3>{titulo}</h3>}
      {children && <p>{children}</p>}
    </div>
  )
}
