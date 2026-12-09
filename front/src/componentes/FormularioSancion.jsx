import { useState } from 'react'
import { api } from '../api/cliente.js'
import { TIPOS_SANCION } from '../utilidades/formato.js'
import AccionesFormulario from './AccionesFormulario.jsx'
import Alerta from './Alerta.jsx'
import Campo from './Campo.jsx'

/** Días sugeridos por tipo; el encargado puede cambiarlos (1 a 90). */
const DIAS_SUGERIDOS = { RETRASO: 3, DANO: 15, PERDIDA: 30 }

/**
 * Sanciona al solicitante de un préstamo. Si no se da `prestamo`, se elige
 * de la lista `opciones`.
 */
export default function FormularioSancion({ prestamo, opciones = [], tipoInicial = 'RETRASO', alCerrar, alGuardar }) {
  const [datos, setDatos] = useState({
    prestamoId: prestamo?.id ?? '',
    tipo: tipoInicial,
    dias: String(DIAS_SUGERIDOS[tipoInicial]),
    motivo: '',
  })
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const elegido = prestamo ?? opciones.find((p) => String(p.id) === String(datos.prestamoId))

  const cambiar = (campo) => (e) => {
    const valor = e.target.value
    const nuevos = { ...datos, [campo]: valor }
    // Al cambiar de tipo se propone su duración, salvo que ya la hayan editado.
    if (campo === 'tipo' && datos.dias === String(DIAS_SUGERIDOS[datos.tipo])) {
      nuevos.dias = String(DIAS_SUGERIDOS[valor])
    }
    setDatos(nuevos)
    setErrores({ ...errores, [campo]: undefined })
  }

  async function guardar(evento) {
    evento.preventDefault()
    const dias = Number(datos.dias)
    const faltan = {}
    if (!datos.prestamoId) faltan.prestamoId = 'Elige el préstamo'
    if (!Number.isInteger(dias) || dias < 1 || dias > 90) faltan.dias = 'De 1 a 90 días'
    if (!datos.motivo.trim()) faltan.motivo = 'Describe el motivo'
    setErrores(faltan)
    if (Object.keys(faltan).length > 0) {
      return
    }
    setGuardando(true)
    setMensaje(null)
    try {
      const sancion = await api('/sanciones', {
        metodo: 'POST',
        cuerpo: { prestamoId: Number(datos.prestamoId), tipo: datos.tipo, dias, motivo: datos.motivo },
      })
      alGuardar(sancion)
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
      {prestamo ? (
        <p className="texto-suave">
          Se aplicará a <strong>{prestamo.solicitante.nombre}</strong> por el préstamo #{prestamo.id}. Mientras esté vigente no podrá pedir
          equipo.
        </p>
      ) : (
        <Campo etiqueta="Préstamo" error={errores.prestamoId} ayuda={elegido ? `Se aplicará a ${elegido.solicitante.nombre}.` : undefined}>
          {(p) => (
            <select {...p} className="entrada" value={datos.prestamoId} onChange={cambiar('prestamoId')} autoFocus>
              <option value="">Elige…</option>
              {opciones.map((o) => (
                <option key={o.id} value={o.id}>
                  #{o.id} · {o.solicitante.nombre} · {o.equipos[0]?.nombre}
                  {o.equipos.length > 1 ? ` y ${o.equipos.length - 1} más` : ''}
                </option>
              ))}
            </select>
          )}
        </Campo>
      )}
      <div className="formulario-columnas">
        <Campo etiqueta="Tipo" error={errores.tipo}>
          {(p) => (
            <select {...p} className="entrada" value={datos.tipo} onChange={cambiar('tipo')}>
              {Object.entries(TIPOS_SANCION).map(([clave, texto]) => (
                <option key={clave} value={clave}>
                  {texto}
                </option>
              ))}
            </select>
          )}
        </Campo>
        <Campo etiqueta="Días sin poder pedir" error={errores.dias}>
          {(p) => <input {...p} type="number" min={1} max={90} className="entrada" value={datos.dias} onChange={cambiar('dias')} />}
        </Campo>
      </div>
      <Campo etiqueta="Motivo" error={errores.motivo}>
        {(p) => (
          <textarea {...p} className="entrada" maxLength={500} value={datos.motivo} onChange={cambiar('motivo')}
            placeholder="Ej. Devolvió la laptop dos días tarde." autoFocus={Boolean(prestamo)} />
        )}
      </Campo>
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} texto="Sancionar" />
    </form>
  )
}
