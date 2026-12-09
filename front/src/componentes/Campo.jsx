import { useId } from 'react'

/**
 * Etiqueta + control + mensaje de error accesibles.
 * children recibe las props que conectan el control con su etiqueta y su error.
 */
export default function Campo({ etiqueta, error, ayuda, children }) {
  const id = useId()
  const idError = `${id}-error`
  const idAyuda = `${id}-ayuda`
  const descritoPor = [error && idError, ayuda && idAyuda].filter(Boolean).join(' ') || undefined
  return (
    <div className="campo">
      <label htmlFor={id}>{etiqueta}</label>
      {children({ id, 'aria-invalid': error ? 'true' : undefined, 'aria-describedby': descritoPor })}
      {ayuda && !error && (
        <span id={idAyuda} className="campo-ayuda">
          {ayuda}
        </span>
      )}
      {error && (
        <span id={idError} className="campo-error">
          {error}
        </span>
      )}
    </div>
  )
}
