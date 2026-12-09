import { createContext, useContext } from 'react'

export const NotificacionesContexto = createContext(() => {})

/** avisar('Guardado', 'exito' | 'error' | 'info') */
export function useAvisar() {
  return useContext(NotificacionesContexto)
}
