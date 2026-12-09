import { ShieldCheck } from 'lucide-react'
import Alerta from '../../componentes/Alerta.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import EstadoSancion from '../../componentes/EstadoSancion.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useDatos } from '../../hooks/useDatos.js'
import { TIPOS_SANCION, fecha } from '../../utilidades/formato.js'

export default function MisSanciones() {
  const carga = useDatos('/sanciones/mias')
  const vigente = carga.datos?.find((s) => s.vigente)

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Mis sanciones</h1>
          <p>Se aplican al devolver tarde, dañado o incompleto. Mientras una está vigente no puedes pedir equipo.</p>
        </div>
      </div>

      <EstadoCarga {...carga}>
        {vigente && (
          <Alerta tipo="error">
            Tienes una sanción vigente hasta el <strong>{fecha(vigente.fechaFin)}</strong>. Si crees que es un error, habla con el encargado del{' '}
            {vigente.laboratorio?.nombre ?? 'laboratorio'}.
          </Alerta>
        )}
        {carga.datos?.length === 0 ? (
          <div className="tarjeta">
            <Vacio icono={ShieldCheck} titulo="Sin sanciones">
              Sigue así: devuelve el equipo a tiempo y en buen estado.
            </Vacio>
          </div>
        ) : (
          <div className="tabla-contenedor" style={{ marginTop: vigente ? '1rem' : 0 }}>
            <table className="tabla">
              <thead>
                <tr>
                  <th>Tipo</th>
                  <th>Motivo</th>
                  <th>Préstamo</th>
                  <th>Desde</th>
                  <th>Hasta</th>
                  <th>Estado</th>
                </tr>
              </thead>
              <tbody>
                {carga.datos?.map((s) => (
                  <tr key={s.id}>
                    <td>
                      <strong>{TIPOS_SANCION[s.tipo]}</strong>
                    </td>
                    <td className="celda-texto">{s.motivo}</td>
                    <td className="texto-suave sin-cortes">
                      {s.prestamoId ? `#${s.prestamoId}` : '—'}
                      {s.laboratorio ? ` · ${s.laboratorio.nombre}` : ''}
                    </td>
                    <td className="texto-suave sin-cortes">{fecha(s.fechaInicio)}</td>
                    <td className="texto-suave sin-cortes">{fecha(s.fechaFin)}</td>
                    <td>
                      <EstadoSancion sancion={s} />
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
