import { LogOut, Menu, X } from 'lucide-react'
import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router'
import { useSesion } from '../sesion/contexto.js'
import { iniciales, MENU, ROLES, rutaInicio } from '../sesion/roles.js'

/** Estructura de las pantallas internas: menú lateral del rol y contenido. */
export default function Estructura() {
  const { usuario, cerrar } = useSesion()
  const [menuAbierto, setMenuAbierto] = useState(false)
  const opciones = MENU[usuario.rol] ?? []
  const logo = `${import.meta.env.BASE_URL}favicon.svg`

  return (
    <div className="app">
      <aside className={`lateral${menuAbierto ? ' abierto' : ''}`} aria-label="Menú principal">
        <Link to={rutaInicio(usuario.rol)} className="marca" onClick={() => setMenuAbierto(false)}>
          <img src={logo} alt="" />
          PrestaLab
        </Link>

        <nav>
          <p className="menu-titulo">{ROLES[usuario.rol]}</p>
          <ul className="menu">
            {opciones.map(({ ruta, texto, icono: Icono, exacta }) => (
              <li key={ruta}>
                <NavLink to={ruta} end={exacta} onClick={() => setMenuAbierto(false)}>
                  <Icono aria-hidden="true" />
                  {texto}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>

        <div className="lateral-pie">
          <div className="usuario-actual">
            <span className="avatar" aria-hidden="true">
              {iniciales(usuario.nombre)}
            </span>
            <div className="usuario-actual-datos">
              <div className="usuario-actual-nombre" title={usuario.nombre}>
                {usuario.nombre}
              </div>
              <div className="usuario-actual-rol">{usuario.correo}</div>
            </div>
          </div>
          <button type="button" className="boton boton-fantasma boton-bloque" onClick={cerrar}>
            <LogOut aria-hidden="true" />
            Cerrar sesión
          </button>
        </div>
      </aside>

      {menuAbierto && <div className="velo" onClick={() => setMenuAbierto(false)} aria-hidden="true" />}

      <div className="principal">
        <header className="cabecera-movil">
          <button
            type="button"
            className="boton boton-fantasma boton-icono"
            onClick={() => setMenuAbierto((v) => !v)}
            aria-label={menuAbierto ? 'Cerrar menú' : 'Abrir menú'}
            aria-expanded={menuAbierto}
          >
            {menuAbierto ? <X /> : <Menu />}
          </button>
          <Link to={rutaInicio(usuario.rol)} className="marca">
            <img src={logo} alt="" />
            PrestaLab
          </Link>
        </header>

        <main className="contenido" id="contenido">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
