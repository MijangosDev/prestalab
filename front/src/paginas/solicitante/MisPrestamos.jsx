import { ClipboardList, Eye, LayoutGrid, X } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '../../api/cliente.js'
import Alerta from '../../componentes/Alerta.jsx'
import Confirmar from '../../componentes/Confirmar.jsx'
import DetallePrestamo, { EstadoPrestamo } from '../../componentes/DetallePrestamo.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import Miniatura from '../../componentes/Miniatura.jsx'
import Modal from '../../componentes/Modal.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useAvisar } from '../../componentes/notificaciones.js'
import { useDatos } from '../../hooks/useDatos.js'
import { ESTADOS_DEVOLUCION, fechaHora } from '../../utilidades/formato.js'
import '../prestamos.css'

const EN_CURSO = ['SOLICITADO', 'APROBADO', 'ENTREGADO', 'VENCIDO']

/** Qué sigue para el alumno en cada estado. */
function siguientePaso(p) {
  switch (p.estado) {
    case 'SOLICITADO':
      return { tipo: 'info', texto: 'Esperando a que el encargado revise tu solicitud.' }
    case 'APROBADO':
      return { tipo: 'exito', texto: `¡Aprobado! Pasa por tu equipo al ${p.laboratorio.nombre}.` }
    case 'ENTREGADO':
      return p.atrasado
        ? { tipo: 'error', texto: 'Ya pasó tu fecha de devolución. Regrésalo cuanto antes para evitar una sanción.' }
        : { tipo: 'info', texto: `Devuélvelo antes del ${fechaHora(p.fechaDevolucionLimite)}.` }
    case 'VENCIDO':
      return { tipo: 'error', texto: 'Préstamo vencido: devuélvelo cuanto antes. Mientras tanto no puedes pedir más equipo.' }
    case 'RECHAZADO':
      return p.observaciones ? { tipo: 'aviso', texto: `Motivo del rechazo: ${p.observaciones}` } : null
    default:
      return null
  }
}

export default function MisPrestamos() {
  const avisar = useAvisar()
  const carga = useDatos('/prestamos/mios')
  const [vista, setVista] = useState('curso')
  const [viendo, setViendo] = useState(null)
  const [cancelando, setCancelando] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const enCurso = carga.datos?.filter((p) => EN_CURSO.includes(p.estado))
  const historial = carga.datos?.filter((p) => !EN_CURSO.includes(p.estado))
  const lista = vista === 'curso' ? enCurso : historial

  async function cancelar() {
    setOcupado(true)
    try {
      await api(`/prestamos/${cancelando.id}/cancelar`, { metodo: 'PUT' })
      avisar(`Solicitud #${cancelando.id} cancelada`)
      carga.recargar()
    } catch (error) {
      avisar(error.message, 'error')
    } finally {
      setOcupado(false)
      setCancelando(null)
    }
  }

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Mis préstamos</h1>
          <p>El estado de tus solicitudes y lo que tienes que devolver.</p>
        </div>
        <Link to="/catalogo" className="boton boton-primario">
          <LayoutGrid aria-hidden="true" /> Pedir equipo
        </Link>
      </div>

      <div className="pestanas" role="tablist" aria-label="Mis préstamos">
        <button type="button" role="tab" aria-selected={vista === 'curso'} className={`pestana${vista === 'curso' ? ' activa' : ''}`} onClick={() => setVista('curso')}>
          En curso {enCurso?.length > 0 && <span className="contador">{enCurso.length}</span>}
        </button>
        <button type="button" role="tab" aria-selected={vista === 'historial'} className={`pestana${vista === 'historial' ? ' activa' : ''}`} onClick={() => setVista('historial')}>
          Historial
        </button>
      </div>

      <EstadoCarga {...carga}>
        {lista?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={ClipboardList} titulo={vista === 'curso' ? 'No tienes préstamos en curso' : 'Aún no tienes historial'}>
              {vista === 'curso' ? (
                <>
                  Busca lo que necesitas en el <Link to="/catalogo">catálogo</Link>.
                </>
              ) : (
                'Aquí verás tus préstamos devueltos, cancelados o rechazados.'
              )}
            </Vacio>
          </div>
        ) : (
          <ul className="lista-prestamos">
            {lista?.map((p) => {
              const paso = siguientePaso(p)
              return (
                <li key={p.id} className="tarjeta tarjeta-prestamo">
                  <div className="prestamo-cabecera">
                    <div>
                      <strong>Préstamo #{p.id}</strong>
                      <span className="texto-suave">{p.laboratorio.nombre}</span>
                    </div>
                    <EstadoPrestamo prestamo={p} />
                  </div>

                  {paso && <Alerta tipo={paso.tipo}>{paso.texto}</Alerta>}

                  <ul className="prestamo-equipos">
                    {p.equipos.map((e) => (
                      <li key={e.id}>
                        <Miniatura equipo={e} />
                        <span>
                          {e.nombre}
                          <span className="texto-mono texto-suave">{e.numeroInventario}</span>
                          {e.estadoDevolucion && (
                            <span className={`devolucion devolucion-${e.estadoDevolucion}`}>{ESTADOS_DEVOLUCION[e.estadoDevolucion]}</span>
                          )}
                        </span>
                      </li>
                    ))}
                  </ul>

                  <dl className="prestamo-fechas">
                    <div>
                      <dt>Pediste</dt>
                      <dd>{fechaHora(p.fechaSolicitud)}</dd>
                    </div>
                    <div className={p.atrasado ? 'fecha-atrasada' : undefined}>
                      <dt>Devolver antes de</dt>
                      <dd>{fechaHora(p.fechaDevolucionLimite)}</dd>
                    </div>
                    <div>
                      <dt>{p.fechaDevolucion ? 'Devolviste' : 'Te lo entregaron'}</dt>
                      <dd>{fechaHora(p.fechaDevolucion ?? p.fechaEntrega)}</dd>
                    </div>
                  </dl>

                  <div className="prestamo-acciones">
                    <button type="button" className="boton boton-fantasma" onClick={() => setViendo(p)}>
                      <Eye aria-hidden="true" /> Detalle
                    </button>
                    {(p.estado === 'SOLICITADO' || p.estado === 'APROBADO') && (
                      <button type="button" className="boton boton-peligro-suave" onClick={() => setCancelando(p)}>
                        <X aria-hidden="true" /> Cancelar solicitud
                      </button>
                    )}
                  </div>
                </li>
              )
            })}
          </ul>
        )}
      </EstadoCarga>

      <Modal abierto={viendo !== null} titulo="Detalle del préstamo" ancho="grande" alCerrar={() => setViendo(null)}>
        {viendo && <DetallePrestamo prestamo={viendo} />}
      </Modal>

      <Confirmar
        abierto={cancelando !== null}
        titulo="Cancelar solicitud"
        mensaje={`¿Cancelar la solicitud #${cancelando?.id}? El equipo quedará libre para otras personas.`}
        textoAccion="Sí, cancelar"
        textoCancelar="No"
        peligro
        ocupado={ocupado}
        alConfirmar={cancelar}
        alCancelar={() => setCancelando(null)}
      />
    </>
  )
}
