import { TriangleAlert } from 'lucide-react'
import { ESTADOS_DEVOLUCION, ESTADOS_PRESTAMO, fechaHora } from '../utilidades/formato.js'
import Insignia from './Insignia.jsx'
import Miniatura from './Miniatura.jsx'

/** Estado de un préstamo, con aviso de atraso cuando aplica. */
export function EstadoPrestamo({ prestamo }) {
  return (
    <span className="estado-prestamo">
      <Insignia estado={prestamo.estado}>{ESTADOS_PRESTAMO[prestamo.estado]}</Insignia>
      {prestamo.atrasado && prestamo.estado !== 'VENCIDO' && (
        <span className="atrasado">
          <TriangleAlert aria-hidden="true" /> Atrasado
        </span>
      )}
    </span>
  )
}

/** Toda la información de un préstamo: quién, qué, cuándo y cómo se devolvió. */
export default function DetallePrestamo({ prestamo: p }) {
  return (
    <div className="detalle-prestamo">
      <div className="detalle-cabecera">
        <EstadoPrestamo prestamo={p} />
        <span className="texto-suave">Préstamo #{p.id}</span>
      </div>

      <dl className="datos">
        <div>
          <dt>Solicitante</dt>
          <dd>
            {p.solicitante.nombre}
            <span className="texto-suave">
              {p.solicitante.correo}
              {p.solicitante.matricula ? ` · ${p.solicitante.matricula}` : ''}
            </span>
          </dd>
        </div>
        <div>
          <dt>Laboratorio</dt>
          <dd>{p.laboratorio.nombre}</dd>
        </div>
        <div>
          <dt>Solicitado</dt>
          <dd>{fechaHora(p.fechaSolicitud)}</dd>
        </div>
        <div>
          <dt>Devolver a más tardar</dt>
          <dd>{fechaHora(p.fechaDevolucionLimite)}</dd>
        </div>
        {p.fechaEntrega && (
          <div>
            <dt>Entregado</dt>
            <dd>{fechaHora(p.fechaEntrega)}</dd>
          </div>
        )}
        {p.fechaDevolucion && (
          <div>
            <dt>Devuelto</dt>
            <dd>{fechaHora(p.fechaDevolucion)}</dd>
          </div>
        )}
        {p.atendidoPor && (
          <div>
            <dt>Atendió</dt>
            <dd>{p.atendidoPor.nombre}</dd>
          </div>
        )}
        {p.motivo && (
          <div className="completo">
            <dt>Motivo</dt>
            <dd>{p.motivo}</dd>
          </div>
        )}
        {p.observaciones && (
          <div className="completo">
            <dt>{p.estado === 'RECHAZADO' ? 'Motivo del rechazo' : 'Observaciones'}</dt>
            <dd>{p.observaciones}</dd>
          </div>
        )}
      </dl>

      <h3 className="detalle-subtitulo">Equipos ({p.equipos.length})</h3>
      <ul className="lista-equipos">
        {p.equipos.map((e) => (
          <li key={e.id} className="celda-principal">
            <Miniatura equipo={e} />
            <div>
              <strong>{e.nombre}</strong>
              <span className="texto-mono texto-suave">{e.numeroInventario}</span>
            </div>
            {e.estadoDevolucion && (
              <span className={`devolucion devolucion-${e.estadoDevolucion}`}>{ESTADOS_DEVOLUCION[e.estadoDevolucion]}</span>
            )}
          </li>
        ))}
      </ul>
    </div>
  )
}
