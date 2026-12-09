/** Etiqueta de color para un estado (los colores están en index.css). */
export default function Insignia({ estado, children }) {
  return <span className={`insignia insignia-${estado}`}>{children}</span>
}
