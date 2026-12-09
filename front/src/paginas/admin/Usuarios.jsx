import { KeyRound, Pencil, Plus, Search, Trash2, Users } from 'lucide-react'
import { useState } from 'react'
import { api } from '../../api/cliente.js'
import AccionesFormulario from '../../componentes/AccionesFormulario.jsx'
import Alerta from '../../componentes/Alerta.jsx'
import Campo from '../../componentes/Campo.jsx'
import Confirmar from '../../componentes/Confirmar.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import Insignia from '../../componentes/Insignia.jsx'
import Modal from '../../componentes/Modal.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useAvisar } from '../../componentes/notificaciones.js'
import { useDatos } from '../../hooks/useDatos.js'
import { consulta, useRetrasado } from '../../hooks/useRetrasado.js'
import { ROLES } from '../../sesion/roles.js'
import { useSesion } from '../../sesion/contexto.js'
import { fecha } from '../../utilidades/formato.js'
import { errorCorreo, errorMatricula, errorPassword, soloErrores } from '../../utilidades/validar.js'

const NUEVO = { nombre: '', correo: '', matricula: '', rol: 'SOLICITANTE', activo: true, password: '' }

export default function Usuarios() {
  const { usuario: yo } = useSesion()
  const avisar = useAvisar()
  const [filtros, setFiltros] = useState({ texto: '', rol: '', activo: '' })
  const texto = useRetrasado(filtros.texto)
  const carga = useDatos(`/usuarios${consulta({ ...filtros, texto })}`)
  const [editando, setEditando] = useState(null)
  const [cambiandoPassword, setCambiandoPassword] = useState(null)
  const [eliminando, setEliminando] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const hayFiltros = filtros.texto || filtros.rol || filtros.activo

  async function eliminar() {
    setOcupado(true)
    try {
      await api(`/usuarios/${eliminando.id}`, { metodo: 'DELETE' })
      avisar(`Usuario "${eliminando.nombre}" eliminado`)
      carga.recargar()
    } catch (error) {
      avisar(error.message, 'error')
    } finally {
      setOcupado(false)
      setEliminando(null)
    }
  }

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Usuarios</h1>
          <p>Cuentas de administradores, encargados y alumnos o docentes.</p>
        </div>
        <button type="button" className="boton boton-primario" onClick={() => setEditando(NUEVO)}>
          <Plus aria-hidden="true" /> Nuevo usuario
        </button>
      </div>

      <div className="barra-herramientas" role="search">
        <div className="buscador">
          <Search aria-hidden="true" />
          <input
            type="search"
            className="entrada"
            placeholder="Buscar por nombre, correo o matrícula"
            aria-label="Buscar usuarios"
            value={filtros.texto}
            onChange={(e) => setFiltros({ ...filtros, texto: e.target.value })}
          />
        </div>
        <select className="entrada" aria-label="Filtrar por rol" value={filtros.rol} onChange={(e) => setFiltros({ ...filtros, rol: e.target.value })}>
          <option value="">Todos los roles</option>
          {Object.entries(ROLES).map(([clave, texto]) => (
            <option key={clave} value={clave}>
              {texto}
            </option>
          ))}
        </select>
        <select className="entrada" aria-label="Filtrar por estado" value={filtros.activo} onChange={(e) => setFiltros({ ...filtros, activo: e.target.value })}>
          <option value="">Activos e inactivos</option>
          <option value="true">Solo activos</option>
          <option value="false">Solo inactivos</option>
        </select>
      </div>

      <EstadoCarga {...carga}>
        {carga.datos?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={Users} titulo={hayFiltros ? 'Nadie coincide con la búsqueda' : 'Aún no hay usuarios'}>
              {hayFiltros ? 'Prueba con otro texto o quita los filtros.' : 'Crea las cuentas de encargados y alumnos.'}
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Usuario</th>
                  <th>Matrícula</th>
                  <th>Rol</th>
                  <th>Estado</th>
                  <th>Alta</th>
                  <th>
                    <span className="solo-lector">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {carga.datos?.map((u) => (
                  <tr key={u.id}>
                    <td>
                      <strong>{u.nombre}</strong>
                      {u.id === yo.id && <span className="texto-suave"> (tú)</span>}
                      <div className="texto-suave">{u.correo}</div>
                    </td>
                    <td className="texto-mono">{u.matricula || '—'}</td>
                    <td>
                      <Insignia estado={u.rol}>{ROLES[u.rol]}</Insignia>
                    </td>
                    <td>
                      <Insignia estado={u.activo ? 'DISPONIBLE' : 'CANCELADO'}>{u.activo ? 'Activo' : 'Inactivo'}</Insignia>
                    </td>
                    <td className="texto-suave">{fecha(u.creadoEn)}</td>
                    <td>
                      <div className="acciones">
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEditando(u)} aria-label={`Editar ${u.nombre}`} title="Editar">
                          <Pencil />
                        </button>
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setCambiandoPassword(u)} aria-label={`Restablecer contraseña de ${u.nombre}`} title="Restablecer contraseña">
                          <KeyRound />
                        </button>
                        {u.id !== yo.id && (
                          <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEliminando(u)} aria-label={`Eliminar ${u.nombre}`} title="Eliminar">
                            <Trash2 />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </EstadoCarga>

      <Modal abierto={editando !== null} titulo={editando?.id ? 'Editar usuario' : 'Nuevo usuario'} alCerrar={() => setEditando(null)}>
        {editando && (
          <FormularioUsuario
            key={editando.id ?? 'nuevo'}
            usuario={editando}
            esYo={editando.id === yo.id}
            alCerrar={() => setEditando(null)}
            alGuardar={(u, nuevo) => {
              avisar(nuevo ? `Usuario "${u.nombre}" creado` : 'Cambios guardados')
              setEditando(null)
              carga.recargar()
            }}
          />
        )}
      </Modal>

      <Modal abierto={cambiandoPassword !== null} titulo="Restablecer contraseña" ancho="chico" alCerrar={() => setCambiandoPassword(null)}>
        {cambiandoPassword && (
          <FormularioPassword
            usuario={cambiandoPassword}
            alCerrar={() => setCambiandoPassword(null)}
            alGuardar={() => {
              avisar(`Contraseña de ${cambiandoPassword.nombre} actualizada`)
              setCambiandoPassword(null)
            }}
          />
        )}
      </Modal>

      <Confirmar
        abierto={eliminando !== null}
        titulo="Eliminar usuario"
        mensaje={`¿Eliminar a "${eliminando?.nombre}"? Si tiene préstamos o sanciones no se podrá; en ese caso, desactívalo.`}
        textoAccion="Eliminar"
        peligro
        ocupado={ocupado}
        alConfirmar={eliminar}
        alCancelar={() => setEliminando(null)}
      />
    </>
  )
}

function FormularioUsuario({ usuario, esYo, alCerrar, alGuardar }) {
  const [datos, setDatos] = useState({ ...NUEVO, ...usuario, matricula: usuario.matricula ?? '' })
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const nuevo = !usuario.id
  const cambiar = (campo) => (e) => {
    setDatos({ ...datos, [campo]: e.target.value })
    setErrores({ ...errores, [campo]: undefined })
  }

  async function guardar(evento) {
    evento.preventDefault()
    const faltan = soloErrores({
      nombre: datos.nombre.trim() ? undefined : 'Escribe el nombre',
      correo: errorCorreo(datos.correo),
      matricula: errorMatricula(datos.matricula),
      password: nuevo ? errorPassword(datos.password) : undefined,
    })
    setErrores(faltan)
    if (Object.keys(faltan).length > 0) {
      return
    }
    setGuardando(true)
    setMensaje(null)
    try {
      const { nombre, correo, matricula, rol, activo, password } = datos
      const guardado = nuevo
        ? await api('/usuarios', { metodo: 'POST', cuerpo: { nombre, correo, matricula, rol, password } })
        : await api(`/usuarios/${usuario.id}`, { metodo: 'PUT', cuerpo: { nombre, correo, matricula, rol, activo } })
      alGuardar(guardado, nuevo)
    } catch (error) {
      setErrores(error.campos ?? {})
      setMensaje(error.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <form className="formulario" onSubmit={guardar} noValidate>
      <Alerta tipo="error">{mensaje}</Alerta>
      <Campo etiqueta="Nombre completo" error={errores.nombre}>
        {(p) => <input {...p} className="entrada" maxLength={120} value={datos.nombre} onChange={cambiar('nombre')} autoComplete="off" autoFocus />}
      </Campo>
      <div className="formulario-columnas">
        <Campo etiqueta="Correo" error={errores.correo}>
          {(p) => <input {...p} type="email" className="entrada" maxLength={120} value={datos.correo} onChange={cambiar('correo')} autoComplete="off" />}
        </Campo>
        <Campo etiqueta="Matrícula (opcional)" error={errores.matricula}>
          {(p) => <input {...p} className="entrada" maxLength={30} value={datos.matricula} onChange={cambiar('matricula')} autoComplete="off" />}
        </Campo>
      </div>
      <Campo etiqueta="Rol" error={errores.rol} ayuda={esYo ? 'No puedes quitarte el rol de administrador.' : undefined}>
        {(p) => (
          <select {...p} className="entrada" value={datos.rol} onChange={cambiar('rol')} disabled={esYo}>
            {Object.entries(ROLES).map(([clave, texto]) => (
              <option key={clave} value={clave}>
                {texto}
              </option>
            ))}
          </select>
        )}
      </Campo>
      {nuevo ? (
        <Campo etiqueta="Contraseña inicial" error={errores.password} ayuda="De 8 a 72 caracteres, con letras y números. Compártela en privado.">
          {(p) => <input {...p} type="password" className="entrada" maxLength={72} value={datos.password} onChange={cambiar('password')} autoComplete="new-password" />}
        </Campo>
      ) : (
        !esYo && (
          <label className="casilla">
            <input type="checkbox" checked={datos.activo} onChange={(e) => setDatos({ ...datos, activo: e.target.checked })} />
            Activo (puede iniciar sesión)
          </label>
        )
      )}
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} />
    </form>
  )
}

function FormularioPassword({ usuario, alCerrar, alGuardar }) {
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)

  async function guardar(evento) {
    evento.preventDefault()
    const problema = errorPassword(password)
    setError(problema)
    if (problema) {
      return
    }
    setGuardando(true)
    setMensaje(null)
    try {
      await api(`/usuarios/${usuario.id}/password`, { metodo: 'PUT', cuerpo: { password } })
      alGuardar()
    } catch (e) {
      setError(e.campos?.password)
      setMensaje(e.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <form className="formulario" onSubmit={guardar} noValidate>
      <p className="texto-suave">
        Nueva contraseña para <strong>{usuario.nombre}</strong> ({usuario.correo}). Compártela en privado.
      </p>
      <Alerta tipo="error">{mensaje}</Alerta>
      <Campo etiqueta="Nueva contraseña" error={error} ayuda="De 8 a 72 caracteres, con letras y números.">
        {(p) => (
          <input {...p} type="password" className="entrada" maxLength={72} value={password} autoComplete="new-password" autoFocus
            onChange={(e) => {
              setPassword(e.target.value)
              setError(null)
            }} />
        )}
      </Campo>
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} />
    </form>
  )
}
