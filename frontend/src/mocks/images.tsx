import { renderToStaticMarkup } from 'react-dom/server'
import { VegeIcon, type VegeKind } from '@/components/VegeIcon'
import { VEGE_BG_HEX } from '@/lib/labels'

/**
 * 목업 상품 사진. 실제로는 S3 주소가 오지만, 개발 중에는 채소 캐릭터를 그린 SVG를 사진처럼 쓴다.
 * variant마다 각도를 바꿔서 여러 장처럼 보이게 한다.
 */
const TRANSFORMS = ['', 'rotate(-16 32 32)', 'rotate(14 32 32)', 'rotate(-6 32 32) translate(-4 2)']

export function mockImageSvg(kind: VegeKind, variant: number) {
  return renderToStaticMarkup(
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="480" height="480">
      <rect width="64" height="64" fill={VEGE_BG_HEX[kind]} />
      <g transform={TRANSFORMS[variant % TRANSFORMS.length]}>
        <g transform="translate(18 18) scale(0.44)">
          <VegeIcon kind={kind} size={64} />
        </g>
      </g>
    </svg>,
  )
}
