/** Validaciones del lado del cliente: las mismas reglas que aplica el back. */

const CORREO = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export function errorCorreo(correo) {
  if (!correo.trim()) return 'Escribe el correo'
  if (!CORREO.test(correo.trim())) return 'El correo no es válido'
  return undefined
}

export function errorPassword(password) {
  if (!password) return 'Escribe la contraseña'
  if (password.length < 8 || password.length > 72) return 'Debe tener entre 8 y 72 caracteres'
  if (!/[A-Za-z]/.test(password) || !/\d/.test(password)) return 'Debe incluir letras y números'
  return undefined
}

export function errorMatricula(matricula) {
  if (matricula && !/^[A-Za-z0-9-]*$/.test(matricula)) return 'Solo letras, números y guiones'
  return undefined
}

/** Quita las claves sin error; devuelve {} si todo está bien. */
export function soloErrores(errores) {
  return Object.fromEntries(Object.entries(errores).filter(([, v]) => v))
}
