import { ImagePlus, Package, Pencil, Plus, Search, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { api, urlFoto } from '../../api/cliente.js'
import AccionesFormulario from '../../componentes/AccionesFormulario.jsx'
import Alerta from '../../componentes/Alerta.jsx'
import Campo from '../../componentes/Campo.jsx'
import Confirmar from '../../componentes/Confirmar.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import Insignia from '../../componentes/Insignia.jsx'
import Miniatura from '../../componentes/Miniatura.jsx'
import Modal from '../../componentes/Modal.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useAvisar } from '../../componentes/notificaciones.js'
import { useDatos } from '../../hooks/useDatos.js'
import { consulta, useRetrasado } from '../../hooks/useRetrasado.js'
import { ESTADOS_EQUIPO } from '../../utilidades/formato.js'
import { soloErrores } from '../../utilidades/validar.js'

const NUEVO = { numeroInventario: '', nombre: '', descripcion: '', categoria: null, laboratorio: null, estado: 'DISPONIBLE' }
const TIPOS_FOTO = ['image/jpeg', 'image/png', 'image/webp']
const MAX_FOTO = 5 * 1024 * 1024

export default function Equipos() {
  const avisar = useAvisar()
  const laboratorios = useDatos('/laboratorios')
  const categorias = useDatos('/categorias')
  const [filtros, setFiltros] = useState({ texto: '', estado: '', laboratorioId: '', categoriaId: '' })
  const texto = useRetrasado(filtros.texto)
  const carga = useDatos(`/equipos${consulta({ ...filtros, texto })}`)
  const [editando, setEditando] = useState(null)
  const [conFoto, setConFoto] = useState(null)
  const [eliminando, setEliminando] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const hayFiltros = Object.values(filtros).some(Boolean)
  const filtro = (campo) => (e) => setFiltros({ ...filtros, [campo]: e.target.value })

  async function eliminar() {
    setOcupado(true)
    try {
      await api(`/equipos/${eliminando.id}`, { metodo: 'DELETE' })
      avisar(`Equipo "${eliminando.nombre}" eliminado`)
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
          <h1>Equipos</h1>
          <p>Inventario de todo lo que se presta, con su estado y su foto.</p>
        </div>
        <button type="button" className="boton boton-primario" onClick={() => setEditando(NUEVO)}>
          <Plus aria-hidden="true" /> Nuevo equipo
        </button>
      </div>

      <div className="barra-herramientas" role="search">
        <div className="buscador">
          <Search aria-hidden="true" />
          <input type="search" className="entrada" placeholder="Buscar por nombre o inventario" aria-label="Buscar equipos"
            value={filtros.texto} onChange={filtro('texto')} />
        </div>
        <select className="entrada" aria-label="Filtrar por estado" value={filtros.estado} onChange={filtro('estado')}>
          <option value="">Todos los estados</option>
          {Object.entries(ESTADOS_EQUIPO).map(([clave, texto]) => (
            <option key={clave} value={clave}>
              {texto}
            </option>
          ))}
        </select>
        <select className="entrada" aria-label="Filtrar por laboratorio" value={filtros.laboratorioId} onChange={filtro('laboratorioId')}>
          <option value="">Todos los laboratorios</option>
          {laboratorios.datos?.map((l) => (
            <option key={l.id} value={l.id}>
              {l.nombre}
            </option>
          ))}
        </select>
        <select className="entrada" aria-label="Filtrar por categoría" value={filtros.categoriaId} onChange={filtro('categoriaId')}>
          <option value="">Todas las categorías</option>
          {categorias.datos?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.nombre}
            </option>
          ))}
        </select>
      </div>

      <EstadoCarga {...carga}>
        {carga.datos?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={Package} titulo={hayFiltros ? 'Ningún equipo coincide' : 'Aún no hay equipos'}>
              {hayFiltros ? 'Prueba con otro texto o quita los filtros.' : 'Registra el primero; antes crea al menos un laboratorio y una categoría.'}
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Equipo</th>
                  <th>Categoría</th>
                  <th>Laboratorio</th>
                  <th>Estado</th>
                  <th>
                    <span className="solo-lector">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {carga.datos?.map((e) => (
                  <tr key={e.id}>
                    <td>
                      <div className="celda-principal">
                        <Miniatura equipo={e} />
                        <div>
                          <strong>{e.nombre}</strong>
                          <span className="texto-mono texto-suave">{e.numeroInventario}</span>
                        </div>
                      </div>
                    </td>
                    <td>{e.categoria.nombre}</td>
                    <td>{e.laboratorio.nombre}</td>
                    <td>
                      <Insignia estado={e.estado}>{ESTADOS_EQUIPO[e.estado]}</Insignia>
                    </td>
                    <td>
                      <div className="acciones">
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEditando(e)} aria-label={`Editar ${e.nombre}`} title="Editar">
                          <Pencil />
                        </button>
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setConFoto(e)} aria-label={`Foto de ${e.nombre}`} title="Foto">
                          <ImagePlus />
                        </button>
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setEliminando(e)} aria-label={`Eliminar ${e.nombre}`} title="Eliminar">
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

      <Modal abierto={editando !== null} titulo={editando?.id ? 'Editar equipo' : 'Nuevo equipo'} alCerrar={() => setEditando(null)}>
        {editando && (
          <FormularioEquipo
            key={editando.id ?? 'nuevo'}
            equipo={editando}
            laboratorios={laboratorios.datos ?? []}
            categorias={categorias.datos ?? []}
            alCerrar={() => setEditando(null)}
            alGuardar={(e, nuevo) => {
              avisar(nuevo ? `Equipo "${e.nombre}" registrado` : 'Cambios guardados')
              setEditando(null)
              carga.recargar()
            }}
          />
        )}
      </Modal>

      <Modal abierto={conFoto !== null} titulo="Foto del equipo" alCerrar={() => setConFoto(null)}>
        {conFoto && (
          <FormularioFoto
            key={conFoto.id}
            equipo={conFoto}
            alCerrar={() => setConFoto(null)}
            alGuardar={(texto) => {
              avisar(texto)
              setConFoto(null)
              carga.recargar()
            }}
          />
        )}
      </Modal>

      <Confirmar
        abierto={eliminando !== null}
        titulo="Eliminar equipo"
        mensaje={`¿Eliminar "${eliminando?.nombre}"? Si ya se prestó alguna vez no se podrá; en ese caso, márcalo como baja.`}
        textoAccion="Eliminar"
        peligro
        ocupado={ocupado}
        alConfirmar={eliminar}
        alCancelar={() => setEliminando(null)}
      />
    </>
  )
}

function FormularioEquipo({ equipo, laboratorios, categorias, alCerrar, alGuardar }) {
  const [datos, setDatos] = useState({
    numeroInventario: equipo.numeroInventario,
    nombre: equipo.nombre,
    descripcion: equipo.descripcion ?? '',
    categoriaId: equipo.categoria?.id ?? '',
    laboratorioId: equipo.laboratorio?.id ?? '',
    estado: equipo.estado,
  })
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const nuevo = !equipo.id
  const prestado = equipo.estado === 'PRESTADO'
  const cambiar = (campo) => (e) => {
    setDatos({ ...datos, [campo]: e.target.value })
    setErrores({ ...errores, [campo]: undefined })
  }

  // Un laboratorio o categoría desactivados siguen apareciendo si el equipo ya los usa.
  const labsVisibles = laboratorios.filter((l) => l.activo || l.id === equipo.laboratorio?.id)
  const catsVisibles = categorias.filter((c) => c.activo || c.id === equipo.categoria?.id)

  async function guardar(evento) {
    evento.preventDefault()
    const faltan = soloErrores({
      numeroInventario: !datos.numeroInventario.trim()
        ? 'Escribe el número de inventario'
        : /^[A-Za-z0-9._/-]+$/.test(datos.numeroInventario.trim())
          ? undefined
          : 'Solo letras, números y . _ / -',
      nombre: datos.nombre.trim() ? undefined : 'Escribe el nombre',
      categoriaId: datos.categoriaId ? undefined : 'Elige una categoría',
      laboratorioId: datos.laboratorioId ? undefined : 'Elige un laboratorio',
    })
    setErrores(faltan)
    if (Object.keys(faltan).length > 0) {
      return
    }
    setGuardando(true)
    setMensaje(null)
    try {
      const cuerpo = {
        ...datos,
        numeroInventario: datos.numeroInventario.trim(),
        categoriaId: Number(datos.categoriaId),
        laboratorioId: Number(datos.laboratorioId),
        estado: prestado ? undefined : datos.estado,
      }
      const guardado = nuevo
        ? await api('/equipos', { metodo: 'POST', cuerpo })
        : await api(`/equipos/${equipo.id}`, { metodo: 'PUT', cuerpo })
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
        {(p) => <input {...p} className="entrada" maxLength={120} value={datos.nombre} onChange={cambiar('nombre')} placeholder="Laptop Dell Latitude" autoFocus />}
      </Campo>
      <div className="formulario-columnas">
        <Campo etiqueta="Número de inventario" error={errores.numeroInventario}>
          {(p) => <input {...p} className="entrada texto-mono" maxLength={40} value={datos.numeroInventario} onChange={cambiar('numeroInventario')} placeholder="LAP-001" />}
        </Campo>
        <Campo etiqueta="Estado" error={errores.estado} ayuda={prestado ? 'Está prestado: cambiará al devolverlo.' : undefined}>
          {(p) => (
            <select {...p} className="entrada" value={datos.estado} onChange={cambiar('estado')} disabled={prestado}>
              {Object.entries(ESTADOS_EQUIPO)
                .filter(([clave]) => clave !== 'PRESTADO' || prestado)
                .map(([clave, texto]) => (
                  <option key={clave} value={clave}>
                    {texto}
                  </option>
                ))}
            </select>
          )}
        </Campo>
        <Campo etiqueta="Categoría" error={errores.categoriaId}>
          {(p) => (
            <select {...p} className="entrada" value={datos.categoriaId} onChange={cambiar('categoriaId')}>
              <option value="">Elige…</option>
              {catsVisibles.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nombre}
                </option>
              ))}
            </select>
          )}
        </Campo>
        <Campo etiqueta="Laboratorio" error={errores.laboratorioId}>
          {(p) => (
            <select {...p} className="entrada" value={datos.laboratorioId} onChange={cambiar('laboratorioId')}>
              <option value="">Elige…</option>
              {labsVisibles.map((l) => (
                <option key={l.id} value={l.id}>
                  {l.nombre}
                </option>
              ))}
            </select>
          )}
        </Campo>
      </div>
      <Campo etiqueta="Descripción (opcional)" error={errores.descripcion}>
        {(p) => <textarea {...p} className="entrada" maxLength={500} value={datos.descripcion} onChange={cambiar('descripcion')} placeholder="Modelo, accesorios incluidos, cuidados…" />}
      </Campo>
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} />
    </form>
  )
}

function FormularioFoto({ equipo, alCerrar, alGuardar }) {
  const [archivo, setArchivo] = useState(null)
  const [vista, setVista] = useState(urlFoto(equipo))
  const [error, setError] = useState(null)
  const [guardando, setGuardando] = useState(false)

  function elegir(evento) {
    const elegido = evento.target.files?.[0]
    setError(null)
    if (!elegido) {
      return
    }
    if (!TIPOS_FOTO.includes(elegido.type)) {
      setError('La foto debe ser JPG, PNG o WEBP.')
      return
    }
    if (elegido.size > MAX_FOTO) {
      setError('La foto pesa más de 5 MB.')
      return
    }
    setArchivo(elegido)
    setVista(URL.createObjectURL(elegido))
  }

  async function ejecutar(accion, texto) {
    setGuardando(true)
    setError(null)
    try {
      await accion()
      alGuardar(texto)
    } catch (e) {
      setError(e.message)
    } finally {
      setGuardando(false)
    }
  }

  function subir(evento) {
    evento.preventDefault()
    if (!archivo) {
      setError('Elige una foto primero.')
      return
    }
    const formulario = new FormData()
    formulario.append('archivo', archivo)
    ejecutar(() => api(`/equipos/${equipo.id}/foto`, { metodo: 'PUT', archivo: formulario }), 'Foto actualizada')
  }

  return (
    <form className="formulario" onSubmit={subir} noValidate>
      <p className="texto-suave">
        <strong>{equipo.nombre}</strong> · <span className="texto-mono">{equipo.numeroInventario}</span>
      </p>
      <div className="foto-vista">
        {vista ? <img src={vista} alt={`Foto de ${equipo.nombre}`} /> : <Package aria-hidden="true" />}
      </div>
      <Alerta tipo="error">{error}</Alerta>
      <Campo etiqueta="Elegir foto" ayuda="JPG, PNG o WEBP de hasta 5 MB.">
        {(p) => <input {...p} type="file" className="entrada" accept={TIPOS_FOTO.join(',')} onChange={elegir} />}
      </Campo>
      <div className="formulario-acciones">
        {equipo.fotoVersion && (
          <button type="button" className="boton boton-peligro-suave" disabled={guardando} style={{ marginRight: 'auto' }}
            onClick={() => ejecutar(() => api(`/equipos/${equipo.id}/foto`, { metodo: 'DELETE' }), 'Foto quitada')}>
            <Trash2 aria-hidden="true" /> Quitar foto
          </button>
        )}
        <button type="button" className="boton boton-secundario" onClick={alCerrar} disabled={guardando}>
          Cancelar
        </button>
        <button type="submit" className="boton boton-primario" disabled={guardando || !archivo}>
          {guardando ? 'Subiendo…' : 'Subir foto'}
        </button>
      </div>
    </form>
  )
}
