import { CalendarClock, Eye, EyeOff, LogIn, PackageCheck, ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router'
import Alerta from '../componentes/Alerta.jsx'
import Campo from '../componentes/Campo.jsx'
import { useSesion } from '../sesion/contexto.js'
import { rutaInicio } from '../sesion/roles.js'
import './login.css'

const CORREO_VALIDO = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

function validar({ correo, password }) {
  const errores = {}
  if (!correo.trim()) {
    errores.correo = 'Escribe tu correo'
  } else if (!CORREO_VALIDO.test(correo.trim())) {
    errores.correo = 'El correo no es válido'
  }
  if (!password) {
    errores.password = 'Escribe tu contraseña'
  }
  return errores
}

export default function Login() {
  const { usuario, iniciar } = useSesion()
  const navegar = useNavigate()
  const ubicacion = useLocation()
  const [datos, setDatos] = useState({ correo: '', password: '' })
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [verPassword, setVerPassword] = useState(false)

  if (usuario) {
    return <Navigate to={rutaInicio(usuario.rol)} replace />
  }

  function cambiar(evento) {
    const { name, value } = evento.target
    setDatos((d) => ({ ...d, [name]: value }))
    setErrores((e) => ({ ...e, [name]: undefined }))
  }

  async function enviar(evento) {
    evento.preventDefault()
    setMensaje(null)
    const encontrados = validar(datos)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) {
      return
    }
    setEnviando(true)
    try {
      const yo = await iniciar(datos.correo.trim(), datos.password)
      // Si venía de una pantalla protegida, regresa a ella
      navegar(ubicacion.state?.desde ?? rutaInicio(yo.rol), { replace: true })
    } catch (error) {
      setErrores(error.campos ?? {})
      setMensaje(error.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="login">
      <aside className="login-marca">
        <div className="login-marca-contenido">
          <div className="marca">
            <img src={`${import.meta.env.BASE_URL}favicon.svg`} alt="" />
            PrestaLab
          </div>
          <h1>El equipo del laboratorio, a un clic.</h1>
          <p>Solicita, aprueba y da seguimiento a los préstamos de laptops, proyectores y kits sin libretas ni filas.</p>
          <ul className="login-beneficios">
            <li>
              <PackageCheck aria-hidden="true" /> Consulta qué equipo está disponible antes de ir
            </li>
            <li>
              <CalendarClock aria-hidden="true" /> Recibe tus fechas de devolución a la mano
            </li>
            <li>
              <ShieldCheck aria-hidden="true" /> Cada préstamo queda registrado
            </li>
          </ul>
        </div>
      </aside>

      <main className="login-formulario">
        <div className="login-caja">
          <div className="marca login-marca-movil">
            <img src={`${import.meta.env.BASE_URL}favicon.svg`} alt="" />
            PrestaLab
          </div>
          <div>
            <h2>Inicia sesión</h2>
            <p className="login-subtitulo">Usa el correo con el que te registró tu laboratorio.</p>
          </div>

          <Alerta tipo="error">{mensaje}</Alerta>

          <form className="formulario" onSubmit={enviar} noValidate>
            <Campo etiqueta="Correo" error={errores.correo}>
              {(props) => (
                <input
                  {...props}
                  className="entrada"
                  type="email"
                  name="correo"
                  autoComplete="username"
                  placeholder="tucorreo@universidad.mx"
                  value={datos.correo}
                  onChange={cambiar}
                  autoFocus
                />
              )}
            </Campo>

            <Campo etiqueta="Contraseña" error={errores.password}>
              {(props) => (
                <div className="entrada-con-boton">
                  <input
                    {...props}
                    className="entrada"
                    type={verPassword ? 'text' : 'password'}
                    name="password"
                    autoComplete="current-password"
                    value={datos.password}
                    onChange={cambiar}
                  />
                  <button
                    type="button"
                    className="boton boton-fantasma boton-icono"
                    onClick={() => setVerPassword((v) => !v)}
                    aria-label={verPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                  >
                    {verPassword ? <EyeOff /> : <Eye />}
                  </button>
                </div>
              )}
            </Campo>

            <button type="submit" className="boton boton-primario boton-bloque" disabled={enviando}>
              <LogIn aria-hidden="true" />
              {enviando ? 'Entrando…' : 'Entrar'}
            </button>
          </form>

          <p className="login-nota">¿No tienes cuenta o olvidaste tu contraseña? Acude con el encargado de tu laboratorio.</p>
        </div>
      </main>
    </div>
  )
}
