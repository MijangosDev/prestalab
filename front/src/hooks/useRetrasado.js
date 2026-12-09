import { useEffect, useState } from 'react'

/** Devuelve el valor cuando deja de cambiar por `ms` milisegundos (para buscar al escribir). */
export function useRetrasado(valor, ms = 300) {
  const [retrasado, setRetrasado] = useState(valor)
  useEffect(() => {
    const temporizador = setTimeout(() => setRetrasado(valor), ms)
    return () => clearTimeout(temporizador)
  }, [valor, ms])
  return retrasado
}

/** Arma "?a=1&b=2" con los filtros que tienen valor. */
export function consulta(filtros) {
  const parametros = new URLSearchParams()
  for (const [clave, valor] of Object.entries(filtros)) {
    if (valor !== '' && valor !== null && valor !== undefined) {
      parametros.set(clave, String(valor).trim())
    }
  }
  const texto = parametros.toString()
  return texto ? `?${texto}` : ''
}
