import { AlertCircle, CheckCircle2, Info, TriangleAlert } from 'lucide-react'

const ICONOS = { error: AlertCircle, exito: CheckCircle2, aviso: TriangleAlert, info: Info }

export default function Alerta({ tipo = 'info', children }) {
  if (!children) {
    return null
  }
  const Icono = ICONOS[tipo]
  return (
    <div className={`alerta alerta-${tipo}`} role={tipo === 'error' ? 'alert' : 'status'}>
      <Icono aria-hidden="true" />
      <div>{children}</div>
    </div>
  )
}
