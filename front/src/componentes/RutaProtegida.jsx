import { Navigate, Outlet, useLocation } from 'react-router'
import { useSesion } from '../sesion/contexto.js'
import { rutaInicio } from '../sesion/roles.js'
import Cargando from './Cargando.jsx'

/** Solo deja pasar a usuarios con sesión y con alguno de los roles indicados. */
export default function RutaProtegida({ roles }) {
  const { usuario, listo } = useSesion()
  const ubicacion = useLocation()

  if (!listo) {
    return <Cargando texto="Verificando tu sesión…" />
  }
  if (!usuario) {
    return <Navigate to="/login" replace state={{ desde: ubicacion.pathname }} />
  }
  if (roles && !roles.includes(usuario.rol)) {
    return <Navigate to={rutaInicio(usuario.rol)} replace />
  }
  return <Outlet />
}
