import { FlaskConical, Pencil, Plus, Trash2 } from 'lucide-react'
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

const VACIO = { nombre: '', edificio: '', ubicacion: '', activo: true, encargados: [] }

export default function Laboratorios() {
  const carga = useDatos('/laboratorios')
  const avisar = useAvisar()
  const [editando, setEditando] = useState(null)
  const [eliminando, setEliminando] = useState(null)
  const [ocupado, setOcupado] = useState(false)

  async function eliminar() {
    setOcupado(true)
    try {
      await api(`/laboratorios/${eliminando.id}`, { metodo: 'DELETE' })
      avisar(`Laboratorio "${eliminando.nombre}" eliminado`)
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
          <h1>Laboratorios</h1>
          <p>Dónde se guarda el equipo y quién lo atiende.</p>
        </div>
        <button type="button" className="boton boton-primario" onClick={() => setEditando(VACIO)}>
          <Plus aria-hidden="true" /> Nuevo laboratorio
        </button>
      </div>

      <EstadoCarga {...carga}>
        {carga.datos?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={FlaskConical} titulo="Aún no hay laboratorios">
              Registra uno y asígnale encargados para que puedan atender préstamos.
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Laboratorio</th>
                  <th>Ubicación</th>
                  <th>Encargados</th>
                  <th>Estado</th>
                  <th>
                    <span className="solo-lector">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {carga.datos?.map((l) => (
                  <tr key={l.id}>
                    <td>
                      <strong>{l.nombre}</strong>
                    </td>
                    <td className="texto-suave">
                      {l.edificio}
                      {l.ubicacion ? ` · ${l.ubicacion}` : ''}
                    </td>
                    <td>
                      {l.encargados.length === 0 ? (
                        <span className="texto-suave">Sin encargado</span>
                      ) : (
                        l.encargados.map((e) => e.nombre).join(', ')
                      )}
                    </td>
                    <td>
                      <Insignia estado={l.activo ? 'DISPONIBLE' : 'CANCELADO'}>{l.activo ? 'Activo' : 'Inactivo'}</Insignia>
                    </td>
                    <td>
                      <div className="acciones">
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEditando(l)} aria-label={`Editar ${l.nombre}`} title="Editar">
                          <Pencil />
                        </button>
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEliminando(l)} aria-label={`Eliminar ${l.nombre}`} title="Eliminar">
                          <Trash2 />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </EstadoCarga>

      <Modal abierto={editando !== null} titulo={editando?.id ? 'Editar laboratorio' : 'Nuevo laboratorio'} alCerrar={() => setEditando(null)}>
        {editando && (
          <Formulario
            key={editando.id ?? 'nuevo'}
            laboratorio={editando}
            alCerrar={() => setEditando(null)}
            alGuardar={(l, nuevo) => {
              avisar(nuevo ? `Laboratorio "${l.nombre}" creado` : 'Cambios guardados')
              setEditando(null)
              carga.recargar()
            }}
          />
        )}
      </Modal>

      <Confirmar
        abierto={eliminando !== null}
        titulo="Eliminar laboratorio"
        mensaje={`¿Eliminar "${eliminando?.nombre}"? Si tiene equipos o préstamos no se podrá; en ese caso, desactívalo.`}
        textoAccion="Eliminar"
        peligro
        ocupado={ocupado}
        alConfirmar={eliminar}
        alCancelar={() => setEliminando(null)}
      />
    </>
  )
}

function Formulario({ laboratorio, alCerrar, alGuardar }) {
  const encargados = useDatos('/usuarios?rol=ENCARGADO&activo=true')
  const [datos, setDatos] = useState({
    nombre: laboratorio.nombre,
    edificio: laboratorio.edificio,
    ubicacion: laboratorio.ubicacion ?? '',
    activo: laboratorio.activo,
    encargadoIds: laboratorio.encargados.map((e) => e.id),
  })
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const nuevo = !laboratorio.id
  const cambiar = (campo) => (e) => {
    setDatos({ ...datos, [campo]: e.target.value })
    setErrores({ ...errores, [campo]: undefined })
  }

  // Un encargado ya asignado pudo desactivarse: se sigue mostrando para poder quitarlo.
  const opciones = [...(encargados.datos ?? [])]
  for (const e of laboratorio.encargados) {
    if (!opciones.some((o) => o.id === e.id)) {
      opciones.push(e)
    }
  }

  function alternar(id) {
    const ids = datos.encargadoIds.includes(id) ? datos.encargadoIds.filter((x) => x !== id) : [...datos.encargadoIds, id]
    setDatos({ ...datos, encargadoIds: ids })
  }

  async function guardar(evento) {
    evento.preventDefault()
    const faltan = {}
    if (!datos.nombre.trim()) faltan.nombre = 'Escribe el nombre'
    if (!datos.edificio.trim()) faltan.edificio = 'Escribe el edificio'
    setErrores(faltan)
    if (Object.keys(faltan).length > 0) {
      return
    }
    setGuardando(true)
    setMensaje(null)
    try {
      const guardado = nuevo
        ? await api('/laboratorios', { metodo: 'POST', cuerpo: datos })
        : await api(`/laboratorios/${laboratorio.id}`, { metodo: 'PUT', cuerpo: datos })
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
      <Campo etiqueta="Nombre" error={errores.nombre}>
        {(p) => <input {...p} className="entrada" maxLength={100} value={datos.nombre} onChange={cambiar('nombre')} autoFocus />}
      </Campo>
      <div className="formulario-columnas">
        <Campo etiqueta="Edificio" error={errores.edificio}>
          {(p) => <input {...p} className="entrada" maxLength={60} value={datos.edificio} onChange={cambiar('edificio')} placeholder="Docencia 3" />}
        </Campo>
        <Campo etiqueta="Ubicación (opcional)" error={errores.ubicacion}>
          {(p) => <input {...p} className="entrada" maxLength={150} value={datos.ubicacion} onChange={cambiar('ubicacion')} placeholder="Planta alta" />}
        </Campo>
      </div>
      <fieldset className="grupo-campos">
        <legend>Encargados</legend>
        {encargados.cargando && !encargados.datos ? (
          <p className="texto-suave">Cargando encargados…</p>
        ) : opciones.length === 0 ? (
          <p className="texto-suave">No hay usuarios con rol de encargado. Créalos en Usuarios.</p>
        ) : (
          <div className="lista-casillas">
            {opciones.map((e) => (
              <label key={e.id} className="casilla">
                <input type="checkbox" checked={datos.encargadoIds.includes(e.id)} onChange={() => alternar(e.id)} />
                <span>
                  {e.nombre} <span className="texto-suave">{e.correo}</span>
                </span>
              </label>
            ))}
          </div>
        )}
      </fieldset>
      {!nuevo && (
        <label className="casilla">
          <input type="checkbox" checked={datos.activo} onChange={(e) => setDatos({ ...datos, activo: e.target.checked })} />
          Activo (aparece en el catálogo y recibe solicitudes)
        </label>
      )}
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} />
    </form>
  )
}
