import { createContext, useContext } from 'react'

export const SesionContexto = createContext(null)

/** { usuario, listo, iniciar(correo, password), cerrar() } */
export function useSesion() {
  const valor = useContext(SesionContexto)
  if (!valor) {
    throw new Error('useSesion debe usarse dentro de <SesionProveedor>')
  }
  return valor
}
