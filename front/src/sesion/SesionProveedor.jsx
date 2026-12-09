import { useCallback, useEffect, useMemo, useState } from 'react'
import { api, borrarSesion, cuandoExpire, guardarSesion, leerSesion } from '../api/cliente.js'
import { SesionContexto } from './contexto.js'

export default function SesionProveedor({ children }) {
  const [usuario, setUsuario] = useState(() => leerSesion()?.usuario ?? null)
  // Sin sesión guardada no hay nada que confirmar: ya está listo.
  const [listo, setListo] = useState(() => leerSesion() === null)

  const cerrar = useCallback(() => {
    borrarSesion()
    setUsuario(null)
  }, [])

  // Si el back responde 401 con un token, la sesión venció: se cierra.
  useEffect(() => {
    cuandoExpire(cerrar)
  }, [cerrar])

  // Al abrir la app, confirma con el back que el usuario sigue activo.
  // Sin conexión se conserva la sesión guardada (para el modo sin conexión).
  useEffect(() => {
    const guardada = leerSesion()
    if (!guardada) {
      return
    }
    api('/auth/yo')
      .then((yo) => {
        guardarSesion({ ...guardada, usuario: yo })
        setUsuario(yo)
      })
      .catch((error) => {
        if (!error.sinConexion) {
          cerrar()
        }
      })
      .finally(() => setListo(true))
  }, [cerrar])

  const iniciar = useCallback(async (correo, password) => {
    const sesion = await api('/auth/login', { metodo: 'POST', cuerpo: { correo, password } })
    guardarSesion(sesion)
    setUsuario(sesion.usuario)
    return sesion.usuario
  }, [])

  const valor = useMemo(() => ({ usuario, listo, iniciar, cerrar }), [usuario, listo, iniciar, cerrar])

  return <SesionContexto.Provider value={valor}>{children}</SesionContexto.Provider>
}
