/** 사진 업로드 공통 규칙 (리뷰 11 · 출품 12). 최종 검사는 서버가 한다 (분석서: 업로드 파일 검사). */
export const MAX_IMAGES = 5
export const MAX_IMAGE_MB = 5
export const IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp']

/** 받을 수 없는 파일이면 이유를, 괜찮으면 null */
export function imageProblem(file: File) {
  if (!IMAGE_TYPES.includes(file.type)) return `「${file.name}」はJPEG・PNG・WebPの画像ではありません`
  if (file.size > MAX_IMAGE_MB * 1024 * 1024) return `「${file.name}」は${MAX_IMAGE_MB}MBを超えています`
  return null
}
