import { AlarmClock, ClipboardCheck, Clock, PackageCheck, ShieldAlert, TriangleAlert } from 'lucide-react'
import EstadoCarga from '../componentes/EstadoCarga.jsx'
import Vacio from '../componentes/Vacio.jsx'
import { useDatos } from '../hooks/useDatos.js'
import { ESTADOS_EQUIPO, fechaHora } from '../utilidades/formato.js'
import './tablero.css'

const INDICADORES = [
  { clave: 'SOLICITADO', texto: 'Por aprobar', icono: ClipboardCheck },
  { clave: 'APROBADO', texto: 'Por entregar', icono: Clock },
  { clave: 'ENTREGADO', texto: 'Prestados ahora', icono: PackageCheck },
  { clave: 'VENCIDO', texto: 'Vencidos', icono: TriangleAlert, alerta: true },
]

const NUMERO = new Intl.NumberFormat('es-MX')

/** Tablero de indicadores: el SuperAdmin ve todo; el encargado, solo sus laboratorios. */
export default function Tablero({ titulo, descripcion }) {
  const carga = useDatos('/tablero')
  const t = carga.datos

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>{titulo}</h1>
          <p>{descripcion}</p>
        </div>
      </div>

      <EstadoCarga {...carga}>
        {t && (
          <div className="tablero">
            <section className="indicadores" aria-label="Préstamos abiertos">
              {INDICADORES.map(({ clave, texto, icono: Icono, alerta }) => (
                <div key={clave} className={`indicador${alerta && t.prestamos[clave] > 0 ? ' indicador-alerta' : ''}`}>
                  <span className="indicador-etiqueta">
                    <Icono aria-hidden="true" /> {texto}
                  </span>
                  <span className="indicador-valor">{NUMERO.format(t.prestamos[clave] ?? 0)}</span>
                </div>
              ))}
              <div className={`indicador${t.sancionesVigentes > 0 ? ' indicador-alerta' : ''}`}>
                <span className="indicador-etiqueta">
                  <ShieldAlert aria-hidden="true" /> Sanciones vigentes
                </span>
                <span className="indicador-valor">{NUMERO.format(t.sancionesVigentes)}</span>
              </div>
            </section>

            <section className="tarjeta panel-inventario">
              <h2>Estado del inventario</h2>
              <Inventario equipos={t.equipos} />
            </section>

            <section className="tarjeta panel-pedidos">
              <h2>Equipos más pedidos</h2>
              <MasPedidos lista={t.masPedidos} />
            </section>

            <section className="tarjeta panel-vencer">
              <h2>Por vencer en las próximas 24 horas</h2>
              {t.porVencer.length === 0 ? (
                <Vacio icono={AlarmClock} titulo="Nada por vencer">
                  Ningún préstamo entregado vence pronto.
                </Vacio>
              ) : (
                <ul className="lista-vencer">
                  {t.porVencer.map((p) => (
                    <li key={p.prestamoId}>
                      <div>
                        <strong>{p.solicitante}</strong>
                        <span className="texto-suave">
                          Préstamo #{p.prestamoId} · {p.laboratorio}
                        </span>
                      </div>
                      <span className="texto-suave">{fechaHora(p.fechaDevolucionLimite)}</span>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>
        )}
      </EstadoCarga>
    </>
  )
}

/** Barra segmentada (un todo dividido en estados) con su leyenda, que funciona también como tabla. */
function Inventario({ equipos }) {
  const partes = Object.keys(ESTADOS_EQUIPO).map((clave) => ({ clave, texto: ESTADOS_EQUIPO[clave], valor: equipos[clave] ?? 0 }))
  const total = partes.reduce((suma, p) => suma + p.valor, 0)
  if (total === 0) {
    return <p className="texto-suave">Aún no hay equipos registrados.</p>
  }
  const porcentaje = (v) => Math.round((v / total) * 100)
  const descripcion = partes.map((p) => `${p.texto}: ${p.valor} (${porcentaje(p.valor)}%)`).join(', ')

  return (
    <>
      <p className="inventario-total">
        <span className="indicador-valor">{NUMERO.format(total)}</span> equipos registrados
      </p>
      <div className="segmentada" role="img" aria-label={`Inventario: ${descripcion}`}>
        {partes
          .filter((p) => p.valor > 0)
          .map((p) => (
            <span
              key={p.clave}
              className={`segmento segmento-${p.clave}`}
              style={{ flexGrow: p.valor }}
              title={`${p.texto}: ${p.valor} (${porcentaje(p.valor)}%)`}
            />
          ))}
      </div>
      <ul className="leyenda">
        {partes.map((p) => (
          <li key={p.clave}>
            <span className={`muestra segmento-${p.clave}`} aria-hidden="true" />
            <span>{p.texto}</span>
            <strong>{NUMERO.format(p.valor)}</strong>
            <span className="texto-suave">{porcentaje(p.valor)}%</span>
          </li>
        ))}
      </ul>
    </>
  )
}

/** Barras horizontales de una sola serie: el valor va en la punta de cada barra. */
function MasPedidos({ lista }) {
  if (lista.length === 0) {
    return <p className="texto-suave">Todavía no hay préstamos registrados.</p>
  }
  const maximo = Math.max(...lista.map((e) => e.veces))
  return (
    <ol className="barras">
      {lista.map((e) => (
        <li key={e.id} title={`${e.nombre} (${e.numeroInventario}): ${e.veces} ${e.veces === 1 ? 'préstamo' : 'préstamos'}`}>
          <span className="barra-nombre">
            {e.nombre} <span className="texto-mono texto-suave">{e.numeroInventario}</span>
          </span>
          <span className="barra-pista">
            <span className="barra" style={{ width: `${(e.veces / maximo) * 100}%` }} />
            <span className="barra-valor">{NUMERO.format(e.veces)}</span>
          </span>
        </li>
      ))}
    </ol>
  )
}
