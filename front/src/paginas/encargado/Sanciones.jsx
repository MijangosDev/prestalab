import { Plus, ShieldAlert, ShieldOff } from 'lucide-react'
import { useState } from 'react'
import { api } from '../../api/cliente.js'
import Confirmar from '../../componentes/Confirmar.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import FormularioSancion from '../../componentes/FormularioSancion.jsx'
import Insignia from '../../componentes/Insignia.jsx'
import Modal from '../../componentes/Modal.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useAvisar } from '../../componentes/notificaciones.js'
import { useDatos } from '../../hooks/useDatos.js'
import { TIPOS_SANCION, fecha } from '../../utilidades/formato.js'

/** Estado legible de una sanción: vigente, levantada antes de tiempo o cumplida. */
export function EstadoSancion({ sancion }) {
  if (sancion.vigente) return <Insignia estado="VENCIDO">Vigente</Insignia>
  if (!sancion.activa) return <Insignia estado="CANCELADO">Levantada</Insignia>
  return <Insignia estado="DEVUELTO">Cumplida</Insignia>
}

export default function Sanciones() {
  const avisar = useAvisar()
  const [soloVigentes, setSoloVigentes] = useState(true)
  const carga = useDatos(`/sanciones?vigentes=${soloVigentes}`)
  const [creando, setCreando] = useState(false)
  const opciones = useDatos(creando ? '/prestamos/bandeja?estado=ENTREGADO&estado=VENCIDO&estado=DEVUELTO' : null)
  const [levantando, setLevantando] = useState(null)
  const [ocupado, setOcupado] = useState(false)

  async function levantar() {
    setOcupado(true)
    try {
      await api(`/sanciones/${levantando.id}/levantar`, { metodo: 'PUT' })
      avisar(`Sanción de ${levantando.usuario.nombre} levantada`)
      carga.recargar()
    } catch (error) {
      avisar(error.message, 'error')
    } finally {
      setOcupado(false)
      setLevantando(null)
    }
  }

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Sanciones</h1>
          <p>Quien tiene una sanción vigente no puede pedir equipo hasta que termine.</p>
        </div>
        <button type="button" className="boton boton-primario" onClick={() => setCreando(true)}>
          <Plus aria-hidden="true" /> Nueva sanción
        </button>
      </div>

      <div className="barra-herramientas">
        <label className="casilla">
          <input type="checkbox" checked={soloVigentes} onChange={(e) => setSoloVigentes(e.target.checked)} />
          Solo vigentes
        </label>
      </div>

      <EstadoCarga {...carga}>
        {carga.datos?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={ShieldAlert} titulo={soloVigentes ? 'Nadie está sancionado' : 'Aún no hay sanciones'}>
              Las sanciones se registran desde la bandeja al recibir equipo tarde, dañado o incompleto.
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor">
            <table className="tabla">
              <thead>
                <tr>
                  <th>Persona</th>
                  <th>Tipo</th>
                  <th>Motivo</th>
                  <th>Desde</th>
                  <th>Hasta</th>
                  <th>Estado</th>
                  <th>
                    <span className="solo-lector">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {carga.datos?.map((s) => (
                  <tr key={s.id}>
                    <td className="sin-cortes">
                      <strong>{s.usuario.nombre}</strong>
                      <div className="texto-suave">
                        {s.prestamoId ? `Préstamo #${s.prestamoId}` : ''}
                        {s.laboratorio ? ` · ${s.laboratorio.nombre}` : ''}
                      </div>
                    </td>
                    <td>{TIPOS_SANCION[s.tipo]}</td>
                    <td className="texto-suave celda-texto">{s.motivo}</td>
                    <td className="texto-suave sin-cortes">{fecha(s.fechaInicio)}</td>
                    <td className="texto-suave sin-cortes">{fecha(s.fechaFin)}</td>
                    <td>
                      <EstadoSancion sancion={s} />
                    </td>
                    <td>
                      <div className="acciones">
                        {s.vigente && (
                          <button type="button" className="boton boton-secundario boton-chico" onClick={() => setLevantando(s)}>
                            <ShieldOff aria-hidden="true" /> Levantar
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

      <Modal abierto={creando} titulo="Nueva sanción" alCerrar={() => setCreando(false)}>
        {creando &&
          (opciones.datos ? (
            <FormularioSancion
              opciones={opciones.datos}
              alCerrar={() => setCreando(false)}
              alGuardar={(s) => {
                avisar(`Sanción registrada a ${s.usuario.nombre}`)
                setCreando(false)
                carga.recargar()
              }}
            />
          ) : (
            <EstadoCarga {...opciones} />
          ))}
      </Modal>

      <Confirmar
        abierto={levantando !== null}
        titulo="Levantar sanción"
        mensaje={`¿Levantar la sanción de ${levantando?.usuario.nombre}? Podrá volver a pedir equipo de inmediato.`}
        textoAccion="Levantar"
        ocupado={ocupado}
        alConfirmar={levantar}
        alCancelar={() => setLevantando(null)}
      />
    </>
  )
}
