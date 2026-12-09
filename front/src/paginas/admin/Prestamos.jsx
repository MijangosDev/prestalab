import { Eye, History } from 'lucide-react'
import { useState } from 'react'
import DetallePrestamo, { EstadoPrestamo } from '../../componentes/DetallePrestamo.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import Modal from '../../componentes/Modal.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useDatos } from '../../hooks/useDatos.js'
import { consulta } from '../../hooks/useRetrasado.js'
import { ESTADOS_PRESTAMO, fechaHora } from '../../utilidades/formato.js'

export default function Prestamos() {
  const laboratorios = useDatos('/laboratorios')
  const [filtros, setFiltros] = useState({ estado: '', laboratorioId: '' })
  const carga = useDatos(`/prestamos${consulta(filtros)}`)
  const [viendo, setViendo] = useState(null)
  const hayFiltros = filtros.estado || filtros.laboratorioId

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Préstamos</h1>
          <p>Historial completo de solicitudes de todos los laboratorios.</p>
        </div>
      </div>

      <div className="barra-herramientas" role="search">
        <select className="entrada" aria-label="Filtrar por estado" value={filtros.estado} onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })}>
          <option value="">Todos los estados</option>
          {Object.entries(ESTADOS_PRESTAMO).map(([clave, texto]) => (
            <option key={clave} value={clave}>
              {texto}
            </option>
          ))}
        </select>
        <select className="entrada" aria-label="Filtrar por laboratorio" value={filtros.laboratorioId} onChange={(e) => setFiltros({ ...filtros, laboratorioId: e.target.value })}>
          <option value="">Todos los laboratorios</option>
          {laboratorios.datos?.map((l) => (
            <option key={l.id} value={l.id}>
              {l.nombre}
            </option>
          ))}
        </select>
        {carga.datos && (
          <span className="texto-suave" aria-live="polite">
            {carga.datos.length} {carga.datos.length === 1 ? 'préstamo' : 'préstamos'}
          </span>
        )}
      </div>

      <EstadoCarga {...carga}>
        {carga.datos?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={History} titulo={hayFiltros ? 'Ningún préstamo coincide' : 'Aún no hay préstamos'}>
              {hayFiltros ? 'Prueba con otro estado o laboratorio.' : 'Aquí aparecerán las solicitudes de los alumnos y docentes.'}
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Solicitante</th>
                  <th>Equipos</th>
                  <th>Laboratorio</th>
                  <th>Solicitado</th>
                  <th>Devolver antes de</th>
                  <th>Estado</th>
                  <th>
                    <span className="solo-lector">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {carga.datos?.map((p) => (
                  <tr key={p.id}>
                    <td className="texto-suave">{p.id}</td>
                    <td className="sin-cortes">
                      <strong>{p.solicitante.nombre}</strong>
                      <div className="texto-suave">{p.solicitante.matricula || p.solicitante.correo}</div>
                    </td>
                    <td>
                      {p.equipos[0]?.nombre}
                      {p.equipos.length > 1 && <span className="texto-suave"> y {p.equipos.length - 1} más</span>}
                    </td>
                    <td className="sin-cortes">{p.laboratorio.nombre}</td>
                    <td className="texto-suave sin-cortes">{fechaHora(p.fechaSolicitud)}</td>
                    <td className="texto-suave sin-cortes">{fechaHora(p.fechaDevolucionLimite)}</td>
                    <td>
                      <EstadoPrestamo prestamo={p} />
                    </td>
                    <td>
                      <div className="acciones">
                        <button type="button" className="boton boton-fantasma boton-icono" onClick={() => setViendo(p)} aria-label={`Ver préstamo ${p.id}`} title="Ver detalle">
                          <Eye />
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

      <Modal abierto={viendo !== null} titulo="Detalle del préstamo" ancho="grande" alCerrar={() => setViendo(null)}>
        {viendo && <DetallePrestamo prestamo={viendo} />}
      </Modal>
    </>
  )
}
