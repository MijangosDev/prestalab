import { useCallback, useEffect, useState } from 'react'
import { api } from '../api/cliente.js'

/**
 * Carga datos de la API: { datos, error, cargando, recargar }.
 * Con ruta = null no carga nada. Mientras recarga conserva los datos anteriores
 * para que la pantalla no parpadee.
 */
export function useDatos(ruta) {
  const [version, setVersion] = useState(0)
  const [estado, setEstado] = useState({ clave: null, datos: null, error: null })
  const clave = ruta ? `${ruta}#${version}` : null

  useEffect(() => {
    if (!ruta) {
      return undefined
    }
    let vigente = true
    api(ruta)
      .then((datos) => vigente && setEstado({ clave, datos, error: null }))
      .catch((error) => vigente && setEstado((e) => ({ clave, datos: e.datos, error })))
    return () => {
      vigente = false
    }
  }, [ruta, clave])

  const recargar = useCallback(() => setVersion((v) => v + 1), [])

  return {
    datos: estado.datos,
    error: estado.clave === clave ? estado.error : null,
    cargando: clave !== null && estado.clave !== clave,
    recargar,
  }
}
