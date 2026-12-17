import { api } from './client'
import type { CreateReviewRequest, CreateReviewResponse } from './types'

/**
 * 리뷰 작성 — multipart/form-data
 *   request: JSON (CreateReviewRequest)
 *   images:  사진 파일 0~5장 (서버가 검사 후 S3에 저장)
 * Spring: @RequestPart("request") CreateReviewRequest, @RequestPart(value = "images", required = false) List<MultipartFile>
 */
export async function createReview(request: CreateReviewRequest, images: File[]) {
  const form = new FormData()
  form.append('request', new Blob([JSON.stringify(request)], { type: 'application/json' }))
  images.forEach((file) => form.append('images', file))
  const { data } = await api.post<CreateReviewResponse>('/reviews', form)
  return data
}
