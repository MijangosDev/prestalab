import { Check, ClipboardList, LayoutGrid, Plus, Search, ShoppingBasket, X } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api, urlFoto } from '../../api/cliente.js'
import AccionesFormulario from '../../componentes/AccionesFormulario.jsx'
import Alerta from '../../componentes/Alerta.jsx'
import Campo from '../../componentes/Campo.jsx'
import EstadoCarga from '../../componentes/EstadoCarga.jsx'
import Miniatura from '../../componentes/Miniatura.jsx'
import Modal from '../../componentes/Modal.jsx'
import Vacio from '../../componentes/Vacio.jsx'
import { useAvisar } from '../../componentes/notificaciones.js'
import { useDatos } from '../../hooks/useDatos.js'
import { consulta, useRetrasado } from '../../hooks/useRetrasado.js'
import { fecha } from '../../utilidades/formato.js'
import './catalogo.css'

/** Reglas del back (ReglasPrestamo): se repiten aquí para avisar antes de enviar. */
const MAX_EQUIPOS = 5
const MAX_ABIERTOS = 3
const ABIERTOS = ['SOLICITADO', 'APROBADO', 'ENTREGADO', 'VENCIDO']
const MINUTOS_MINIMOS = 30
const DIAS_MAXIMOS = 14

/** Lo que impide pedir equipo ahora mismo, o null si puede pedir. */
function impedimento(prestamos, sanciones) {
  const vigente = sanciones?.find((s) => s.vigente)
  if (vigente) {
    return `Tienes una sanción vigente hasta el ${fecha(vigente.fechaFin)}. Podrás pedir equipo cuando termine.`
  }
  if (prestamos?.some((p) => p.estado === 'VENCIDO')) {
    return 'Tienes un préstamo vencido. Devuélvelo para poder pedir más equipo.'
  }
  if (prestamos && prestamos.filter((p) => ABIERTOS.includes(p.estado)).length >= MAX_ABIERTOS) {
    return `Ya tienes ${MAX_ABIERTOS} préstamos en curso, el máximo. Devuelve o cancela alguno para pedir más.`
  }
  return null
}

export default function Catalogo() {
  const avisar = useAvisar()
  const navegar = useNavigate()
  const categorias = useDatos('/categorias')
  const laboratorios = useDatos('/laboratorios')
  const mios = useDatos('/prestamos/mios')
  const sanciones = useDatos('/sanciones/mias')
  const [filtros, setFiltros] = useState({ texto: '', categoriaId: '', laboratorioId: '' })
  const texto = useRetrasado(filtros.texto)
  const carga = useDatos(`/equipos${consulta({ ...filtros, texto })}`)
  const [elegidos, setElegidos] = useState([])
  const [pidiendo, setPidiendo] = useState(false)
  const [aviso, setAviso] = useState(null)
  const bloqueo = impedimento(mios.datos, sanciones.datos)
  const filtro = (campo) => (e) => setFiltros({ ...filtros, [campo]: e.target.value })
  const hayFiltros = Object.values(filtros).some(Boolean)

  function agregar(equipo) {
    setAviso(null)
    if (elegidos.length > 0 && elegidos[0].laboratorio.id !== equipo.laboratorio.id) {
      setAviso(`Tu solicitud es del ${elegidos[0].laboratorio.nombre}. Todo el equipo de un préstamo debe ser del mismo laboratorio.`)
      return
    }
    if (elegidos.length >= MAX_EQUIPOS) {
      setAviso(`Puedes pedir hasta ${MAX_EQUIPOS} equipos por préstamo.`)
      return
    }
    setElegidos([...elegidos, equipo])
  }

  function quitar(equipo) {
    setAviso(null)
    setElegidos(elegidos.filter((e) => e.id !== equipo.id))
  }

  return (
    <>
      <div className="pagina-encabezado">
        <div>
          <h1>Catálogo</h1>
          <p>Elige el equipo que necesitas, de un mismo laboratorio, y envía tu solicitud.</p>
        </div>
      </div>

      {bloqueo && <Alerta tipo="aviso">{bloqueo}</Alerta>}

      <div className="barra-herramientas" role="search">
        <div className="buscador">
          <Search aria-hidden="true" />
          <input type="search" className="entrada" placeholder="¿Qué necesitas? Laptop, proyector…" aria-label="Buscar equipo"
            value={filtros.texto} onChange={filtro('texto')} />
        </div>
        <select className="entrada" aria-label="Filtrar por categoría" value={filtros.categoriaId} onChange={filtro('categoriaId')}>
          <option value="">Todas las categorías</option>
          {categorias.datos?.filter((c) => c.activo).map((c) => (
            <option key={c.id} value={c.id}>
              {c.nombre}
            </option>
          ))}
        </select>
        <select className="entrada" aria-label="Filtrar por laboratorio" value={filtros.laboratorioId} onChange={filtro('laboratorioId')}>
          <option value="">Todos los laboratorios</option>
          {laboratorios.datos?.filter((l) => l.activo).map((l) => (
            <option key={l.id} value={l.id}>
              {l.nombre}
            </option>
          ))}
        </select>
      </div>

      <div className="catalogo">
        <EstadoCarga {...carga}>
          {carga.datos?.length === 0 ? (
            <div className="tarjeta">
              <Vacio icono={LayoutGrid} titulo={hayFiltros ? 'No encontramos ese equipo' : 'No hay equipo disponible'}>
                {hayFiltros ? 'Prueba con otra palabra o quita los filtros.' : 'Vuelve más tarde: todo está prestado o en mantenimiento.'}
              </Vacio>
            </div>
          ) : (
            <ul className="rejilla-equipos">
              {carga.datos?.map((e) => {
                const elegido = elegidos.some((x) => x.id === e.id)
                return (
                  <li key={e.id} className={`tarjeta-equipo${elegido ? ' elegido' : ''}`}>
                    <div className="equipo-foto">
                      {urlFoto(e) ? <img src={urlFoto(e)} alt="" loading="lazy" /> : <Miniatura equipo={e} />}
                    </div>
                    <div className="equipo-cuerpo">
                      <span className="equipo-categoria">{e.categoria.nombre}</span>
                      <h2>{e.nombre}</h2>
                      <span className="texto-suave">
                        {e.laboratorio.nombre} · <span className="texto-mono">{e.numeroInventario}</span>
                      </span>
                      {e.descripcion && <p className="equipo-descripcion">{e.descripcion}</p>}
                    </div>
                    {elegido ? (
                      <button type="button" className="boton boton-elegido" onClick={() => quitar(e)} aria-label={`Quitar ${e.nombre} de la solicitud`}>
                        <Check aria-hidden="true" /> En tu solicitud
                      </button>
                    ) : (
                      <button type="button" className="boton boton-primario" onClick={() => agregar(e)} disabled={Boolean(bloqueo)}
                        aria-label={`Agregar ${e.nombre} a la solicitud`}>
                        <Plus aria-hidden="true" /> Agregar
                      </button>
                    )}
                  </li>
                )
              })}
            </ul>
          )}
        </EstadoCarga>

        <aside className={`solicitud${elegidos.length > 0 ? ' con-equipo' : ''}`} aria-label="Tu solicitud">
          <h2>
            <ShoppingBasket aria-hidden="true" /> Tu solicitud
            {elegidos.length > 0 && (
              <span className="contador">
                {elegidos.length}/{MAX_EQUIPOS}
              </span>
            )}
          </h2>
          {aviso && <Alerta tipo="aviso">{aviso}</Alerta>}
          {elegidos.length === 0 ? (
            <p className="texto-suave">Agrega equipo del catálogo. Hasta {MAX_EQUIPOS}, del mismo laboratorio.</p>
          ) : (
            <>
              <p className="texto-suave">{elegidos[0].laboratorio.nombre}</p>
              <ul className="solicitud-lista">
                {elegidos.map((e) => (
                  <li key={e.id}>
                    <Miniatura equipo={e} />
                    <span className="solicitud-nombre">{e.nombre}</span>
                    <button type="button" className="boton boton-fantasma boton-icono" onClick={() => quitar(e)} aria-label={`Quitar ${e.nombre}`}>
                      <X />
                    </button>
                  </li>
                ))}
              </ul>
              <button type="button" className="boton boton-primario boton-bloque" onClick={() => setPidiendo(true)} disabled={Boolean(bloqueo)}>
                <ClipboardList aria-hidden="true" /> Continuar
              </button>
            </>
          )}
        </aside>
      </div>

      <Modal abierto={pidiendo} titulo="Enviar solicitud" alCerrar={() => setPidiendo(false)}>
        {pidiendo && (
          <FormularioSolicitud
            equipos={elegidos}
            alCerrar={() => setPidiendo(false)}
            alGuardar={(p) => {
              avisar(`Solicitud #${p.id} enviada. Te avisaremos en "Mis préstamos" cuando la aprueben.`)
              setElegidos([])
              setPidiendo(false)
              navegar('/mis-prestamos')
            }}
          />
        )}
      </Modal>
    </>
  )
}

/** Fecha local para <input type="datetime-local">: "2026-12-10T14:00". */
function paraEntrada(d) {
  const dos = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${dos(d.getMonth() + 1)}-${dos(d.getDate())}T${dos(d.getHours())}:${dos(d.getMinutes())}`
}

/** Por defecto: mañana a la siguiente hora en punto. */
function devolucionSugerida() {
  const d = new Date(Date.now() + 24 * 3600e3)
  d.setMinutes(0, 0, 0)
  d.setHours(d.getHours() + 1)
  return paraEntrada(d)
}

function FormularioSolicitud({ equipos, alCerrar, alGuardar }) {
  const [limite, setLimite] = useState(devolucionSugerida)
  const [motivo, setMotivo] = useState('')
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const [ahora] = useState(() => Date.now())
  const minimo = paraEntrada(new Date(ahora + (MINUTOS_MINIMOS + 1) * 60e3))
  const maximo = paraEntrada(new Date(ahora + DIAS_MAXIMOS * 24 * 3600e3))

  async function guardar(evento) {
    evento.preventDefault()
    const elegida = new Date(limite)
    const minutos = (elegida.getTime() - Date.now()) / 60e3
    let error
    if (!limite || Number.isNaN(elegida.getTime())) error = 'Indica cuándo lo devolverás'
    else if (minutos < MINUTOS_MINIMOS) error = `Debe ser al menos ${MINUTOS_MINIMOS} minutos después de ahora`
    else if (minutos > DIAS_MAXIMOS * 24 * 60) error = `Máximo ${DIAS_MAXIMOS} días`
    setErrores(error ? { fechaDevolucionLimite: error } : {})
    if (error) {
      return
    }
    setGuardando(true)
    setMensaje(null)
    try {
      const prestamo = await api('/prestamos', {
        metodo: 'POST',
        cuerpo: { equipoIds: equipos.map((e) => e.id), fechaDevolucionLimite: elegida.toISOString(), motivo },
      })
      alGuardar(prestamo)
    } catch (e) {
      setErrores(e.campos ?? {})
      setMensaje(e.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <form className="formulario" onSubmit={guardar} noValidate>
      <Alerta tipo="error">{mensaje}</Alerta>
      <div>
        <p className="texto-suave">
          {equipos.length} {equipos.length === 1 ? 'equipo' : 'equipos'} del {equipos[0].laboratorio.nombre}:
        </p>
        <ul className="solicitud-resumen">
          {equipos.map((e) => (
            <li key={e.id}>{e.nombre}</li>
          ))}
        </ul>
      </div>
      <Campo etiqueta="¿Cuándo lo devolverás?" error={errores.fechaDevolucionLimite} ayuda={`Entre ${MINUTOS_MINIMOS} minutos y ${DIAS_MAXIMOS} días a partir de ahora.`}>
        {(p) => (
          <input {...p} type="datetime-local" className="entrada" value={limite} min={minimo} max={maximo}
            onChange={(e) => {
              setLimite(e.target.value)
              setErrores({})
            }} />
        )}
      </Campo>
      <Campo etiqueta="¿Para qué lo necesitas? (opcional)" error={errores.motivo}>
        {(p) => (
          <textarea {...p} className="entrada" maxLength={255} value={motivo} onChange={(e) => setMotivo(e.target.value)}
            placeholder="Ej. Práctica de redes de la materia de Conmutación." />
        )}
      </Campo>
      <p className="texto-suave">El encargado revisará tu solicitud. Cuando la apruebe, pasa al laboratorio por tu equipo.</p>
      <AccionesFormulario alCancelar={alCerrar} ocupado={guardando} texto="Enviar solicitud" />
    </form>
  )
}
