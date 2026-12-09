import { ClipboardList, FlaskConical, Gauge, History, LayoutGrid, Package, ShieldAlert, Tags, Users } from 'lucide-react'

export const ROLES = {
  SUPERADMIN: 'Administrador',
  ENCARGADO: 'Encargado de laboratorio',
  SOLICITANTE: 'Alumno o docente',
}

/** Menú de cada rol: las rutas se agregan en las partes del front de cada rol. */
export const MENU = {
  SUPERADMIN: [
    { ruta: '/admin', texto: 'Tablero', icono: Gauge, exacta: true },
    { ruta: '/admin/equipos', texto: 'Equipos', icono: Package },
    { ruta: '/admin/laboratorios', texto: 'Laboratorios', icono: FlaskConical },
    { ruta: '/admin/categorias', texto: 'Categorías', icono: Tags },
    { ruta: '/admin/usuarios', texto: 'Usuarios', icono: Users },
    { ruta: '/admin/prestamos', texto: 'Préstamos', icono: History },
  ],
  ENCARGADO: [
    { ruta: '/encargado', texto: 'Tablero', icono: Gauge, exacta: true },
    { ruta: '/encargado/bandeja', texto: 'Bandeja', icono: ClipboardList },
    { ruta: '/encargado/equipos', texto: 'Equipos', icono: Package },
    { ruta: '/encargado/sanciones', texto: 'Sanciones', icono: ShieldAlert },
  ],
  SOLICITANTE: [
    { ruta: '/catalogo', texto: 'Catálogo', icono: LayoutGrid, exacta: true },
    { ruta: '/mis-prestamos', texto: 'Mis préstamos', icono: ClipboardList },
    { ruta: '/mis-sanciones', texto: 'Mis sanciones', icono: ShieldAlert },
  ],
}

/** Pantalla a la que llega cada rol al iniciar sesión. */
export function rutaInicio(rol) {
  return MENU[rol]?.[0]?.ruta ?? '/'
}

export function iniciales(nombre = '') {
  return nombre
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0].toUpperCase())
    .join('')
}
