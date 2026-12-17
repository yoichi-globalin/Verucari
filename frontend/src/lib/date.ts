const jstFormatter = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Tokyo' })

/** 오늘 날짜 YYYY-MM-DD (일본 표준시) */
export const todayJst = () => jstFormatter.format(new Date())

/** YYYY-MM-DD 두 날짜 사이 일수 */
const DAY = 86_400_000
export const daysBetween = (from: string, to: string) => Math.round((Date.parse(to) - Date.parse(from)) / DAY)

/** YYYY-MM-DD에 n일 더하기 */
export const addDays = (date: string, n: number) => new Date(Date.parse(date) + n * DAY).toISOString().slice(0, 10)

/** ISO 8601 시각 → 일본 표준시 날짜 YYYY-MM-DD */
export const toJstDate = (iso: string) => jstFormatter.format(new Date(iso))
