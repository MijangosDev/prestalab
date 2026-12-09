import { Pencil, Plus, Tags, Trash2 } from 'lucide-react'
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

const VACIA = { nombre: '', descripcion: '', activo: true }

export default function Categorias() {
  const carga = useDatos('/categorias')
  const avisar = useAvisar()
  const [editando, setEditando] = useState(null) // null = cerrado; {} = nueva; {id...} = editar
  const [eliminando, setEliminando] = useState(null)
  const [ocupado, setOcupado] = useState(false)

  async function eliminar() {
    setOcupado(true)
    try {
      await api(`/categorias/${eliminando.id}`, { metodo: 'DELETE' })
      avisar(`Categoría "${eliminando.nombre}" eliminada`)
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
          <h1>Categorías</h1>
          <p>Tipos de equipo que se prestan: laptops, proyectores, kits…</p>
        </div>
        <button type="button" className="boton boton-primario" onClick={() => setEditando(VACIA)}>
          <Plus aria-hidden="true" /> Nueva categoría
        </button>
      </div>

      <EstadoCarga {...carga}>
        {carga.datos?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={Tags} titulo="Aún no hay categorías">
              Crea la primera para empezar a registrar equipos.
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Nombre</th>
                  <th>Descripción</th>
                  <th>Estado</th>
                  <th>
                    <span className="solo-lector">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {carga.datos?.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <strong>{c.nombre}</strong>
                    </td>
                    <td className="texto-suave">{c.descripcion || '—'}</td>
                    <td>
                      <Insignia estado={c.activo ? 'DISPONIBLE' : 'CANCELADO'}>{c.activo ? 'Activa' : 'Inactiva'}</Insignia>
                    </td>
                    <td>
                      <div className="acciones">
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEditando(c)} aria-label={`Editar ${c.nombre}`} title="Editar">
                          <Pencil />
                        </button>
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEliminando(c)} aria-label={`Eliminar ${c.nombre}`} title="Eliminar">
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

      <FormularioCategoria
        categoria={editando}
        alCerrar={() => setEditando(null)}
        alGuardar={(c, nueva) => {
          avisar(nueva ? `Categoría "${c.nombre}" creada` : 'Cambios guardados')
          setEditando(null)
          carga.recargar()
        }}
      />

      <Confirmar
        abierto={eliminando !== null}
        titulo="Eliminar categoría"
        mensaje={`¿Eliminar "${eliminando?.nombre}"? Si tiene equipos registrados no se podrá; en ese caso, desactívala.`}
        textoAccion="Eliminar"
        peligro
        ocupado={ocupado}
        alConfirmar={eliminar}
        alCancelar={() => setEliminando(null)}
      />
    </>
  )
}

function FormularioCategoria({ categoria, alCerrar, alGuardar }) {
  const abierto = categoria !== null
  return (
    <Modal abierto={abierto} titulo={categoria?.id ? 'Editar categoría' : 'Nueva categoría'} alCerrar={alCerrar}>
      {abierto && <Contenido key={categoria.id ?? 'nueva'} categoria={categoria} alCerrar={alCerrar} alGuardar={alGuardar} />}
    </Modal>
  )
}

function Contenido({ categoria, alCerrar, alGuardar }) {
  const [datos, setDatos] = useState({ ...VACIA, ...categoria, descripcion: categoria.descripcion ?? '' })
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const nueva = !categoria.id

  async function guardar(evento) {
    evento.preventDefault()
    if (!datos.nombre.trim()) {
      setErrores({ nombre: 'Escribe el nombre' })
      return
    }
    setGuardando(true)
    setMensaje(null)
    try {
      const cuerpo = { nombre: datos.nombre, descripcion: datos.descripcion, activo: datos.activo }
      const guardada = nueva
        ? await api('/categorias', { metodo: 'POST', cuerpo })
        : await api(`/categorias/${categoria.id}`, { metodo: 'PUT', cuerpo })
      alGuardar(guardada, nueva)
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
        {(p) => (
          <input {...p} className="entrada" maxLength={80} value={datos.nombre} autoFocus
            onChange={(e) => {
              setDatos({ ...datos, nombre: e.target.value })
              setErrores({ ...errores, nombre: undefined })
            }} />
        )}
      </Campo>
      <Campo etiqueta="Descripción (opcional)" error={errores.descripcion}>
        {(p) => (
          <textarea {...p} className="entrada" maxLength={255} value={datos.descripcion}
            onChange={(e) => setDatos({ ...datos, descripcion: e.target.value })} />
        )}
      </Campo>
      {!nueva && (
        <label className="casilla">
          <input type="checkbox" checked={datos.activo} onChange={(e) => setDatos({ ...datos, activo: e.target.checked })} />
          Activa (los solicitantes la ven en el catálogo)
        </label>
      )}
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} />
    </form>
  )
}
