import { useState, type InputHTMLAttributes } from 'react'
import { Eye, EyeOff } from 'lucide-react'

type CampoContrasenaProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'type'>

/**
 * Campo de contraseña con botón para mostrarla u ocultarla (el "ojito").
 * Recibe las mismas props que un <input>, salvo `type`, que maneja el componente.
 */
export function CampoContrasena({ className = '', ...props }: CampoContrasenaProps) {
  const [visible, setVisible] = useState(false)

  return (
    <div className="relative">
      <input
        {...props}
        type={visible ? 'text' : 'password'}
        className={`w-full pr-14 ${className}`}
      />
      <button
        type="button"
        onClick={() => setVisible((v) => !v)}
        aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
        aria-pressed={visible}
        title={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
        className="absolute inset-y-0 right-1 my-auto flex size-11 items-center justify-center rounded-full text-tinta hover:bg-tinta/5"
      >
        {visible ? <EyeOff size={20} aria-hidden /> : <Eye size={20} aria-hidden />}
      </button>
    </div>
  )
}
