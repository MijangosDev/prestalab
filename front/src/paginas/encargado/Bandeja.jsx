import { Check, ClipboardList, Eye, PackageCheck, PackageOpen, ShieldAlert, X } from 'lucide-react'
import { useState } from 'react'
import { api } from '../../api/cliente.js'
import AccionesFormulario from '../../componentes/AccionesFormulario.jsx'
import Alerta from '../../componentes/Alerta.jsx'
import Campo from '../../componentes/Campo.jsx'
import Confirmar from '../../componentes/Confirmar.jsx'
import DetallePrestamo, { EstadoPrestamo } from '../../componentes/DetallePrestamo.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import FormularioSancion from '../../componentes/FormularioSancion.jsx'
import Miniatura from '../../componentes/Miniatura.jsx'
import Modal from '../../componentes/Modal.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useAvisar } from '../../componentes/notificaciones.js'
import { useDatos } from '../../hooks/useDatos.js'
import { ESTADOS_DEVOLUCION, fechaHora } from '../../utilidades/formato.js'
import '../prestamos.css'

const PESTANAS = [
  { clave: 'SOLICITADO', texto: 'Por aprobar', vacio: 'No hay solicitudes nuevas.' },
  { clave: 'APROBADO', texto: 'Por entregar', vacio: 'No hay préstamos aprobados esperando entrega.' },
  { clave: 'ENTREGADO', texto: 'Prestados', vacio: 'No hay equipo prestado en este momento.' },
  { clave: 'VENCIDO', texto: 'Vencidos', vacio: 'Nadie se ha pasado de su fecha de devolución.' },
  { clave: 'DEVUELTO', texto: 'Devueltos', vacio: 'Aún no se ha devuelto ningún préstamo.' },
]

export default function Bandeja() {
  const avisar = useAvisar()
  const abiertos = useDatos('/prestamos/bandeja')
  const [pestana, setPestana] = useState('SOLICITADO')
  const devueltos = useDatos(pestana === 'DEVUELTO' ? '/prestamos/bandeja?estado=DEVUELTO' : null)
  const carga = pestana === 'DEVUELTO' ? devueltos : abiertos
  const lista = pestana === 'DEVUELTO' ? devueltos.datos : abiertos.datos?.filter((p) => p.estado === pestana)
  const actual = PESTANAS.find((p) => p.clave === pestana)

  // Acciones con ventana: { tipo: 'rechazar' | 'entregar' | 'devolver' | 'sancionar' | 'ver', prestamo }
  const [accion, setAccion] = useState(null)
  const [ocupado, setOcupado] = useState(null)
  const cerrar = () => setAccion(null)

  function terminado(texto) {
    avisar(texto)
    setAccion(null)
    abiertos.recargar()
    if (pestana === 'DEVUELTO') devueltos.recargar()
  }

  async function ejecutar(prestamo, ruta, texto) {
    setOcupado(prestamo.id)
    try {
      await api(`/prestamos/${prestamo.id}/${ruta}`, { metodo: 'PUT' })
      terminado(texto)
    } catch (error) {
      avisar(error.message, 'error')
      abiertos.recargar()
    } finally {
      setOcupado(null)
    }
  }

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Bandeja</h1>
          <p>Solicitudes de tus laboratorios, de la más urgente a la menos urgente.</p>
        </div>
      </div>

      <div className="pestanas" role="tablist" aria-label="Estado de los préstamos">
        {PESTANAS.map((p) => {
          const cuantos = p.clave === 'DEVUELTO' ? null : abiertos.datos?.filter((x) => x.estado === p.clave).length
          return (
            <button key={p.clave} type="button" role="tab" aria-selected={pestana === p.clave}
              className={`pestana${pestana === p.clave ? ' activa' : ''}`} onClick={() => setPestana(p.clave)}>
              {p.texto}
              {cuantos > 0 && <span className={`contador${p.clave === 'VENCIDO' ? ' contador-alerta' : ''}`}>{cuantos}</span>}
            </button>
          )
        })}
      </div>

      <EstadoCarga {...carga}>
        {lista?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={ClipboardList} titulo="Todo al día">
              {actual.vacio}
            </Vacio>
          </div>
        ) : (
          <ul className="lista-prestamos">
            {lista?.map((p) => (
              <li key={p.id} className="tarjeta tarjeta-prestamo">
                <div className="prestamo-cabecera">
                  <div>
                    <strong>{p.solicitante.nombre}</strong>
                    <span className="texto-suave">
                      {p.solicitante.matricula || p.solicitante.correo} · Préstamo #{p.id}
                    </span>
                  </div>
                  <EstadoPrestamo prestamo={p} />
                </div>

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
                    <dt>Pidió</dt>
                    <dd>{fechaHora(p.fechaSolicitud)}</dd>
                  </div>
                  <div className={p.atrasado ? 'fecha-atrasada' : undefined}>
                    <dt>Devolver antes de</dt>
                    <dd>{fechaHora(p.fechaDevolucionLimite)}</dd>
                  </div>
                  <div>
                    <dt>Laboratorio</dt>
                    <dd>{p.laboratorio.nombre}</dd>
                  </div>
                </dl>
                {p.motivo && <p className="prestamo-motivo">“{p.motivo}”</p>}

                <div className="prestamo-acciones">
                  <button type="button" className="boton boton-fantasma" onClick={() => setAccion({ tipo: 'ver', prestamo: p })}>
                    <Eye aria-hidden="true" /> Detalle
                  </button>
                  {(p.estado === 'SOLICITADO' || p.estado === 'APROBADO') && (
                    <button type="button" className="boton boton-peligro-suave" disabled={ocupado === p.id}
                      onClick={() => setAccion({ tipo: 'rechazar', prestamo: p })}>
                      <X aria-hidden="true" /> Rechazar
                    </button>
                  )}
                  {p.estado === 'SOLICITADO' && (
                    <button type="button" className="boton boton-primario" disabled={ocupado === p.id}
                      onClick={() => ejecutar(p, 'aprobar', `Préstamo #${p.id} aprobado: avísale que pase por el equipo`)}>
                      <Check aria-hidden="true" /> {ocupado === p.id ? 'Aprobando…' : 'Aprobar'}
                    </button>
                  )}
                  {p.estado === 'APROBADO' && (
                    <button type="button" className="boton boton-primario" onClick={() => setAccion({ tipo: 'entregar', prestamo: p })}>
                      <PackageOpen aria-hidden="true" /> Entregar
                    </button>
                  )}
                  {(p.estado === 'ENTREGADO' || p.estado === 'VENCIDO') && (
                    <button type="button" className="boton boton-primario" onClick={() => setAccion({ tipo: 'devolver', prestamo: p })}>
                      <PackageCheck aria-hidden="true" /> Registrar devolución
                    </button>
                  )}
                  {(p.estado === 'VENCIDO' || p.estado === 'DEVUELTO') && (
                    <button type="button" className="boton boton-secundario" onClick={() => setAccion({ tipo: 'sancionar', prestamo: p })}>
                      <ShieldAlert aria-hidden="true" /> Sancionar
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </EstadoCarga>

      <Modal abierto={accion?.tipo === 'ver'} titulo="Detalle del préstamo" ancho="grande" alCerrar={cerrar}>
        {accion?.tipo === 'ver' && <DetallePrestamo prestamo={accion.prestamo} />}
      </Modal>

      <Modal abierto={accion?.tipo === 'rechazar'} titulo={`Rechazar préstamo #${accion?.prestamo.id}`} alCerrar={cerrar}>
        {accion?.tipo === 'rechazar' && (
          <FormularioRechazo prestamo={accion.prestamo} alCerrar={cerrar} alGuardar={() => terminado(`Préstamo #${accion.prestamo.id} rechazado`)} />
        )}
      </Modal>

      <Modal abierto={accion?.tipo === 'devolver'} titulo={`Devolución del préstamo #${accion?.prestamo.id}`} ancho="grande" alCerrar={cerrar}>
        {accion?.tipo === 'devolver' && (
          <FormularioDevolucion
            prestamo={accion.prestamo}
            alCerrar={cerrar}
            alGuardar={(devuelto, tipoSugerido) => {
              terminado(`Devolución del préstamo #${devuelto.id} registrada`)
              // Si regresó tarde, dañado o incompleto, se ofrece sancionar de una vez.
              if (tipoSugerido) setAccion({ tipo: 'sancionar', prestamo: devuelto, tipoSugerido })
            }}
          />
        )}
      </Modal>

      <Modal abierto={accion?.tipo === 'sancionar'} titulo="Sancionar" alCerrar={cerrar}>
        {accion?.tipo === 'sancionar' && (
          <FormularioSancion
            prestamo={accion.prestamo}
            tipoInicial={accion.tipoSugerido ?? (accion.prestamo.atrasado || accion.prestamo.estado === 'VENCIDO' ? 'RETRASO' : 'DANO')}
            alCerrar={cerrar}
            alGuardar={(s) => terminado(`Sanción registrada a ${s.usuario.nombre}`)}
          />
        )}
      </Modal>

      <Confirmar
        abierto={accion?.tipo === 'entregar'}
        titulo="Entregar equipo"
        mensaje={`¿Ya entregaste el equipo del préstamo #${accion?.prestamo.id} a ${accion?.prestamo.solicitante.nombre}? Quedará como prestado hasta que lo devuelva.`}
        textoAccion="Sí, entregado"
        ocupado={ocupado !== null}
        alConfirmar={() => ejecutar(accion.prestamo, 'entregar', `Préstamo #${accion.prestamo.id} entregado`)}
        alCancelar={cerrar}
      />
    </>
  )
}

function FormularioRechazo({ prestamo, alCerrar, alGuardar }) {
  const [motivo, setMotivo] = useState('')
  const [error, setError] = useState(null)
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)

  async function guardar(evento) {
    evento.preventDefault()
    if (!motivo.trim()) {
      setError('Escribe el motivo del rechazo')
      return
    }
    setGuardando(true)
    try {
      await api(`/prestamos/${prestamo.id}/rechazar`, { metodo: 'PUT', cuerpo: { motivo } })
      alGuardar()
    } catch (e) {
      setError(e.campos?.motivo)
      setMensaje(e.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <form className="formulario" onSubmit={guardar} noValidate>
      <Alerta tipo="error">{mensaje}</Alerta>
      <Campo etiqueta="Motivo" error={error} ayuda={`${prestamo.solicitante.nombre} lo verá en sus préstamos.`}>
        {(p) => (
          <textarea {...p} className="entrada" maxLength={500} value={motivo} autoFocus placeholder="Ej. El equipo está reservado para una práctica ese día."
            onChange={(e) => {
              setMotivo(e.target.value)
              setError(null)
            }} />
        )}
      </Campo>
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} texto="Rechazar" />
    </form>
  )
}

function FormularioDevolucion({ prestamo, alCerrar, alGuardar }) {
  const [estados, setEstados] = useState(() => Object.fromEntries(prestamo.equipos.map((e) => [e.id, 'BUENO'])))
  const [observaciones, setObservaciones] = useState('')
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const conProblema = Object.values(estados).some((v) => v !== 'BUENO')

  async function guardar(evento) {
    evento.preventDefault()
    setGuardando(true)
    setMensaje(null)
    try {
      const devuelto = await api(`/prestamos/${prestamo.id}/devolver`, {
        metodo: 'PUT',
        cuerpo: { equipos: Object.entries(estados).map(([equipoId, estado]) => ({ equipoId: Number(equipoId), estado })), observaciones },
      })
      const valores = Object.values(estados)
      const sugerido = valores.includes('PERDIDO') ? 'PERDIDA' : valores.includes('DANADO') ? 'DANO' : prestamo.atrasado ? 'RETRASO' : null
      alGuardar(devuelto, sugerido)
    } catch (e) {
      setMensaje(e.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <form className="formulario" onSubmit={guardar} noValidate>
      <Alerta tipo="error">{mensaje}</Alerta>
      {prestamo.atrasado && (
        <Alerta tipo="aviso">Se devuelve después de la fecha límite ({fechaHora(prestamo.fechaDevolucionLimite)}).</Alerta>
      )}
      <fieldset className="grupo-campos">
        <legend>¿Cómo regresó cada equipo?</legend>
        <ul className="lista-devolucion">
          {prestamo.equipos.map((e) => (
            <li key={e.id}>
              <span className="celda-principal">
                <Miniatura equipo={e} />
                <span>
                  <strong>{e.nombre}</strong>
                  <span className="texto-mono texto-suave">{e.numeroInventario}</span>
                </span>
              </span>
              <div className="opciones-devolucion" role="radiogroup" aria-label={`Estado de ${e.nombre}`}>
                {Object.entries(ESTADOS_DEVOLUCION).map(([clave, texto]) => (
                  <label key={clave} className={`opcion opcion-${clave}${estados[e.id] === clave ? ' elegida' : ''}`}>
                    <input type="radio" name={`equipo-${e.id}`} value={clave} checked={estados[e.id] === clave}
                      onChange={() => setEstados({ ...estados, [e.id]: clave })} />
                    {texto}
                  </label>
                ))}
              </div>
            </li>
          ))}
        </ul>
      </fieldset>
      {conProblema && (
        <p className="texto-suave">Lo dañado pasa a mantenimiento y lo perdido se da de baja. Después podrás sancionar.</p>
      )}
      <Campo etiqueta="Observaciones (opcional)">
        {(p) => (
          <textarea {...p} className="entrada" maxLength={500} value={observaciones} onChange={(e) => setObservaciones(e.target.value)}
            placeholder="Ej. Falta el cargador; la pantalla tiene un rayón." />
        )}
      </Campo>
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} texto="Registrar devolución" />
    </form>
  )
}
