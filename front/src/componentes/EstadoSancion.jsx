import Insignia from './Insignia.jsx'

/** Estado legible de una sanción: vigente, levantada antes de tiempo o cumplida. */
export default function EstadoSancion({ sancion }) {
  if (sancion.vigente) return <Insignia estado="VENCIDO">Vigente</Insignia>
  if (!sancion.activa) return <Insignia estado="CANCELADO">Levantada</Insignia>
  return <Insignia estado="DEVUELTO">Cumplida</Insignia>
}
