import { createBrowserRouter, Navigate, RouterProvider } from 'react-router'
import Estructura from './componentes/Estructura.jsx'
import RutaProtegida from './componentes/RutaProtegida.jsx'
import Cargando from './componentes/Cargando.jsx'
import Categorias from './paginas/admin/Categorias.jsx'
import Equipos from './paginas/admin/Equipos.jsx'
import Prestamos from './paginas/admin/Prestamos.jsx'
import Laboratorios from './paginas/admin/Laboratorios.jsx'
import Usuarios from './paginas/admin/Usuarios.jsx'
import Bandeja from './paginas/encargado/Bandeja.jsx'
import EquiposEncargado from './paginas/encargado/Equipos.jsx'
import Sanciones from './paginas/encargado/Sanciones.jsx'
import Catalogo from './paginas/solicitante/Catalogo.jsx'
import MisPrestamos from './paginas/solicitante/MisPrestamos.jsx'
import MisSanciones from './paginas/solicitante/MisSanciones.jsx'
import Login from './paginas/Login.jsx'
import NoEncontrada from './paginas/NoEncontrada.jsx'
import Tablero from './paginas/Tablero.jsx'
import { useSesion } from './sesion/contexto.js'
import { MENU, rutaInicio } from './sesion/roles.js'

/** "/" lleva a la pantalla de inicio del rol, o al login. */
function Inicio() {
  const { usuario, listo } = useSesion()
  if (!listo) {
    return <Cargando />
  }
  return <Navigate to={usuario ? rutaInicio(usuario.rol) : '/login'} replace />
}

function TableroAdmin() {
  return <Tablero titulo="Tablero" descripcion="Cómo va el préstamo de equipo en todos los laboratorios." />
}

function TableroEncargado() {
  return <Tablero titulo="Tablero" descripcion="Cómo va el préstamo de equipo en tus laboratorios." />
}

/** Pantalla de cada opción del menú. */
const PAGINAS = {
  '/admin': TableroAdmin,
  '/admin/equipos': Equipos,
  '/admin/laboratorios': Laboratorios,
  '/admin/categorias': Categorias,
  '/admin/usuarios': Usuarios,
  '/admin/prestamos': Prestamos,
  '/encargado': TableroEncargado,
  '/encargado/bandeja': Bandeja,
  '/encargado/equipos': EquiposEncargado,
  '/encargado/sanciones': Sanciones,
  '/catalogo': Catalogo,
  '/mis-prestamos': MisPrestamos,
  '/mis-sanciones': MisSanciones,
}

/** Rutas de un rol: una por cada opción de su menú. */
function rutasDe(rol) {
  return {
    element: <RutaProtegida roles={[rol]} />,
    children: [
      {
        element: <Estructura />,
        children: MENU[rol].map(({ ruta }) => {
          const Pagina = PAGINAS[ruta]
          return { path: ruta, element: <Pagina /> }
        }),
      },
    ],
  }
}

// basename: en la EC2 la app vive en /prestalab/
const enrutador = createBrowserRouter(
  [
    { path: '/', element: <Inicio /> },
    { path: '/login', element: <Login /> },
    rutasDe('SUPERADMIN'),
    rutasDe('ENCARGADO'),
    rutasDe('SOLICITANTE'),
    { path: '*', element: <NoEncontrada /> },
  ],
  { basename: import.meta.env.BASE_URL },
)

export default function App() {
  return <RouterProvider router={enrutador} />
}
