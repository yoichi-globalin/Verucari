import { Camera, X } from 'lucide-react'
import { useEffect, useId, useRef, useState } from 'react'
import { IMAGE_TYPES, imageProblem, MAX_IMAGES } from '@/lib/images'
import { toast } from '@/stores/toast'

/**
 * 사진 고르기 (리뷰 11 · 출품 12 공용).
 * 왼쪽 「📷 n / 5」 칸을 눌러 고르고, 미리보기의 ✕로 뺀다.
 */
export function ImagePicker({
  files,
  onChange,
  max = MAX_IMAGES,
  label,
  existing = [],
  onRemoveExisting,
  invalid,
}: {
  files: File[]
  onChange: (files: File[]) => void
  max?: number
  /** 수정 화면: 이미 올린 사진 주소. 새 사진보다 앞에 보이고 개수에 포함된다 */
  existing?: string[]
  onRemoveExisting?: (url: string) => void
  /** 오류 테두리 */
  invalid?: boolean
  /** 스크린 리더용 이름 */
  label: string
}) {
  const inputId = useId()
  const inputRef = useRef<HTMLInputElement>(null)

  // 미리보기 주소: 파일이 바뀌면 새로 만들고, 예전 것은 메모리에서 푼다.
  // 만들기와 풀기를 같은 effect에 둬야 StrictMode(effect 두 번 실행)에서도 깨지지 않는다.
  const [previews, setPreviews] = useState<string[]>([])
  useEffect(() => {
    const urls = files.map((f) => URL.createObjectURL(f))
    setPreviews(urls)
    return () => urls.forEach((url) => URL.revokeObjectURL(url))
  }, [files])

  const add = (picked: FileList | null) => {
    if (!picked?.length) return
    const ok: File[] = []
    for (const file of Array.from(picked)) {
      const problem = imageProblem(file)
      if (problem) toast(problem, { tone: 'error' })
      else ok.push(file)
    }
    const room = max - existing.length - files.length
    if (ok.length > room) toast(`写真は${max}枚までです`, { tone: 'error' })
    onChange([...files, ...ok.slice(0, room)])
    // 같은 파일을 다시 고를 수 있도록 비운다
    if (inputRef.current) inputRef.current.value = ''
  }

  return (
    <div className="flex flex-wrap gap-2">
      {existing.length + files.length < max && (
        <label
          htmlFor={inputId}
          className={`grid size-20 cursor-pointer place-items-center rounded-2xl border border-dashed ${invalid ? 'border-sale' : 'border-leaf-dark/60'} bg-leaf text-leaf-dark focus-within:ring-2 focus-within:ring-brown hover:bg-leaf/70`}
        >
          <span className="flex flex-col items-center gap-1 text-[11px] font-bold">
            <Camera className="size-4" />
            {existing.length + files.length} / {max}
          </span>
          <input
            ref={inputRef}
            id={inputId}
            type="file"
            accept={IMAGE_TYPES.join(',')}
            multiple
            aria-label={`${label}（${existing.length + files.length} / ${max}枚）`}
            className="sr-only"
            onChange={(e) => add(e.target.files)}
          />
        </label>
      )}
      {existing.map((url, i) => (
        <div key={url} className="relative size-20">
          <img src={url} alt={`${label} ${i + 1}枚目`} className="size-full rounded-2xl bg-beige object-cover" />
          {i === 0 && (
            <span className="absolute bottom-1 left-1 rounded-full bg-ink/70 px-1.5 text-[10px] text-white">表紙</span>
          )}
          <button
            type="button"
            onClick={() => onRemoveExisting?.(url)}
            aria-label={`${i + 1}枚目の写真を外す`}
            className="absolute -top-1.5 -right-1.5 grid size-6 place-items-center rounded-full bg-ink text-white shadow"
          >
            <X className="size-3.5" />
          </button>
        </div>
      ))}
      {previews.map((url, i) => (
        <div key={url} className="relative size-20">
          <img
            src={url}
            alt={`${label} ${existing.length + i + 1}枚目`}
            className="size-full rounded-2xl object-cover"
          />
          {existing.length + i === 0 && (
            <span className="absolute bottom-1 left-1 rounded-full bg-ink/70 px-1.5 text-[10px] text-white">表紙</span>
          )}
          <button
            type="button"
            onClick={() => onChange(files.filter((_, j) => j !== i))}
            aria-label={`${existing.length + i + 1}枚目の写真を外す`}
            className="absolute -top-1.5 -right-1.5 grid size-6 place-items-center rounded-full bg-ink text-white shadow"
          >
            <X className="size-3.5" />
          </button>
        </div>
      ))}
    </div>
  )
}
