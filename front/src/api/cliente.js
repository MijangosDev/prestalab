// Cliente de la API: agrega el token, convierte los errores del back en
// ErrorApi y avisa cuando la sesión expira.

const BASE = (import.meta.env.VITE_API_URL || '/api').replace(/\/$/, '')
const CLAVE_SESION = 'prestalab.sesion'

/** Error con el formato del back: { estado, mensaje, campos }. */
export class ErrorApi extends Error {
  constructor(estado, mensaje, campos = null) {
    super(mensaje)
    this.estado = estado
    this.campos = campos
  }

  /** true si no se pudo hablar con el servidor (sin internet o back apagado). */
  get sinConexion() {
    return this.estado === 0
  }
}

let alExpirar = null

/** Registra qué hacer cuando el back responde 401 con un token (sesión vencida). */
export function cuandoExpire(funcion) {
  alExpirar = funcion
}

// ---------------------------------------------------------------- Sesión guardada

export function leerSesion() {
  try {
    const sesion = JSON.parse(localStorage.getItem(CLAVE_SESION))
    if (!sesion?.token || new Date(sesion.expira) <= new Date()) {
      return null
    }
    return sesion
  } catch {
    return null
  }
}

export function guardarSesion(sesion) {
  localStorage.setItem(CLAVE_SESION, JSON.stringify(sesion))
}

export function borrarSesion() {
  localStorage.removeItem(CLAVE_SESION)
}

// ---------------------------------------------------------------- Peticiones

/**
 * Llama a la API.
 * @param {string} ruta por ejemplo '/equipos'
 * @param {{metodo?: string, cuerpo?: object, archivo?: FormData}} opciones
 */
export async function api(ruta, { metodo = 'GET', cuerpo, archivo } = {}) {
  const token = leerSesion()?.token
  const cabeceras = { Accept: 'application/json' }
  if (token) {
    cabeceras.Authorization = `Bearer ${token}`
  }
  let body
  if (archivo) {
    body = archivo
  } else if (cuerpo !== undefined) {
    cabeceras['Content-Type'] = 'application/json'
    body = JSON.stringify(cuerpo)
  }

  let respuesta
  try {
    respuesta = await fetch(BASE + ruta, { method: metodo, headers: cabeceras, body })
  } catch {
    throw new ErrorApi(0, 'No hay conexión con el servidor. Revisa tu internet e inténtalo de nuevo.')
  }

  if (respuesta.status === 204) {
    return null
  }
  const datos = await respuesta.json().catch(() => null)
  if (!respuesta.ok) {
    if (respuesta.status === 401 && token) {
      alExpirar?.()
    }
    throw new ErrorApi(
      respuesta.status,
      datos?.mensaje || 'Ocurrió un error inesperado. Inténtalo de nuevo.',
      datos?.campos || null,
    )
  }
  return datos
}

/** URL de la foto de un equipo, o null si no tiene. */
export function urlFoto(equipo) {
  return equipo?.fotoVersion ? `${BASE}/equipos/${equipo.id}/foto?v=${equipo.fotoVersion}` : null
}
