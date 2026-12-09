import { createBrowserRouter, Navigate, RouterProvider } from 'react-router'
import Estructura from './componentes/Estructura.jsx'
import RutaProtegida from './componentes/RutaProtegida.jsx'
import Cargando from './componentes/Cargando.jsx'
import Login from './paginas/Login.jsx'
import NoEncontrada from './paginas/NoEncontrada.jsx'
import Proximamente from './paginas/Proximamente.jsx'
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

/** Rutas de un rol: por ahora, una pantalla provisional por cada opción del menú. */
function rutasDe(rol) {
  return {
    element: <RutaProtegida roles={[rol]} />,
    children: [
      {
        element: <Estructura />,
        children: MENU[rol].map(({ ruta, texto }) => ({
          path: ruta,
          element: <Proximamente titulo={texto} />,
        })),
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
