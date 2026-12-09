const FECHA_HORA = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'short' })
const FECHA = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium' })

/** "9 dic 2026, 1:05 p.m." */
export function fechaHora(iso) {
  return iso ? FECHA_HORA.format(new Date(iso)) : '—'
}

/** "9 dic 2026" */
export function fecha(iso) {
  return iso ? FECHA.format(new Date(iso)) : '—'
}

export const ESTADOS_PRESTAMO = {
  SOLICITADO: 'Solicitado',
  APROBADO: 'Aprobado',
  RECHAZADO: 'Rechazado',
  CANCELADO: 'Cancelado',
  ENTREGADO: 'Entregado',
  VENCIDO: 'Vencido',
  DEVUELTO: 'Devuelto',
}

export const ESTADOS_EQUIPO = {
  DISPONIBLE: 'Disponible',
  PRESTADO: 'Prestado',
  MANTENIMIENTO: 'Mantenimiento',
  BAJA: 'Baja',
}

export const TIPOS_SANCION = {
  RETRASO: 'Retraso',
  DANO: 'Daño',
  PERDIDA: 'Pérdida',
}

export const ESTADOS_DEVOLUCION = {
  BUENO: 'Buen estado',
  DANADO: 'Dañado',
  PERDIDO: 'Perdido',
}
