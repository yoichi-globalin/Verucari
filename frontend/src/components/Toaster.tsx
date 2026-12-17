import { Link } from 'react-router'
import { useToast } from '@/stores/toast'

export function Toaster() {
  const { toast, hide } = useToast()
  if (!toast) return null

  return (
    <div className="pointer-events-none fixed inset-x-0 bottom-24 z-50 flex justify-center px-4 md:bottom-8">
      <div
        key={toast.id}
        role="status"
        className={`pointer-events-auto flex items-center gap-4 rounded-full px-5 py-3 text-sm text-white shadow-lg ${
          toast.tone === 'error' ? 'bg-sale' : 'bg-ink'
        }`}
      >
        <span>{toast.message}</span>
        {toast.link && (
          <Link to={toast.link.to} onClick={hide} className="font-bold text-leaf underline-offset-2 hover:underline">
            {toast.link.label}
          </Link>
        )}
      </div>
    </div>
  )
}
