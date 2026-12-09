import { Package } from 'lucide-react'
import { useState } from 'react'
import { urlFoto } from '../api/cliente.js'

/** Foto pequeña de un equipo; si no tiene (o no carga), un ícono. */
export default function Miniatura({ equipo }) {
  const url = urlFoto(equipo)
  const [fallida, setFallida] = useState(null)
  if (!url || fallida === url) {
    return (
      <span className="miniatura" aria-hidden="true">
        <Package />
      </span>
    )
  }
  return <img className="miniatura" src={url} alt="" loading="lazy" onError={() => setFallida(url)} />
}
