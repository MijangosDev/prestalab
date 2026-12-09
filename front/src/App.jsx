import { createBrowserRouter, Navigate, RouterProvider } from 'react-router'
import Login from './paginas/Login.jsx'

// basename: en la EC2 la app vive en /prestalab/
const enrutador = createBrowserRouter(
  [
    { path: '/login', element: <Login /> },
    { path: '*', element: <Navigate to="/login" replace /> },
  ],
  { basename: import.meta.env.BASE_URL },
)

export default function App() {
  return <RouterProvider router={enrutador} />
}
