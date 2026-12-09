import { Package, Search, Wrench, CircleCheck } from 'lucide-react'
import { useState } from 'react'
import { api } from '../../api/cliente.js'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import Insignia from '../../componentes/Insignia.jsx'
import Miniatura from '../../componentes/Miniatura.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useAvisar } from '../../componentes/notificaciones.js'
import { useDatos } from '../../hooks/useDatos.js'
import { consulta, useRetrasado } from '../../hooks/useRetrasado.js'
import { ESTADOS_EQUIPO } from '../../utilidades/formato.js'

/** Equipos de los laboratorios que atiende el encargado. */
export default function EquiposEncargado() {
  const avisar = useAvisar()
  const mios = useDatos('/laboratorios/mios')
  const [filtros, setFiltros] = useState({ texto: '', estado: '', laboratorioId: '' })
  const texto = useRetrasado(filtros.texto)
  const carga = useDatos(mios.datos ? `/equipos${consulta({ ...filtros, texto })}` : null)
  const [ocupado, setOcupado] = useState(null)
  const filtro = (campo) => (e) => setFiltros({ ...filtros, [campo]: e.target.value })

  const ids = new Set(mios.datos?.map((l) => l.id))
  const lista = carga.datos?.filter((e) => ids.has(e.laboratorio.id))

  async function cambiar(equipo, estado) {
    setOcupado(equipo.id)
    try {
      await api(`/equipos/${equipo.id}/estado`, { metodo: 'PUT', cuerpo: { estado } })
      avisar(estado === 'MANTENIMIENTO' ? `${equipo.nombre} pasó a mantenimiento` : `${equipo.nombre} vuelve a estar disponible`)
      carga.recargar()
    } catch (error) {
      avisar(error.message, 'error')
    } finally {
      setOcupado(null)
    }
  }

  if (mios.datos?.length === 0) {
    return (
      <>
        <div className="pagina-encabezado">
          <div>
            <h1>Equipos</h1>
          </div>
        </div>
        <div className="tarjeta">
          <Vacio icono={Package} titulo="Aún no atiendes ningún laboratorio">
            Pide al administrador que te asigne uno.
          </Vacio>
        </div>
      </>
    )
  }

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Equipos</h1>
          <p>
            Inventario de {mios.datos?.length === 1 ? mios.datos[0].nombre : 'tus laboratorios'}. Manda a mantenimiento lo que necesite
            revisión.
          </p>
        </div>
      </div>

      <div className="barra-herramientas" role="search">
        <div className="buscador">
          <Search aria-hidden="true" />
          <input type="search" className="entrada" placeholder="Buscar por nombre o inventario" aria-label="Buscar equipos"
            value={filtros.texto} onChange={filtro('texto')} />
        </div>
        <select className="entrada" aria-label="Filtrar por estado" value={filtros.estado} onChange={filtro('estado')}>
          <option value="">Todos los estados</option>
          {Object.entries(ESTADOS_EQUIPO).map(([clave, t]) => (
            <option key={clave} value={clave}>
              {t}
            </option>
          ))}
        </select>
        {mios.datos?.length > 1 && (
          <select className="entrada" aria-label="Filtrar por laboratorio" value={filtros.laboratorioId} onChange={filtro('laboratorioId')}>
            <option value="">Todos mis laboratorios</option>
            {mios.datos.map((l) => (
              <option key={l.id} value={l.id}>
                {l.nombre}
              </option>
            ))}
          </select>
        )}
      </div>

      <EstadoCarga {...(mios.datos ? carga : mios)}>
        {lista?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={Package} titulo="Ningún equipo coincide">
              Prueba con otro texto o quita los filtros.
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Equipo</th>
                  <th>Categoría</th>
                  {mios.datos?.length > 1 && <th>Laboratorio</th>}
                  <th>Estado</th>
                  <th>
                    <span className="solo-lector">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {lista?.map((e) => (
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
                    {mios.datos?.length > 1 && <td>{e.laboratorio.nombre}</td>}
                    <td>
                      <Insignia estado={e.estado}>{ESTADOS_EQUIPO[e.estado]}</Insignia>
                    </td>
                    <td>
                      <div className="acciones">
                        {e.estado === 'DISPONIBLE' && (
                          <button type="button" className="boton boton-secundario boton-chico" disabled={ocupado === e.id}
                            onClick={() => cambiar(e, 'MANTENIMIENTO')}>
                            <Wrench aria-hidden="true" /> A mantenimiento
                          </button>
                        )}
                        {e.estado === 'MANTENIMIENTO' && (
                          <button type="button" className="boton boton-secundario boton-chico" disabled={ocupado === e.id}
                            onClick={() => cambiar(e, 'DISPONIBLE')}>
                            <CircleCheck aria-hidden="true" /> Marcar disponible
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
    </>
  )
}
